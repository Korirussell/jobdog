'use client';

import { useState, type FormEvent } from 'react';
import AccountPanel, { fieldClass, PanelMessage, primaryButtonClass } from '@/components/account/AccountPanel';
import { api } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');
  const [result, setResult] = useState('');

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setPending(true);
    setError('');
    try {
      const { emailEnabled } = await api.requestPasswordReset(email);
      setResult(emailEnabled
        ? 'If that email has an account, a reset link is on its way. It expires in 30 minutes.'
        : 'Password reset by email is not available yet. If your account uses the same email, you can sign in with Google or GitHub.');
    } catch (failure) {
      setError(messageFrom(failure));
    } finally {
      setPending(false);
    }
  };

  return (
    <AccountPanel title="Reset your password">
      {error && <PanelMessage tone="error">{error}</PanelMessage>}
      {result ? <PanelMessage tone="success">{result}</PanelMessage> : (
        <form onSubmit={submit} className="space-y-4">
          <label className="block font-mono text-sm font-bold">
            Email
            <input type="email" required autoComplete="email" value={email}
              onChange={(event) => setEmail(event.target.value)} className={`mt-1 ${fieldClass}`} />
          </label>
          <button type="submit" disabled={pending} className={primaryButtonClass}>
            {pending ? 'Sending...' : 'Send reset link'}
          </button>
        </form>
      )}
    </AccountPanel>
  );
}
