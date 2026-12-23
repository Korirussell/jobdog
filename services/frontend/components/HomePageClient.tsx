'use client';

import { usePathname, useRouter, useSearchParams } from 'next/navigation';
import { useCallback, useMemo, useRef, useSyncExternalStore, useTransition } from 'react';
import AlertButton from '@/components/alerts/AlertButton';
import JobListRow from '@/components/JobListRow';
import Pagination from '@/components/Pagination';
import TopBar from '@/components/TopBar';
import JobFilterBar from '@/components/filters/JobFilterBar';
import { hideAppliedChoice } from '@/components/tracking/hideAppliedChoice';
import { wasSubmitted } from '@/components/tracking/useApplications';
import { useJobTracking } from '@/components/tracking/useJobTracking';
import { useSavedJobs } from '@/components/tracking/useSavedJobs';
import { useAuth } from '@/contexts/AuthContext';
import { activeFilters, describeView, filtersFromQuery, filtersToQuery, withoutFilters, type JobFilters } from '@/lib/jobs/filters';
import type { JobSummary } from '@/lib/public-jobs';
import { timeAgo } from '@/lib/time';

interface HomePageClientProps {
  jobs: JobSummary[];
  total: number;
  lastSync: string | null;
  page: number;
  pageSize: number;
}

export default function HomePageClient({ jobs, total, lastSync, page, pageSize }: HomePageClientProps) {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const { isAuthenticated } = useAuth();
  const { applications, closedJobIds, openJob, notify, overlay } = useJobTracking();
  const { isSaved, setSaved } = useSavedJobs(notify);
  const [updating, startUpdate] = useTransition();
  const searchInput = useRef<HTMLInputElement>(null);
  const hideApplied = useSyncExternalStore(hideAppliedChoice.subscribe, hideAppliedChoice.read, () => false);

  const filters = useMemo(() => filtersFromQuery(new URLSearchParams(searchParams)), [searchParams]);
  const filtered = activeFilters(filters).length > 0 || !!filters.search;

  const showFilters = useCallback((next: JobFilters) => {
    const query = filtersToQuery(next).toString();
    startUpdate(() => router.push(query ? `${pathname}?${query}` : pathname, { scroll: false }));
  }, [pathname, router]);

  const hrefForPage = (target: number) => {
    const next = new URLSearchParams(searchParams);
    if (target <= 0) next.delete('page');
    else next.set('page', String(target));
    const query = next.toString();
    return query ? `${pathname}?${query}` : pathname;
  };

  const open = jobs.filter((job) => !closedJobIds.has(job.jobId));
  const shown = hideApplied ? open.filter((job) => !wasSubmitted(applications.get(job.jobId))) : open;
  const hiddenHere = open.length - shown.length;
  const from = page * pageSize + 1;

  return (
    <div className="min-h-screen bg-background">
      <TopBar onSearchFocus={() => { searchInput.current?.focus(); searchInput.current?.select(); }} />
      {overlay}

      <div className="border-b border-black/8 bg-background px-6 py-6 text-center">
        <h1 className="font-mono text-2xl font-bold text-text-primary sm:text-3xl">Intern &amp; New Grad Jobs</h1>
        <p className="mx-auto mt-2 max-w-xl text-sm text-text-secondary">
          Software jobs from company boards and community lists, checked every two hours.{lastSync && ` Last check ${timeAgo(lastSync)}.`}
        </p>
      </div>

      <main className="mx-auto max-w-5xl px-3 pb-10 sm:px-6">
        <JobFilterBar
          searchInputRef={searchInput}
          filters={filters}
          hideApplied={hideApplied}
          onChange={showFilters}
          onHideAppliedChange={hideAppliedChoice.write}
        />

        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-black/8 py-2">
          <p role="status" className="font-mono text-xs text-text-secondary">
            {updating ? 'Updating…' : total === 0 ? 'No jobs found' : (
              <>
                {describeView(filters)}: <strong className="text-text-primary">{total.toLocaleString('en-US')}</strong> {total === 1 ? 'job' : 'jobs'}{filtered && ' matching your filters'}
                {total > pageSize && `, showing ${from.toLocaleString('en-US')} to ${(from + jobs.length - 1).toLocaleString('en-US')}`}
                {hiddenHere > 0 && `. ${hiddenHere} on this page hidden because you applied`}
              </>
            )}
          </p>
          <AlertButton filters={filters} notify={notify} />
        </div>

        <div aria-busy={updating} className={updating ? 'opacity-50' : undefined}>
          {total === 0 && (
            <div className="py-20 text-center">
              <p className="font-mono text-base font-bold text-text-primary">Nothing matches{filters.search && ` “${filters.search}”`} right now</p>
              <p className="mt-2 text-sm text-text-secondary">Try fewer filters or another search.</p>
              {filtered && (
                <button type="button" onClick={() => showFilters(withoutFilters(filters))}
                  className="mt-5 min-h-10 border-2 border-black bg-primary px-5 font-mono text-sm font-bold shadow-[2px_2px_0px_0px_rgba(0,0,0,1)]">
                  Clear filters
                </button>
              )}
            </div>
          )}
          {shown.map((job) => {
            const application = applications.get(job.jobId);
            return (
              <JobListRow
                key={job.jobId}
                {...job}
                detailHref={`/jobs/${job.jobId}`}
                alreadyApplied={wasSubmitted(application)}
                opened={!!application}
                isSaved={isSaved(job.jobId)}
                onApply={() => openJob(job, job.applyUrl)}
                onSave={isAuthenticated ? setSaved : undefined}
              />
            );
          })}
        </div>

        <Pagination page={page} totalPages={Math.ceil(total / pageSize)} hrefFor={hrefForPage} />
      </main>
    </div>
  );
}
