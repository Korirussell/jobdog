'use client';

import { useCallback, useEffect, useState } from 'react';
import type { NoticeMessage } from '@/components/Notice';
import { useAuth } from '@/contexts/AuthContext';
import { api, type Application } from '@/lib/api';

type ByJob = ReadonlyMap<string, Application>;

function withApplication(byJob: ByJob, application: Application): ByJob {
  const next = new Map(byJob);
  for (const jobId of [application.jobId, application.currentJobId]) if (jobId) next.set(jobId, application);
  return next;
}

export function wasSubmitted(application: Application | undefined): boolean {
  return !!application && (application.submitted ?? application.status !== 'OPENED');
}

export function useApplications(notify: (message: NoticeMessage) => void) {
  const { isAuthenticated } = useAuth();
  const [byJob, setByJob] = useState<ByJob>(new Map());

  useEffect(() => {
    function load() {
      api.getApplications()
        .then((applications) => setByJob([...applications].reverse().reduce(withApplication, new Map() as ByJob)))
        .catch(() => notify({ text: 'Could not load your applications.', retry: load }));
    }
    if (isAuthenticated) load();
  }, [isAuthenticated, notify]);

  const recordOpened = useCallback((jobId: string) => {
    function record() {
      api.recordOpened(jobId)
        .then((application) => setByJob((current) => withApplication(current, application)))
        .catch(() => notify({ text: 'Could not add this job to your tracker.', retry: record }));
    }
    if (isAuthenticated) record();
  }, [isAuthenticated, notify]);

  const markApplied = useCallback((jobId: string) => {
    async function save() {
      try {
        const opened = byJob.get(jobId) ?? await api.recordOpened(jobId);
        const application = await api.updateApplication(opened.applicationId, { status: 'APPLIED' });
        setByJob((current) => withApplication(current, application ?? { ...opened, status: 'APPLIED', submitted: true }));
        notify({ text: 'Added to your applications.' });
      } catch {
        notify({ text: 'Could not save that you applied.', retry: save });
      }
    }
    save();
  }, [byJob, notify]);

  return { byJob, recordOpened, markApplied };
}
