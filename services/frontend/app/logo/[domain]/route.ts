import { isKnownDomain } from '@/lib/companies/domains';

const ONE_DAY = 86_400;
const THIRTY_DAYS = 30 * ONE_DAY;

export async function GET(_: Request, { params }: { params: Promise<{ domain: string }> }) {
  const { domain } = await params;
  if (!isKnownDomain(domain)) return new Response(null, { status: 404 });

  const icon = await fetch(`https://www.google.com/s2/favicons?domain=${domain}&sz=64`, { next: { revalidate: THIRTY_DAYS } }).catch(() => null);
  const type = icon?.headers.get('content-type') ?? '';
  if (!icon?.ok || !type.startsWith('image/') || type.includes('svg')) {
    return new Response(null, { status: 404, headers: { 'Cache-Control': `public, max-age=${ONE_DAY}` } });
  }
  return new Response(await icon.arrayBuffer(), {
    headers: { 'Content-Type': type, 'Cache-Control': `public, max-age=${ONE_DAY}, s-maxage=${THIRTY_DAYS}`, 'X-Content-Type-Options': 'nosniff' },
  });
}
