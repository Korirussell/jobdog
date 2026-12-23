'use client';

import { useEffect, useState } from 'react';
import BulletReviews from '@/components/resume/BulletReviews';
import ExtractedTextPanel from '@/components/resume/ExtractedTextPanel';
import ReviewSetup, { type ReviewTarget } from '@/components/resume/ReviewSetup';
import ReviewSummary from '@/components/resume/ReviewSummary';
import ScoreParts from '@/components/resume/ScoreParts';
import SectionNotes from '@/components/resume/SectionNotes';
import TopEdits from '@/components/resume/TopEdits';
import { api, type PreviousReview, type ResumeAnalysis } from '@/lib/api';
import { messageFrom } from '@/lib/errors';
import type { CandidateLevel } from '@/lib/resume/targets';

type Tab = 'edits' | 'bullets' | 'sections' | 'text';

export default function ResumeReview({ resumeId }: { resumeId: string }) {
  const [analysis, setAnalysis] = useState<ResumeAnalysis | null | undefined>(undefined);
  const [previous, setPrevious] = useState<PreviousReview | null>(null);
  const [running, setRunning] = useState(false);
  const [error, setError] = useState('');
  const [tab, setTab] = useState<Tab>('edits');

  useEffect(() => {
    let current = true;
    api.getResumeAnalysis(resumeId)
      .then((found) => { if (current) setAnalysis(found); })
      .catch((failure) => { if (current) { setAnalysis(null); setError(messageFrom(failure)); } });
    api.getPreviousReview(resumeId).then((found) => { if (current) setPrevious(found); }).catch(() => {});
    return () => { current = false; };
  }, [resumeId]);

  const review = async ({ level, role }: ReviewTarget) => {
    setRunning(true);
    setError('');
    try {
      setAnalysis(await api.analyzeResume(resumeId, level, role));
      setTab('edits');
    } catch (failure) {
      setError(messageFrom(failure));
    } finally {
      setRunning(false);
    }
  };

  if (analysis === undefined) return <p className="text-sm text-text-secondary">Loading your last review…</p>;

  const last = analysis ? { level: analysis.userLevel as CandidateLevel, role: analysis.targetRole } : undefined;
  const tabs: Array<{ id: Tab; label: string }> = [
    ...(analysis ? [
      { id: 'edits' as const, label: 'Top edits' },
      { id: 'bullets' as const, label: `Bullets (${analysis.bulletFeedback.length})` },
      { id: 'sections' as const, label: 'Section notes' },
    ] : []),
    { id: 'text', label: 'Text we extracted' },
  ];
  const shown = analysis ? tab : 'text';

  return (
    <div className="space-y-4">
      <ReviewSetup key={analysis?.analysisId ?? 'first'} last={last} running={running} onReview={review} />
      {error && <p role="alert" className="text-sm font-bold text-red-700">{error}</p>}
      {running && <p role="status" className="text-sm text-text-secondary">Reading your resume and writing the review. This can take up to a minute.</p>}
      {!analysis && !running && <p className="text-sm text-text-secondary">Choose what you are applying for, then start your first review.</p>}

      <div role="group" aria-label="Review sections" className="flex flex-wrap gap-1 border-b-2 border-black/15">
        {tabs.map(({ id, label }) => (
          <button key={id} type="button" aria-pressed={shown === id} onClick={() => setTab(id)}
            className={`-mb-0.5 min-h-11 border-b-4 px-3 font-mono text-sm font-bold ${shown === id ? 'border-black text-text-primary' : 'border-transparent text-text-secondary hover:text-text-primary'}`}>
            {label}
          </button>
        ))}
      </div>

      {analysis && shown === 'edits' && (
        <>
          <TopEdits edits={analysis.topEdits?.length ? analysis.topEdits : analysis.improvements.slice(0, 3).map((edit) => ({ edit, reason: '' }))} />
          <ReviewSummary analysis={analysis} />
          <ScoreParts analysis={analysis} previous={previous} />
        </>
      )}
      {analysis && shown === 'bullets' && <BulletReviews bullets={analysis.bulletFeedback} />}
      {analysis && shown === 'sections' && <SectionNotes analysis={analysis} />}
      {shown === 'text' && <ExtractedTextPanel resumeId={resumeId} />}
    </div>
  );
}
