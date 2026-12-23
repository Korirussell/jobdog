package skills

import (
	"slices"
	"testing"
)

func TestFindsSkillsThatPunctuationHid(t *testing.T) {
	required, _ := Extract("Experience with C++, C#, Node.js, CI/CD and REST APIs.")
	for _, want := range []string{"c++", "c#", "node", "ci/cd", "rest", "api"} {
		if !slices.Contains(required, want) {
			t.Errorf("missing %q in %v", want, required)
		}
	}
	if slices.Contains(required, "java") {
		t.Errorf("found java in %v", required)
	}
}

func TestOrdinaryWordsAreNotSkills(t *testing.T) {
	required, preferred := Extract("Go the extra mile with the rest of the team this Spring 2027. React quickly, express ideas and shell out advice. We go fast. JavaScript helps")
	if want := []string{"javascript"}; !slices.Equal(required, want) || len(preferred) != 0 {
		t.Errorf("got %v and %v, want %v", required, preferred, want)
	}
}

func TestFindsGoWhenItIsTheLanguage(t *testing.T) {
	for _, text := range []string{"Python, Go, or Rust", "Golang services", "written in Go and Java", "Java/Go/C++"} {
		if required, _ := Extract(text); !slices.Contains(required, "go") {
			t.Errorf("missing go in %q: %v", text, required)
		}
	}
}

func TestSeparatesPreferredSkillsWithinOneParagraph(t *testing.T) {
	required, preferred := Extract("You know Python. Kubernetes is a plus. Docker preferred.")
	if !slices.Equal(required, []string{"python"}) || !slices.Equal(preferred, []string{"docker", "kubernetes"}) {
		t.Errorf("got %v and %v", required, preferred)
	}
}

func TestSpringNeedsItsFramework(t *testing.T) {
	if required, _ := Extract("Java, Spring and SQL"); !slices.Contains(required, "spring") {
		t.Errorf("missing spring in %v", required)
	}
}
