'use client';

import { useState, type FormEvent } from 'react';
import AccountPanel, { fieldClass, PanelMessage, primaryButtonClass } from '@/components/account/AccountPanel';
import { MISSING_TOKEN, useLinkToken } from '@/components/account/useLinkToken';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

export default function VerifyEmailPage() {
  const linkToken = useLinkToken();
  const { refreshUser } = useAuth();
  const [password, setPassword] = useState('');
  const [needsPassword, setNeedsPassword] = useState(false);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const [done, setDone] = useState(false);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    if (!linkToken()) {
      setError(MISSING_TOKEN);
      return;
    }
    setPending(true);
    setError('');
    try {
      await api.verifyEmail(linkToken(), password || undefined);
      setDone(true);
      refreshUser();
    } catch (failure) {
      const message = messageFrom(failure);
      setError(message);
      if (message.includes('password')) setNeedsPassword(true);
    } finally {
      setPending(false);
    }
  };

  return (
    <AccountPanel title="Confirm your email">
      {error && <PanelMessage tone="error">{error}</PanelMessage>}
      {done ? <PanelMessage tone="success">Your email is confirmed.</PanelMessage> : (
        <form onSubmit={submit} className="space-y-4">
          <p className="font-mono text-sm text-text-secondary">
            Only confirm if you created this JobDog account yourself.
          </p>
          {needsPassword && (
            <label className="block font-mono text-sm font-bold">
              JobDog password
              <input type="password" required autoComplete="current-password" value={password}
                onChange={(event) => setPassword(event.target.value)} className={`mt-1 ${fieldClass}`} />
            </label>
          )}
          <button type="submit" disabled={pending} className={primaryButtonClass}>
            {pending ? 'Confirming...' : 'Confirm email'}
          </button>
        </form>
      )}
    </AccountPanel>
  );
}
