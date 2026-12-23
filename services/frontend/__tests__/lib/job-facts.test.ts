import { describe, expect, it } from 'vitest';
import { requirementsOf } from '@/lib/jobs/eligibility';
import { formatPay } from '@/lib/jobs/pay';

describe('formatPay', () => {
  it.each([
    [{ min: 45, max: 60, currency: 'USD', period: 'HOUR' }, '$45–$60/hr'],
    [{ min: 45.5, max: 45.5, currency: 'USD', period: 'HOUR' }, '$45.5/hr'],
    [{ min: 120000, max: 152500, currency: 'USD', period: 'YEAR' }, '$120k–$152.5k/yr'],
    [{ min: 40000, max: 40000, currency: 'GBP', period: 'YEAR' }, '£40k/yr'],
  ])('writes %o', (pay, expected) => expect(formatPay(pay)).toBe(expected));

  it('falls back to the original text, then to nothing', () => {
    expect(formatPay(null, 'Competitive, $50/hr')).toBe('Competitive, $50/hr');
    expect(formatPay(undefined, null)).toBeNull();
  });
});

describe('requirementsOf', () => {
  it('lists only what the posting says, with its sentence', () => {
    const found = requirementsOf({
      noSponsorship: true, citizenshipRequired: false, clearanceRequired: false, advancedDegree: false,
      evidence: { no_sponsorship: 'We cannot sponsor visas.' },
    });
    expect(found).toHaveLength(1);
    expect(found[0]).toMatchObject({ label: 'No visa sponsorship', evidence: 'We cannot sponsor visas.' });
  });

  it('says nothing when the server does not send eligibility yet', () => {
    expect(requirementsOf(undefined)).toEqual([]);
  });
});
