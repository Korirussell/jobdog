'use client';

import Image from 'next/image';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { useEffect } from 'react';
import AccountMenu from '@/components/shell/AccountMenu';
import ThemeToggle from '@/components/shell/ThemeToggle';
import { MAIN_LINKS } from '@/components/shell/navigation';
import { useAuth } from '@/contexts/AuthContext';

export default function TopBar({ onSearchFocus }: { onSearchFocus?: () => void }) {
  const pathname = usePathname();
  const { isAuthenticated, loading } = useAuth();

  useEffect(() => {
    if (!onSearchFocus) return;
    const onKey = (event: KeyboardEvent) => {
      if (!(event.metaKey || event.ctrlKey) || event.key !== 'k') return;
      event.preventDefault();
      onSearchFocus();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [onSearchFocus]);

  return (
    <header className="sticky top-0 z-[100] border-b-2 border-black bg-background" style={{ paddingTop: 'env(safe-area-inset-top, 0px)' }}>
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-3 px-3 sm:px-6">
        <Link href="/" className="flex min-h-10 items-center gap-2.5">
          <Image src="/assets/jobdog.png" alt="" width={40} height={40} className="pixelated h-9 w-9 shrink-0 sm:h-10 sm:w-10" priority />
          <span className="font-mono text-base font-bold text-text-primary">jobdog.dev</span>
        </Link>

        <nav aria-label="Main" className="hidden items-center gap-1 md:flex">
          {MAIN_LINKS.filter(({ signedIn }) => !signedIn || isAuthenticated).map(({ href, label }) => (
            <Link key={href} href={href} aria-current={pathname === href ? 'page' : undefined}
              className={`flex min-h-10 items-center border-b-4 px-3 pt-1 font-mono text-sm font-bold ${pathname === href ? 'border-primary text-text-primary' : 'border-transparent text-text-secondary hover:text-text-primary'}`}>
              {label}
            </Link>
          ))}
        </nav>

        <div className="flex items-center gap-2">
          <ThemeToggle />
          {!loading && !isAuthenticated && (
            <Link href="/login" className="hidden h-10 items-center border-2 border-black bg-primary px-4 font-mono text-sm font-bold shadow-[2px_2px_0px_0px_rgba(0,0,0,1)] sm:flex">Log in</Link>
          )}
          {!loading && <AccountMenu />}
        </div>
      </div>
    </header>
  );
}
