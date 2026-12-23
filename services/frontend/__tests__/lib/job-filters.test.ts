import { describe, expect, it } from 'vitest';
import { DEFAULT_FILTERS, activeFilters, describeView, filtersFromQuery, filtersToApi, filtersToQuery, graduationYears } from '@/lib/jobs/filters';

const from = (query: string) => filtersFromQuery(new URLSearchParams(query));

describe('job filters', () => {
  it('shows software jobs in the US or remote by default, and says so', () => {
    const filters = from('');
    expect(filters).toEqual(DEFAULT_FILTERS);
    expect(filtersToApi(filters).toString()).toBe('entryTypes=INTERN&roles=SOFTWARE');
    expect(describeView(filters)).toBe('Software internships, US or remote');
  });

  it('survives a round trip through the address bar', () => {
    const query = 'tab=newgrad&roles=SOFTWARE%2CDATA_ML&outsideUs=true&minPay=93600&remote=true&gradYear=2027&search=rust&hideNoSponsorship=true';
    const filters = from(query);
    expect(from(filtersToQuery(filters).toString())).toEqual(filters);
    expect(describeView(filters)).toBe('Software, Data & ML new grad and entry-level jobs, any country');
  });

  it('keeps old "all roles" links working', () => {
    const filters = from('sweOnly=false');
    expect(filters.outsideUs).toBe(true);
    expect(filters.roles).toContain('HARDWARE');
  });

  it('ignores values it does not know', () => {
    expect(from('roles=WIZARD&companyTier=X&minPay=lots&gradYear=2027')).toEqual(DEFAULT_FILTERS);
  });

  it('removes one filter at a time', () => {
    const [remote] = activeFilters(from('remote=true&hasSalary=true'));
    expect(remote.label).toBe('Remote only');
    expect(filtersToQuery(remote.without).toString()).toBe('hasSalary=true');
  });

  it('offers graduation years from the current date', () => {
    expect(graduationYears(new Date('2030-05-01T12:00:00Z'))).toEqual(['2030', '2031', '2032']);
  });
});
