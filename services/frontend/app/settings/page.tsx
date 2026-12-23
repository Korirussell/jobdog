import type { Metadata } from 'next';
import AuthGuard from '@/components/AuthGuard';
import TopBar from '@/components/TopBar';
import AccountSettings from '@/components/account/AccountSettings';

export const metadata: Metadata = { title: 'Settings | JobDog', robots: { index: false } };

export default function SettingsPage() {
  return (
    <div className="min-h-screen bg-background">
      <TopBar />
      <AuthGuard>
        <main className="mx-auto max-w-2xl px-4 pb-16 pt-8 sm:px-6"><AccountSettings /></main>
      </AuthGuard>
    </div>
  );
}
