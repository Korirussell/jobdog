export function withoutPrivateParts(rawUrl: string): string {
  const url = new URL(rawUrl);
  url.hash = '';
  if (url.pathname.startsWith('/auth/')) url.search = '';
  url.searchParams.delete('token');
  return url.toString();
}
