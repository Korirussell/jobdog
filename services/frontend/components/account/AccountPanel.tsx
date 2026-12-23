import Link from 'next/link';
import type { ReactNode } from 'react';

export const fieldClass =
  'w-full border-2 border-black/20 bg-white px-4 py-3 font-mono text-sm focus:border-primary focus:outline-none';

export const primaryButtonClass =
  'w-full border-2 border-black bg-primary px-6 py-3 font-mono text-sm font-bold text-[#3E2723]! shadow-[4px_4px_0px_0px_rgba(0,0,0,1)] disabled:opacity-50';

export default function AccountPanel({ title, children }: { title: string; children: ReactNode }) {
  return (
    <main className="flex min-h-screen items-center justify-center bg-background px-4">
      <div className="w-full max-w-md border-2 border-black bg-white p-6 shadow-[4px_4px_0px_0px_rgba(0,0,0,1)]">
        <h1 className="mb-4 font-mono text-2xl font-bold text-text-primary">{title}</h1>
        {children}
        <Link href="/login" className="mt-6 inline-block font-mono text-sm text-text-secondary underline hover:text-text-primary">
          Back to login
        </Link>
      </div>
    </main>
  );
}

export function PanelMessage({ tone, children }: { tone: 'error' | 'success'; children: ReactNode }) {
  const color = tone === 'error' ? 'border-red-300 bg-red-50 text-red-700' : 'border-emerald-300 bg-emerald-50 text-emerald-800';
  return (
    <p role={tone === 'error' ? 'alert' : 'status'} className={`mb-4 border-2 p-3 font-mono text-sm ${color}`}>
      {children}
    </p>
  );
}
