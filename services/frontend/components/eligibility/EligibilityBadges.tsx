import { requirementsOf, type Eligibility } from '@/lib/jobs/eligibility';

export default function EligibilityBadges({ eligibility }: { eligibility?: Eligibility | null }) {
  const requirements = requirementsOf(eligibility);
  if (!requirements.length) return null;
  return (
    <ul className="mt-1.5 flex flex-wrap gap-1.5" aria-label="Eligibility">
      {requirements.map(({ key, label, explanation }) => (
        <li key={key} title={explanation} className="border border-amber-700/40 bg-amber-50 px-1.5 py-0.5 font-mono text-[11px] font-bold text-amber-900">
          {label}
        </li>
      ))}
    </ul>
  );
}
