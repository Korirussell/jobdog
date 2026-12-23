import { describe, it, expect } from 'vitest';
import { buildJobPostingSchema, serializeJsonLd } from '@/lib/job-posting-schema';
import type { JobDetail } from '@/lib/public-jobs';

const URL = 'https://jobdog.dev/jobs/abc';

function job(overrides: Partial<JobDetail> = {}): JobDetail {
  return {
    jobId: 'abc',
    title: 'Software Engineer Intern',
    company: 'Esri',
    location: 'Redlands, CA',
    employmentType: 'INTERNSHIP',
    postedAt: '2026-08-25T00:00:00Z',
    scrapedAt: '2026-12-16T00:00:00Z',
    addedAt: '2026-08-26T00:00:00Z',
    jobStatus: 'ACTIVE',
    applyUrl: 'https://example.com/apply',
    companyTier: null,
    experienceLevel: null,
    entryType: 'INTERN',
    gradYearMin: null,
    gradYearMax: null,
    salaryRaw: null,
    description: 'Build maps.\nShip code.',
    gradEvidence: null,
    ...overrides,
  };
}

describe('buildJobPostingSchema', () => {
  it('builds a JobPosting for an active on-site job', () => {
    const schema = buildJobPostingSchema(job(), URL)!;
    expect(schema['@type']).toBe('JobPosting');
    expect(schema.employmentType).toBe('INTERN');
    expect(schema.datePosted).toBe('2026-08-25T00:00:00Z');
    expect(schema.hiringOrganization).toEqual({ '@type': 'Organization', name: 'Esri' });
    expect(schema.jobLocation).toEqual({
      '@type': 'Place',
      address: { '@type': 'PostalAddress', addressLocality: 'Redlands', addressRegion: 'CA', addressCountry: 'US' },
    });
    expect(schema.description).toBe('Build maps.<br>Ship code.');
  });

  it('never claims an end date, because no source states one', () => {
    expect(buildJobPostingSchema(job(), URL)).not.toHaveProperty('validThrough');
  });

  it('emits nothing for a closed job', () => {
    expect(buildJobPostingSchema(job({ jobStatus: 'CLOSED' }), URL)).toBeNull();
  });

  it('falls back to the date JobDog first saw the posting', () => {
    expect(buildJobPostingSchema(job({ postedAt: null }), URL)!.datePosted).toBe('2026-08-26T00:00:00Z');
  });

  it('marks a US remote role as telecommute with a country requirement', () => {
    const schema = buildJobPostingSchema(job({ location: 'United States - Remote' }), URL)!;
    expect(schema.jobLocationType).toBe('TELECOMMUTE');
    expect(schema.applicantLocationRequirements).toEqual({ '@type': 'Country', name: 'USA' });
    expect(schema.jobLocation).toBeUndefined();
  });

  it('keeps a free-form location when it cannot be parsed', () => {
    const schema = buildJobPostingSchema(job({ location: 'Berlin (Remote)' }), URL)!;
    expect(schema.jobLocationType).toBe('TELECOMMUTE');
    expect(schema.jobLocation).toEqual({
      '@type': 'Place',
      address: { '@type': 'PostalAddress', addressLocality: 'Berlin (Remote)' },
    });
  });

  it('escapes HTML in scraped descriptions', () => {
    const schema = buildJobPostingSchema(job({ description: '<img src=x onerror=alert(1)>' }), URL)!;
    expect(schema.description).toBe('&lt;img src=x onerror=alert(1)&gt;');
  });
});

describe('serializeJsonLd', () => {
  it('cannot close the surrounding script tag', () => {
    const out = serializeJsonLd({ title: '</script><script>alert(1)</script>' });
    expect(out).not.toContain('</script>');
    expect(JSON.parse(out).title).toBe('</script><script>alert(1)</script>');
  });
});
