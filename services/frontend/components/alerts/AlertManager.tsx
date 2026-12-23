'use client';

import Link from 'next/link';
import { useCallback, useEffect, useState } from 'react';
import { useAuth } from '@/contexts/AuthContext';
import { api, type AlertOverview } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

export default function AlertManager() {
  const { user } = useAuth();
  const [overview, setOverview] = useState<AlertOverview | null>(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const apply = useCallback((request: Promise<AlertOverview>) => {
    setSaving(true);
    setError('');
    return request.then(setOverview).catch((failure) => setError(messageFrom(failure))).finally(() => setSaving(false));
  }, []);

  useEffect(() => {
    api.getAlerts().then(setOverview).catch((failure) => setError(messageFrom(failure)));
  }, []);

  return (
    <>
      <h1 className="font-mono text-2xl font-bold text-text-primary">Email alerts</h1>
      <p className="mt-1 text-sm text-text-secondary">At most one email a day, and none when there is nothing new. We never send the same job twice.</p>

      {user && user.emailEnabled === false && <p role="note" className="mt-4 border-2 border-amber-700 bg-amber-50 p-4 text-sm text-amber-900">Emails are not switched on for this site yet.</p>}
      {user?.emailEnabled && !user.emailVerified && (
        <p role="note" className="mt-4 border-2 border-amber-700 bg-amber-50 p-4 text-sm text-amber-900">
          Confirm your email address in <Link href="/settings" className="font-bold underline">Settings</Link> to get alerts.
        </p>
      )}
      {error && <p role="alert" className="mt-4 text-sm font-bold text-red-700">{error}</p>}
      {!overview && !error && <p role="status" className="mt-4 text-sm text-text-secondary">Loading your alerts…</p>}

      {overview && (
        <>
          <fieldset disabled={saving} className="mt-6 space-y-3 border-2 border-black bg-white p-4 text-sm text-text-primary">
            <legend className="px-1 font-mono text-xs font-bold">Emails</legend>
            <label className="flex min-h-9 items-center gap-3">
              <input type="checkbox" checked={overview.emailsOn} onChange={(event) => apply(api.setAlertPreferences(event.target.checked, overview.closedJobNews || event.target.checked))} />
              Send me emails
            </label>
            <label className="flex min-h-9 items-center gap-3">
              <input type="checkbox" disabled={!overview.emailsOn} checked={overview.emailsOn && overview.closedJobNews}
                onChange={(event) => apply(api.setAlertPreferences(true, event.target.checked))} />
              Tell me when a job I saved closes
            </label>
          </fieldset>

          <h2 className="mt-8 font-mono text-base font-bold text-text-primary">Your alerts</h2>
          {overview.alerts.length === 0 ? (
            <p className="mt-2 text-sm text-text-secondary">
              None yet. <Link href="/" className="font-bold underline">Set filters on the job list</Link>, then choose “Email me new matches”.
            </p>
          ) : (
            <ul className="mt-2 divide-y divide-black/10 border border-black/20 bg-white">
              {overview.alerts.map(({ alertId, name }) => (
                <li key={alertId} className="flex items-center justify-between gap-4 p-4 text-sm text-text-primary">
                  <span>{name}</span>
                  <button type="button" disabled={saving} aria-label={`Delete alert: ${name}`} onClick={() => apply(api.deleteAlert(alertId))} className="min-h-9 shrink-0 font-mono font-bold text-red-700 underline">Delete</button>
                </li>
              ))}
            </ul>
          )}
        </>
      )}
    </>
  );
}
