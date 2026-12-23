import type { MetadataRoute } from 'next';
import { publishedLandingPages } from '@/lib/landing/live';
import { fetchOpenJobs, getSiteUrl } from '@/lib/public-jobs';

export const dynamic = 'force-dynamic';

const REFRESH_SECONDS = 3600;

function latest(...dates: Array<string | null>): Date {
  return new Date(Math.max(...dates.filter((date) => date !== null).map((date) => new Date(date).getTime())));
}

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const [jobs, pages] = await Promise.all([fetchOpenJobs({ next: { revalidate: REFRESH_SECONDS } }), publishedLandingPages()]);
  const newest = jobs.length ? latest(...jobs.map((job) => job.addedAt)) : undefined;
  return [
    { url: getSiteUrl('/'), lastModified: newest },
    ...pages.map((page) => ({ url: getSiteUrl(`/browse/${page.slug}`), lastModified: newest })),
    ...jobs.map((job) => ({ url: getSiteUrl(`/jobs/${job.jobId}`), lastModified: latest(job.postedAt, job.addedAt) })),
  ];
}
