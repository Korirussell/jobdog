'use client';

import type { ReportVerdict } from '@/lib/api';
import type { OpenedJob } from '@/components/tracking/pendingOpen';

interface ReturnPromptProps {
  job: OpenedJob;
  askApplied: boolean;
  askLink: boolean;
  onApplied: (applied: boolean) => void;
  onLink: (verdict: ReportVerdict) => void;
  onClose: () => void;
}

const ANSWER = 'min-h-10 border-2 border-black/40 bg-white px-3 font-mono text-sm font-bold text-text-primary hover:border-black';

export default function ReturnPrompt({ job, askApplied, askLink, onApplied, onLink, onClose }: ReturnPromptProps) {
  if (!askApplied && !askLink) return null;
  return (
    <section aria-label="About the job you opened" className="fixed bottom-6 right-4 z-[310] w-[calc(100vw-2rem)] max-w-sm border-2 border-black bg-white p-4 shadow-[4px_4px_0px_0px_rgba(0,0,0,1)]">
      <div className="flex items-start gap-3">
        <p className="min-w-0 flex-1 truncate text-sm text-text-secondary">{job.title}, {job.company}</p>
        <button type="button" aria-label="Close" onClick={onClose} className="-mr-2 -mt-2 min-h-9 min-w-9 text-text-secondary hover:text-text-primary">✕</button>
      </div>
      {askApplied && (
        <div className="mt-1 flex flex-wrap items-center gap-2">
          <p className="basis-full font-mono text-sm font-bold text-text-primary">Did you apply?</p>
          <button type="button" className={ANSWER} onClick={() => onApplied(true)}>Yes, I applied</button>
          <button type="button" className={ANSWER} onClick={() => onApplied(false)}>Not yet</button>
        </div>
      )}
      {askLink && (
        <div className="mt-3 flex flex-wrap items-center gap-2">
          <p className="basis-full font-mono text-sm font-bold text-text-primary">Did the link work?</p>
          <button type="button" className={ANSWER} onClick={() => onLink('WORKS')}>It works</button>
          <button type="button" className={ANSWER} onClick={() => onLink('DEAD')}>Dead link</button>
        </div>
      )}
    </section>
  );
}
