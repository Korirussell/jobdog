import type { AdminOverview } from '@/lib/api';

const COLUMNS = [
  ['visits', 'Visits'], ['signups', 'Sign-ups'], ['applyClicks', 'Apply clicks'], ['uploads', 'Uploads'], ['shares', 'Shares'], ['alerts', 'Alerts'],
] as const;

function Returned({ days, returned, eligible }: { days: number; returned: number; eligible: number }) {
  return (
    <p className="border border-black/20 bg-white p-4 text-sm text-text-secondary">
      <strong className="block font-mono text-2xl text-text-primary">{eligible ? `${Math.round((100 * returned) / eligible)}%` : '–'}</strong>
      {returned} of {eligible} people were active {days} or more days after signing up
    </p>
  );
}

export default function UsageReport({ data }: { data: AdminOverview }) {
  if (!data.weeks || !data.returns) return null;
  return (
    <section aria-labelledby="usage">
      <h2 id="usage" className="mb-2 font-mono text-sm font-bold text-text-primary">By week</h2>
      <div role="region" aria-labelledby="usage" tabIndex={0} className="overflow-x-auto border border-black/20 bg-white">
        <table className="w-full min-w-[560px] text-right font-mono text-sm">
          <thead>
            <tr className="border-b border-black/20 text-xs text-text-secondary">
              <th scope="col" className="px-3 py-2 text-left">Week</th>
              {COLUMNS.map(([key, label]) => <th key={key} scope="col" className="px-3 py-2">{label}</th>)}
            </tr>
          </thead>
          <tbody>
            {data.weeks.map((week) => (
              <tr key={week.weeksAgo} className="border-b border-black/10 last:border-0">
                <th scope="row" className="px-3 py-2 text-left font-normal">{week.weeksAgo === 0 ? 'Last 7 days' : `${week.weeksAgo} earlier`}</th>
                {COLUMNS.map(([key]) => <td key={key} className="px-3 py-2">{week[key].toLocaleString('en-US')}</td>)}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="mt-3 grid gap-3 sm:grid-cols-2">
        <Returned days={7} returned={data.returns.returned7d} eligible={data.returns.eligible7d} />
        <Returned days={30} returned={data.returns.returned30d} eligible={data.returns.eligible30d} />
      </div>
      <p className="mt-2 text-xs text-text-secondary">A visit is one browser tab session. Visits, apply clicks and shares are plain totals with nothing about the person. Alerts counts those that still exist.</p>
    </section>
  );
}
