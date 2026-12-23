import type { Metadata } from 'next';
import AuthGuard from '@/components/AuthGuard';
import TopBar from '@/components/TopBar';
import ApplicationBoard from '@/components/applications/ApplicationBoard';

export const metadata: Metadata = { title: 'Your applications | JobDog', robots: { index: false } };

export default function ApplicationsPage() {
  return (
    <div className="min-h-screen bg-background">
      <TopBar />
      <AuthGuard>
        <main className="mx-auto max-w-5xl px-4 pb-16 pt-8 sm:px-6"><ApplicationBoard /></main>
      </AuthGuard>
    </div>
  );
}
