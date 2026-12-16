import type { JobDetail } from './public-jobs';

// schema.org JobPosting structured data, which is what makes a posting eligible
// for Google's job search experience. Field rules follow Google's JobPosting
// guidelines: only live postings may carry the markup, description is HTML,
// and a remote role is marked TELECOMMUTE with the country applicants must be in.

const EMPLOYMENT_TYPES: Record<string, string> = {
  INTERNSHIP: 'INTERN',
  INTERN: 'INTERN',
  FULL_TIME: 'FULL_TIME',
  PART_TIME: 'PART_TIME',
  CONTRACT: 'CONTRACTOR',
  CONTRACTOR: 'CONTRACTOR',
  TEMPORARY: 'TEMPORARY',
};

const US_PATTERN = /\b(united states|usa|us)\b/i;
const CITY_STATE = /^(.+?),\s*([A-Z]{2})$/;

function escapeHtml(text: string) {
  return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

function locationFields(location: string | null | undefined) {
  const raw = (location ?? '').trim();
  if (!raw) return {};

  const fields: Record<string, unknown> = {};
  const remote = /remote/i.test(raw);
  if (remote) {
    fields.jobLocationType = 'TELECOMMUTE';
    if (US_PATTERN.test(raw)) {
      fields.applicantLocationRequirements = { '@type': 'Country', name: 'USA' };
      return fields;
    }
  }

  const cityState = raw.match(CITY_STATE);
  const address = cityState
    ? { '@type': 'PostalAddress', addressLocality: cityState[1], addressRegion: cityState[2], addressCountry: 'US' }
    : { '@type': 'PostalAddress', addressLocality: raw };
  fields.jobLocation = { '@type': 'Place', address };
  return fields;
}

export function buildJobPostingSchema(job: JobDetail, url: string): Record<string, unknown> | null {
  if (job.jobStatus !== 'ACTIVE') return null;

  const datePosted = job.postedAt ?? job.addedAt;
  if (!job.title || !job.company || !datePosted) return null;

  const description = job.description?.trim()
    ? escapeHtml(job.description.trim()).replace(/\r?\n/g, '<br>')
    : escapeHtml(`${job.title} at ${job.company}`);

  const schema: Record<string, unknown> = {
    '@context': 'https://schema.org',
    '@type': 'JobPosting',
    title: job.title,
    description,
    datePosted,
    hiringOrganization: { '@type': 'Organization', name: job.company },
    directApply: false,
    url,
    ...locationFields(job.location),
  };

  const employmentType = EMPLOYMENT_TYPES[job.employmentType?.toUpperCase() ?? ''];
  if (employmentType) schema.employmentType = employmentType;

  return schema;
}

// JSON.stringify does not escape "<", so a description containing "</script>"
// would end the tag early. < is the same character to a JSON parser.
export function serializeJsonLd(schema: Record<string, unknown>) {
  return JSON.stringify(schema).replace(/</g, '\\u003c');
}
