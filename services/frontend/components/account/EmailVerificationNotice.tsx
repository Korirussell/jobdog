'use client';

import { useState } from 'react';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

export default function EmailVerificationNotice() {
  const { user } = useAuth();
  const [message, setMessage] = useState('');
  if (user?.emailVerified !== false || !user.emailEnabled) return null;

  const resend = async () => {
    try {
      await api.resendVerification();
      setMessage('Sent. Open the link in the email to confirm.');
    } catch (failure) {
      setMessage(messageFrom(failure));
    }
  };

  return (
    <div className="border-2 border-amber-400 bg-amber-50 p-3 font-mono text-sm text-amber-900">
      <p>Your email is not confirmed yet.</p>
      <button type="button" onClick={resend} className="mt-2 font-bold underline">Send a confirmation email</button>
      {message && <p role="status" className="mt-2">{message}</p>}
    </div>
  );
}
