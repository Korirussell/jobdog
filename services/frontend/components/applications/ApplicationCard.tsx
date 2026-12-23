import Link from 'next/link';
import { STATUSES, formatDay, statusLabel } from '@/components/applications/statuses';
import type { FailedSave } from '@/components/applications/useApplicationBoard';
import { resumeName } from '@/components/resume/ResumeList';
import type { Application, ApplicationChanges, ApplicationStatus, Resume } from '@/lib/api';

interface ApplicationCardProps {
  application: Application;
  resumes: Resume[];
  failure?: FailedSave;
  onChange: (changes: ApplicationChanges) => void;
  onDelete: () => void;
}

const FIELD = 'mt-1 min-h-10 w-full min-w-0 border border-black/40 bg-white px-2 text-sm font-normal text-text-primary focus:border-black';
const LABEL = 'block font-mono text-xs font-bold text-text-secondary';

export default function ApplicationCard({ application, resumes, failure, onChange, onDelete }: ApplicationCardProps) {
  const { jobTitle, company, status, jobStatus, jobUrl, deadline, notes, resumeId, history = [] } = application;
  const jobId = application.currentJobId ?? application.jobId;

  return (
    <li className="border border-black/20 bg-white p-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="min-w-0">
          <h2 className="font-bold text-text-primary">
            {jobId ? <Link href={`/jobs/${jobId}`} className="hover:underline">{jobTitle}</Link> : jobTitle}
          </h2>
          <p className="text-sm text-text-secondary">
            {company}
            {application.appliedAt && `, ${status === 'OPENED' ? 'opened' : 'applied'} ${formatDay(application.appliedAt)}`}
          </p>
          {jobStatus === 'CLOSED' && <p className="mt-1 text-sm font-bold text-amber-900">This listing has closed. Your application is kept here.</p>}
        </div>
        <div className="flex items-center gap-4 font-mono text-sm font-bold">
          {jobUrl && <a href={jobUrl} target="_blank" rel="noopener noreferrer" className="min-h-9 content-center underline">Job page</a>}
          <button type="button" onClick={onDelete} aria-label={`Delete ${jobTitle} at ${company}`} className="min-h-9 text-red-700 underline">Delete</button>
        </div>
      </div>

      <div className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-3">
        <label className={`${LABEL} col-span-2 sm:col-span-1`}>
          Status
          <select value={status} onChange={(event) => onChange({ status: event.target.value as ApplicationStatus })} className={FIELD}>
            {STATUSES.map(({ value, label }) => <option key={value} value={value}>{label}</option>)}
          </select>
        </label>
        <label className={LABEL}>
          Resume
          <select value={resumeId ?? ''} onChange={(event) => onChange(event.target.value ? { resumeId: event.target.value } : { clearResume: true })} className={FIELD}>
            <option value="">None</option>
            {resumeId && !resumes.some((resume) => resume.resumeId === resumeId) && <option value={resumeId}>{application.resumeName}</option>}
            {resumes.map((resume) => <option key={resume.resumeId} value={resume.resumeId}>{resumeName(resume)}</option>)}
          </select>
        </label>
        <label className={LABEL}>
          Next date
          <input type="date" value={deadline ?? ''} onChange={(event) => onChange(event.target.value ? { deadline: event.target.value } : { clearDeadline: true })} className={FIELD} />
        </label>
        <label className={`${LABEL} col-span-2 sm:col-span-3`}>
          Notes
          <textarea key={notes} defaultValue={notes ?? ''} rows={1} maxLength={5000} className={`${FIELD} py-2`}
            onBlur={(event) => {
              const value = event.target.value.trim();
              if (value !== (notes ?? '')) onChange(value ? { notes: value } : { clearNotes: true });
            }} />
        </label>
      </div>

      {failure && (
        <p role="alert" className="mt-3 text-sm font-bold text-red-700">
          {failure.message} <button type="button" onClick={failure.retry} className="underline">Try again</button>
        </p>
      )}

      {history.length > 1 && (
        <details className="mt-3 text-sm text-text-secondary">
          <summary className="cursor-pointer font-mono text-xs font-bold">History</summary>
          <ol className="mt-2 space-y-1">
            {history.map((change) => <li key={change.changedAt + change.status}>{formatDay(change.changedAt)}: {statusLabel(change.status)}</li>)}
          </ol>
        </details>
      )}
    </li>
  );
}
