'use client';

import { useCallback, useEffect, useState } from 'react';
import type { NoticeMessage } from '@/components/Notice';
import { useAuth } from '@/contexts/AuthContext';
import { api, type ReportVerdict } from '@/lib/api';

export function useJobReports(notify: (message: NoticeMessage) => void) {
  const { isAuthenticated, applyCredits } = useAuth();
  const [verdicts, setVerdicts] = useState<Record<string, ReportVerdict>>({});
  const [closedJobIds, setClosedJobIds] = useState<ReadonlySet<string>>(new Set());

  useEffect(() => {
    if (isAuthenticated) api.getMyJobReports().then(setVerdicts).catch(() => {});
  }, [isAuthenticated]);

  const report = useCallback((jobId: string, verdict: ReportVerdict) => {
    async function send() {
      try {
        const result = await api.reportJob(jobId, verdict);
        setVerdicts((current) => ({ ...current, [jobId]: verdict }));
        applyCredits(result.resumeCredits, result.reportsToNextCredit);
        if (result.jobClosed) setClosedJobIds((current) => new Set(current).add(jobId));
        notify({
          text: result.jobClosed ? 'Thanks. Enough people reported this one, so it has been removed.'
            : result.earnedCredit ? 'Thanks. You earned a resume upload.'
            : `Thanks. ${result.reportsToNextCredit} more to earn a resume upload.`,
        });
      } catch {
        notify({ text: 'Could not send your report.', retry: send });
      }
    }
    send();
  }, [applyCredits, notify]);

  return { verdicts, closedJobIds, report };
}
