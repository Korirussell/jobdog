'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import Image from 'next/image';
import Link from 'next/link';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';

export default function AuthCallbackPage() {
  const router = useRouter();
  const { completeSocialSignIn } = useAuth();
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const legacyToken = params.get('token');
    window.history.replaceState(null, '', window.location.pathname);
    if (legacyToken) api.keepLegacyToken(legacyToken);

    const signIn = params.get('error') ? Promise.reject(new Error('refused')) : completeSocialSignIn();
    signIn.then(() => router.replace('/')).catch(() => setFailed(true));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-background px-4">
      <Image src="/assets/jobdog.png" alt="JobDog" width={80} height={80} className="pixelated mb-8" />
      {failed ? (
        <div className="w-full max-w-md border-2 border-secondary bg-secondary/10 p-6 text-center">
          <p role="alert" className="font-mono text-sm font-bold text-secondary">⚠ OAuth login failed. Please try again.</p>
          <Link href="/login" className="mt-4 inline-block border-2 border-black bg-primary px-6 py-2 font-mono text-sm font-bold shadow-[4px_4px_0px_0px_rgba(0,0,0,1)]">
            Back to login
          </Link>
          <Link href="/" className="mt-4 block font-mono text-xs text-text-secondary underline hover:text-text-primary">
            Return to job listings
          </Link>
        </div>
      ) : (
        <p role="status" className="font-mono text-sm font-bold text-text-secondary">
          <span className="animate-pulse">█</span> AUTHENTICATING...
        </p>
      )}
    </div>
  );
}
