export interface Eligibility {
  noSponsorship: boolean;
  citizenshipRequired: boolean;
  clearanceRequired: boolean;
  advancedDegree: boolean;
  evidence?: Record<string, string>;
}

export interface Requirement {
  key: string;
  label: string;
  explanation: string;
  evidence?: string;
}

const REQUIREMENTS: Array<Omit<Requirement, 'evidence'> & { flag: Exclude<keyof Eligibility, 'evidence'> }> = [
  { flag: 'noSponsorship', key: 'no_sponsorship', label: 'No visa sponsorship', explanation: 'The posting says the employer will not sponsor a work visa for this job.' },
  { flag: 'citizenshipRequired', key: 'citizenship', label: 'US citizenship required', explanation: 'The posting limits this job to US citizens.' },
  { flag: 'clearanceRequired', key: 'clearance', label: 'Security clearance', explanation: 'The posting asks for a security clearance, or for someone who can get one.' },
  { flag: 'advancedDegree', key: 'advanced_degree', label: "Master's or PhD", explanation: 'The posting asks for a degree above a bachelor’s.' },
];

export function requirementsOf(eligibility: Eligibility | null | undefined): Requirement[] {
  if (!eligibility) return [];
  return REQUIREMENTS.filter(({ flag }) => eligibility[flag]).map(({ key, label, explanation }) => ({
    key, label, explanation, evidence: eligibility.evidence?.[key],
  }));
}
