import { FEWEST_JOBS, landingPages, type LandingPage } from '@/lib/landing/pages';
import { filtersToApi } from '@/lib/jobs/filters';
import { fetchJobsOrFail, type JobSummary } from '@/lib/public-jobs';

const REFRESH_SECONDS = 1800;
const SHOWN = 50;

export async function landingJobs(page: LandingPage): Promise<{ jobs: JobSummary[]; total: number }> {
  const params = filtersToApi(page.filters);
  params.set('size', String(SHOWN));
  const { items, total } = await fetchJobsOrFail(params, { next: { revalidate: REFRESH_SECONDS } });
  return { jobs: items, total };
}

export async function publishedLandingPages(): Promise<LandingPage[]> {
  const pages = landingPages();
  const totals = await Promise.all(pages.map((page) => landingJobs(page).then(({ total }) => total)));
  return pages.filter((_, index) => totals[index] >= FEWEST_JOBS);
}
