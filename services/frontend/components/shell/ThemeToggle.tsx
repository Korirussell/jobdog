'use client';

import { useSyncExternalStore } from 'react';
import { theme } from '@/components/shell/theme';

const SUN = 'M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z';
const MOON = 'M20.354 15.354A9 9 0 018.646 3.646 9.003 9.003 0 0012 21a9.003 9.003 0 008.354-5.646z';

export default function ThemeToggle() {
  const dark = useSyncExternalStore(theme.subscribe, theme.read, () => 'light') === 'dark';
  return (
    <button type="button" aria-label="Dark mode" aria-pressed={dark} onClick={() => theme.write(dark ? 'light' : 'dark')}
      className="flex h-10 w-10 items-center justify-center border-2 border-black/20 bg-white text-text-secondary hover:border-black hover:text-text-primary">
      <svg aria-hidden="true" className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
        <path strokeLinecap="round" strokeLinejoin="round" d={dark ? SUN : MOON} />
      </svg>
    </button>
  );
}
