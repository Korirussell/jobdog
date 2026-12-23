import Link from 'next/link';
import TopBar from '@/components/TopBar';

export default function JobNotFound() {
  return (
    <div className="min-h-screen bg-background">
      <TopBar />
      <main className="mx-auto max-w-xl px-4 py-20 text-center">
        <h1 className="font-mono text-2xl font-bold text-text-primary">We no longer have this job</h1>
        <p className="mt-3 text-sm text-text-secondary">We remove a listing about a month after it closes, unless someone saved it or applied. The link may also be mistyped.</p>
        <Link href="/" className="mt-6 inline-block border-2 border-black bg-primary px-5 py-2.5 font-mono text-sm font-bold">See open jobs</Link>
      </main>
    </div>
  );
}
