import Link from 'next/link';
import CompanyLogo from '@/components/CompanyLogo';
import EligibilityBadges from '@/components/eligibility/EligibilityBadges';
import type { Eligibility } from '@/lib/jobs/eligibility';
import { TIERS } from '@/lib/jobs/filters';
import { formatPay, type Pay } from '@/lib/jobs/pay';
import { isWithinADay, timeAgo } from '@/lib/time';

interface JobListRowProps {
  jobId: string;
  company: string;
  title: string;
  location: string;
  postedAt: string | null;
  addedAt: string;
  jobStatus?: string;
  companyTier?: string | null;
  entryType?: string | null;
  gradYearMin?: number | null;
  gradYearMax?: number | null;
  salaryRaw?: string | null;
  pay?: Pay | null;
  eligibility?: Eligibility | null;
  detailHref: string;
  alreadyApplied?: boolean;
  opened?: boolean;
  isSaved?: boolean;
  onApply?: (jobId: string) => void;
  onSave?: (jobId: string, saved: boolean) => void;
}

function audience({ entryType, gradYearMin, gradYearMax }: Pick<JobListRowProps, 'entryType' | 'gradYearMin' | 'gradYearMax'>): string | null {
  if (entryType === 'ENTRY_LEVEL_OPEN') return 'Entry level';
  if (entryType !== 'NEW_GRAD_COHORT') return null;
  if (!gradYearMin || !gradYearMax) return 'New grad';
  return gradYearMin === gradYearMax ? `Class of ${gradYearMin}` : `Class of ${gradYearMin} to ${gradYearMax}`;
}

export default function JobListRow({
  jobId, company, title, location, postedAt, addedAt, jobStatus, companyTier, entryType, gradYearMin, gradYearMax,
  salaryRaw, pay, eligibility, detailHref, alreadyApplied = false, opened = false, isSaved = false, onApply, onSave,
}: JobListRowProps) {
  const closed = jobStatus === 'CLOSED';
  const seen = postedAt ?? addedAt;
  const payLabel = formatPay(pay, salaryRaw);
  const details = [location, audience({ entryType, gradYearMin, gradYearMax }), TIERS.find((tier) => tier.value && tier.value === companyTier)?.label].filter(Boolean);

  return (
    <article className={`flex flex-col gap-3 border-b border-black/10 px-3 py-4 hover:bg-black/[0.025] sm:flex-row sm:items-start sm:gap-4 ${isWithinADay(seen) && !closed ? 'shadow-[inset_4px_0_0_0_var(--primary)]' : ''}`}>
      <div className="flex min-w-0 flex-1 gap-3">
        <CompanyLogo company={company} />
        <div className="min-w-0 flex-1">
          <h3 className="font-bold leading-snug text-text-primary">
            <Link href={detailHref} className="hover:underline">{title}</Link>
          </h3>
          <p className="mt-0.5 text-sm text-text-primary">{company}</p>
          <p className="mt-0.5 text-sm text-text-secondary">{details.join(' · ')}</p>
          <p className="mt-1.5 flex flex-wrap gap-x-3 gap-y-1 font-mono text-xs text-text-secondary">
            {payLabel && <span className="font-bold text-emerald-700" title={salaryRaw ?? undefined}>{payLabel}</span>}
            {seen && <span>{postedAt ? 'Posted' : 'Added'} {timeAgo(seen)}</span>}
            {alreadyApplied && <span className="font-bold text-emerald-700">✓ Applied</span>}
            {opened && !alreadyApplied && <span className="font-bold">Opened</span>}
            {closed && <span className="font-bold text-red-700">Closed</span>}
          </p>
          <EligibilityBadges eligibility={eligibility} />
        </div>
      </div>

      <div className="flex shrink-0 items-center gap-2 pl-12 sm:pl-0">
        {onSave && (
          <button
            type="button"
            onClick={() => onSave(jobId, !isSaved)}
            aria-pressed={isSaved}
            aria-label={`Save ${title} at ${company}`}
            className={`flex h-11 w-11 items-center justify-center border-2 ${isSaved ? 'border-black bg-primary' : 'border-black/30 bg-white text-text-secondary hover:border-black'}`}
          >
            <svg aria-hidden="true" className="h-4 w-4" fill={isSaved ? 'currentColor' : 'none'} viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
              <path strokeLinecap="round" strokeLinejoin="round" d="M5 5a2 2 0 012-2h10a2 2 0 012 2v16l-7-3.5L5 21V5z" />
            </svg>
          </button>
        )}
        {onApply && !closed && !alreadyApplied && (
          <button type="button" aria-label={`Apply to ${title} at ${company}`} onClick={() => onApply(jobId)}
            className="min-h-11 border-2 border-black bg-primary px-5 font-mono text-sm font-bold shadow-[2px_2px_0px_0px_rgba(0,0,0,1)] transition-all hover:translate-x-[1px] hover:translate-y-[1px] hover:shadow-none">
            Apply
          </button>
        )}
      </div>
    </article>
  );
}
