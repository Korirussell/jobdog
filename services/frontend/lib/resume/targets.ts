export type CandidateLevel = 'INTERN' | 'NEW_GRAD';

export const LEVELS: Array<{ value: CandidateLevel; label: string }> = [
  { value: 'INTERN', label: 'Internships' },
  { value: 'NEW_GRAD', label: 'New grad jobs' },
];

export const TARGET_ROLES: Array<{ group: string; roles: string[] }> = [
  { group: 'Engineering', roles: ['Software Engineer', 'Frontend Engineer', 'Backend Engineer', 'Full Stack Engineer', 'Mobile Engineer (iOS)', 'Mobile Engineer (Android)', 'Embedded Systems Engineer', 'Systems Engineer', 'Infrastructure / DevOps', 'Site Reliability Engineer', 'Security Engineer', 'Compiler / PL Engineer'] },
  { group: 'AI / Data', roles: ['Machine Learning Engineer', 'AI / LLM Engineer', 'Data Scientist', 'Data Engineer', 'Research Scientist'] },
  { group: 'Product / Design', roles: ['Product Manager', 'Product Designer / UX', 'UX Researcher'] },
  { group: 'Quant / Finance', roles: ['Quantitative Analyst', 'Software Engineer (Fintech)'] },
  { group: 'Other', roles: ['Technical Program Manager', 'Solutions Engineer', 'Developer Advocate'] },
];
