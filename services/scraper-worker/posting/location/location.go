package location

import (
	"regexp"
	"strings"
)

type Scope string

const (
	USOrRemote Scope = "US_OR_REMOTE"
	NonUS      Scope = "NON_US"
)

var (
	separators   = regexp.MustCompile(`[,;|/()•·\n]|\s[-–—]\s|\band\b|\bor\b`)
	unitedStates = regexp.MustCompile(`(?i)\b(?:usa|u\.s\.a?\.?|united states(?: of america)?|us)\b`)
)

func ScopeOf(location string) Scope {
	if unitedStates.MatchString(location) {
		return USOrRemote
	}
	abroad := false
	previous := ""
	for _, raw := range separators.Split(location, -1) {
		part := normalize(raw)
		if part == "" {
			continue
		}
		if isState(part, previous) {
			return USOrRemote
		}
		if country(part) != "" {
			abroad = true
		}
		previous = part
	}
	if abroad {
		return NonUS
	}
	return USOrRemote
}

func isState(part, previous string) bool {
	if stateNames[part] != "" && part != "georgia" {
		return true
	}
	code := strings.TrimRight(strings.TrimSpace(zipCode.ReplaceAllString(part, "")), " ")
	if !stateCodes[code] {
		return false
	}
	return country(previous) != code
}

func country(part string) string {
	if code := places[part]; code != "" {
		return code
	}
	for _, word := range []string{"remote ", "greater ", "hybrid "} {
		if code := places[strings.TrimPrefix(part, word)]; code != "" {
			return code
		}
	}
	fields := strings.Fields(part)
	if len(fields) > 1 {
		return places[fields[len(fields)-1]]
	}
	return ""
}

var zipCode = regexp.MustCompile(`\b\d{5}(?:-\d{4})?\b`)

func normalize(part string) string {
	return strings.ToLower(strings.Join(strings.Fields(strings.Trim(part, " .:-–")), " "))
}

func CityStates(location string) []string {
	var parts []string
	for _, raw := range separators.Split(location, -1) {
		if part := normalize(raw); part != "" {
			parts = append(parts, part)
		}
	}
	seen := map[string]bool{}
	var pairs []string
	for i := 1; i < len(parts); i++ {
		code := strings.TrimSpace(zipCode.ReplaceAllString(parts[i], ""))
		if name := stateNames[code]; name != "" {
			code = name
		}
		if !stateCodes[code] || stateCodes[parts[i-1]] {
			continue
		}
		pair := parts[i-1] + ", " + code
		if !seen[pair] {
			seen[pair] = true
			pairs = append(pairs, pair)
		}
	}
	return pairs
}
