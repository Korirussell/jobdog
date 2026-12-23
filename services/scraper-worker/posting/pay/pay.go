package pay

import (
	"math"
	"regexp"
	"strconv"
	"strings"
)

type Period string

const (
	Hour  Period = "HOUR"
	Week  Period = "WEEK"
	Month Period = "MONTH"
	Year  Period = "YEAR"
)

type Range struct {
	Min      float64
	Max      float64
	Currency string
	Period   Period
	Raw      string
}

var periodsPerYear = map[Period]float64{Hour: 2080, Week: 52, Month: 12, Year: 1}

var plausible = map[Period][2]float64{
	Hour:  {8, 300},
	Week:  {300, 8000},
	Month: {1000, 35000},
	Year:  {18000, 1000000},
}

const (
	money     = `(?:(US\$|CA\$|C\$|\$|£|€|USD|CAD|GBP|EUR)\s?)?(\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d+(?:\.\d+)?)\s?([kK]\b)?(?:\s?(USD|CAD|GBP|EUR)\b)?`
	dash      = `\s*(?:-|–|—|to|and|up to)\s*`
	perPeriod = `(?:\s*(?:USD|CAD|GBP|EUR))?\s*(?:/|per|an?|each)?\s*(hourly|hour|hr|h|weekly|week|wk|monthly|month|mo|annually|annual|annum|yearly|year|yr)\b`
)

var (
	rangePattern  = regexp.MustCompile(`(?i)` + money + `(?:` + perPeriod + `)?` + dash + money + `(?:` + perPeriod + `)?`)
	singlePattern = regexp.MustCompile(`(?i)` + money + `\s*(?:/|per|an)\s*(hour|hr|week|month|annum|year|yr)\b`)
	notPay        = regexp.MustCompile(`(?i)\b(?:bonus|stipend|relocation|sign-?on|reimburse|401|revenue|funding|raised|valuation|million|billion|customers|users|discount|donat|allowance|equity|RSU|grant|budget|assets|savings|scholarship)`)
	scale         = regexp.MustCompile(`(?i)^\s*(?:m|mm|b|bn|million|billion|%)\b`)
)

func Parse(text string) (Range, bool) {
	var found Range
	for _, match := range rangePattern.FindAllStringSubmatchIndex(text, -1) {
		groups := captures(text, match)
		candidate, ok := build(groups[1], groups[2], groups[3], groups[4], groups[6], groups[7], groups[8], groups[9],
			firstOf(groups[10], groups[5]))
		if !ok || !readsAsPay(text, match[0], match[1]) {
			continue
		}
		candidate.Raw = strings.TrimSpace(text[match[0]:match[1]])
		found = widen(found, candidate)
	}
	if found.Raw != "" {
		return found, true
	}
	for _, match := range singlePattern.FindAllStringSubmatchIndex(text, -1) {
		groups := captures(text, match)
		candidate, ok := build(groups[1], groups[2], groups[3], groups[4], groups[1], groups[2], groups[3], groups[4], groups[5])
		if ok && readsAsPay(text, match[0], match[1]) {
			candidate.Raw = strings.TrimSpace(text[match[0]:match[1]])
			return candidate, true
		}
	}
	return Range{}, false
}

func (r Range) AnnualMin() float64 {
	return math.Round(r.Min * periodsPerYear[r.Period])
}

func build(symbolA, amountA, thousandA, codeA, symbolB, amountB, thousandB, codeB, periodText string) (Range, bool) {
	currency := currencyOf(symbolA, codeA, symbolB, codeB)
	if currency == "" {
		return Range{}, false
	}
	low, high := number(amountA), number(amountB)
	if thousandB != "" {
		high *= 1000
	}
	if thousandA != "" || (thousandB != "" && low < 1000) {
		low *= 1000
	}
	if low <= 0 || high < low || high > low*5 {
		return Range{}, false
	}
	period := periodOf(periodText)
	if period == "" {
		period = guessPeriod(low, high)
	}
	limits, known := plausible[period]
	if !known || low < limits[0] || high > limits[1] {
		return Range{}, false
	}
	return Range{Min: low, Max: high, Currency: currency, Period: period}, true
}

func widen(current, next Range) Range {
	if current.Raw == "" {
		return next
	}
	if current.Currency != next.Currency || current.Period != next.Period {
		return current
	}
	if next.Min < current.Min || next.Max > current.Max {
		current.Raw += "; " + next.Raw
	}
	current.Min = math.Min(current.Min, next.Min)
	current.Max = math.Max(current.Max, next.Max)
	return current
}

func readsAsPay(text string, start, end int) bool {
	if scale.MatchString(text[end:]) {
		return false
	}
	before := text[max(0, start-45):start]
	after := text[end:min(len(text), end+25)]
	if cut := strings.LastIndexAny(before, ".;!?"); cut >= 0 {
		before = before[cut+1:]
	}
	if cut := strings.IndexAny(after, ".;!?,(+"); cut >= 0 {
		after = after[:cut]
	}
	return !notPay.MatchString(before) && !notPay.MatchString(after)
}

func guessPeriod(low, high float64) Period {
	switch {
	case high <= 200 && low >= 10:
		return Hour
	case low >= 25000:
		return Year
	default:
		return ""
	}
}

func periodOf(value string) Period {
	switch strings.ToLower(value) {
	case "hourly", "hour", "hr", "h":
		return Hour
	case "weekly", "week", "wk":
		return Week
	case "monthly", "month", "mo":
		return Month
	case "annually", "annual", "annum", "yearly", "year", "yr":
		return Year
	default:
		return ""
	}
}

func currencyOf(values ...string) string {
	codes := map[string]string{
		"US$": "USD", "$": "USD", "USD": "USD", "CA$": "CAD", "C$": "CAD", "CAD": "CAD",
		"£": "GBP", "GBP": "GBP", "€": "EUR", "EUR": "EUR",
	}
	found := ""
	for _, value := range values {
		code := codes[strings.ToUpper(value)]
		if code != "" && (found == "" || value != "$") {
			found = code
		}
	}
	return found
}

func number(value string) float64 {
	parsed, _ := strconv.ParseFloat(strings.ReplaceAll(value, ",", ""), 64)
	return parsed
}

func captures(text string, indexes []int) []string {
	groups := make([]string, len(indexes)/2)
	for i := range groups {
		if indexes[2*i] >= 0 {
			groups[i] = text[indexes[2*i]:indexes[2*i+1]]
		}
	}
	return groups
}

func firstOf(values ...string) string {
	for _, value := range values {
		if value != "" {
			return value
		}
	}
	return ""
}
