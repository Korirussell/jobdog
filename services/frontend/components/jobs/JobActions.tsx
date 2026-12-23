'use client';

import type { OpenedJob } from '@/components/tracking/pendingOpen';
import { wasSubmitted } from '@/components/tracking/useApplications';
import { useJobTracking } from '@/components/tracking/useJobTracking';
import { useSavedJobs } from '@/components/tracking/useSavedJobs';
import { useAuth } from '@/contexts/AuthContext';

interface JobActionsProps {
  job: OpenedJob;
  applyUrl: string;
  closed: boolean;
}

export default function JobActions({ job, applyUrl, closed }: JobActionsProps) {
  const { isAuthenticated } = useAuth();
  const { applications, openJob, notify, overlay } = useJobTracking();
  const { isSaved, setSaved } = useSavedJobs(notify);
  const saved = isSaved(job.jobId);

  return (
    <>
      {overlay}
      <div className="flex flex-wrap items-center gap-3">
        <a href={applyUrl} target="_blank" rel="noopener noreferrer" onClick={() => openJob(job)}
          className={`min-h-11 flex-1 content-center border-2 border-black px-4 py-2.5 text-center font-mono text-sm font-bold ${closed ? 'bg-white text-text-primary' : 'bg-primary shadow-[4px_4px_0px_0px_rgba(0,0,0,1)]'}`}>
          {closed ? 'Open the original page' : 'Apply on the company site'}
        </a>
        {isAuthenticated && (
          <button type="button" aria-pressed={saved} onClick={() => setSaved(job.jobId, !saved)} className="min-h-11 self-stretch border-2 border-black bg-white px-4 font-mono text-sm font-bold text-text-primary">
            {saved ? 'Saved ✓' : 'Save'}
          </button>
        )}
      </div>
      {wasSubmitted(applications.get(job.jobId)) && <p className="mt-3 text-sm font-bold text-emerald-700">You applied to this job.</p>}
    </>
  );
}
