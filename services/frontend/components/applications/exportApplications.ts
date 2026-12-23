import { formatDay, statusLabel } from '@/components/applications/statuses';
import type { Application } from '@/lib/api';
import { toCsv } from '@/lib/csv';

export function exportApplications(applications: Application[]) {
  const rows = applications.map((application) => [
    application.company, application.jobTitle, statusLabel(application.status), formatDay(application.appliedAt),
    application.resumeName ?? '', application.deadline ?? '', application.jobUrl ?? '', application.notes ?? '',
  ]);
  const csv = toCsv([['Company', 'Job title', 'Status', 'Date', 'Resume', 'Next date', 'Link', 'Notes'], ...rows]);
  const address = URL.createObjectURL(new Blob([csv], { type: 'text/csv' }));
  const link = document.createElement('a');
  link.href = address;
  link.download = 'applications.csv';
  link.click();
  URL.revokeObjectURL(address);
}
