'use client';

import { useEffect, useState } from 'react';
import TopBar from '@/components/TopBar';
import AuthGuard from '@/components/AuthGuard';
import JobListRow from '@/components/JobListRow';
import { api } from '@/lib/api';
import { useAuth } from '@/contexts/AuthContext';

interface SavedJob {
  jobId: string;
  title: string;
  company: string;
  location: string;
  employmentType: string;
  postedAt: string | null;
  scrapedAt: string;
  jobStatus: string;
  applyUrl: string;
  savedAt: string;
}

export default function SavedPage() {
  const { isAuthenticated } = useAuth();
  const [savedJobs, setSavedJobs] = useState<SavedJob[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!isAuthenticated) {
      setLoading(false);
      return;
    }
    api.getSavedJobs()
      .then((res) => setSavedJobs(res.items))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [isAuthenticated]);

  const handleUnsave = async (jobId: string) => {
    try {
      await api.unsaveJob(jobId);
      setSavedJobs((prev) => prev.filter((j) => j.jobId !== jobId));
    } catch {}
  };

  return (
    <div className="min-h-screen">
      <TopBar />
      <AuthGuard>
      <main className="mx-auto min-h-screen max-w-6xl px-6 pt-8">
        <div className="mb-6">
          <h1 className="mb-2 font-mono text-2xl font-bold text-text-primary">
            SAVED_JOBS/
          </h1>
          <p className="font-mono text-sm text-text-secondary">
            Your bookmarked opportunities
          </p>
        </div>

        <div className="border-b-2 border-black/10 py-2">
          <p className="font-mono text-xs font-bold uppercase text-text-secondary">
            SHOWING <span className="text-text-primary">{savedJobs.length}</span> SAVED POSITIONS
          </p>
        </div>

        {loading ? (
          <div className="flex items-center justify-center py-20">
            <div className="font-mono text-sm text-text-secondary">
              <span className="animate-pulse">|</span> LOADING_SAVED.EXE
            </div>
          </div>
        ) : savedJobs.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-20">
            <p className="mb-2 font-mono text-sm text-text-secondary">
              NO_SAVED_JOBS.TXT
            </p>
            <p className="text-sm text-text-tertiary">
              Tap the bookmark on any job in the list to save it here
            </p>
          </div>
        ) : (
          <div>
            {savedJobs.map((job) => (
              <div key={job.jobId}>
                <JobListRow
                  jobId={job.jobId}
                  company={job.company}
                  title={job.title}
                  location={job.location}
                  employmentType={job.employmentType}
                  postedAt={job.postedAt}
                  addedAt={job.savedAt}
                  jobStatus={job.jobStatus}
                  applyUrl={job.applyUrl}
                  detailHref={`/jobs/${job.jobId}`}
                  onApply={() => window.open(job.applyUrl, '_blank', 'noopener,noreferrer')}
                  // The row's own bookmark is the unsave control: same button, same place as on the main list.
                  isSaved
                  onSave={(jobId, save) => { if (!save) handleUnsave(jobId); }}
                />
              </div>
            ))}
          </div>
        )}
      </main>
      </AuthGuard>
    </div>
  );
}
