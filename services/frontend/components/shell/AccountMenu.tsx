'use client';

import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect, useRef, useState } from 'react';
import { ACCOUNT_LINKS, MAIN_LINKS } from '@/components/shell/navigation';
import { useAuth } from '@/contexts/AuthContext';

const ITEM = 'flex min-h-11 w-full items-center px-4 text-left font-mono text-sm font-bold text-text-primary hover:bg-black/5';

export default function AccountMenu() {
  const { user, logout } = useAuth();
  const router = useRouter();
  const pathname = usePathname();
  const [open, setOpen] = useState(false);
  const container = useRef<HTMLDivElement>(null);
  const button = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!open) return;
    const onPointer = (event: PointerEvent) => { if (!container.current?.contains(event.target as Node)) setOpen(false); };
    const onKey = (event: KeyboardEvent) => {
      if (event.key !== 'Escape') return;
      setOpen(false);
      button.current?.focus();
    };
    document.addEventListener('pointerdown', onPointer);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('pointerdown', onPointer);
      document.removeEventListener('keydown', onKey);
    };
  }, [open]);

  const signedInOnly = user ? MAIN_LINKS : MAIN_LINKS.filter(({ signedIn }) => !signedIn);
  const link = ({ href, label }: { href: string; label: string }) => (
    <Link key={href} href={href} onClick={() => setOpen(false)} aria-current={pathname === href ? 'page' : undefined} className={ITEM}>{label}</Link>
  );

  return (
    <div ref={container} className={`relative ${user ? '' : 'md:hidden'}`}>
      <button ref={button} type="button" aria-expanded={open} aria-controls="account-menu" onClick={() => setOpen(!open)}
        className="flex h-10 items-center border-2 border-black/20 bg-white px-3 font-mono text-sm font-bold text-text-primary hover:border-black">
        <span className="md:hidden">Menu</span>
        <span className="hidden max-w-32 truncate md:block">{user?.displayName.split(' ')[0]}</span>
      </button>
      {open && (
        <nav id="account-menu" aria-label="Menu" className="absolute right-0 top-12 w-60 border-2 border-black bg-white py-1 shadow-[4px_4px_0px_0px_rgba(0,0,0,1)]">
          <div className="border-b border-black/10 pb-1 md:hidden">{signedInOnly.map(link)}</div>
          {user ? (
            <>
              <p className="truncate px-4 pt-2 text-xs text-text-secondary">{user.email}</p>
              {ACCOUNT_LINKS.map(link)}
              {user.role === 'ADMIN' && link({ href: '/admin', label: 'Admin' })}
              <button type="button" className={ITEM} onClick={() => { setOpen(false); logout(); router.replace('/'); }}>Log out</button>
            </>
          ) : link({ href: '/login', label: 'Log in or sign up' })}
        </nav>
      )}
    </div>
  );
}
