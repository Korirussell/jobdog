package repository

import (
	"os"
	"testing"

	"jobdog/scraper-worker/database"
	"jobdog/scraper-worker/models"

	"github.com/google/uuid"
)

func testRepository(t *testing.T) *JobRepository {
	t.Helper()
	url := os.Getenv("TEST_DATABASE_URL")
	if url == "" {
		t.Skip("TEST_DATABASE_URL is not set")
	}
	db, err := database.Connect(url)
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { db.Close() })
	return NewJobRepository(db)
}

func testJob(source string) *models.Job {
	id := uuid.NewString()
	return &models.Job{
		Source: source, SourceJobID: id, SourceURL: "https://jobs.example.com/" + id,
		Title: "Software Engineer Intern", Company: "Acme " + id, Location: "Austin, TX",
		EmploymentType: "INTERNSHIP", DescriptionText: "Build things. We cannot sponsor visas.", Status: "ACTIVE",
		RoleCategory: "SOFTWARE", LocationScope: "US_OR_REMOTE", FactsVersion: 1,
	}
}

func save(t *testing.T, repo *JobRepository, job *models.Job) string {
	t.Helper()
	id, _, err := repo.UpsertJob(job)
	if err != nil {
		t.Fatal(err)
	}
	return id
}

func statusOf(t *testing.T, repo *JobRepository, id string) (status string, mergedInto *string) {
	t.Helper()
	if err := repo.db.QueryRow(`SELECT status, merged_into FROM jobs WHERE id = $1`, id).Scan(&status, &mergedInto); err != nil {
		t.Fatal(err)
	}
	return status, mergedInto
}

func TestAMergedJobStaysClosedWhileTheKeptOneIsOpen(t *testing.T) {
	repo := testRepository(t)
	kept, duplicate := testJob("greenhouse"), testJob("github-simplify")
	keptID, duplicateID := save(t, repo, kept), save(t, repo, duplicate)

	if merged, err := repo.CloseMerged(duplicateID, keptID, "SAME_LISTING"); err != nil || !merged {
		t.Fatalf("merge failed: %v %v", merged, err)
	}
	save(t, repo, duplicate)
	if status, target := statusOf(t, repo, duplicateID); status != "CLOSED" || target == nil || *target != keptID {
		t.Errorf("after a new scrape: status %s, merged into %v", status, target)
	}

	if _, err := repo.CloseJobsByID([]string{keptID}); err != nil {
		t.Fatal(err)
	}
	save(t, repo, duplicate)
	if status, target := statusOf(t, repo, duplicateID); status != "ACTIVE" || target != nil {
		t.Errorf("after the kept job closed: status %s, merged into %v", status, target)
	}
}

func TestMergesNeverFormChains(t *testing.T) {
	repo := testRepository(t)
	a, b, c := save(t, repo, testJob("github-a")), save(t, repo, testJob("lever")), save(t, repo, testJob("greenhouse"))
	for _, pair := range [][2]string{{a, b}, {b, c}} {
		if _, err := repo.CloseMerged(pair[0], pair[1], "SAME_LISTING"); err != nil {
			t.Fatal(err)
		}
	}
	if _, target := statusOf(t, repo, a); target == nil || *target != c {
		t.Errorf("the first merge points to %v, want %s", target, c)
	}
}

func TestListEligibilityMovesToTheKeptJob(t *testing.T) {
	repo := testRepository(t)
	kept, duplicate := testJob("greenhouse"), testJob("github-simplify")
	duplicate.CitizenshipRequired = true
	duplicate.EligibilityEvidence = map[string]string{"citizenship": "Marked by the list"}
	keptID, duplicateID := save(t, repo, kept), save(t, repo, duplicate)

	if err := repo.CopyEligibility(keptID, []string{duplicateID}); err != nil {
		t.Fatal(err)
	}
	save(t, repo, kept)

	var citizenship, sponsorship bool
	if err := repo.db.QueryRow(`SELECT citizenship_required, no_sponsorship FROM jobs WHERE id = $1`, keptID).Scan(&citizenship, &sponsorship); err != nil {
		t.Fatal(err)
	}
	if !citizenship || sponsorship {
		t.Errorf("citizenship %v, no sponsorship %v", citizenship, sponsorship)
	}
}

func TestPayIsStoredAndNotLostWhenAScrapeOmitsIt(t *testing.T) {
	repo := testRepository(t)
	job := testJob("greenhouse")
	job.Pay = &models.Pay{Min: 45, Max: 60, Currency: "USD", Period: "HOUR", AnnualMin: 93600}
	id := save(t, repo, job)
	job.Pay = nil
	save(t, repo, job)

	var annual float64
	var period string
	if err := repo.db.QueryRow(`SELECT pay_annual_min, pay_period FROM jobs WHERE id = $1`, id).Scan(&annual, &period); err != nil {
		t.Fatal(err)
	}
	if annual != 93600 || period != "HOUR" {
		t.Errorf("stored %v per %s", annual, period)
	}
}
