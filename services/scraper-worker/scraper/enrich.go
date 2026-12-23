package scraper

import (
	"jobdog/scraper-worker/models"
	"jobdog/scraper-worker/posting/eligibility"
	"jobdog/scraper-worker/posting/location"
	"jobdog/scraper-worker/posting/pay"
)

const FactsVersion = 1

func Enrich(job *models.Job) {
	facts := eligibility.Read(job.Title, job.DescriptionText)
	job.Title = eligibility.CleanTitle(job.Title)
	job.DescriptionText = eligibility.WithoutMarkers(job.DescriptionText)

	job.ExperienceLevel = ClassifyExperienceLevel(job.Title, job.DescriptionText)
	job.RoleCategory = string(ClassifyRoleCategory(job.Title))
	job.LocationScope = string(location.ScopeOf(job.Location))
	job.FactsVersion = FactsVersion

	job.NoSponsorship = facts.Has(eligibility.NoSponsorship)
	job.CitizenshipRequired = facts.Has(eligibility.Citizenship)
	job.ClearanceRequired = facts.Has(eligibility.Clearance)
	job.AdvancedDegree = facts.Has(eligibility.AdvancedDegree)
	job.EligibilityEvidence = map[string]string{}
	for requirement, evidence := range facts {
		job.EligibilityEvidence[string(requirement)] = evidence
	}

	applyPay(job)
}

func applyPay(job *models.Job) {
	var found pay.Range
	ok := false
	if job.SalaryRaw != nil {
		found, ok = pay.Parse(*job.SalaryRaw)
	}
	if !ok {
		found, ok = pay.Parse(job.DescriptionText)
	}
	if !ok {
		return
	}
	job.Pay = &models.Pay{
		Min:       found.Min,
		Max:       found.Max,
		Currency:  found.Currency,
		Period:    string(found.Period),
		AnnualMin: found.AnnualMin(),
	}
	if job.SalaryRaw == nil {
		job.SalaryRaw = &found.Raw
	}
}
