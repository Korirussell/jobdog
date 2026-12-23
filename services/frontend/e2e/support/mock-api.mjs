import { createServer } from 'node:http';

const id = (n) => `00000000-0000-4000-8000-${String(n).padStart(12, '0')}`;
const now = () => new Date().toISOString();

const JOBS = [
  { n: 1, title: 'Backend Engineer Intern', company: 'Acme', tab: 'INTERN', role: 'SOFTWARE' },
  { n: 2, title: 'Frontend Engineer Intern', company: 'Contoso', tab: 'INTERN', role: 'SOFTWARE' },
  { n: 3, title: 'Data Science Intern', company: 'Initech', tab: 'INTERN', role: 'DATA_ML' },
  { n: 4, title: 'Software Engineer, New Grad 2027', company: 'Globex', tab: 'NEW_GRAD_COHORT', role: 'SOFTWARE' },
  { n: 9, title: 'Closed Intern', company: 'Hooli', tab: 'INTERN', role: 'SOFTWARE', closed: true },
];

const REVIEW = {
  analysisId: id(700), userLevel: 'INTERN', targetRole: 'Backend Engineer', overallScore: 63, scoreLow: 58, scoreHigh: 68, atsScore: 86, atsIssues: [],
  sectionScores: { projects: 70, impact_language: 50 }, currentRubric: true,
  scoreParts: [['experience', 'Experience', null, 0], ['impact_language', 'Bullet points', 50, 55], ['projects', 'Projects', 70, 45]]
    .map(([key, label, score, sharePercent]) => ({ key, label, score, sharePercent })),
  topEdits: [{ edit: 'Say who used the scheduler', reason: 'The bullet names the work but not why it mattered.' }],
  bulletFeedback: [{ original: 'Built a chat app with React', score: 50, issue: 'No result.', improved: 'Built a React chat app for [how many users?]' }],
  strengths: ['A scheduler that 40 teams use'], improvements: [], summaryVerdict: 'Real projects, vague bullets.',
  recruiterTake: [{ section: 'Projects', comment: 'Two real projects.', red_flags: ['Dates are missing'] }], analyzedAt: '2026-12-01T00:00:00Z',
  charactersRead: 30000, charactersTotal: 41000,
};
const ADMIN = {
  users: { total: 12, new7d: 2, new30d: 5, active24h: 1, active7d: 4, active30d: 8, viaSocialLogin: 6 }, signupsByDay: [],
  engagement: { resumes: 3, applications: 9, savedJobs: 7, jobReports: 4, deadReports: 1, usersWhoReported: 2 }, jobs: { active: 4, closedAsDead: 1 },
  weeks: Array.from({ length: 8 }, (_, weeksAgo) => ({ weeksAgo, visits: 100, applyClicks: 20, shares: 1, signups: 2, uploads: 1, alerts: 1 })),
  returns: { eligible7d: 10, returned7d: 4, eligible30d: 7, returned30d: 2 },
  recentUsers: [{ name: 'Sam', email: 'sam@example.com', joined: '2026-12-01T00:00:00Z', lastSeen: null, role: 'ADMIN', uploadsLeft: 2, socialLogin: true, resumes: 1, applications: 2, saved: 1, reports: 0 }],
};

let state;
function reset({ resumes = 0 } = {}) {
  state = {
    resumes: Array.from({ length: resumes }, (_, i) => ({
      resumeId: id(100 + i), label: 'default', originalFilename: `resume-${i + 1}.pdf`, status: 'PARSED', uploadedAt: now(),
    })),
    applications: [], saved: [], alerts: { emailsOn: false, closedJobNews: false, alerts: [] }, closed: new Set(), failNext: null, nextId: 500,
  };
}
reset();

const toJob = ({ n, title, company, tab, role, closed }) => ({
  jobId: id(n), title, company, location: 'Austin, TX', employmentType: 'INTERNSHIP', postedAt: '2026-12-01T00:00:00Z', scrapedAt: now(),
  addedAt: '2026-12-01T00:00:00Z', jobStatus: closed || state.closed.has(id(n)) ? 'CLOSED' : 'ACTIVE', applyUrl: `http://localhost:8099/posting/${n}`,
  companyTier: n === 4 ? 'UNICORN' : null, experienceLevel: null, entryType: tab, gradYearMin: n === 4 ? 2027 : null, gradYearMax: n === 4 ? 2027 : null, salaryRaw: null, roleCategory: role,
  eligibility: { noSponsorship: n === 2, citizenshipRequired: n === 1, clearanceRequired: false, advancedDegree: false, evidence: n === 1 ? { citizenship: 'Applicants must be US citizens.' } : {} },
  pay: n === 1 ? { min: 45, max: 60, currency: 'USD', period: 'HOUR' } : null, description: 'Build things.',
});
const findJob = (jobId) => JOBS.map(toJob).find((job) => job.jobId === jobId);

function present(application) {
  const job = application.jobId ? findJob(application.jobId) : null;
  const resume = state.resumes.find((item) => item.resumeId === application.resumeId);
  return {
    ...application, currentJobId: application.jobId, jobStatus: job?.jobStatus ?? null, resumeName: resume?.originalFilename ?? null,
    submitted: application.status !== 'OPENED', reachedInterview: application.history.some(({ status }) => ['INTERVIEWING', 'OFFER'].includes(status)),
  };
}
function addApplication(fields) {
  const application = {
    applicationId: id(state.nextId++), jobId: null, jobTitle: '', company: '', jobUrl: null, status: 'APPLIED', appliedAt: now(), resumeId: null,
    deadline: null, notes: null, ...fields,
  };
  application.history = [{ status: application.status, changedAt: now() }];
  state.applications.unshift(application);
  return application;
}

const user = { userId: id(900), email: 'sam@example.com', displayName: 'Sam', emailVerified: true, emailEnabled: true, hasPassword: true, profileVisibility: 'PRIVATE', role: 'ADMIN', resumeCredits: 2, reportsToNextCredit: 3 };

const routes = [
  ['POST', '/test/reset', (_, body) => reset(body)],
  ['POST', '/test/close', (_, body) => { state.closed.add(id(body.job)); }],
  ['POST', '/test/fail-next', (_, body) => { state.failNext = body; }],
  ['GET', '/posting/:id', () => ({ html: '<h1>Company site</h1>' })],
  ['GET', '/api/v1/jobs', ({ query }) => {
    const tabs = (query.get('entryTypes') ?? '').split(',');
    const roles = (query.get('roles') ?? 'SOFTWARE').split(',');
    const search = (query.get('search') ?? '').toLowerCase();
    const items = JOBS.filter((job) => !job.closed && tabs.includes(job.tab) && roles.includes(job.role) && `${job.title} ${job.company}`.toLowerCase().includes(search)).map(toJob);
    return { items, page: 0, size: 25, total: items.length, lastSync: now() };
  }],
  ['GET', '/api/v1/jobs/open-index', () => JOBS.map(toJob).filter(({ jobStatus }) => jobStatus === 'ACTIVE').map(({ jobId, postedAt, addedAt }) => ({ jobId, postedAt, addedAt }))],
  ['GET', '/api/v1/alerts', () => state.alerts],
  ['POST', '/api/v1/alerts', (_, body) => {
    state.alerts = { emailsOn: true, closedJobNews: true, alerts: [...state.alerts.alerts, { alertId: id(state.nextId++), name: body.name, createdAt: now() }] };
    return state.alerts;
  }],
  ['PUT', '/api/v1/alerts/preferences', (_, body) => { state.alerts = { ...state.alerts, ...body }; return state.alerts; }],
  ['DELETE', '/api/v1/alerts/:id', ({ params }) => {
    state.alerts = { ...state.alerts, alerts: state.alerts.alerts.filter(({ alertId }) => alertId !== params[0]) };
    return state.alerts;
  }],
  ['POST', '/api/v1/public/alerts/unsubscribe', () => { state.alerts = { ...state.alerts, emailsOn: false }; }],
  ['POST', '/api/v1/public/usage/:id', () => undefined],
  ['GET', '/api/v1/jobs/:id', ({ params }) => findJob(params[0])],
  ['POST', '/api/v1/jobs/:id/applications/opened', ({ params }) => {
    const job = findJob(params[0]);
    return present(state.applications.find((item) => item.jobId === params[0])
      ?? addApplication({ jobId: job.jobId, jobTitle: job.title, company: job.company, jobUrl: job.applyUrl, status: 'OPENED' }));
  }],
  ['GET', '/api/v1/applications', () => state.applications.map(present)],
  ['POST', '/api/v1/applications', (_, body) => present(addApplication(body))],
  ['PATCH', '/api/v1/applications/:id', ({ params }, body) => {
    const application = state.applications.find((item) => item.applicationId === params[0]);
    Object.assign(application, body);
    if (body.status) application.history.push({ status: body.status, changedAt: now() });
    return present(application);
  }],
  ['DELETE', '/api/v1/applications/:id', ({ params }) => { state.applications = state.applications.filter((item) => item.applicationId !== params[0]); }],
  ['GET', '/api/v1/saved-jobs', () => ({ items: state.saved.map((jobId) => ({ ...findJob(jobId), currentJobId: jobId, savedAt: now() })) })],
  ['POST', '/api/v1/saved-jobs', (_, body) => { state.saved.push(body.jobId); return { jobId: body.jobId }; }],
  ['DELETE', '/api/v1/saved-jobs/:id', ({ params }) => { state.saved = state.saved.filter((jobId) => jobId !== params[0]); }],
  ['GET', '/api/v1/resumes', () => ({ items: state.resumes })],
  ['GET', '/api/v1/resumes/:id/text', () => ({ text: 'Sam Student\nsam@example.com', characters: 27, checks: [{ label: 'Email address found', passed: true, advice: '' }, { label: 'Dates found', passed: false, advice: 'We could not find any years.' }] })],
  ['GET', '/api/v1/resume-analysis/:id', ({ params }) => ({ ...REVIEW, resumeId: params[0] })],
  ['GET', '/api/v1/admin/overview', () => ADMIN],
  ['GET', '/api/v1/auth/me', () => user],
  ['GET', '/api/v1/job-reports/mine', () => ({})],
  ['POST', '/api/v1/job-reports', () => ({ verdict: 'WORKS', earnedCredit: false, resumeCredits: 2, reportsToNextCredit: 2, jobClosed: false })],
];

createServer((request, response) => {
  response.setHeader('Access-Control-Allow-Origin', request.headers.origin ?? '*');
  response.setHeader('Access-Control-Allow-Credentials', 'true');
  response.setHeader('Access-Control-Allow-Headers', 'content-type,authorization');
  response.setHeader('Access-Control-Allow-Methods', 'GET,POST,PUT,PATCH,DELETE');
  if (request.method === 'OPTIONS') return response.end();

  let text = '';
  request.on('data', (chunk) => { text += chunk; }).on('end', () => {
    const url = new URL(request.url, 'http://localhost');
    const reply = (status, body) => { response.writeHead(status, { 'content-type': 'application/json' }); response.end(body === undefined ? '' : JSON.stringify(body)); };
    if (state.failNext && request.method === state.failNext.method && url.pathname.startsWith(state.failNext.path)) {
      state.failNext = null;
      return reply(500, { message: 'Server error' });
    }
    for (const [method, pattern, handle] of routes) {
      const match = method === request.method && url.pathname.match(new RegExp(`^${pattern.replace(/:id/g, '([^/]+)')}$`));
      if (!match) continue;
      const result = handle({ params: match.slice(1), query: url.searchParams }, text ? JSON.parse(text) : {});
      if (result?.html) { response.writeHead(200, { 'content-type': 'text/html' }); return response.end(result.html); }
      return reply(result === undefined ? (request.method === 'GET' ? 404 : 204) : 200, result);
    }
    reply(404, { message: 'Not found' });
  });
}).listen(8099);
