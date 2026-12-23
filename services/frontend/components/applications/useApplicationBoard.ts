'use client';

import { useCallback, useEffect, useState } from 'react';
import { api, type Application, type ApplicationChanges, type NewApplication, type Resume } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

export interface FailedSave {
  message: string;
  retry: () => void;
}

export function useApplicationBoard() {
  const [applications, setApplications] = useState<Application[] | null>(null);
  const [resumes, setResumes] = useState<Resume[]>([]);
  const [loadError, setLoadError] = useState('');
  const [failures, setFailures] = useState<Record<string, FailedSave | undefined>>({});

  const load = useCallback(
    () => api.getApplications()
      .then((items) => { setApplications(items); setLoadError(''); })
      .catch((failure) => setLoadError(messageFrom(failure))),
    [],
  );

  useEffect(() => {
    load();
    api.getResumes().then(({ items }) => setResumes(items)).catch(() => {});
  }, [load]);

  const attempt = useCallback((applicationId: string, message: string, save: () => Promise<void>) => {
    const show = (failure?: FailedSave) => setFailures((current) => ({ ...current, [applicationId]: failure }));
    async function run() {
      show();
      try {
        await save();
      } catch {
        show({ message, retry: run });
      }
    }
    run();
  }, []);

  const update = (applicationId: string, changes: ApplicationChanges) =>
    attempt(applicationId, 'Your change was not saved.', async () => {
      const saved = await api.updateApplication(applicationId, changes);
      if (saved) setApplications((current) => current?.map((item) => (item.applicationId === applicationId ? saved : item)) ?? current);
      else await load();
    });

  const remove = (applicationId: string) =>
    attempt(applicationId, 'This application was not deleted.', async () => {
      await api.deleteApplication(applicationId);
      setApplications((current) => current?.filter((item) => item.applicationId !== applicationId) ?? current);
    });

  const add = async (application: NewApplication) => {
    const added = await api.addApplication(application);
    setApplications((current) => [added, ...(current ?? [])]);
  };

  return { applications, resumes, loadError, failures, load, update, remove, add };
}
