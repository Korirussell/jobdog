'use client';

import Link from 'next/link';
import { useState } from 'react';
import type { NoticeMessage } from '@/components/Notice';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';
import { messageFrom } from '@/lib/errors';
import { describeAlert, filtersToAlert, type JobFilters } from '@/lib/jobs/filters';

const STYLE = 'min-h-9 border-2 border-black bg-white px-3 py-1.5 font-mono text-xs font-bold text-text-primary disabled:opacity-60';

export default function AlertButton({ filters, notify }: { filters: JobFilters; notify: (message: NoticeMessage) => void }) {
  const { user } = useAuth();
  const [saving, setSaving] = useState(false);
  const [savedFor, setSavedFor] = useState('');
  const name = describeAlert(filters);

  if (!user) return <Link href="/login" className={STYLE}>Sign in for email alerts</Link>;
  if (!user.emailEnabled) return null;
  if (!user.emailVerified) return <Link href="/settings" className={STYLE}>Confirm your email to get alerts</Link>;
  if (savedFor === name) return <Link href="/alerts" className={STYLE}>Alert on. Manage alerts</Link>;

  const create = async () => {
    setSaving(true);
    try {
      await api.createAlert(name, filtersToAlert(filters));
      setSavedFor(name);
      notify({ text: 'Done. You get at most one email a day, only when there is something new.' });
    } catch (failure) {
      notify({ text: messageFrom(failure), retry: create });
    } finally {
      setSaving(false);
    }
  };
  return <button type="button" disabled={saving} onClick={create} className={STYLE}>Email me new matches</button>;
}
