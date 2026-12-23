import type { Metadata } from 'next';
import Link from 'next/link';
import { notFound } from 'next/navigation';
import TopBar from '@/components/TopBar';
import { createJobMetadataDescription, fetchJob, getSiteUrl } from '@/lib/public-jobs';
import { buildJobPostingSchema, serializeJsonLd } from '@/lib/job-posting-schema';
import EligibilityDetails from '@/components/eligibility/EligibilityDetails';
import { formatPay } from '@/lib/jobs/pay';
import JobActions from '@/components/jobs/JobActions';

export const revalidate = 300;

function formatDate(value: string | null) {
  if (!value) return null;
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return null;
  return new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', year: 'numeric' }).format(date);
}

/**
 * Generates dynamic metadata for job detail pages.
 * Creates SEO-optimized title, description, and Open Graph tags.
 * Used by Next.js for server-side meta tag generation.
 * 
 * @param params Dynamic route parameters containing jobId
 * @returns Metadata object with title, description, canonical URL, and social tags
 */
export async function generateMetadata({ params }: { params: Promise<{ jobId: string }> }): Promise<Metadata> {
  const { jobId } = await params;

  try {
    const job = await fetchJob(jobId, { next: { revalidate } });
    const title = `${job.title} at ${job.company} | JobDog`;
    const description = createJobMetadataDescription(job);
    const canonical = getSiteUrl(`/jobs/${job.jobId}`);

    return {
      title,
      description,
      alternates: {
        canonical,
      },
      robots: job.jobStatus === 'CLOSED' ? { index: false } : undefined,
      openGraph: {
        title,
        description,
        url: canonical,
        type: 'article',
      },
      twitter: {
        card: 'summary_large_image',
        title,
        description,
      },
    };
  } catch {
    return {
      title: 'Job Not Found | JobDog',
      description: 'This job listing is no longer available.',
    };
  }
}

/**
 * Server-rendered job detail page with full description.
 * Implements ISR with 5-minute revalidation for fresh content.
 * Triggers Next.js notFound() if job doesn't exist.
 * 
 * @param params Dynamic route parameters containing jobId
 * @returns Server component with complete job details
 */
export default async function JobDetailPage({ params }: { params: Promise<{ jobId: string }> }) {
  const { jobId } = await params;

  let job;
  try {
    job = await fetchJob(jobId, { next: { revalidate } });
  } catch (failure) {
    if (failure instanceof Error && failure.message === 'NOT_FOUND') notFound();
    throw failure;
  }

  const closed = job.jobStatus === 'CLOSED';
  const payLabel = formatPay(job.pay, job.salaryRaw);
  const postedLabel = formatDate(job.postedAt);
  const scrapedLabel = formatDate(job.scrapedAt);
  const jobPostingSchema = buildJobPostingSchema(job, getSiteUrl(`/jobs/${job.jobId}`));

  return (
    <div className="min-h-screen bg-white">
      {jobPostingSchema && (
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: serializeJsonLd(jobPostingSchema) }}
        />
      )}
      <TopBar />
      <main className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
        <div className="mb-6">
          <Link href="/" className="font-mono text-xs font-bold text-text-secondary hover:text-text-primary">
            ← Back to jobs
          </Link>
        </div>

        <article className="border border-black/10 bg-white p-6 shadow-sm">
          <header className="border-b border-black/8 pb-6">
            {closed && (
              <p role="note" className="mb-4 border-2 border-amber-700 bg-amber-50 px-4 py-3 text-sm text-amber-900">
                <strong>This job has closed.</strong> It was removed from the company&rsquo;s board or reported as a dead link. We keep the page for people who saved it or applied.
              </p>
            )}
            <p className="font-mono text-xs font-bold uppercase tracking-wide text-text-tertiary">{job.company}</p>
            <h1 className="mt-2 text-3xl font-bold text-text-primary">{job.title}</h1>
            <div className="mt-4 flex flex-wrap gap-3 font-mono text-sm text-text-secondary">
              {job.location && <span>{job.location}</span>}
              {job.employmentType && <span>{job.employmentType}</span>}
              {postedLabel && <span>Posted {postedLabel}</span>}
              {scrapedLabel && <span>Synced {scrapedLabel}</span>}
            </div>
            <div className="mt-3 flex flex-wrap gap-2 font-mono text-xs font-bold">
              {job.companyTier && (
                <span className="border border-primary/40 bg-primary/10 px-2 py-1 text-primary">{job.companyTier}</span>
              )}
              {job.entryType === 'NEW_GRAD_COHORT' && (
                <span
                  className="border border-primary/40 bg-primary/10 px-2 py-1 text-primary"
                  title={job.gradEvidence ?? undefined}
                >
                  {job.gradYearMin && job.gradYearMax
                    ? job.gradYearMin === job.gradYearMax
                      ? `Class of ${job.gradYearMin}`
                      : `Grad ${job.gradYearMin}–${job.gradYearMax}`
                    : 'New Grad Cohort'}
                </span>
              )}
              {job.entryType === 'ENTRY_LEVEL_OPEN' && (
                <span
                  className="border border-black/15 bg-black/[0.03] px-2 py-1 text-text-secondary"
                  title="Junior role open to any recent grad — not restricted to a specific graduation window"
                >
                  Entry Level
                </span>
              )}
              {payLabel ? (
                <span className="border border-emerald-600/30 bg-emerald-50 px-2 py-1 text-emerald-700">{payLabel}</span>
              ) : (
                <span className="border border-black/15 px-2 py-1 text-text-secondary">Pay not listed</span>
              )}
            </div>
            {job.pay && job.salaryRaw && <p className="mt-2 text-xs text-text-secondary">Pay as written: {job.salaryRaw}</p>}
            <div className="mt-6">
              <JobActions job={{ jobId: job.jobId, title: job.title, company: job.company }} applyUrl={job.applyUrl} closed={closed} />
            </div>
          </header>

          <EligibilityDetails eligibility={job.eligibility} />

          <section className="prose prose-sm max-w-none pt-6 text-text-primary">
            <div className="whitespace-pre-wrap leading-7">{job.description}</div>
          </section>
        </article>
      </main>
    </div>
  );
}
