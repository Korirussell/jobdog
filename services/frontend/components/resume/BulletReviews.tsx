import type { BulletFeedback } from '@/lib/api';

export default function BulletReviews({ bullets }: { bullets: BulletFeedback[] }) {
  if (!bullets.length) return <p className="border border-black/15 bg-white p-5 text-sm text-text-secondary">The review has no comments on single bullet points.</p>;
  return (
    <div className="space-y-3">
      <p className="text-sm text-text-secondary">
        Suggested rewrites use only what your bullet already says. Fill in anything in [square brackets], and check every line before you use it.
      </p>
      {bullets.map(({ original, issue, improved }) => (
        <article key={original} className="border border-black/15 bg-white p-4 text-sm">
          <p className="border-l-4 border-black/20 pl-3 text-text-primary">{original}</p>
          {issue && <p className="mt-2 text-text-secondary"><strong className="text-text-primary">Problem:</strong> {issue}</p>}
          {improved && <p className="mt-2 border-l-4 border-emerald-600 pl-3 text-text-primary"><strong>Try:</strong> {improved}</p>}
        </article>
      ))}
    </div>
  );
}
