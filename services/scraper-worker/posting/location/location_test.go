package location

import (
	"reflect"
	"testing"
)

func TestScopeOf(t *testing.T) {
	cases := map[string]Scope{
		"":                               USOrRemote,
		"San Francisco, CA":              USOrRemote,
		"San Francisco":                  USOrRemote,
		"Remote":                         USOrRemote,
		"Remote - US":                    USOrRemote,
		"Remote in USA":                  USOrRemote,
		"Multiple Locations":             USOrRemote,
		"New York City, NY":              USOrRemote,
		"Austin, Texas":                  USOrRemote,
		"Dublin, CA":                     USOrRemote,
		"Dublin, OH":                     USOrRemote,
		"Vancouver, WA":                  USOrRemote,
		"Paris, TX 75460":                USOrRemote,
		"London, UK, New York, NY":       USOrRemote,
		"Toronto, ON, Canada; Remote US": USOrRemote,
		"Remote (UK)":                    NonUS,
		"UK (Remote)":                    NonUS,
		"Remote - Canada":                NonUS,
		"Remote, Germany":                NonUS,
		"Remote Canada":                  NonUS,
		"London, UK":                     NonUS,
		"Toronto, ON, CA":                NonUS,
		"Toronto, Canada":                NonUS,
		"Vancouver, BC":                  NonUS,
		"Berlin, DE":                     NonUS,
		"Bangalore, India":               NonUS,
		"Bengaluru, IN":                  NonUS,
		"Tel Aviv, IL":                   NonUS,
		"Remote EMEA":                    NonUS,
	}
	for location, want := range cases {
		if got := ScopeOf(location); got != want {
			t.Errorf("ScopeOf(%q) = %s, want %s", location, got, want)
		}
	}
}

func TestCityStates(t *testing.T) {
	cases := map[string][]string{
		"665 Clyde Avenue, Mountain View, CA, USA": {"mountain view, ca"},
		"Austin, Texas":                   {"austin, tx"},
		"New York, NY, San Francisco, CA": {"new york, ny", "san francisco, ca"},
		"Remote":                          nil,
	}
	for location, want := range cases {
		if got := CityStates(location); !reflect.DeepEqual(got, want) {
			t.Errorf("CityStates(%q) = %v, want %v", location, got, want)
		}
	}
}
