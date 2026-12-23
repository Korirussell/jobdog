package pay

import "testing"

func TestParse(t *testing.T) {
	cases := []struct {
		text     string
		min, max float64
		currency string
		period   Period
	}{
		{"$207K – $259K + Token Compensation", 207000, 259000, "USD", Year},
		{"USD 40-55/per-hour-wage", 40, 55, "USD", Hour},
		{"USD 110000-150000/per-year-salary", 110000, 150000, "USD", Year},
		{"The base salary range is $120,000 - $165,000 per year.", 120000, 165000, "USD", Year},
		{"Pay: $42.50 to $58.00 per hour", 42.5, 58, "USD", Hour},
		{"$45/hr - $60/hr", 45, 60, "USD", Hour},
		{"Interns earn $38 per hour.", 38, 38, "USD", Hour},
		{"The monthly pay is $8,000 - $10,500 per month plus housing", 8000, 10500, "USD", Month},
		{"$110-140k", 110000, 140000, "USD", Year},
		{"Salary range: 95,000 - 120,000 CAD annually", 95000, 120000, "CAD", Year},
		{"CA: $130,000 - $150,000. NY: $120,000 - $140,000.", 120000, 150000, "USD", Year},
		{"between $30 and $45 an hour", 30, 45, "USD", Hour},
	}
	for _, tc := range cases {
		got, ok := Parse(tc.text)
		if !ok || got.Min != tc.min || got.Max != tc.max || got.Currency != tc.currency || got.Period != tc.period {
			t.Errorf("Parse(%q) = %+v, %v", tc.text, got, ok)
		}
	}
}

func TestIgnoresAmountsThatAreNotPay(t *testing.T) {
	for _, text := range []string{
		"",
		"We raised $20 - $50 million last year",
		"relocation stipend of $2,000 - $5,000",
		"a sign-on bonus of $25,000 - $40,000",
		"Work 20 - 40 hours a week",
		"Class of 2026 - 2027",
		"managing $50,000 - $90,000 budget items",
		"$500 - $900",
		"Team of 100-150",
	} {
		if got, ok := Parse(text); ok {
			t.Errorf("Parse(%q) = %+v, want nothing", text, got)
		}
	}
}

func TestAnnualMinMakesPeriodsComparable(t *testing.T) {
	cases := []struct {
		pay  Range
		want float64
	}{
		{Range{Min: 50, Period: Hour}, 104000},
		{Range{Min: 8000, Period: Month}, 96000},
		{Range{Min: 2000, Period: Week}, 104000},
		{Range{Min: 120000, Period: Year}, 120000},
	}
	for _, tc := range cases {
		if got := tc.pay.AnnualMin(); got != tc.want {
			t.Errorf("%+v: got %v, want %v", tc.pay, got, tc.want)
		}
	}
}
