import type { Metadata } from 'next';
import AuthGuard from '@/components/AuthGuard';
import TopBar from '@/components/TopBar';
import SavedJobList from '@/components/jobs/SavedJobList';

export const metadata: Metadata = { title: 'Saved jobs | JobDog', robots: { index: false } };

export default function SavedPage() {
  return (
    <div className="min-h-screen bg-background">
      <TopBar />
      <AuthGuard>
        <main className="mx-auto max-w-5xl px-4 pb-16 pt-8 sm:px-6"><SavedJobList /></main>
      </AuthGuard>
    </div>
  );
}
