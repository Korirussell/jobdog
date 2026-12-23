'use client';

import Link from 'next/link';
import { useState, type FormEvent, type ReactNode } from 'react';
import { fieldClass } from '@/components/account/AccountPanel';
import DeleteAccount from '@/components/account/DeleteAccount';
import EmailVerificationNotice from '@/components/account/EmailVerificationNotice';
import ShareScoreControls from '@/components/account/ShareScoreControls';
import { useAuth } from '@/contexts/AuthContext';
import { messageFrom } from '@/lib/errors';

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="mt-6 border-2 border-black bg-white p-5">
      <h2 className="font-mono text-base font-bold text-text-primary">{title}</h2>
      <div className="mt-3 space-y-4 text-sm text-text-secondary">{children}</div>
    </section>
  );
}

export default function AccountSettings() {
  const { user, updateShareName } = useAuth();
  const [saving, setSaving] = useState(false);
  const [result, setResult] = useState('');
  if (!user) return null;

  const saveName = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const name = String(new FormData(event.currentTarget).get('shareName') ?? '');
    setSaving(true);
    try {
      await updateShareName(name);
      setResult('Saved.');
    } catch (failure) {
      setResult(messageFrom(failure));
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <h1 className="font-mono text-2xl font-bold text-text-primary">Settings</h1>
      <Section title="Account">
        <EmailVerificationNotice />
        <p><strong className="text-text-primary">{user.displayName}</strong><br />{user.email}</p>
        <p><Link href="/alerts" className="font-bold underline">Manage email alerts</Link></p>
      </Section>
      <Section title="Sharing">
        <ShareScoreControls />
        <form key={user.shareName} onSubmit={saveName}>
          <label className="block font-mono text-sm font-bold text-text-primary">
            Name on your share page
            <input name="shareName" defaultValue={user.shareName ?? ''} placeholder={user.displayName} maxLength={40} className={`mt-1 font-normal ${fieldClass}`} />
          </label>
          <p className="mt-1 text-xs">Leave it empty to use your account name.</p>
          <div className="mt-3 flex items-center gap-3">
            <button type="submit" disabled={saving} className="min-h-10 border-2 border-black bg-primary px-4 font-mono text-sm font-bold disabled:opacity-60">{saving ? 'Saving…' : 'Save name'}</button>
            <span role="status">{result}</span>
          </div>
        </form>
      </Section>
      <Section title="Delete your account"><DeleteAccount /></Section>
    </>
  );
}
