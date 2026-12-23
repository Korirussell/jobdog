package scraper

import (
	"jobdog/scraper-worker/posting/identity"
	"jobdog/scraper-worker/repository"

	"github.com/rs/zerolog/log"
)

func MergeDuplicates(repo *repository.JobRepository) error {
	postings, err := repo.ActivePostings()
	if err != nil {
		return err
	}

	merges := identity.FindMerges(postings)
	dropped := map[string][]string{}
	for _, merge := range merges {
		merged, err := repo.CloseMerged(merge.DropID, merge.KeepID, string(merge.Reason))
		if err != nil {
			return err
		}
		if merged {
			dropped[merge.KeepID] = append(dropped[merge.KeepID], merge.DropID)
			log.Info().Str("kept", merge.KeepID).Str("merged", merge.DropID).Str("reason", string(merge.Reason)).
				Msg("Merged duplicate job")
		}
	}
	for keepID, dropIDs := range dropped {
		if err := repo.CopyEligibility(keepID, dropIDs); err != nil {
			return err
		}
	}
	log.Info().Int("active", len(postings)).Int("merged", len(merges)).Msg("Checked for duplicate jobs")
	return nil
}
