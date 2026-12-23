'use client';

import { useState } from 'react';
import Choice from '@/components/filters/Choice';
import { ELIGIBILITY_FILTERS, MIN_PAY, graduationYears, type JobFilters } from '@/lib/jobs/filters';

interface FilterPanelProps {
  filters: JobFilters;
  hideApplied: boolean;
  onChange: (changes: Partial<JobFilters>) => void;
  onHideAppliedChange: (hide: boolean) => void;
}

function Group({ title, note, children }: { title: string; note?: string; children: React.ReactNode }) {
  return (
    <fieldset className="min-w-0">
      <legend className="mb-1.5 font-mono text-xs font-bold text-text-primary">{title}</legend>
      <div className="flex flex-wrap gap-1.5">{children}</div>
      {note && <p className="mt-1.5 max-w-prose text-xs text-text-secondary">{note}</p>}
    </fieldset>
  );
}

export default function FilterPanel({ filters, hideApplied, onChange, onHideAppliedChange }: FilterPanelProps) {
  const [city, setCity] = useState(filters.location);
  const applyCity = () => { if (city.trim() !== filters.location) onChange({ location: city.trim() }); };

  return (
    <div id="more-filters" className="space-y-5 border-t border-black/10 bg-black/[0.02] px-4 py-4">
      <Group title="Where">
        <Choice selected={filters.remote} onClick={() => onChange({ remote: !filters.remote })}>Remote only</Choice>
        <Choice selected={filters.outsideUs} onClick={() => onChange({ outsideUs: !filters.outsideUs })}>Include jobs outside the US</Choice>
        <input
          type="text"
          aria-label="City or state"
          value={city}
          onChange={(event) => setCity(event.target.value)}
          onBlur={applyCity}
          onKeyDown={(event) => { if (event.key === 'Enter') applyCity(); }}
          placeholder="City or state"
          className="min-h-9 border border-black/30 bg-white px-3 font-mono text-xs text-text-primary placeholder-text-tertiary focus:border-black"
        />
      </Group>

      <Group title="Eligibility" note="These hide jobs whose posting says so. A job that says nothing stays in the list.">
        {ELIGIBILITY_FILTERS.map(({ value, label }) => (
          <Choice key={value} selected={filters[value]} onClick={() => onChange({ [value]: !filters[value] })}>{label}</Choice>
        ))}
      </Group>

      <Group title="Pay" note={filters.minPay ? 'Jobs that do not list pay in US dollars are hidden. Hourly pay is compared as 2,080 hours a year, using the low end of each range.' : undefined}>
        <select
          aria-label="Minimum pay"
          value={filters.minPay}
          onChange={(event) => onChange({ minPay: event.target.value })}
          className="min-h-9 border border-black/30 bg-white px-2 font-mono text-xs text-text-primary"
        >
          {MIN_PAY.map(({ value, label }) => <option key={value} value={value}>{value ? `At least ${label}` : label}</option>)}
        </select>
        <Choice selected={filters.hasSalary} onClick={() => onChange({ hasSalary: !filters.hasSalary })}>Only jobs that list pay</Choice>
      </Group>

      {filters.tab === 'newgrad' && (
        <Group title="Graduating">
          <Choice selected={!filters.gradYear} onClick={() => onChange({ gradYear: '' })}>Any year</Choice>
          {graduationYears().map((year) => (
            <Choice key={year} selected={filters.gradYear === year} onClick={() => onChange({ gradYear: year })}>{year}</Choice>
          ))}
        </Group>
      )}

      <Group title="Your applications">
        <Choice selected={hideApplied} onClick={() => onHideAppliedChange(!hideApplied)}>Hide jobs I applied to</Choice>
      </Group>
    </div>
  );
}
