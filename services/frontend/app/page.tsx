import type { Metadata } from 'next';
import HomePageClient from '@/components/HomePageClient';
import { filtersFromQuery, filtersToApi } from '@/lib/jobs/filters';
import { fetchJobsOrFail } from '@/lib/public-jobs';

const PAGE_SIZE = 25;
export const revalidate = 300;

export const metadata: Metadata = {
  title: 'Intern & New Grad Jobs | JobDog',
  description: 'Live software internships and new grad jobs from company boards and community lists, checked every two hours. Filter by role, sponsorship, citizenship and pay.',
  alternates: { canonical: '/' },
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
  const data = await fetchJobsOrFail(params, { next: { revalidate } });

  return (
    <HomePageClient
      jobs={data.items}
      total={data.total}
      lastSync={data.lastSync ?? null}
      page={safePage}
      pageSize={PAGE_SIZE}
    />
  );
}
