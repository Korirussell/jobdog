'use client';

import { useState } from 'react';
import { useAuth } from '@/contexts/AuthContext';
import { countUsage } from '@/lib/usage';

export default function ShareScoreControls() {
  const { user, updateScoreSharing, updateShareResume } = useAuth();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  if (!user) return null;

  const shared = user.profileVisibility === 'PUBLIC';

  const change = async (update: () => Promise<void>) => {
    setPending(true);
    setError('');
    try {
      await update();
    } catch {
      setError('Could not save that. Please try again.');
    } finally {
      setPending(false);
    }
  };

  return (
    <fieldset disabled={pending} className="space-y-2 font-mono text-xs text-text-secondary">
      <legend className="sr-only">Sharing</legend>
      <label className="flex cursor-pointer items-start gap-2">
        <input type="checkbox" className="mt-0.5" checked={shared}
          onChange={(event) => { const next = event.target.checked; change(async () => { await updateScoreSharing(next); if (next) countUsage('SHARE'); }); }} />
        <span>Share my best score with anyone who has my link</span>
      </label>
      {shared && (
        <>
          <label className="flex cursor-pointer items-start gap-2">
            <input type="checkbox" className="mt-0.5" checked={user.shareResume ?? false}
              onChange={(event) => { const next = event.target.checked; change(() => updateShareResume(next)); }} />
            <span>Also show my resume PDF, including any contact details on it</span>
          </label>
          <a href={`/u/${user.userId}`} target="_blank" rel="noopener noreferrer"
            className="inline-block border border-black/20 bg-white px-3 py-1.5 font-bold hover:border-black/40 hover:text-text-primary">
            Open my share page
          </a>
        </>
      )}
      {error && <p role="alert" className="text-red-700">{error}</p>}
    </fieldset>
  );
}
