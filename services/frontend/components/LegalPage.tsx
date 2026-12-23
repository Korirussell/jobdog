import type { ReactNode } from 'react';
import TopBar from '@/components/TopBar';

export default function LegalPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="min-h-screen bg-background">
      <TopBar />
      <main className="mx-auto max-w-3xl space-y-4 px-6 py-10 text-base leading-7 text-text-primary [&_h2]:pt-4 [&_h2]:font-mono [&_h2]:text-lg [&_h2]:font-bold [&_li]:ml-6 [&_li]:list-disc">
        <h1 className="font-mono text-3xl font-bold">{title}</h1>
        <p className="border-2 border-amber-400 bg-amber-50 p-3 font-mono text-sm text-amber-900">
          Draft for review. Not yet final.
        </p>
        {children}
      </main>
    </div>
  );
}

export const CONTACT_PLACEHOLDER = '[contact email to be added]';
