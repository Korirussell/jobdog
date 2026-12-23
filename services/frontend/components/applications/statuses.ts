import type { Application, ApplicationStatus } from '@/lib/api';

export const STATUSES: Array<{ value: ApplicationStatus; label: string }> = [
  { value: 'OPENED', label: 'Opened, not applied' },
  { value: 'APPLIED', label: 'Applied' },
  { value: 'INTERVIEWING', label: 'Interviewing' },
  { value: 'OFFER', label: 'Offer' },
  { value: 'REJECTED', label: 'Rejected' },
  { value: 'WITHDRAWN', label: 'Withdrawn' },
];

export function statusLabel(status: string): string {
  return STATUSES.find(({ value }) => value === status)?.label ?? 'Applied';
}

export interface ApplicationStats {
  submitted: number;
  reachedInterview: number;
  offers: number;
  interviewRate: number | null;
}

export function statsOf(applications: Application[]): ApplicationStats {
  const submitted = applications.filter((application) => application.submitted ?? application.status !== 'OPENED');
  const reachedInterview = submitted.filter((application) =>
    application.reachedInterview ?? ['INTERVIEWING', 'OFFER'].includes(application.status)).length;
  return {
    submitted: submitted.length,
    reachedInterview,
    offers: submitted.filter((application) => application.status === 'OFFER').length,
    interviewRate: submitted.length ? Math.round((100 * reachedInterview) / submitted.length) : null,
  };
}

export function formatDay(value: string | null | undefined): string {
  const date = value ? new Date(value.length === 10 ? `${value}T12:00:00` : value) : null;
  return date && !Number.isNaN(date.getTime()) ? date.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' }) : '';
}
