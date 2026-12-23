package main

import (
	"context"
	"database/sql"
	"fmt"
	"os"

	"jobdog/scraper-worker/config"
	"jobdog/scraper-worker/database"
	"jobdog/scraper-worker/posting/eligibility"
	"jobdog/scraper-worker/repository"
	"jobdog/scraper-worker/scraper"

	"github.com/rs/zerolog"
)

const boardsPerPlatform = 12

var tabs = map[string]string{
	"internships": `entry_type = 'INTERN'`,
	"new grad":    `entry_type IN ('NEW_GRAD_COHORT', 'ENTRY_LEVEL_OPEN')`,
}

func main() {
	zerolog.SetGlobalLevel(zerolog.WarnLevel)
	if os.Getenv("DRY_RUN_DATABASE_URL") == "" {
		fail(fmt.Errorf("DRY_RUN_DATABASE_URL must name an empty, throwaway database"))
	}
	cfg, err := config.Load()
	check(err)
	db, err := database.Connect(os.Getenv("DRY_RUN_DATABASE_URL"))
	check(err)
	defer db.Close()

	var existing int
	check(db.QueryRow(`SELECT count(*) FROM jobs`).Scan(&existing))
	if existing > 0 {
		fail(fmt.Errorf("refusing to run: the database already holds %d jobs", existing))
	}

	repo := repository.NewJobRepository(db)
	scrape(cfg, repo)
	before := activeJobs(db.DB)
	check(scraper.MergeDuplicates(repo))
	fmt.Printf("active before merging: %d, after: %d\n", before, activeJobs(db.DB))

	passed := true
	for tab, condition := range tabs {
		passed = inspectTab(db.DB, tab, condition) && passed
	}
	passed = inspectTitles(db.DB) && passed
	printFacts(db.DB)
	if !passed {
		os.Exit(1)
	}
}

func scrape(cfg *config.Config, repo *repository.JobRepository) {
	ctx := context.Background()
	cohorts := scraper.NewCohortResolver(repo, scraper.NewGradYearClassifier(scraper.GradYearClassifierConfig{}))

	github, greenhouse := scraper.NewGitHubScraper(repo), scraper.NewGreenhouseScraper(repo)
	lever, ashby := scraper.NewLeverScraper(repo), scraper.NewAshbyScraper(repo)
	github.SetCohortResolver(cohorts)
	greenhouse.SetCohortResolver(cohorts)
	lever.SetCohortResolver(cohorts)
	ashby.SetCohortResolver(cohorts)

	for _, list := range cfg.Aggregators {
		_, err := github.ScrapeRepo(ctx, list.Repo, list.EmploymentType)
		report(list.Repo, err)
	}
	for _, board := range firstOf(cfg.GreenhouseSources) {
		report(board.Company, greenhouse.ScrapeCompany(ctx, board.Company, board.BoardToken))
	}
	for _, board := range firstOf(cfg.LeverSources) {
		report(board.Company, lever.ScrapeCompany(ctx, board.Company, board.Slug))
	}
	for _, board := range firstOf(cfg.AshbySources) {
		report(board.Company, ashby.ScrapeCompany(ctx, board.Company, board.Token))
	}
}

func firstOf[T any](sources []T) []T {
	return sources[:min(len(sources), boardsPerPlatform)]
}

func activeJobs(db *sql.DB) (count int) {
	check(db.QueryRow(`SELECT count(*) FROM jobs WHERE status = 'ACTIVE'`).Scan(&count))
	return count
}

func inspectTab(db *sql.DB, tab, condition string) bool {
	rows, err := db.Query(`
		WITH shown AS (
			SELECT id, title, company, COALESCE(location, '') AS location, source_url,
			       regexp_replace(lower(company), '[^a-z0-9]', '', 'g') AS company_key,
			       regexp_replace(lower(title), '[^a-z0-9+#]', '', 'g') AS title_key
			FROM jobs
			WHERE status = 'ACTIVE' AND role_category = 'SOFTWARE' AND location_scope = 'US_OR_REMOTE' AND ` + condition + `
			ORDER BY CASE entry_type WHEN 'ENTRY_LEVEL_OPEN' THEN 1 ELSE 0 END, COALESCE(posted_at, created_at) DESC, id
			LIMIT 100
		)
		SELECT a.company, a.title, a.location, b.location, a.source_url, b.source_url
		FROM shown a JOIN shown b ON a.id < b.id AND a.company_key = b.company_key AND a.title_key = b.title_key
	`)
	check(err)
	defer rows.Close()

	duplicates, variants := 0, 0
	for rows.Next() {
		var company, title, firstPlace, secondPlace, firstURL, secondURL string
		check(rows.Scan(&company, &title, &firstPlace, &secondPlace, &firstURL, &secondURL))
		if firstPlace != secondPlace {
			variants++
			fmt.Printf("  [%s] other location: %s | %s | %s <> %s\n", tab, company, title, firstPlace, secondPlace)
			continue
		}
		duplicates++
		fmt.Printf("  [%s] DUPLICATE: %s | %s | %s\n    %s\n    %s\n", tab, company, title, firstPlace, firstURL, secondURL)
	}
	check(rows.Err())
	fmt.Printf("%s, first 100: %d duplicate pairs, %d same-title pairs in other locations\n", tab, duplicates, variants)
	return duplicates <= 1
}

func inspectTitles(db *sql.DB) bool {
	rows, err := db.Query(`SELECT title FROM jobs`)
	check(err)
	defer rows.Close()

	total, marked := 0, 0
	for rows.Next() {
		var title string
		check(rows.Scan(&title))
		total++
		if eligibility.HasMarkers(title) {
			marked++
		}
	}
	check(rows.Err())
	fmt.Printf("titles with eligibility symbols: %d of %d\n", marked, total)
	return marked == 0 && total > 0
}

func printFacts(db *sql.DB) {
	var sponsorship, citizenship, clearance, degree, pay int
	check(db.QueryRow(`
		SELECT count(*) FILTER (WHERE no_sponsorship), count(*) FILTER (WHERE citizenship_required),
		       count(*) FILTER (WHERE clearance_required), count(*) FILTER (WHERE advanced_degree),
		       count(*) FILTER (WHERE pay_min IS NOT NULL)
		FROM jobs WHERE status = 'ACTIVE'
	`).Scan(&sponsorship, &citizenship, &clearance, &degree, &pay))
	fmt.Printf("facts found: no sponsorship %d, citizenship %d, clearance %d, advanced degree %d, pay %d\n",
		sponsorship, citizenship, clearance, degree, pay)
}

func report(source string, err error) {
	if err != nil {
		fmt.Printf("  skipped %s: %v\n", source, err)
	}
}

func check(err error) {
	if err != nil {
		fail(err)
	}
}

func fail(err error) {
	fmt.Fprintln(os.Stderr, err)
	os.Exit(1)
}
