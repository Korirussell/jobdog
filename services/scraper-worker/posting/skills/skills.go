package skills

import (
	"regexp"
	"sort"

	"jobdog/scraper-worker/posting/text"
)

type skill struct {
	name    string
	pattern *regexp.Regexp
}

const (
	before = `(?:^|[^A-Za-z0-9+#.])`
	after  = `(?:$|[^A-Za-z0-9+#]|\.(?:\s|$))`
)

func word(name string) skill {
	return skill{name, regexp.MustCompile(`(?i)` + before + regexp.QuoteMeta(name) + after)}
}

func matching(name, pattern string) skill {
	return skill{name, regexp.MustCompile(before + `(?:` + pattern + `)` + after)}
}

func listed(name, pattern string) skill {
	return skill{name, regexp.MustCompile(before + `(?:` + pattern + `)` + `(?:$|\s?[,/);]|\s(?:and|or|programming|language|services?|developer|experience)\b)`)}
}

func anyOf(name string, options ...skill) skill {
	joined := ""
	for i, option := range options {
		if i > 0 {
			joined += "|"
		}
		joined += "(?:" + option.pattern.String() + ")"
	}
	return skill{name, regexp.MustCompile(joined)}
}

var known = []skill{
	word("java"), word("python"), word("rust"), word("c++"), word("c#"), word("kotlin"), word("scala"), word("ruby"),
	matching("javascript", `(?i:javascript)|JS`),
	matching("typescript", `(?i:typescript)|TS`),
	anyOf("go", word("golang"), listed("go", `Go`)),
	matching("swift", `Swift|SwiftUI`),
	anyOf("react", matching("react", `(?i:react\.?js|react native)`), listed("react", `React`),
		skill{"react", regexp.MustCompile(`[^A-Za-z0-9+#.]React` + after)}),
	matching("vue", `Vue(?:\.?[Jj][Ss])?|(?i:vue\.?js)`),
	matching("angular", `Angular(?:\.?[Jj][Ss])?|(?i:angular\.?js)`),
	matching("node", `Node(?:\.?[Jj][Ss])?|(?i:node\.?js)`),
	matching("next.js", `(?i:next\.?js)`),
	anyOf("express", matching("express", `(?i:express\.?js)`), listed("express", `Express`)),
	matching("spring", `(?i:spring (?:boot|framework|mvc|cloud|data))|Java[,/ ]+(?:and )?Spring`),
	matching("django", `(?i:django)`),
	matching("flask", `Flask`),
	matching("postgresql", `(?i:postgres(?:ql)?)`),
	word("mysql"), word("mongodb"), word("redis"), word("elasticsearch"), word("kafka"), word("spark"),
	word("docker"), matching("kubernetes", `(?i:kubernetes|k8s)`), word("terraform"), word("jenkins"),
	matching("aws", `AWS|(?i:amazon web services)`), matching("gcp", `GCP|(?i:google cloud)`), matching("azure", `Azure`),
	word("git"), word("github actions"), matching("ci/cd", `(?i:ci\s?/\s?cd)`),
	matching("rest", `REST(?:ful)?|(?i:restful|rest apis?)`), word("graphql"), word("grpc"),
	word("linux"), word("bash"), anyOf("shell", matching("shell", `(?i:shell script(?:s|ing)?)`), listed("shell", `Shell`)),
	word("machine learning"), word("deep learning"), word("tensorflow"), word("pytorch"),
	matching("ml", `ML`), matching("ai", `AI`), matching("api", `(?i:apis?)`),
	matching("sql", `SQL`), word("nosql"), matching("database", `(?i:databases?)`),
	word("microservices"), word("distributed systems"), word("agile"), matching("scrum", `(?i:scrum)`),
}

var optional = regexp.MustCompile(`(?i)\b(?:preferred|nice to have|nice-to-have|bonus|a plus|is a plus|desired|ideally|pluses)\b`)

func Extract(description string) (required, preferred []string) {
	needed, wanted := map[string]bool{}, map[string]bool{}
	for _, sentence := range text.Sentences(description) {
		target := needed
		if optional.MatchString(sentence) {
			target = wanted
		}
		for _, candidate := range known {
			if candidate.pattern.MatchString(sentence) {
				target[candidate.name] = true
			}
		}
	}
	for name := range needed {
		required = append(required, name)
		delete(wanted, name)
	}
	for name := range wanted {
		preferred = append(preferred, name)
	}
	sort.Strings(required)
	sort.Strings(preferred)
	return required, preferred
}
