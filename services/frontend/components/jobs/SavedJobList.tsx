'use client';

import Link from 'next/link';
import JobListRow from '@/components/JobListRow';
import { wasSubmitted } from '@/components/tracking/useApplications';
import { useJobTracking } from '@/components/tracking/useJobTracking';
import { useSavedJobs } from '@/components/tracking/useSavedJobs';
import type { SavedJob } from '@/lib/api';

export default function SavedJobList() {
  const { applications, openJob, notify, overlay } = useJobTracking();
  const { jobs, setSaved } = useSavedJobs(notify);

  const row = (job: SavedJob) => {
    const jobId = job.currentJobId ?? job.jobId;
    const application = applications.get(job.jobId) ?? applications.get(jobId);
    return (
      <JobListRow
        key={job.jobId}
        {...job}
        jobId={jobId}
        addedAt={job.savedAt}
        detailHref={`/jobs/${jobId}`}
        alreadyApplied={wasSubmitted(application)}
        opened={!!application}
        isSaved
        onApply={() => openJob({ ...job, jobId }, job.applyUrl)}
        onSave={() => setSaved(job.jobId, false)}
      />
    );
  };
  const open = jobs?.filter((job) => job.jobStatus !== 'CLOSED') ?? [];
  const closed = jobs?.filter((job) => job.jobStatus === 'CLOSED') ?? [];

  return (
    <>
      {overlay}
      <h1 className="font-mono text-2xl font-bold text-text-primary">Saved jobs</h1>
      {!jobs && <p role="status" className="mt-4 text-sm text-text-secondary">Loading your saved jobs…</p>}
      {jobs?.length === 0 && (
        <p className="mt-6 border border-black/20 bg-white p-10 text-center text-sm text-text-secondary">
          Nothing saved yet. Use the bookmark on any job to keep it here. <Link href="/" className="font-bold underline">Browse jobs</Link>
        </p>
      )}
      {open.length > 0 && <div className="mt-4 border-t border-black/10">{open.map(row)}</div>}
      {closed.length > 0 && (
        <section aria-labelledby="closed" className="mt-10">
          <h2 id="closed" className="font-mono text-base font-bold text-text-primary">Closed since you saved them</h2>
          <p className="mt-1 text-sm text-text-secondary">These listings no longer accept applications, as far as we can tell.</p>
          <div className="mt-2 border-t border-black/10">{closed.map(row)}</div>
        </section>
      )}
    </>
  );
}
