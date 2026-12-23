package eligibility

import "testing"

func TestReadsCommunityListMarkers(t *testing.T) {
	facts := Read("Embedded Systems Intern 🇺🇸 🛂", "")
	if !facts.Has(Citizenship) || !facts.Has(NoSponsorship) || facts.Has(AdvancedDegree) {
		t.Fatalf("unexpected facts %v", facts)
	}
	if got := CleanTitle("Data Analytics Research 🎓"); got != "Data Analytics Research" {
		t.Fatalf("CleanTitle = %q", got)
	}
}

func TestReadsDescriptions(t *testing.T) {
	cases := []struct {
		name        string
		description string
		requirement Requirement
		want        bool
	}{
		{"unable to sponsor", "We are unable to sponsor visas for this role.", NoSponsorship, true},
		{"will not sponsor", "Acme will not sponsor applicants for work visas.", NoSponsorship, true},
		{"does not provide", "The company does not provide immigration sponsorship for this position.", NoSponsorship, true},
		{"without sponsorship", "Must be authorized to work in the U.S. without the need for employment-based visa sponsorship now or in the future.", NoSponsorship, true},
		{"not available", "Visa sponsorship is not available.", NoSponsorship, true},
		{"offers sponsorship", "We offer visa sponsorship for this role.", NoSponsorship, false},
		{"question only", "Will you now or in the future require visa sponsorship?", NoSponsorship, false},
		{"event sponsorship", "You will not manage event budgets or sponsors.", NoSponsorship, false},

		{"must be a citizen", "Applicants must be a U.S. citizen.", Citizenship, true},
		{"citizenship required", "US Citizenship is required for this position.", Citizenship, true},
		{"export rules allow residents", "Must be a U.S. citizen, lawful permanent resident, refugee or asylee.", Citizenship, false},
		{"equal opportunity", "We hire without regard to race, religion or U.S. citizenship as required by law.", Citizenship, false},
		{"preferred", "U.S. citizenship preferred but not required.", Citizenship, false},

		{"obtain clearance", "Ability to obtain and maintain a U.S. security clearance.", Clearance, true},
		{"ts/sci", "Active TS/SCI required.", Clearance, true},
		{"clearance a plus", "An active security clearance is a plus.", Clearance, false},
		{"other clearance", "You will plan store clearance events, which is required.", Clearance, false},
	}
	for _, tc := range cases {
		t.Run(tc.name, func(t *testing.T) {
			if got := Read("Software Engineer Intern", tc.description).Has(tc.requirement); got != tc.want {
				t.Errorf("%q: got %v, want %v", tc.description, got, tc.want)
			}
		})
	}
}

func TestReadsDegreeFromTitle(t *testing.T) {
	cases := map[string]bool{
		"Research Scientist, PhD New College Grad 2027":           true,
		"Software Engineer Intern (Master's)":                     true,
		"Software Engineer, Bachelor's/Master's New College Grad": false,
		"Scrum Master Intern":                                     false,
		"Master Data Analyst Intern":                              false,
		"Software Engineer Intern":                                false,
	}
	for title, want := range cases {
		if got := Read(title, "").Has(AdvancedDegree); got != want {
			t.Errorf("%q: got %v, want %v", title, got, want)
		}
	}
}

func TestKeepsTheSupportingSentence(t *testing.T) {
	facts := Read("Intern", "Great team. Applicants must be a U.S. citizen. Free lunch.")
	if facts[Citizenship] != "Applicants must be a US citizen" {
		t.Fatalf("evidence = %q", facts[Citizenship])
	}
}

func TestNeverInfersThatSponsorshipIsOffered(t *testing.T) {
	if facts := Read("Intern", "Visa sponsorship available."); len(facts) != 0 {
		t.Fatalf("expected no facts, got %v", facts)
	}
}
