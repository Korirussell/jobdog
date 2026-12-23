import type { ApplicationStats } from '@/components/applications/statuses';

export default function ApplicationSummary({ stats }: { stats: ApplicationStats }) {
  const items = [
    { label: 'Applied', value: stats.submitted },
    { label: 'Reached an interview', value: stats.reachedInterview },
    { label: 'Offers', value: stats.offers },
    { label: 'Interview rate', value: stats.interviewRate === null ? '–' : `${stats.interviewRate}%` },
  ];
  return (
    <dl className="mb-6 grid grid-cols-2 border-2 border-black bg-white sm:grid-cols-4">
      {items.map(({ label, value }) => (
        <div key={label} className="flex flex-col-reverse justify-end p-4">
          <dt className="text-xs text-text-secondary">{label}</dt>
          <dd className="font-mono text-2xl font-bold text-text-primary">{value}</dd>
        </div>
      ))}
    </dl>
  );
}
