import Link from 'next/link';

export default function SiteFooter() {
  return (
    <footer className="border-t-2 border-black/10 bg-background px-6 py-6 text-center font-mono text-xs text-text-secondary">
      <Link href="/privacy" className="underline hover:text-text-primary">Privacy</Link>
      <span className="mx-3" aria-hidden="true">·</span>
      <Link href="/terms" className="underline hover:text-text-primary">Terms</Link>
    </footer>
  );
}
