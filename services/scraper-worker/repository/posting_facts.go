package repository

import (
	"context"
	"encoding/json"
	"fmt"
	"time"

	"jobdog/scraper-worker/models"

	"github.com/lib/pq"
	"github.com/rs/zerolog/log"
)

const communityListEvidence = "Marked %"

func (r *JobRepository) WaitForSchema(ctx context.Context) error {
	for {
		var ready bool
		err := r.db.QueryRowContext(ctx, `
			SELECT EXISTS (
				SELECT 1 FROM information_schema.columns
				WHERE table_name = 'jobs' AND column_name = 'facts_version'
			)
		`).Scan(&ready)
		if err == nil && ready {
			return nil
		}
		log.Info().Err(err).Msg("Waiting for the database schema to be migrated")
		select {
		case <-ctx.Done():
			return ctx.Err()
		case <-time.After(10 * time.Second):
		}
	}
}

func (r *JobRepository) saveFacts(id string, job *models.Job, keepEarlierEvidence bool) error {
	evidence := job.EligibilityEvidence
	if evidence == nil {
		evidence = map[string]string{}
	}
	encoded, err := json.Marshal(evidence)
	if err != nil {
		return fmt.Errorf("encoding eligibility evidence: %w", err)
	}

	var payMin, payMax, payAnnualMin *float64
	var payCurrency, payPeriod *string
	if job.Pay != nil {
		payMin, payMax, payAnnualMin = &job.Pay.Min, &job.Pay.Max, &job.Pay.AnnualMin
		payCurrency, payPeriod = &job.Pay.Currency, &job.Pay.Period
	}

	_, err = r.db.Exec(`
		WITH listed AS (
			SELECT COALESCE(jsonb_object_agg(e.key, e.value), '{}'::jsonb) AS evidence
			FROM jobs j, jsonb_each_text(j.eligibility_evidence) e
			WHERE j.id = $1 AND ($14 OR e.value LIKE $12)
		), merged AS (
			SELECT listed.evidence || $6::jsonb AS evidence FROM listed
		)
		UPDATE jobs SET
			no_sponsorship       = $2 OR merged.evidence ? 'no_sponsorship',
			citizenship_required = $3 OR merged.evidence ? 'citizenship',
			clearance_required   = $4 OR merged.evidence ? 'clearance',
			advanced_degree      = $5 OR merged.evidence ? 'advanced_degree',
			eligibility_evidence = merged.evidence,
			pay_min              = COALESCE($7, pay_min),
			pay_max              = CASE WHEN $7::numeric IS NULL THEN pay_max ELSE $8 END,
			pay_currency         = CASE WHEN $7::numeric IS NULL THEN pay_currency ELSE $9 END,
			pay_period           = CASE WHEN $7::numeric IS NULL THEN pay_period ELSE $10 END,
			pay_annual_min       = CASE WHEN $7::numeric IS NULL THEN pay_annual_min ELSE $11 END,
			facts_version        = $13
		FROM merged
		WHERE jobs.id = $1
	`, id, job.NoSponsorship, job.CitizenshipRequired, job.ClearanceRequired, job.AdvancedDegree, string(encoded),
		payMin, payMax, payCurrency, payPeriod, payAnnualMin, communityListEvidence, job.FactsVersion, keepEarlierEvidence)
	if err != nil {
		return fmt.Errorf("saving posting facts: %w", err)
	}
	return nil
}

func (r *JobRepository) ActiveJobsWithOldFacts(version, limit int) ([]models.Job, error) {
	rows, err := r.db.Query(`
		SELECT id, title, COALESCE(location, ''), description_text, salary_raw
		FROM jobs
		WHERE status = 'ACTIVE' AND facts_version < $1
		ORDER BY id
		LIMIT $2
	`, version, limit)
	if err != nil {
		return nil, fmt.Errorf("querying jobs with old facts: %w", err)
	}
	defer rows.Close()

	var jobs []models.Job
	for rows.Next() {
		var job models.Job
		if err := rows.Scan(&job.ID, &job.Title, &job.Location, &job.DescriptionText, &job.SalaryRaw); err != nil {
			return nil, fmt.Errorf("scanning job with old facts: %w", err)
		}
		jobs = append(jobs, job)
	}
	return jobs, rows.Err()
}

func (r *JobRepository) RefreshFacts(job *models.Job) error {
	if _, err := r.db.Exec(`
		UPDATE jobs SET title = $2, description_text = $3, role_category = $4, location_scope = $5,
			salary_raw = COALESCE(salary_raw, $6), updated_at = NOW()
		WHERE id = $1
	`, job.ID, truncateRunes(job.Title, 255), job.DescriptionText, job.RoleCategory, job.LocationScope, job.SalaryRaw); err != nil {
		return fmt.Errorf("refreshing job %s: %w", job.ID, err)
	}
	return r.saveFacts(job.ID, job, false)
}

func (r *JobRepository) CloseMerged(dropID, keepID, reason string) (bool, error) {
	result, err := r.db.Exec(`
		UPDATE jobs SET status = 'CLOSED', merged_into = $2, merge_reason = $3, updated_at = NOW()
		WHERE id = $1 AND status = 'ACTIVE'
	`, dropID, keepID, reason)
	if err != nil {
		return false, fmt.Errorf("merging job %s into %s: %w", dropID, keepID, err)
	}
	if _, err := r.db.Exec(`UPDATE jobs SET merged_into = $2 WHERE merged_into = $1`, dropID, keepID); err != nil {
		return false, fmt.Errorf("moving earlier merges from %s to %s: %w", dropID, keepID, err)
	}
	affected, err := result.RowsAffected()
	return affected > 0, err
}

func (r *JobRepository) CopyEligibility(keepID string, dropIDs []string) error {
	_, err := r.db.Exec(`
		UPDATE jobs keep SET
			no_sponsorship       = keep.no_sponsorship OR found.no_sponsorship,
			citizenship_required = keep.citizenship_required OR found.citizenship_required,
			advanced_degree      = keep.advanced_degree OR found.advanced_degree,
			eligibility_evidence = found.evidence || keep.eligibility_evidence
		FROM (
			SELECT bool_or(j.eligibility_evidence ->> 'no_sponsorship' LIKE $3) IS TRUE AS no_sponsorship,
			       bool_or(j.eligibility_evidence ->> 'citizenship' LIKE $3) IS TRUE AS citizenship_required,
			       bool_or(j.eligibility_evidence ->> 'advanced_degree' LIKE $3) IS TRUE AS advanced_degree,
			       COALESCE(jsonb_object_agg(e.key, e.value) FILTER (WHERE e.value LIKE $3), '{}'::jsonb) AS evidence
			FROM jobs j LEFT JOIN LATERAL jsonb_each_text(j.eligibility_evidence) e ON TRUE
			WHERE j.id = ANY($2)
		) found
		WHERE keep.id = $1
	`, keepID, pq.Array(dropIDs), communityListEvidence)
	if err != nil {
		return fmt.Errorf("copying eligibility to %s: %w", keepID, err)
	}
	return nil
}
