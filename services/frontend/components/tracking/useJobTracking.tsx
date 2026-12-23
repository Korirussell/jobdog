'use client';

import { useCallback, useEffect, useState } from 'react';
import Notice, { type NoticeMessage } from '@/components/Notice';
import ReturnPrompt from '@/components/tracking/ReturnPrompt';
import { pendingOpen, type OpenedJob } from '@/components/tracking/pendingOpen';
import { useApplications, wasSubmitted } from '@/components/tracking/useApplications';
import { useJobReports } from '@/components/tracking/useJobReports';
import { countUsage } from '@/lib/usage';
import { useAuth } from '@/contexts/AuthContext';

export function useJobTracking() {
  const { isAuthenticated } = useAuth();
  const [notice, setNotice] = useState<NoticeMessage | null>(null);
  const [asking, setAsking] = useState<{ job: OpenedJob; applied: boolean; link: boolean } | null>(null);
  const { byJob, recordOpened, markApplied } = useApplications(setNotice);
  const { verdicts, closedJobIds, report } = useJobReports(setNotice);
  const closeNotice = useCallback(() => setNotice(null), []);

  useEffect(() => {
    if (!isAuthenticated) return;
    const ask = () => {
      const job = document.visibilityState === 'visible' ? pendingOpen.read() : null;
      if (!job) return;
      pendingOpen.write(null);
      setAsking({ job, applied: true, link: true });
    };
    ask();
    document.addEventListener('visibilitychange', ask);
    window.addEventListener('focus', ask);
    return () => {
      document.removeEventListener('visibilitychange', ask);
      window.removeEventListener('focus', ask);
    };
  }, [isAuthenticated]);

  const openJob = useCallback((job: OpenedJob, url?: string) => {
    countUsage('APPLY_CLICK');
    if (url) window.open(url, '_blank', 'noopener,noreferrer');
    if (!isAuthenticated) return;
    recordOpened(job.jobId);
    setTimeout(() => pendingOpen.write(job), 300);
  }, [isAuthenticated, recordOpened]);

  const overlay = (
    <>
      <Notice message={notice} onClose={closeNotice} />
      {asking && (
        <ReturnPrompt
          job={asking.job}
          askApplied={asking.applied && !wasSubmitted(byJob.get(asking.job.jobId))}
          askLink={asking.link && !verdicts[asking.job.jobId]}
          onApplied={(applied) => { if (applied) markApplied(asking.job.jobId); setAsking({ ...asking, applied: false }); }}
          onLink={(verdict) => { report(asking.job.jobId, verdict); setAsking({ ...asking, link: false }); }}
          onClose={() => setAsking(null)}
        />
      )}
    </>
  );

  return { applications: byJob, closedJobIds, openJob, notify: setNotice, overlay };
}
