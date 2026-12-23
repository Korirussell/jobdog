import type { ResumeAnalysis } from '@/lib/api';
import { getTier, scoreRange } from '@/lib/tiers';

export default function ReviewSummary({ analysis }: { analysis: ResumeAnalysis }) {
  const tier = getTier(analysis.overallScore);
  const range = scoreRange(analysis.overallScore);
  const low = analysis.scoreLow ?? range.low;
  const high = analysis.scoreHigh ?? range.high;
  const cut = analysis.charactersRead && analysis.charactersTotal && analysis.charactersRead < analysis.charactersTotal;

  return (
    <section aria-label="Score" className="border-2 border-black bg-white p-5">
      <div className="flex flex-wrap items-start gap-5">
        <div>
          <p className="font-mono text-4xl font-bold text-text-primary">{low}–{high}</p>
          <p className="font-mono text-xs text-text-secondary">out of 100</p>
        </div>
        <div className="min-w-0 flex-1 basis-64">
          <p className={`inline-block border px-2 py-1 font-mono text-xs font-bold ${tier.bg} ${tier.border} ${tier.color}`}>{tier.emoji} {tier.label}</p>
          <p className="mt-1 text-sm text-text-secondary">{tier.desc}</p>
          <p className="mt-3 text-sm leading-relaxed text-text-primary">{analysis.summaryVerdict}</p>
        </div>
      </div>
      <p className="mt-4 border-t border-black/10 pt-3 text-xs text-text-secondary">
        This is an AI opinion, not a prediction of interviews. Reviewed for {analysis.userLevel === 'NEW_GRAD' ? 'new grad jobs' : 'internships'}, {analysis.targetRole}.
      </p>
      {cut && (
        <p role="note" className="mt-2 border border-amber-700/40 bg-amber-50 px-3 py-2 text-sm text-amber-900">
          Your resume is longer than we can read. We read the first {Math.round((100 * analysis.charactersRead!) / analysis.charactersTotal!)}% of it, and the review covers only that part.
        </p>
      )}
      {analysis.currentRubric === false && (
        <p role="note" className="mt-2 text-sm text-text-secondary">This review used our old scoring. Review again to see your top three edits and how the score is built.</p>
      )}
    </section>
  );
}
