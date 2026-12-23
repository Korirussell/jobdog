package repository

import (
	"fmt"

	"jobdog/scraper-worker/posting/identity"
)

func (r *JobRepository) ActivePostings() ([]identity.Posting, error) {
	rows, err := r.db.Query(`
		SELECT id, source, source_url, company, title, COALESCE(location, ''), length(description_text), created_at,
		       COALESCE(entry_type, '') IN ('INTERN', 'NEW_GRAD_COHORT', 'ENTRY_LEVEL_OPEN')
		FROM jobs
		WHERE status = 'ACTIVE'
	`)
	if err != nil {
		return nil, fmt.Errorf("querying active postings: %w", err)
	}
	defer rows.Close()

	var postings []identity.Posting
	for rows.Next() {
		var p identity.Posting
		if err := rows.Scan(&p.ID, &p.Source, &p.SourceURL, &p.Company, &p.Title, &p.Location, &p.DescriptionLength, &p.CreatedAt, &p.Classified); err != nil {
			return nil, fmt.Errorf("scanning active posting: %w", err)
		}
		postings = append(postings, p)
	}
	return postings, rows.Err()
}
