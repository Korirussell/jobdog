import type { MetadataRoute } from 'next';
import { getSiteUrl } from '@/lib/public-jobs';

export default function robots(): MetadataRoute.Robots {
  return {
    rules: { userAgent: '*', allow: '/', disallow: ['/admin', '/alerts', '/applications', '/auth/', '/saved', '/settings', '/unsubscribe', '/vault'] },
    sitemap: getSiteUrl('/sitemap.xml'),
  };
}
