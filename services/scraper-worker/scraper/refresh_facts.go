package scraper

import (
	"context"
	"time"

	"jobdog/scraper-worker/models"
	"jobdog/scraper-worker/posting/skills"
	"jobdog/scraper-worker/repository"

	"github.com/rs/zerolog/log"
)

const (
	factsBatchSize  = 100
	factsBatchPause = 500 * time.Millisecond
)

func RefreshOldFacts(ctx context.Context, repo *repository.JobRepository) error {
	refreshed := 0
	for {
		jobs, err := repo.ActiveJobsWithOldFacts(FactsVersion, factsBatchSize)
		if err != nil {
			return err
		}
		if len(jobs) == 0 {
			log.Info().Int("count", refreshed).Msg("Refreshed facts on stored jobs")
			return nil
		}
		for i := range jobs {
			Enrich(&jobs[i])
			if err := repo.RefreshFacts(&jobs[i]); err != nil {
				return err
			}
			if err := saveSkills(repo, jobs[i].ID, jobs[i].DescriptionText); err != nil {
				return err
			}
			refreshed++
		}
		select {
		case <-ctx.Done():
			return ctx.Err()
		case <-time.After(factsBatchPause):
		}
	}
}

func saveSkills(repo *repository.JobRepository, jobID, description string) error {
	required, preferred := skills.Extract(description)
	return repo.UpsertJobRequirementProfile(&models.JobRequirementProfile{
		JobID:            jobID,
		RequiredSkills:   required,
		PreferredSkills:  preferred,
		ExtractionMethod: "KEYWORD",
	})
}
