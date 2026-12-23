import type { Metadata } from 'next';
import AuthGuard from '@/components/AuthGuard';
import TopBar from '@/components/TopBar';
import AlertManager from '@/components/alerts/AlertManager';

export const metadata: Metadata = { title: 'Email alerts | JobDog', robots: { index: false } };

export default function AlertsPage() {
  return (
    <div className="min-h-screen bg-background">
      <TopBar />
      <AuthGuard>
        <main className="mx-auto max-w-3xl px-4 pb-16 pt-8 sm:px-6"><AlertManager /></main>
      </AuthGuard>
    </div>
  );
}
