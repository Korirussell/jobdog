export type JobTab = 'intern' | 'newgrad';
export type Role = 'SOFTWARE' | 'DATA_ML' | 'SECURITY' | 'IT' | 'QUANT_TRADING' | 'HARDWARE' | 'PRODUCT_MANAGEMENT' | 'SALES' | 'OTHER';
export type CompanyTier = '' | 'ANY' | 'FAANG' | 'UNICORN' | 'NOTABLE';
export type EligibilityFilter = 'hideNoSponsorship' | 'hideCitizenshipRequired' | 'hideClearanceRequired' | 'hideAdvancedDegree';

export interface JobFilters extends Record<EligibilityFilter, boolean> {
  tab: JobTab;
  search: string;
  roles: Role[];
  outsideUs: boolean;
  remote: boolean;
  location: string;
  companyTier: CompanyTier;
  gradYear: string;
  hasSalary: boolean;
  minPay: string;
}

export const ROLES: Array<{ value: Role; label: string }> = [
  { value: 'SOFTWARE', label: 'Software' },
  { value: 'DATA_ML', label: 'Data & ML' },
  { value: 'SECURITY', label: 'Security' },
  { value: 'IT', label: 'IT' },
  { value: 'QUANT_TRADING', label: 'Quant & trading' },
  { value: 'HARDWARE', label: 'Hardware' },
  { value: 'PRODUCT_MANAGEMENT', label: 'Product' },
  { value: 'SALES', label: 'Sales' },
  { value: 'OTHER', label: 'Other' },
];

export const TIERS: Array<{ value: CompanyTier; label: string; hint: string }> = [
  { value: '', label: 'All companies', hint: 'Every company' },
  { value: 'ANY', label: '★ Well-known', hint: 'Any recognisable name below' },
  { value: 'FAANG', label: 'Big Tech', hint: 'Google, Meta, Amazon, Apple, Microsoft, Netflix' },
  { value: 'UNICORN', label: 'Top tech', hint: 'Nvidia, Stripe, Databricks, Palantir, Tesla and similar' },
  { value: 'NOTABLE', label: 'Big names', hint: 'Chips, defense and aerospace, finance, industrial' },
];

export const MIN_PAY: Array<{ value: string; label: string }> = [
  { value: '', label: 'Any pay' },
  { value: '52000', label: '$25/hr · $52k/yr' },
  { value: '72800', label: '$35/hr · $73k/yr' },
  { value: '93600', label: '$45/hr · $94k/yr' },
  { value: '124800', label: '$60/hr · $125k/yr' },
  { value: '156000', label: '$75/hr · $156k/yr' },
];

export const ELIGIBILITY_FILTERS: Array<{ value: EligibilityFilter; label: string }> = [
  { value: 'hideNoSponsorship', label: 'Hide jobs that say no sponsorship' },
  { value: 'hideCitizenshipRequired', label: 'Hide jobs that require US citizenship' },
  { value: 'hideClearanceRequired', label: 'Hide jobs that need a clearance' },
  { value: 'hideAdvancedDegree', label: "Hide jobs that need a master's or PhD" },
];

export const DEFAULT_FILTERS: JobFilters = {
  tab: 'intern', search: '', roles: ['SOFTWARE'], outsideUs: false, remote: false, location: '',
  companyTier: '', gradYear: '', hasSalary: false, minPay: '',
  hideNoSponsorship: false, hideCitizenshipRequired: false, hideClearanceRequired: false, hideAdvancedDegree: false,
};

export function graduationYears(now = new Date()): string[] {
  return [0, 1, 2].map((offset) => String(now.getFullYear() + offset));
}

type Query = Record<string, string | string[] | undefined>;

export function filtersFromQuery(source: URLSearchParams | Query): JobFilters {
  const read = (name: string) => {
    if (source instanceof URLSearchParams) return source.get(name) ?? '';
    const value = source[name];
    return (Array.isArray(value) ? value[0] : value) ?? '';
  };
  const on = (name: string) => read(name) === 'true';
  const everyRole = read('sweOnly') === 'false';
  const tab: JobTab = read('tab') === 'newgrad' ? 'newgrad' : 'intern';
  const requested = read('roles').split(',');
  const roles = ROLES.map((role) => role.value).filter((role) => everyRole || requested.includes(role));
  const tier = read('companyTier') as CompanyTier;

  return {
    tab,
    search: read('search'),
    roles: roles.length ? roles : DEFAULT_FILTERS.roles,
    outsideUs: on('outsideUs') || everyRole,
    remote: on('remote'),
    location: read('location'),
    companyTier: TIERS.some((option) => option.value === tier) ? tier : '',
    gradYear: tab === 'newgrad' && /^20\d\d$/.test(read('gradYear')) ? read('gradYear') : '',
    hasSalary: on('hasSalary'),
    minPay: /^\d{1,7}$/.test(read('minPay')) ? read('minPay') : '',
    hideNoSponsorship: on('hideNoSponsorship'),
    hideCitizenshipRequired: on('hideCitizenshipRequired'),
    hideClearanceRequired: on('hideClearanceRequired'),
    hideAdvancedDegree: on('hideAdvancedDegree'),
  };
}

function hasDefaultRoles(filters: JobFilters) {
  return filters.roles.join() === DEFAULT_FILTERS.roles.join();
}

function setFlags(params: URLSearchParams, filters: JobFilters) {
  if (filters.remote) params.set('remote', 'true');
  if (filters.location) params.set('location', filters.location);
  if (filters.companyTier) params.set('companyTier', filters.companyTier);
  if (filters.tab === 'newgrad' && filters.gradYear) params.set('gradYear', filters.gradYear);
  if (filters.hasSalary) params.set('hasSalary', 'true');
  if (filters.search) params.set('search', filters.search);
  for (const { value } of ELIGIBILITY_FILTERS) if (filters[value]) params.set(value, 'true');
}

export function filtersToQuery(filters: JobFilters): URLSearchParams {
  const params = new URLSearchParams();
  if (filters.tab === 'newgrad') params.set('tab', 'newgrad');
  if (!hasDefaultRoles(filters)) params.set('roles', filters.roles.join(','));
  if (filters.outsideUs) params.set('outsideUs', 'true');
  if (filters.minPay) params.set('minPay', filters.minPay);
  setFlags(params, filters);
  return params;
}

const ENTRY_TYPES: Record<JobTab, string[]> = {
  intern: ['INTERN'],
  newgrad: ['NEW_GRAD_COHORT', 'ENTRY_LEVEL_OPEN'],
};

export interface AlertCriteria extends Record<EligibilityFilter, boolean> {
  entryTypes: string[];
  roles: Role[];
  search?: string;
  location?: string;
  companyTier?: string;
  gradYear?: number;
  minAnnualPay?: number;
  remote: boolean;
  hasSalary: boolean;
  includeOutsideUs: boolean;
}

export function filtersToAlert(filters: JobFilters): AlertCriteria {
  return {
    entryTypes: ENTRY_TYPES[filters.tab],
    roles: filters.roles,
    search: filters.search || undefined,
    location: filters.location || undefined,
    companyTier: filters.companyTier || undefined,
    gradYear: Number(filters.gradYear) || undefined,
    minAnnualPay: Number(filters.minPay) || undefined,
    remote: filters.remote,
    hasSalary: filters.hasSalary,
    includeOutsideUs: filters.outsideUs,
    hideNoSponsorship: filters.hideNoSponsorship,
    hideCitizenshipRequired: filters.hideCitizenshipRequired,
    hideClearanceRequired: filters.hideClearanceRequired,
    hideAdvancedDegree: filters.hideAdvancedDegree,
  };
}

export function describeAlert(filters: JobFilters): string {
  const extras = [filters.search && `matching “${filters.search}”`, ...activeFilters(filters).map(({ label }) => label)].filter(Boolean);
  return [describeView(filters), ...extras].join(', ').slice(0, 200);
}

export function filtersToApi(filters: JobFilters): URLSearchParams {
  const params = new URLSearchParams();
  params.set('entryTypes', ENTRY_TYPES[filters.tab].join(','));
  params.set('roles', filters.roles.join(','));
  if (filters.outsideUs) params.set('includeOutsideUs', 'true');
  if (filters.minPay) params.set('minAnnualPay', filters.minPay);
  setFlags(params, filters);
  return params;
}

export function describeView(filters: JobFilters): string {
  const kind = filters.tab === 'newgrad' ? 'new grad and entry-level jobs' : 'internships';
  const labels = ROLES.filter((role) => filters.roles.includes(role.value)).map((role) => role.label);
  const roles = labels.length === ROLES.length ? 'All roles' : labels.join(', ');
  return `${roles} ${kind}, ${filters.outsideUs ? 'any country' : 'US or remote'}`;
}

export interface ActiveFilter {
  key: string;
  label: string;
  without: JobFilters;
}

export function activeFilters(filters: JobFilters): ActiveFilter[] {
  const active: ActiveFilter[] = [];
  const add = <K extends keyof JobFilters>(key: K, label: string) =>
    active.push({ key, label, without: { ...filters, [key]: DEFAULT_FILTERS[key] } });

  if (filters.remote) add('remote', 'Remote only');
  if (filters.location) add('location', filters.location);
  if (filters.companyTier) add('companyTier', TIERS.find((tier) => tier.value === filters.companyTier)!.label);
  if (filters.gradYear) add('gradYear', `Class of ${filters.gradYear}`);
  if (filters.hasSalary) add('hasSalary', 'Pay listed');
  if (filters.minPay) add('minPay', `At least $${Math.round(Number(filters.minPay) / 1000)}k/yr`);
  for (const { value, label } of ELIGIBILITY_FILTERS) if (filters[value]) add(value, label);
  return active;
}

export function withoutFilters(filters: JobFilters): JobFilters {
  return { ...DEFAULT_FILTERS, tab: filters.tab, roles: filters.roles, outsideUs: filters.outsideUs };
}
