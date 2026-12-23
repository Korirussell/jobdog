package scraper

import (
	"testing"

	"jobdog/scraper-worker/models"
)

func TestEnrichMovesSymbolsIntoFields(t *testing.T) {
	job := models.Job{
		Title:           "Embedded Systems Intern 🇺🇸",
		Location:        "Ashburn, VA",
		DescriptionText: "Embedded Systems Intern 🇺🇸 at Overview Energy - Ashburn, VA",
	}
	Enrich(&job)

	if job.Title != "Embedded Systems Intern" || job.DescriptionText != "Embedded Systems Intern at Overview Energy - Ashburn, VA" {
		t.Errorf("symbols remain in %q or %q", job.Title, job.DescriptionText)
	}
	if !job.CitizenshipRequired || job.NoSponsorship || job.EligibilityEvidence["citizenship"] == "" {
		t.Errorf("unexpected eligibility %+v", job)
	}
}

func TestEnrichReadsPayFromTheDescription(t *testing.T) {
	job := models.Job{Title: "Software Engineer Intern", DescriptionText: "You will build things. The pay range is $45 - $60 per hour."}
	Enrich(&job)

	if job.Pay == nil || job.Pay.AnnualMin != 93600 || job.Pay.Period != "HOUR" {
		t.Fatalf("unexpected pay %+v", job.Pay)
	}
	if job.SalaryRaw == nil || *job.SalaryRaw != "$45 - $60 per hour" {
		t.Errorf("unexpected original text %v", job.SalaryRaw)
	}
}

func TestEnrichPrefersPayTheBoardStates(t *testing.T) {
	stated := "$120K – $150K"
	job := models.Job{Title: "Software Engineer", SalaryRaw: &stated, DescriptionText: "Interns earn $40 per hour."}
	Enrich(&job)

	if job.Pay == nil || job.Pay.Min != 120000 || *job.SalaryRaw != stated {
		t.Errorf("unexpected pay %+v", job.Pay)
	}
}
