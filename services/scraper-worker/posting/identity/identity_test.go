package identity

import (
	"testing"
	"time"
)

func listing(id, source, url, company, title, location string) Posting {
	return Posting{ID: id, Source: source, SourceURL: url, Company: company, Title: title, Location: location, CreatedAt: time.Unix(0, 0)}
}

func TestPairsThatMustMerge(t *testing.T) {
	cases := []struct {
		name   string
		a, b   Posting
		reason Reason
	}{
		{
			"same role from two community lists",
			listing("1", "github-simplifyjobs", "https://jobs.example.com/a", "United Educators", "Data Engineer Intern", "Bethesda, MD"),
			listing("2", "github-vanshb03", "https://go.vansh.nyc/28h", "United Educators", "Data Engineer Intern", "Bethesda, MD"),
			SameListing,
		},
		{
			"symbols, punctuation and country differ",
			listing("1", "github-simplifyjobs", "https://a.example/1", "Overview Energy", "Embedded Systems Intern", "Ashburn, VA, USA"),
			listing("2", "github-vanshb03", "https://b.example/1", "Overview Energy, Inc.", "Embedded  Systems Intern 🇺🇸", "Ashburn, VA"),
			SameListing,
		},
		{
			"same Greenhouse job on two addresses",
			listing("1", "greenhouse", "https://boards.greenhouse.io/acme/jobs/4520123", "Acme", "Software Engineer, New Grad", "Remote"),
			listing("2", "github-simplifyjobs", "https://acme.com/careers?gh_jid=4520123", "Acme Labs", "New Grad SWE", "Remote in USA"),
			SameRequisition,
		},
		{
			"same Workday requisition on two career sites",
			listing("1", "workday", "https://nvidia.wd5.myworkdayjobs.com/External/job/US-CA/SWE_JR1999", "NVIDIA", "SWE", "Santa Clara, CA"),
			listing("2", "github-simplifyjobs", "https://nvidia.wd5.myworkdayjobs.com/Campus/job/US-CA/SWE_JR1999-1", "Nvidia", "Software Engineer", "Santa Clara"),
			SameRequisition,
		},
	}
	for _, tc := range cases {
		t.Run(tc.name, func(t *testing.T) {
			merges := FindMerges([]Posting{tc.a, tc.b})
			if len(merges) != 1 || merges[0].Reason != tc.reason {
				t.Fatalf("got %+v, want one %s merge", merges, tc.reason)
			}
		})
	}
}

func TestPairsThatMustStaySeparate(t *testing.T) {
	base := listing("1", "greenhouse", "https://boards.greenhouse.io/acme/jobs/1000001", "Acme", "Software Engineer Intern, Summer 2027", "Austin, TX")
	cases := map[string]Posting{
		"season":   listing("2", "greenhouse", "https://boards.greenhouse.io/acme/jobs/1000002", "Acme", "Software Engineer Intern, Fall 2027", "Austin, TX"),
		"year":     listing("2", "greenhouse", "https://boards.greenhouse.io/acme/jobs/1000002", "Acme", "Software Engineer Intern, Summer 2028", "Austin, TX"),
		"degree":   listing("2", "greenhouse", "https://boards.greenhouse.io/acme/jobs/1000002", "Acme", "Software Engineer Intern, PhD, Summer 2027", "Austin, TX"),
		"team":     listing("2", "greenhouse", "https://boards.greenhouse.io/acme/jobs/1000002", "Acme", "Software Engineer Intern, Payments, Summer 2027", "Austin, TX"),
		"location": listing("2", "greenhouse", "https://boards.greenhouse.io/acme/jobs/1000002", "Acme", "Software Engineer Intern, Summer 2027", "Denver, CO"),
		"company":  listing("2", "greenhouse", "https://boards.greenhouse.io/acme/jobs/1000002", "Apex", "Software Engineer Intern, Summer 2027", "Austin, TX"),
		"language": listing("2", "greenhouse", "https://boards.greenhouse.io/acme/jobs/1000002", "Acme", "C++ Software Engineer Intern, Summer 2027", "Austin, TX"),
	}
	for name, other := range cases {
		t.Run(name, func(t *testing.T) {
			if merges := FindMerges([]Posting{base, other}); len(merges) != 0 {
				t.Fatalf("merged different jobs: %+v", merges)
			}
		})
	}
}

func TestKeepsTheCompanysOwnListing(t *testing.T) {
	community := listing("1", "github-simplifyjobs", "https://boards.greenhouse.io/acme/jobs/4520123", "Acme", "SWE", "Remote")
	community.DescriptionLength = 9000
	board := listing("2", "greenhouse", "https://acme.com/jobs?gh_jid=4520123", "Acme", "SWE", "Remote")
	merges := FindMerges([]Posting{community, board})
	if len(merges) != 1 || merges[0].KeepID != "2" {
		t.Fatalf("got %+v", merges)
	}
}

func TestMergesChainThroughOneListing(t *testing.T) {
	merges := FindMerges([]Posting{
		listing("1", "greenhouse", "https://boards.greenhouse.io/acme/jobs/4520123", "Acme", "SWE Intern", "Austin, TX"),
		listing("2", "github-a", "https://boards.greenhouse.io/acme/jobs/7777777", "Acme", "SWE Intern", "Austin, TX"),
		listing("3", "github-b", "https://acme.com/?gh_jid=7777777", "Acme Co", "Intern", "Austin"),
	})
	if len(merges) != 2 || merges[0].KeepID != "1" || merges[1].KeepID != "1" {
		t.Fatalf("got %+v", merges)
	}
}

func TestPostingsWithoutACompanyNameNeverMergeByListing(t *testing.T) {
	merges := FindMerges([]Posting{
		listing("1", "github-a", "https://a.example/1", "↳", "Software Engineer Intern", "Austin, TX"),
		listing("2", "github-a", "https://b.example/2", "↳", "Software Engineer Intern", "Austin, TX"),
	})
	if len(merges) != 0 {
		t.Errorf("unexpected merges %+v", merges)
	}
}
