import type { PreviousReview, ResumeAnalysis, ScorePart } from '@/lib/api';

const NOISE = 5;

function partsOf(analysis: ResumeAnalysis): ScorePart[] {
  return analysis.scoreParts ?? Object.entries(analysis.sectionScores).map(([key, score]) => ({
    key, score, label: key.replace(/_/g, ' ').replace(/^./, (letter) => letter.toUpperCase()), sharePercent: 0,
  }));
}

function Change({ now, before }: { now: number; before: number | undefined }) {
  if (before === undefined) return <span className="text-text-secondary">new</span>;
  const change = now - before;
  if (Math.abs(change) < NOISE) return <span className="text-text-secondary">about the same</span>;
  return <span className={change > 0 ? 'text-emerald-700' : 'text-red-700'}>{change > 0 ? `up ${change}` : `down ${-change}`}</span>;
}

export default function ScoreParts({ analysis, previous }: { analysis: ResumeAnalysis; previous: PreviousReview | null }) {
  const comparable = analysis.currentRubric ? previous : null;
  const sameTarget = comparable?.userLevel === analysis.userLevel && comparable?.targetRole === analysis.targetRole;

  return (
    <section aria-labelledby="score-parts" className="border border-black/15 bg-white p-5">
      <h2 id="score-parts" className="font-mono text-sm font-bold text-text-primary">How the score is built</h2>
      <p className="mt-1 text-xs text-text-secondary">
        The AI scores each part. The total is a weighted average that we calculate. A part your resume does not have is left out and does not lower it.
      </p>
      <table className="mt-3 w-full text-left text-sm">
        <thead className="sr-only sm:not-sr-only">
          <tr className="font-mono text-xs text-text-secondary">
            <th scope="col" className="pb-1 font-normal">Part</th>
            <th scope="col" className="pb-1 text-right font-normal">Weight</th>
            <th scope="col" className="pb-1 text-right font-normal">Score</th>
            {comparable && <th scope="col" className="pb-1 text-right font-normal">Since last version</th>}
          </tr>
        </thead>
        <tbody>
          {partsOf(analysis).map(({ key, label, score, sharePercent }) => (
            <tr key={key} className="border-t border-black/10">
              <th scope="row" className="py-2 font-bold text-text-primary">{label}</th>
              <td className="py-2 text-right font-mono text-text-secondary">{sharePercent ? `${sharePercent}%` : '–'}</td>
              <td className="py-2 text-right font-mono font-bold text-text-primary">{score ?? 'Not found'}</td>
              {comparable && <td className="py-2 text-right font-mono text-xs font-bold">{score !== null && <Change now={score} before={comparable.sectionScores[key]} />}</td>}
            </tr>
          ))}
        </tbody>
      </table>
      {comparable && (
        <p className="mt-3 text-xs text-text-secondary">
          Compared with {comparable.resumeName}, reviewed {new Date(comparable.analyzedAt).toLocaleDateString('en-US')}.
          {sameTarget ? ' ' : ` That review was for ${comparable.targetRole}, so scores are not directly comparable. `}
          We treat changes under {NOISE} points as the same.
        </p>
      )}
    </section>
  );
}
