import type { AlertCriteria } from './jobs/filters';
import { sessionStorageHints } from './session/storage';

const API_BASE = process.env.NEXT_PUBLIC_API_URL || '';

if (!API_BASE) {
  console.warn('NEXT_PUBLIC_API_URL is not set, API calls may fail');
}

export interface BulletFeedback {
  original: string;
  score: number;
  issue: string;
  improved: string;
}

export interface RecruiterTakeItem {
  section: string;
  grade: string;
  comment: string;
  red_flags: string[];
}

export interface AtsParsedSections {
  name?: string;
  contact?: string;
  education?: string[];
  experience?: string[];
  projects?: string[];
  skills?: string[];
  certifications?: string[];
  missing_sections?: string[];
}

export interface ResumeAnalysis {
  analysisId: string;
  resumeId: string;
  userLevel: string;
  targetRole: string;
  overallScore: number;
  atsScore: number;
  atsIssues: string[];
  sectionScores: Record<string, number>;
  bulletFeedback: BulletFeedback[];
  strengths: string[];
  improvements: string[];
  summaryVerdict: string;
  atsParsedSections?: AtsParsedSections;
  recruiterTake?: RecruiterTakeItem[];
  analyzedAt: string;
  currentRubric?: boolean;
  scoreLow?: number;
  scoreHigh?: number;
  scoreParts?: ScorePart[];
  topEdits?: Array<{ edit: string; reason: string }>;
  charactersRead?: number | null;
  charactersTotal?: number | null;
}

export interface ScorePart {
  key: string;
  label: string;
  score: number | null;
  sharePercent: number;
}

export interface Resume {
  resumeId: string;
  label: string;
  originalFilename: string;
  status: string;
  uploadedAt: string;
  failureMessage?: string | null;
}

export interface PreviousReview {
  resumeName: string;
  analyzedAt: string;
  userLevel: string;
  targetRole: string;
  overallScore: number;
  sectionScores: Record<string, number>;
}

export interface ExtractedText {
  text: string;
  characters: number;
  checks: Array<{ label: string; passed: boolean; advice: string }>;
}

export type ApplicationStatus = 'OPENED' | 'APPLIED' | 'INTERVIEWING' | 'OFFER' | 'REJECTED' | 'WITHDRAWN';

export interface Application {
  applicationId: string;
  jobId: string | null;
  currentJobId?: string | null;
  jobTitle: string;
  company: string;
  jobUrl?: string | null;
  jobStatus?: string | null;
  status: ApplicationStatus;
  submitted?: boolean;
  reachedInterview?: boolean;
  appliedAt: string | null;
  resumeId: string | null;
  resumeName: string | null;
  deadline: string | null;
  notes: string | null;
  history?: Array<{ status: ApplicationStatus; changedAt: string }>;
}

export interface NewApplication {
  jobTitle: string;
  company: string;
  jobUrl?: string;
  status: ApplicationStatus;
  appliedOn?: string;
  resumeId?: string;
  notes?: string;
}

export interface ApplicationChanges {
  status?: ApplicationStatus;
  deadline?: string;
  clearDeadline?: boolean;
  notes?: string;
  clearNotes?: boolean;
  resumeId?: string;
  clearResume?: boolean;
}

export interface SavedJob {
  jobId: string;
  currentJobId?: string;
  title: string;
  company: string;
  location: string;
  employmentType: string;
  postedAt: string | null;
  jobStatus: string;
  applyUrl: string;
  savedAt: string;
}

export interface AlertOverview {
  emailsOn: boolean;
  closedJobNews: boolean;
  alerts: Array<{ alertId: string; name: string; createdAt: string }>;
}

export type ReportVerdict = 'WORKS' | 'DEAD';

export interface ReportResult {
  verdict: ReportVerdict;
  // True when this report completed a set of confirmations and earned a resume upload.
  earnedCredit: boolean;
  resumeCredits: number;
  reportsToNextCredit: number;
  // True when the listing is now closed (enough people reported it dead).
  jobClosed: boolean;
}

export interface AdminOverview {
  users: {
    total: number;
    new7d: number;
    new30d: number;
    active24h: number;
    active7d: number;
    active30d: number;
    viaSocialLogin: number;
  };
  weeks?: Array<{ weeksAgo: number; visits: number; applyClicks: number; shares: number; signups: number; uploads: number; alerts: number }>;
  returns?: { eligible7d: number; returned7d: number; eligible30d: number; returned30d: number };
  signupsByDay: Array<{ day: string; signups: number }>;
  engagement: {
    resumes: number;
    applications: number;
    savedJobs: number;
    jobReports: number;
    deadReports: number;
    usersWhoReported: number;
  };
  jobs: { active: number; closedAsDead: number };
  recentUsers: Array<{
    name: string;
    email: string;
    joined: string;
    lastSeen: string | null;
    role: string;
    uploadsLeft: number;
    socialLogin: boolean;
    resumes: number;
    applications: number;
    saved: number;
    reports: number;
  }>;
}

export interface AuthResult {
  status?: 'SIGNED_IN' | 'CHECK_EMAIL';
  userId: string;
  email: string;
  displayName: string;
  token?: string | null;
}

export interface Profile {
  userId: string;
  email: string;
  displayName: string;
  emailVerified?: boolean;
  emailEnabled?: boolean;
  hasPassword?: boolean;
  profileVisibility?: string;
  shareName?: string | null;
  shareResume?: boolean;
  role?: string;
  resumeCredits?: number;
  reportsToNextCredit?: number;
}

export class ApiClient {
  async restoreSession(): Promise<boolean> {
    const legacyToken = sessionStorageHints.legacyToken();
    if (legacyToken) {
      const upgrade = await this.send('/api/v1/auth/session/upgrade', { method: 'POST' }).catch(() => null);
      if (upgrade?.ok) {
        sessionStorageHints.dropLegacyToken();
        sessionStorageHints.markSignedIn();
      } else if (upgrade?.status === 401) {
        sessionStorageHints.clear();
      }
    }
    return sessionStorageHints.mayBeSignedIn();
  }

  keepLegacyToken(token: string) {
    sessionStorageHints.keepLegacyToken(token);
  }

  forgetSession() {
    sessionStorageHints.clear();
  }

  private startSession(data: AuthResult) {
    if (data.status === 'SIGNED_IN') sessionStorageHints.markSignedIn();
    else if (!data.status && data.token) sessionStorageHints.keepLegacyToken(data.token);
  }

  private send(endpoint: string, options: RequestInit = {}): Promise<Response> {
    const headers = new Headers(options.headers);
    const legacyToken = sessionStorageHints.legacyToken();
    if (legacyToken) headers.set('Authorization', `Bearer ${legacyToken}`);
    return fetch(`${API_BASE}${endpoint}`, { ...options, headers, credentials: 'include' });
  }

  private endExpiredSession(): never {
    this.forgetSession();
    if (typeof window !== 'undefined' && !window.location.pathname.startsWith('/login')) {
      window.location.href = '/login?session=expired';
    }
    throw new Error('Session expired. Please log in again.');
  }

  async request<T>(endpoint: string, options: RequestInit = {}): Promise<T> {
    const headers = new Headers(options.headers);
    if (!headers.has('Content-Type')) headers.set('Content-Type', 'application/json');
    const response = await this.send(endpoint, { ...options, headers });

    if (!response.ok) {
      if (response.status === 401) this.endExpiredSession();

      const responseText = await response.text().catch(() => "");
      let message = `API ${response.status}: ${response.statusText}`;
      if (responseText) {
        try {
          const parsed = JSON.parse(responseText);
          message = parsed.message || parsed.error || message;
        } catch {
          message = responseText.slice(0, 300) || message;
        }
      }
      throw new Error(message);
    }

    if (response.status === 204) {
      return undefined as T;
    }
    return response.json();
  }

  // Auth
  async register(email: string, password: string, displayName: string) {
    const data = await this.request<AuthResult>('/api/v1/auth/register', {
      method: 'POST',
      body: JSON.stringify({ email, password, displayName }),
    });
    this.startSession(data);
    return data;
  }

  async login(email: string, password: string) {
    const data = await this.request<AuthResult>('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    this.startSession(data);
    return data;
  }

  async me(): Promise<Profile> {
    const response = await this.send('/api/v1/auth/me');
    if (!response.ok) {
      if (response.status === 401) this.forgetSession();
      throw new Error('Not signed in');
    }
    sessionStorageHints.markSignedIn();
    return response.json();
  }

  async requestPasswordReset(email: string) {
    return this.request<{ emailEnabled: boolean }>('/api/v1/auth/password/forgot', {
      method: 'POST',
      body: JSON.stringify({ email }),
    });
  }

  async resetPassword(token: string, password: string) {
    await this.request<void>('/api/v1/auth/password/reset', { method: 'POST', body: JSON.stringify({ token, password }) });
    this.forgetSession();
  }

  async verifyEmail(token: string, password?: string) {
    return this.request<void>('/api/v1/auth/email/verify', { method: 'POST', body: JSON.stringify({ token, password }) });
  }

  async resendVerification() {
    return this.request<{ emailEnabled: boolean }>('/api/v1/auth/email/resend', { method: 'POST' });
  }

  async deleteAccount(confirmEmail: string, password?: string) {
    await this.request<void>('/api/v1/account/delete', {
      method: 'POST',
      body: JSON.stringify({ confirmEmail, password }),
    });
    this.forgetSession();
  }

  // Omitted fields are left unchanged; an empty shareName clears it.
  async updateProfile(patch: { profileVisibility?: string; shareName?: string; shareResume?: boolean }) {
    return this.request<Profile>('/api/v1/auth/me', {
      method: 'PATCH',
      body: JSON.stringify(patch),
    });
  }

  async logout() {
    await this.send('/api/v1/auth/logout', { method: 'POST' }).catch(() => null);
    this.forgetSession();
  }

  // Jobs
  async getJobs(params?: URLSearchParams) {
    const qs = params ? `?${params.toString()}` : '';
    return this.request<{
      items: Array<{
        jobId: string;
        title: string;
        company: string;
        location: string;
        employmentType: string;
        postedAt: string;
        applyUrl: string;
        companyTier: string | null;
        experienceLevel: string | null;
      }>;
      page: number;
      size: number;
      total: number;
    }>(`/api/v1/jobs${qs}`);
  }

  // Resumes
  async uploadResume(file: File, label?: string) {
    const formData = new FormData();
    formData.append('file', file);
    if (label) formData.append('label', label);

    const response = await this.send('/api/v1/resumes', { method: 'POST', body: formData });

    if (!response.ok) {
      if (response.status === 401) this.endExpiredSession();
      let msg = `Upload failed (${response.status})`;
      try {
        const body = await response.json();
        if (body?.message) msg = body.message;
      } catch {}
      throw new Error(msg);
    }

    return response.json() as Promise<{ resumeId: string }>;
  }

  async getResumes() {
    return this.request<{ items: Resume[] }>('/api/v1/resumes');
  }

  async getResumeText(resumeId: string) {
    return this.request<ExtractedText>(`/api/v1/resumes/${resumeId}/text`);
  }

  async getPreviousReview(resumeId: string): Promise<PreviousReview | null> {
    const response = await this.send(`/api/v1/resume-analysis/${resumeId}/previous`);
    return response.status === 200 ? response.json() : null;
  }

  async deleteResume(resumeId: string) {
    return this.request<void>(`/api/v1/resumes/${resumeId}`, { method: 'DELETE' });
  }


  // Applications
  async recordOpened(jobId: string) {
    return this.request<Application>(`/api/v1/jobs/${jobId}/applications/opened`, { method: 'POST' });
  }

  async getApplications() {
    return this.request<Application[]>('/api/v1/applications');
  }

  async addApplication(application: NewApplication) {
    return this.request<Application>('/api/v1/applications', { method: 'POST', body: JSON.stringify(application) });
  }

  async updateApplication(applicationId: string, changes: ApplicationChanges) {
    return this.request<Application>(`/api/v1/applications/${applicationId}`, { method: 'PATCH', body: JSON.stringify(changes) });
  }

  async deleteApplication(applicationId: string) {
    return this.request<void>(`/api/v1/applications/${applicationId}`, { method: 'DELETE' });
  }

  // Alerts
  async getAlerts() {
    return this.request<AlertOverview>('/api/v1/alerts');
  }

  async createAlert(name: string, criteria: AlertCriteria) {
    return this.request<AlertOverview>('/api/v1/alerts', { method: 'POST', body: JSON.stringify({ name, criteria }) });
  }

  async setAlertPreferences(emailsOn: boolean, closedJobNews: boolean) {
    return this.request<AlertOverview>('/api/v1/alerts/preferences', { method: 'PUT', body: JSON.stringify({ emailsOn, closedJobNews }) });
  }

  async deleteAlert(alertId: string) {
    return this.request<AlertOverview>(`/api/v1/alerts/${alertId}`, { method: 'DELETE' });
  }

  async unsubscribe(key: string) {
    return this.request<void>(`/api/v1/public/alerts/unsubscribe?key=${encodeURIComponent(key)}`, { method: 'POST' });
  }

  // Saved Jobs
  async saveJob(jobId: string) {
    return this.request<{ savedJobId: string; jobId: string }>('/api/v1/saved-jobs', {
      method: 'POST',
      body: JSON.stringify({ jobId }),
    });
  }

  async unsaveJob(jobId: string) {
    return this.request<void>(`/api/v1/saved-jobs/${jobId}`, {
      method: 'DELETE',
    });
  }

  async getSavedJobs() {
    return this.request<{ items: SavedJob[] }>('/api/v1/saved-jobs');
  }

  // Resume Analysis
  async getResumeAnalysis(resumeId: string) {
    const response = await this.send(`/api/v1/resume-analysis/${resumeId}`);
    if (response.status === 204) return null;
    if (!response.ok) {
      if (response.status === 401) this.endExpiredSession();
      const body = await response.json().catch(() => ({}));
      throw new Error(body?.message || `Error ${response.status}`);
    }
    return response.json() as Promise<ResumeAnalysis>;
  }

  async analyzeResume(resumeId: string, userLevel: string, targetRole: string) {
    return this.request<ResumeAnalysis>('/api/v1/resume-analysis', {
      method: 'POST',
      body: JSON.stringify({ resumeId, userLevel, targetRole }),
    });
  }

  // Listing feedback: does this job's apply link actually work?
  async reportJob(jobId: string, verdict: ReportVerdict) {
    return this.request<ReportResult>('/api/v1/job-reports', {
      method: 'POST',
      body: JSON.stringify({ jobId, verdict }),
    });
  }

  // The signed-in user's own verdicts, keyed by job id.
  async getMyJobReports() {
    return this.request<Record<string, ReportVerdict>>('/api/v1/job-reports/mine');
  }

  // Admin only: who is using the site.
  async getAdminOverview() {
    return this.request<AdminOverview>('/api/v1/admin/overview');
  }

}

export const api = new ApiClient();
