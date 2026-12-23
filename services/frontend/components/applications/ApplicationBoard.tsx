'use client';

import Link from 'next/link';
import { useState } from 'react';
import AddApplicationForm from '@/components/applications/AddApplicationForm';
import ApplicationCard from '@/components/applications/ApplicationCard';
import ApplicationSummary from '@/components/applications/ApplicationSummary';
import { exportApplications } from '@/components/applications/exportApplications';
import { STATUSES, statsOf } from '@/components/applications/statuses';
import { useApplicationBoard } from '@/components/applications/useApplicationBoard';
import type { Application, ApplicationStatus } from '@/lib/api';

const BUTTON = 'min-h-10 border-2 border-black bg-white px-4 font-mono text-sm font-bold text-text-primary';

export default function ApplicationBoard() {
  const { applications, resumes, loadError, failures, load, update, remove, add } = useApplicationBoard();
  const [status, setStatus] = useState<ApplicationStatus | ''>('');
  const [adding, setAdding] = useState(false);

  const askThenRemove = (application: Application) => {
    if (confirm(`Delete ${application.jobTitle} at ${application.company} from your applications? This cannot be undone.`)) remove(application.applicationId);
  };
  const shown = applications?.filter((application) => !status || application.status === status);

  return (
    <>
      <div className="mb-6 flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="font-mono text-2xl font-bold text-text-primary">Applications</h1>
          <p className="mt-1 text-sm text-text-secondary">Jobs you opened or applied to, here or on other sites.</p>
        </div>
        {!adding && <button type="button" onClick={() => setAdding(true)} className="min-h-10 border-2 border-black bg-primary px-4 font-mono text-sm font-bold shadow-[2px_2px_0px_0px_rgba(0,0,0,1)]">Add an application</button>}
      </div>

      {adding && <AddApplicationForm resumes={resumes} onAdd={add} onClose={() => setAdding(false)} />}

      {loadError && (
        <p role="alert" className="border-2 border-red-700 bg-white p-4 text-sm font-bold text-red-700">
          Your applications did not load. {loadError} <button type="button" onClick={load} className="underline">Try again</button>
        </p>
      )}
      {!applications && !loadError && <p role="status" className="text-sm text-text-secondary">Loading your applications…</p>}

      {applications && applications.length === 0 && !adding && (
        <div className="border border-black/20 bg-white p-10 text-center">
          <p className="font-mono font-bold text-text-primary">Nothing here yet</p>
          <p className="mx-auto mt-2 max-w-md text-sm text-text-secondary">Open a job and it shows up here. When you come back, tell us whether you applied.</p>
          <Link href="/" className="mt-4 inline-block font-mono text-sm font-bold underline">Browse jobs</Link>
        </div>
      )}

      {applications && applications.length > 0 && (
        <>
          <ApplicationSummary stats={statsOf(applications)} />
          <div className="mb-4 flex flex-wrap items-end justify-between gap-3">
            <label className="font-mono text-xs font-bold text-text-primary">
              Show
              <select value={status} onChange={(event) => setStatus(event.target.value as ApplicationStatus | '')} className="ml-2 min-h-10 border-2 border-black/40 bg-white px-2 text-sm">
                <option value="">All ({applications.length})</option>
                {STATUSES.map(({ value, label }) => (
                  <option key={value} value={value}>{label} ({applications.filter((application) => application.status === value).length})</option>
                ))}
              </select>
            </label>
            <button type="button" onClick={() => exportApplications(applications)} className={BUTTON}>Download as CSV</button>
          </div>
          {shown?.length === 0 && <p className="text-sm text-text-secondary">No applications have this status.</p>}
          <ul className="space-y-3">
            {shown?.map((application) => (
              <ApplicationCard key={application.applicationId} application={application} resumes={resumes} failure={failures[application.applicationId]}
                onChange={(changes) => update(application.applicationId, changes)} onDelete={() => askThenRemove(application)} />
            ))}
          </ul>
        </>
      )}
    </>
  );
}
