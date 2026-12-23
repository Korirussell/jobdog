import { useCallback, useEffect, useRef } from 'react';

export function useLinkToken(): () => string {
  const token = useRef('');

  useEffect(() => {
    const found = new URLSearchParams(window.location.hash.slice(1)).get('token');
    if (!found) return;
    token.current = found;
    window.history.replaceState(null, '', window.location.pathname);
  }, []);

  return useCallback(() => token.current, []);
}

export const MISSING_TOKEN = 'This link is incomplete. Open it again from the email.';
