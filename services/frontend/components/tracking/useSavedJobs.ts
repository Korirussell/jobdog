'use client';

import { useCallback, useEffect, useState } from 'react';
import type { NoticeMessage } from '@/components/Notice';
import { useAuth } from '@/contexts/AuthContext';
import { api, type SavedJob } from '@/lib/api';

export function useSavedJobs(notify: (message: NoticeMessage) => void) {
  const { isAuthenticated } = useAuth();
  const [savedAs, setSavedAs] = useState<ReadonlyMap<string, string>>(new Map());
  const [jobs, setJobs] = useState<SavedJob[] | null>(null);

  useEffect(() => {
    function load() {
      api.getSavedJobs()
        .then(({ items }) => {
          setJobs(items);
          setSavedAs(new Map(items.flatMap((job) => [[job.jobId, job.jobId], [job.currentJobId ?? job.jobId, job.jobId]] as const)));
        })
        .catch(() => notify({ text: 'Could not load your saved jobs.', retry: load }));
    }
    if (isAuthenticated) load();
  }, [isAuthenticated, notify]);

  const setSaved = useCallback((jobId: string, save: boolean) => {
    const storedId = savedAs.get(jobId) ?? jobId;
    const show = (saved: boolean) => setSavedAs((current) => {
      const next = new Map(current);
      if (saved) next.set(jobId, storedId);
      else next.delete(jobId);
      return next;
    });
    async function send() {
      show(save);
      try {
        await (save ? api.saveJob(jobId) : api.unsaveJob(storedId));
        if (!save) setJobs((current) => current?.filter((job) => job.jobId !== storedId) ?? current);
      } catch {
        show(!save);
        notify({ text: save ? 'Could not save that job.' : 'Could not remove that job.', retry: send });
      }
    }
    send();
  }, [notify, savedAs]);

  return { jobs, isSaved: (jobId: string) => savedAs.has(jobId), setSaved };
}
