'use client';

import { Analytics } from '@vercel/analytics/next';
import { withoutPrivateParts } from '@/lib/session/analytics-url';

export default function SiteAnalytics() {
  return <Analytics beforeSend={(event) => ({ ...event, url: withoutPrivateParts(event.url) })} />;
}
