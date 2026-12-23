'use client';

import { useState } from 'react';
import { STATUSES } from '@/components/applications/statuses';
import { resumeName } from '@/components/resume/ResumeList';
import type { ApplicationStatus, NewApplication, Resume } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

interface AddApplicationFormProps {
  resumes: Resume[];
  onAdd: (application: NewApplication) => Promise<void>;
  onClose: () => void;
}

const FIELD = 'mt-1 min-h-10 w-full border-2 border-black/30 bg-white px-2 text-sm font-normal text-text-primary focus:border-black';
const LABEL = 'block font-mono text-xs font-bold text-text-primary';

export default function AddApplicationForm({ resumes, onAdd, onClose }: AddApplicationFormProps) {
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const read = (name: string) => String(form.get(name) ?? '').trim() || undefined;
    setSaving(true);
    setError('');
    try {
      await onAdd({
        company: read('company') ?? '', jobTitle: read('jobTitle') ?? '', status: (read('status') ?? 'APPLIED') as ApplicationStatus,
        jobUrl: read('jobUrl'), appliedOn: read('appliedOn'), resumeId: read('resumeId'), notes: read('notes'),
      });
      onClose();
    } catch (failure) {
      setError(messageFrom(failure));
      setSaving(false);
    }
  };

  return (
    <form onSubmit={submit} aria-label="Add an application" className="mb-6 grid gap-4 border-2 border-black bg-white p-4 sm:grid-cols-2">
      <label className={LABEL}>Company<input name="company" required maxLength={255} className={FIELD} /></label>
      <label className={LABEL}>Job title<input name="jobTitle" required maxLength={255} className={FIELD} /></label>
      <label className={LABEL}>Link (optional)<input name="jobUrl" type="url" placeholder="https://" className={FIELD} /></label>
      <label className={LABEL}>Date applied (optional)<input name="appliedOn" type="date" className={FIELD} /></label>
      <label className={LABEL}>
        Status
        <select name="status" defaultValue="APPLIED" className={FIELD}>{STATUSES.map(({ value, label }) => <option key={value} value={value}>{label}</option>)}</select>
      </label>
      <label className={LABEL}>
        Resume (optional)
        <select name="resumeId" defaultValue="" className={FIELD}>
          <option value="">None</option>
          {resumes.map((resume) => <option key={resume.resumeId} value={resume.resumeId}>{resumeName(resume)}</option>)}
        </select>
      </label>
      <label className={`${LABEL} sm:col-span-2`}>Notes (optional)<textarea name="notes" rows={2} maxLength={5000} className={FIELD} /></label>
      {error && <p role="alert" className="text-sm font-bold text-red-700 sm:col-span-2">{error}</p>}
      <div className="flex gap-3 sm:col-span-2">
        <button type="submit" disabled={saving} className="min-h-10 border-2 border-black bg-primary px-5 font-mono text-sm font-bold disabled:opacity-60">{saving ? 'Saving…' : 'Add application'}</button>
        <button type="button" onClick={onClose} className="min-h-10 px-3 font-mono text-sm font-bold underline">Cancel</button>
      </div>
    </form>
  );
}
