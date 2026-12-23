const HINT_KEY = 'jobdog_signed_in';
const LEGACY_TOKEN_KEY = 'jwt_token';

function storage(): Storage | null {
  try {
    return typeof window === 'undefined' ? null : window.localStorage;
  } catch {
    return null;
  }
}

export const sessionStorageHints = {
  mayBeSignedIn: () => storage()?.getItem(HINT_KEY) === '1' || !!storage()?.getItem(LEGACY_TOKEN_KEY),
  markSignedIn: () => storage()?.setItem(HINT_KEY, '1'),
  legacyToken: () => storage()?.getItem(LEGACY_TOKEN_KEY) ?? null,
  keepLegacyToken: (token: string) => storage()?.setItem(LEGACY_TOKEN_KEY, token),
  dropLegacyToken: () => storage()?.removeItem(LEGACY_TOKEN_KEY),
  clear: () => {
    storage()?.removeItem(HINT_KEY);
    storage()?.removeItem(LEGACY_TOKEN_KEY);
  },
};
