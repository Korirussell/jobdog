import { describe, expect, it } from 'vitest';
import { filtersToApi } from '@/lib/jobs/filters';
import { landingPages } from '@/lib/landing/pages';

describe('landing pages', () => {
  it('moves on to the next summer once this one has started', () => {
    const slugs = (date: string) => landingPages(new Date(date)).map(({ slug }) => slug);
    expect(slugs('2027-03-01T12:00:00Z')).toContain('summer-2027-software-internships');
    expect(slugs('2027-08-01T12:00:00Z')).not.toContain('summer-2027-software-internships');
    expect(slugs('2026-12-23T12:00:00Z')).toEqual(expect.arrayContaining(['class-of-2027-new-grad-software-jobs', 'summer-2027-software-internships']));
  });

  it('gives every page its own title, description and results', () => {
    const pages = landingPages();
    for (const read of [(page: (typeof pages)[0]) => page.title, (page: (typeof pages)[0]) => page.includes, (page: (typeof pages)[0]) => filtersToApi(page.filters).toString()]) {
      expect(new Set(pages.map(read)).size).toBe(pages.length);
    }
  });
});
