'use client';

import { useState, type FormEvent } from 'react';
import { fieldClass, PanelMessage } from '@/components/account/AccountPanel';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

export default function DeleteAccount() {
  const { user } = useAuth();
  const [open, setOpen] = useState(false);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setPending(true);
    setError('');
    try {
      await api.deleteAccount(email, password || undefined);
      window.location.replace(window.location.origin);
    } catch (failure) {
      setError(messageFrom(failure));
      setPending(false);
    }
  };

  if (!open) {
    return (
      <button type="button" onClick={() => setOpen(true)} className="font-mono text-sm text-red-600 underline">
        Delete my account
      </button>
    );
  }

  return (
    <form onSubmit={submit} className="max-w-md space-y-3 border-2 border-red-500 p-4 font-mono text-sm">
      <p className="font-bold text-red-600">
        This permanently deletes your resumes, analyses, saved jobs and applications. It cannot be undone.
      </p>
      {error && <PanelMessage tone="error">{error}</PanelMessage>}
      <label className="block">
        Type {user?.email} to confirm
        <input type="email" required autoComplete="off" value={email}
          onChange={(event) => setEmail(event.target.value)} className={`mt-1 ${fieldClass}`} />
      </label>
      {user?.hasPassword && (
        <label className="block">
          Password
          <input type="password" required autoComplete="current-password" value={password}
            onChange={(event) => setPassword(event.target.value)} className={`mt-1 ${fieldClass}`} />
        </label>
      )}
      <div className="flex gap-3">
        <button type="submit" disabled={pending} className="border-2 border-red-600 bg-red-600 px-4 py-2 font-bold text-[#ffffff]! disabled:opacity-50">
          {pending ? 'Deleting...' : 'Delete everything'}
        </button>
        <button type="button" onClick={() => setOpen(false)} className="border-2 border-black/20 px-4 py-2 font-bold">Cancel</button>
      </div>
    </form>
  );
}
