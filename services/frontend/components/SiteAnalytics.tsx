'use client';

import { Analytics } from '@vercel/analytics/next';
import { useEffect } from 'react';
import { withoutPrivateParts } from '@/lib/session/analytics-url';
import { countVisitOnce } from '@/lib/usage';

export default function SiteAnalytics() {
  useEffect(countVisitOnce, []);
  return <Analytics beforeSend={(event) => ({ ...event, url: withoutPrivateParts(event.url) })} />;
}
