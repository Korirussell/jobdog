'use client';

import { useCallback, useEffect, useState } from 'react';
import { api, type Resume } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

const CHECK_EVERY_MS = 3000;

function isBeingRead(resume: Resume) {
  return resume.status === 'UPLOADED' || resume.status === 'PROCESSING';
}

export function useResumes() {
  const [resumes, setResumes] = useState<Resume[] | null>(null);
  const [error, setError] = useState('');

  const refresh = useCallback(
    () => api.getResumes()
      .then(({ items }) => { setResumes(items); setError(''); })
      .catch((failure) => setError(messageFrom(failure))),
    [],
  );

  useEffect(() => { refresh(); }, [refresh]);

  const reading = resumes?.some(isBeingRead) ?? false;
  useEffect(() => {
    if (!reading) return;
    const timer = setInterval(refresh, CHECK_EVERY_MS);
    return () => clearInterval(timer);
  }, [reading, refresh]);

  return { resumes, error, refresh, reading };
}
