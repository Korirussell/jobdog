package eligibility

import (
	"regexp"
	"strings"

	"jobdog/scraper-worker/posting/text"
)

type Requirement string

const (
	NoSponsorship  Requirement = "no_sponsorship"
	Citizenship    Requirement = "citizenship"
	Clearance      Requirement = "clearance"
	AdvancedDegree Requirement = "advanced_degree"
)

type Facts map[Requirement]string

func (f Facts) Has(requirement Requirement) bool {
	_, found := f[requirement]
	return found
}

const evidenceLimit = 300

var markers = []struct {
	symbol      string
	requirement Requirement
	evidence    string
}{
	{"🛂", NoSponsorship, "Marked \"does not offer sponsorship\" in a community job list"},
	{"🇺🇸", Citizenship, "Marked \"requires US citizenship\" in a community job list"},
	{"🎓", AdvancedDegree, "Marked \"advanced degree required\" in a community job list"},
}

var decorations = strings.NewReplacer("🛂", " ", "🇺🇸", " ", "🎓", " ", "🔒", " ", "🔥", " ", "\ufe0f", "")

var (
	refusesSponsorship = regexp.MustCompile(`(?i)\b(?:(?:unable|not able|not eligible|ineligible) (?:to (?:offer |provide |receive )?|for )(?:[\w/-]+ ){0,4}sponsor|(?:not|cannot|can't|won't|don't) (?:currently |be able to |able to )?(?:offer |provide |support |consider |pursue )?(?:[\w/-]+ ){0,5}sponsor|no (?:visa |immigration |work )?sponsorship|sponsorship (?:is|will be) (?:not|un)\s?available|sponsorship (?:is|will) not(?: be)? (?:available|offered|provided)|without (?:the need for |need for |requiring |needing )?(?:[\w/-]+ ){0,5}sponsorship)`)
	mentionsWorkVisa   = regexp.MustCompile(`(?i)visa|immigration|employment|work authori[sz]ation|authori[sz]ed to work|h-?1b|\bopt\b|\bcpt\b|sponsorship`)

	needsCitizenship    = regexp.MustCompile(`(?i)\b(?:must (?:be|have|hold|possess|maintain)|required?|requires|requirement|only|need to be)\b`)
	usCitizen           = regexp.MustCompile(`(?i)\b(?:US|United States|American) citizen(?:s|ship)?\b|\bcitizen(?:s|ship)? of the (?:US|United States)\b`)
	notOnlyForCitizens  = regexp.MustCompile(`(?i)permanent resident|green card|lawful|refugee|asylee|US person|US national|or authori[sz]ed|regardless|without regard|not (?:be )?required|preferred|a plus|equal opportunity|discriminat`)
	securityClearance   = regexp.MustCompile(`(?i)\b(?:security|government|secret|TS/SCI|top secret|DoD|Q|L)\b[^,]{0,25}\bclearance\b|\bTS/SCI\b`)
	needsClearance      = regexp.MustCompile(`(?i)\b(?:must|required?|requires|ability to (?:obtain|get|receive)|able to obtain|eligib(?:le|ility)|obtain and maintain|active)\b`)
	clearanceIsOptional = regexp.MustCompile(`(?i)not (?:be )?required|no clearance|preferred|a plus|nice to have|desired|bonus`)

	advancedDegreeTitle = regexp.MustCompile(`(?i)\b(?:ph\.?\s?d|doctora(?:l|te)|master'?s?|MBA)\b`)
	lowerDegreeTitle    = regexp.MustCompile(`(?i)\b(?:bachelor'?s?|undergrad(?:uate)?|BS|BA|B\.S)\b`)
	webmaster           = regexp.MustCompile(`(?i)\b(?:scrum|web|harbor)\s?master\b|\bmaster (?:data|scheduler|planner)`)
)

func Read(title, description string) Facts {
	facts := Facts{}
	for _, marker := range markers {
		if strings.Contains(title, marker.symbol) {
			facts[marker.requirement] = marker.evidence
		}
	}

	if advancedDegreeTitle.MatchString(title) && !lowerDegreeTitle.MatchString(title) && !webmaster.MatchString(title) {
		facts.add(AdvancedDegree, CleanTitle(title))
	}

	for _, sentence := range text.Sentences(description) {
		if refusesSponsorship.MatchString(sentence) && mentionsWorkVisa.MatchString(sentence) {
			facts.add(NoSponsorship, sentence)
		}
		if usCitizen.MatchString(sentence) && needsCitizenship.MatchString(sentence) && !notOnlyForCitizens.MatchString(sentence) {
			facts.add(Citizenship, sentence)
		}
		if securityClearance.MatchString(sentence) && needsClearance.MatchString(sentence) && !clearanceIsOptional.MatchString(sentence) {
			facts.add(Clearance, sentence)
		}
	}
	return facts
}

func (f Facts) add(requirement Requirement, evidence string) {
	if !f.Has(requirement) {
		f[requirement] = text.Shorten(evidence, evidenceLimit)
	}
}

func CleanTitle(title string) string {
	return strings.Join(strings.Fields(decorations.Replace(title)), " ")
}

func HasMarkers(value string) bool {
	return decorations.Replace(value) != value
}

func WithoutMarkers(value string) string {
	if !HasMarkers(value) {
		return value
	}
	return CleanTitle(value)
}
