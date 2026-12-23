import Link from 'next/link';
import type { ReactNode } from 'react';

interface ProblemPanelProps {
  title: string;
  children: ReactNode;
  action?: { label: string; onClick: () => void };
}

const BUTTON = 'mt-6 inline-flex min-h-11 items-center border-2 border-black bg-primary px-5 font-mono text-sm font-bold';

export default function ProblemPanel({ title, children, action }: ProblemPanelProps) {
  return (
    <main className="flex min-h-[80vh] items-center justify-center bg-background px-4">
      <div className="w-full max-w-md border-2 border-black bg-white p-6 shadow-[4px_4px_0px_0px_rgba(0,0,0,1)]">
        <h1 className="font-mono text-xl font-bold text-text-primary">{title}</h1>
        <p className="mt-3 text-sm text-text-secondary">{children}</p>
        {action
          ? <button type="button" onClick={action.onClick} className={BUTTON}>{action.label}</button>
          : <Link href="/" className={BUTTON}>See open jobs</Link>}
      </div>
    </main>
  );
}
