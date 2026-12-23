import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiClient } from '@/lib/api';
import { withoutPrivateParts } from '@/lib/session/analytics-url';

const respond = (status: number, body: unknown = null) =>
  new Response(status === 204 ? null : JSON.stringify(body), { status });

const account = { userId: 'u1', email: 'a@example.com', displayName: 'A' };

describe('sessions', () => {
  const fetchMock = vi.fn();

  beforeEach(() => {
    localStorage.clear();
    fetchMock.mockReset();
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => vi.unstubAllGlobals());

  it('never stores the token once the server sets a cookie', async () => {
    fetchMock.mockResolvedValue(respond(200, { ...account, status: 'SIGNED_IN', token: 'secret-token' }));
    await new ApiClient().login('a@example.com', 'password');

    expect(JSON.stringify({ ...localStorage })).not.toContain('secret-token');
    expect(fetchMock.mock.calls[0][1].credentials).toBe('include');
  });

  it('exchanges a stored token for a cookie and removes it', async () => {
    localStorage.setItem('jwt_token', 'old-token');
    fetchMock.mockResolvedValue(respond(204));

    expect(await new ApiClient().restoreSession()).toBe(true);
    expect(fetchMock.mock.calls[0][1].headers.get('Authorization')).toBe('Bearer old-token');
    expect(localStorage.getItem('jwt_token')).toBeNull();
  });

  it('keeps working against a server that has no cookie support yet', async () => {
    fetchMock.mockResolvedValueOnce(respond(200, { ...account, token: 'old-style' }));
    const api = new ApiClient();
    await api.login('a@example.com', 'password');
    fetchMock.mockResolvedValueOnce(respond(500));

    expect(await api.restoreSession()).toBe(true);
    expect(localStorage.getItem('jwt_token')).toBe('old-style');
  });

  it('does not contact the server for anonymous visitors', async () => {
    expect(await new ApiClient().restoreSession()).toBe(false);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('forgets an expired session', async () => {
    localStorage.setItem('jobdog_signed_in', '1');
    fetchMock.mockResolvedValue(respond(401));
    const api = new ApiClient();

    await expect(api.me()).rejects.toThrow();
    expect(await api.restoreSession()).toBe(false);
  });
});

describe('withoutPrivateParts', () => {
  it('removes link and sign-in secrets but keeps filters', () => {
    expect(withoutPrivateParts('https://jobdog.dev/reset-password#token=abc')).toBe('https://jobdog.dev/reset-password');
    expect(withoutPrivateParts('https://jobdog.dev/auth/callback?token=abc&email=x')).toBe('https://jobdog.dev/auth/callback');
    expect(withoutPrivateParts('https://jobdog.dev/?tab=newgrad')).toBe('https://jobdog.dev/?tab=newgrad');
  });
});
