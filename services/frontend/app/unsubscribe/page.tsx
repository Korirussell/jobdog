'use client';

import Link from 'next/link';
import { useState } from 'react';
import AccountPanel, { PanelMessage, primaryButtonClass } from '@/components/account/AccountPanel';
import { MISSING_TOKEN, useLinkToken } from '@/components/account/useLinkToken';
import { api } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

export default function UnsubscribePage() {
  const linkToken = useLinkToken();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const [done, setDone] = useState(false);

  const stop = async () => {
    if (!linkToken()) {
      setError(MISSING_TOKEN);
      return;
    }
    setPending(true);
    setError('');
    try {
      await api.unsubscribe(linkToken());
      setDone(true);
    } catch (failure) {
      setError(messageFrom(failure));
    } finally {
      setPending(false);
    }
  };

  return (
    <AccountPanel title="Stop JobDog emails">
      {error && <PanelMessage tone="error">{error}</PanelMessage>}
      {done ? (
        <PanelMessage tone="success">Done. You will not get any more job emails. You can turn them on again under <Link href="/alerts" className="underline">Email alerts</Link>.</PanelMessage>
      ) : (
        <button type="button" onClick={stop} disabled={pending} className={primaryButtonClass}>{pending ? 'Stopping…' : 'Stop all job emails'}</button>
      )}
    </AccountPanel>
  );
}
