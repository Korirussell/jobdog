'use client';

import { useState, type FormEvent } from 'react';
import AccountPanel, { fieldClass, PanelMessage, primaryButtonClass } from '@/components/account/AccountPanel';
import { MISSING_TOKEN, useLinkToken } from '@/components/account/useLinkToken';
import { api } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

export default function ResetPasswordPage() {
  const linkToken = useLinkToken();
  const [password, setPassword] = useState('');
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
      await api.resetPassword(linkToken(), password);
      setDone(true);
    } catch (failure) {
      setError(messageFrom(failure));
    } finally {
      setPending(false);
    }
  };

  return (
    <AccountPanel title="Choose a new password">
      {error && <PanelMessage tone="error">{error}</PanelMessage>}
      {done ? <PanelMessage tone="success">Password changed. You are signed out everywhere, so log in again.</PanelMessage> : (
        <form onSubmit={submit} className="space-y-4">
          <label className="block font-mono text-sm font-bold">
            New password (at least 8 characters)
            <input type="password" required minLength={8} autoComplete="new-password" value={password}
              onChange={(event) => setPassword(event.target.value)} className={`mt-1 ${fieldClass}`} />
          </label>
          <button type="submit" disabled={pending} className={primaryButtonClass}>
            {pending ? 'Saving...' : 'Save password'}
          </button>
        </form>
      )}
    </AccountPanel>
  );
}
