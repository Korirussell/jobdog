import { requirementsOf, type Eligibility } from '@/lib/jobs/eligibility';

export default function EligibilityDetails({ eligibility }: { eligibility?: Eligibility | null }) {
  const requirements = requirementsOf(eligibility);
  return (
    <section aria-labelledby="eligibility" className="border-b border-black/8 py-6">
      <h2 id="eligibility" className="font-mono text-sm font-bold text-text-primary">Who can apply</h2>
      {requirements.length === 0 ? (
        <p className="mt-2 text-sm text-text-secondary">
          We found nothing about sponsorship, citizenship, clearance or an advanced degree in this posting. That does not mean the employer
          offers sponsorship, so check with them.
        </p>
      ) : (
        <ul className="mt-3 space-y-3">
          {requirements.map(({ key, label, explanation, evidence }) => (
            <li key={key} className="border-l-4 border-amber-600 pl-3">
              <p className="font-mono text-sm font-bold text-text-primary">{label}</p>
              <p className="text-sm text-text-secondary">{explanation}</p>
              {evidence && <blockquote className="mt-1 text-sm italic text-text-primary">“{evidence}”</blockquote>}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
