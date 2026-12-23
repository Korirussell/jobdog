package identity

import (
	"net/url"
	"regexp"
	"sort"
	"strings"
	"time"
	"unicode"

	"jobdog/scraper-worker/posting/eligibility"
	"jobdog/scraper-worker/posting/location"
)

type Posting struct {
	ID                string
	Source            string
	SourceURL         string
	Company           string
	Title             string
	Location          string
	DescriptionLength int
	Classified        bool
	CreatedAt         time.Time
}

type Reason string

const (
	SameRequisition Reason = "SAME_REQUISITION"
	SameListing     Reason = "SAME_LISTING"
)

type Merge struct {
	KeepID string
	DropID string
	Reason Reason
}

var (
	greenhousePath = regexp.MustCompile(`greenhouse\.io/.*?/jobs/(\d{6,})`)
	greenhouseID   = regexp.MustCompile(`^\d{6,}$`)
	uuidPath       = regexp.MustCompile(`(?i)(lever\.co|ashbyhq\.com)/.*?([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})`)
	workdayHost    = regexp.MustCompile(`(?i)^([a-z0-9-]+)\.(?:wd\d+\.)?myworkday(?:jobs|site)\.com$`)
	workdayID      = regexp.MustCompile(`_([A-Za-z]{0,4}-?\d[\w-]*)$`)
	workdayCopy    = regexp.MustCompile(`-\d$`)
	companySuffix  = regexp.MustCompile(`\b(?:inc|incorporated|llc|ltd|limited|corp|corporation|co|company|plc|gmbh|the)\b`)
)

func RequisitionKey(sourceURL string) string {
	parsed, err := url.Parse(sourceURL)
	if err != nil {
		return ""
	}
	if id := parsed.Query().Get("gh_jid"); greenhouseID.MatchString(id) {
		return "greenhouse:" + id
	}
	if match := greenhousePath.FindStringSubmatch(sourceURL); match != nil {
		return "greenhouse:" + match[1]
	}
	if match := uuidPath.FindStringSubmatch(sourceURL); match != nil {
		return strings.ToLower(match[2])
	}
	if host := workdayHost.FindStringSubmatch(parsed.Host); host != nil {
		path := strings.TrimSuffix(strings.TrimSuffix(parsed.Path, "/"), "/apply")
		if id := workdayID.FindStringSubmatch(path); id != nil {
			return "workday:" + strings.ToLower(host[1]+":"+workdayCopy.ReplaceAllString(id[1], ""))
		}
	}
	return ""
}

func ListingKey(posting Posting) string {
	company := companySuffix.ReplaceAllString(words(posting.Company), " ")
	return strings.Join([]string{squash(company), words(eligibility.CleanTitle(posting.Title)), place(posting.Location)}, "|")
}

func place(raw string) string {
	if pairs := location.CityStates(raw); len(pairs) > 0 {
		sort.Strings(pairs)
		return strings.Join(pairs, ";")
	}
	normalized := " " + words(raw) + " "
	for _, noise := range []string{" united states of america ", " united states ", " usa ", " us ", " in "} {
		normalized = strings.ReplaceAll(normalized, noise, " ")
	}
	return squash(normalized)
}

func words(value string) string {
	mapped := strings.Map(func(r rune) rune {
		switch {
		case unicode.IsLetter(r), unicode.IsDigit(r), r == '+', r == '#':
			return unicode.ToLower(r)
		case r == '\'', r == '’', r == '.':
			return -1
		default:
			return ' '
		}
	}, strings.ReplaceAll(value, "&", " and "))
	return squash(mapped)
}

func squash(value string) string {
	return strings.Join(strings.Fields(value), " ")
}

func FindMerges(postings []Posting) []Merge {
	ordered := append([]Posting(nil), postings...)
	sort.SliceStable(ordered, func(i, j int) bool { return better(ordered[i], ordered[j]) })

	byRequisition, byListing := map[string]string{}, map[string]string{}
	var merges []Merge
	for _, posting := range ordered {
		requisition, listing := RequisitionKey(posting.SourceURL), ListingKey(posting)
		if keep := byRequisition[requisition]; requisition != "" && keep != "" {
			merges = append(merges, Merge{keep, posting.ID, SameRequisition})
			continue
		}
		if strings.HasPrefix(listing, "|") {
			continue
		}
		if keep := byListing[listing]; keep != "" {
			merges = append(merges, Merge{keep, posting.ID, SameListing})
			if requisition != "" {
				byRequisition[requisition] = keep
			}
			continue
		}
		byListing[listing] = posting.ID
		if requisition != "" {
			byRequisition[requisition] = posting.ID
		}
	}
	return merges
}

func better(a, b Posting) bool {
	if a.Classified != b.Classified {
		return a.Classified
	}
	if fromList := isCommunityList(a); fromList != isCommunityList(b) {
		return !fromList
	}
	if a.DescriptionLength != b.DescriptionLength {
		return a.DescriptionLength > b.DescriptionLength
	}
	if !a.CreatedAt.Equal(b.CreatedAt) {
		return a.CreatedAt.Before(b.CreatedAt)
	}
	return a.ID < b.ID
}

func isCommunityList(posting Posting) bool {
	return strings.HasPrefix(posting.Source, "github-")
}
