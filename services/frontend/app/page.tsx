import type { Metadata } from 'next';
import HomePageClient from '@/components/HomePageClient';
import { filtersFromQuery, filtersToApi } from '@/lib/jobs/filters';
import { fetchJobs } from '@/lib/public-jobs';

const PAGE_SIZE = 25;
export const revalidate = 300;

export const metadata: Metadata = {
  title: 'Intern & New Grad Jobs | JobDog',
  description: 'Browse active internship and new grad software roles with crawlable job pages and fresh listings from JobDog.',
};

export default async function Home({
  searchParams,
}: {
  searchParams: Promise<Record<string, string | string[] | undefined>>;
}) {
  const query = await searchParams;
  const page = Number.parseInt(String(query.page ?? '0'), 10);
  const safePage = Number.isNaN(page) || page < 0 ? 0 : page;
  const params = filtersToApi(filtersFromQuery(query));
  params.set('page', String(safePage));
  params.set('size', String(PAGE_SIZE));
  const data = await fetchJobs(params, { next: { revalidate } });

  return (
    <HomePageClient
      initialJobs={data.items}
      initialTotal={data.total}
      initialLastSync={data.lastSync ?? null}
      initialPage={safePage}
      pageSize={PAGE_SIZE}
    />
  );
}
