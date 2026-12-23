package text

import (
	"regexp"
	"strings"
)

var (
	unitedStates     = regexp.MustCompile(`\bU\.\s?S\.(?:\s?A\.)?`)
	sentenceBoundary = regexp.MustCompile(`[!?;\n\r•▪]+|\.(?:\s+|$)`)
)

func Sentences(description string) []string {
	joined := unitedStates.ReplaceAllString(description, "US")
	var sentences []string
	for _, part := range sentenceBoundary.Split(joined, -1) {
		if trimmed := strings.TrimSpace(part); trimmed != "" {
			sentences = append(sentences, trimmed)
		}
	}
	return sentences
}

func Shorten(value string, limit int) string {
	runes := []rune(value)
	if len(runes) <= limit {
		return value
	}
	return strings.TrimSpace(string(runes[:limit-1])) + "…"
}
