'use client';

import { useState } from 'react';
import AuthGuard from '@/components/AuthGuard';
import TopBar from '@/components/TopBar';
import ShareScoreControls from '@/components/account/ShareScoreControls';
import ResumeList, { resumeName } from '@/components/resume/ResumeList';
import ResumeReview from '@/components/resume/ResumeReview';
import ResumeUpload from '@/components/resume/ResumeUpload';
import { useResumes } from '@/components/resume/useResumes';
import { useAuth } from '@/contexts/AuthContext';
import { api, type Resume } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

function ResumeVault() {
  const { refreshUser } = useAuth();
  const { resumes, error: listError, refresh } = useResumes();
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState('');

  const selected = resumes?.find((resume) => resume.resumeId === selectedId) ?? resumes?.[0];

  const upload = async (file: File) => {
    setUploading(true);
    setError('');
    try {
      const { resumeId } = await api.uploadResume(file);
      setSelectedId(resumeId);
      await refresh();
    } catch (failure) {
      setError(messageFrom(failure));
    } finally {
      setUploading(false);
      refreshUser();
    }
  };

  const remove = async (resume: Resume) => {
    if (!confirm(`Delete ${resumeName(resume)} and its reviews? This cannot be undone.`)) return;
    setError('');
    try {
      await api.deleteResume(resume.resumeId);
      await refresh();
    } catch (failure) {
      setError(messageFrom(failure));
    }
  };

  return (
    <main className="mx-auto max-w-6xl px-4 py-6 sm:px-6">
      <div className="mb-6 flex flex-col justify-between gap-4 sm:flex-row">
        <div>
          <h1 className="font-mono text-2xl font-bold text-text-primary">Resume review</h1>
          <p className="mt-1 text-sm text-text-secondary">Three edits to make first, and how your resume reads for the job you want.</p>
        </div>
        <div className="shrink-0"><ShareScoreControls /></div>
      </div>

      {(error || listError) && <p role="alert" className="mb-4 text-sm font-bold text-red-700">{error || listError}</p>}

      <div className="flex flex-col gap-6 lg:flex-row">
        <div className="w-full shrink-0 space-y-4 lg:w-72">
          <ResumeUpload uploading={uploading} onUpload={upload} />
          {resumes && <ResumeList resumes={resumes} selectedId={selected?.resumeId ?? null} onSelect={setSelectedId} onDelete={remove} />}
        </div>
        <div className="min-w-0 flex-1">
          {!resumes && !listError && <p className="text-sm text-text-secondary">Loading your resumes…</p>}
          {resumes && !selected && (
            <p className="border border-black/15 bg-white p-8 text-center text-sm text-text-secondary">Upload a PDF to get your first review.</p>
          )}
          {selected?.status === 'PARSED' && <ResumeReview key={selected.resumeId} resumeId={selected.resumeId} />}
          {selected?.status === 'FAILED' && (
            <p role="alert" className="border-2 border-red-700 bg-white p-5 text-sm text-text-primary">
              {selected.failureMessage ?? 'We could not read this resume. Upload it again.'}
              {selected.failureMessage && ' We gave you the upload back.'}
            </p>
          )}
          {selected && ['UPLOADED', 'PROCESSING'].includes(selected.status) && (
            <p role="status" className="border border-black/15 bg-white p-5 text-sm text-text-secondary">Reading {resumeName(selected)}. This page updates by itself.</p>
          )}
        </div>
      </div>
    </main>
  );
}

export default function VaultPage() {
  return (
    <div className="min-h-screen bg-background">
      <TopBar />
      <AuthGuard><ResumeVault /></AuthGuard>
    </div>
  );
}
