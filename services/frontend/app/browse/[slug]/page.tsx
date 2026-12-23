import type { Metadata } from 'next';
import Link from 'next/link';
import { notFound } from 'next/navigation';
import { cache } from 'react';
import TopBar from '@/components/TopBar';
import EligibilityBadges from '@/components/eligibility/EligibilityBadges';
import { filtersToQuery } from '@/lib/jobs/filters';
import { formatPay } from '@/lib/jobs/pay';
import { landingJobs } from '@/lib/landing/live';
import { FEWEST_JOBS, landingPages } from '@/lib/landing/pages';
import { getSiteUrl } from '@/lib/public-jobs';

export const dynamic = 'force-dynamic';

const load = cache(async (slug: string) => {
  const page = landingPages().find((candidate) => candidate.slug === slug);
  if (!page) notFound();
  const { jobs, total } = await landingJobs(page);
  if (total < FEWEST_JOBS) notFound();
  return { page, jobs, total };
});

type Params = { params: Promise<{ slug: string }> };

export async function generateMetadata({ params }: Params): Promise<Metadata> {
  const { page, jobs, total } = await load((await params).slug);
  const companies = [...new Set(jobs.map((job) => job.company))].slice(0, 3).join(', ');
  return {
    title: `${page.title} (${total} open) | JobDog`,
    description: `${total} open now, including ${companies}. ${page.includes}`,
    alternates: { canonical: getSiteUrl(`/browse/${page.slug}`) },
  };
}

export default async function LandingPage({ params }: Params) {
  const { page, jobs, total } = await load((await params).slug);
  const companies = new Set(jobs.map((job) => job.company)).size;
  const paid = jobs.filter((job) => job.pay || job.salaryRaw).length;
  const allHref = `/?${filtersToQuery(page.filters)}`;

  return (
    <div className="min-h-screen bg-background">
      <TopBar />
      <main className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
        <h1 className="font-mono text-2xl font-bold text-text-primary sm:text-3xl">{page.heading}</h1>
        <p className="mt-2 text-text-secondary">{page.includes}</p>
        <p className="mt-2 text-text-secondary">
          {total.toLocaleString('en-US')} open now. The newest {jobs.length} come from {companies} {companies === 1 ? 'company' : 'companies'}, and {paid} of them list pay.
        </p>
        <p className="mt-4"><Link href={allHref} className="inline-block border-2 border-black bg-primary px-5 py-2.5 font-mono text-sm font-bold shadow-[2px_2px_0px_0px_rgba(0,0,0,1)]">Filter these jobs</Link></p>
        <ul className="mt-6 divide-y divide-black/10 border-y border-black/10">
          {jobs.map((job) => (
            <li key={job.jobId} className="py-4">
              <Link href={`/jobs/${job.jobId}`} className="font-bold text-text-primary hover:underline">{job.title}</Link>
              <p className="mt-0.5 text-sm text-text-secondary">{[job.company, job.location, formatPay(job.pay, job.salaryRaw)].filter(Boolean).join(' · ')}</p>
              <EligibilityBadges eligibility={job.eligibility} />
            </li>
          ))}
        </ul>
        {total > jobs.length && <p className="mt-6"><Link href={allHref} className="font-mono text-sm font-bold underline">See all {total.toLocaleString('en-US')}</Link></p>}
        <p className="mt-10 text-sm text-text-secondary"><Link href="/" className="underline">All internships and new grad jobs</Link></p>
      </main>
    </div>
  );
}
