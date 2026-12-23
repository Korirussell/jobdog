'use client';

import { useState } from 'react';
import Choice from '@/components/filters/Choice';
import FilterPanel from '@/components/filters/FilterPanel';
import SearchBox from '@/components/filters/SearchBox';
import { ROLES, TIERS, activeFilters, withoutFilters, type JobFilters, type Role } from '@/lib/jobs/filters';

interface JobFilterBarProps {
  filters: JobFilters;
  hideApplied: boolean;
  onChange: (filters: JobFilters) => void;
  onHideAppliedChange: (hide: boolean) => void;
  searchInputRef: React.RefObject<HTMLInputElement | null>;
}

export default function JobFilterBar({ filters, hideApplied, onChange, onHideAppliedChange, searchInputRef }: JobFilterBarProps) {
  const [open, setOpen] = useState(false);
  const active = activeFilters(filters);
  const count = active.length + (hideApplied ? 1 : 0);

  const change = (changes: Partial<JobFilters>) => onChange({ ...filters, ...changes });
  const toggleRole = (role: Role) => {
    const roles = ROLES.map(({ value }) => value).filter((value) => filters.roles.includes(value) !== (value === role));
    if (roles.length) change({ roles });
  };

  return (
    <div className="mt-4 border-2 border-black bg-white">
      <div className="space-y-3 p-3">
        <div className="flex flex-wrap items-center gap-2">
          <div className="flex gap-1.5" role="group" aria-label="Kind of job">
            <Choice selected={filters.tab === 'intern'} onClick={() => change({ tab: 'intern', gradYear: '' })}>Internships</Choice>
            <Choice selected={filters.tab === 'newgrad'} onClick={() => change({ tab: 'newgrad' })}>New Grad</Choice>
          </div>
          <button
            type="button"
            onClick={() => setOpen(!open)}
            aria-expanded={open}
            aria-controls="more-filters"
            className="min-h-9 border border-black/40 bg-white px-3 py-1.5 font-mono text-xs font-bold text-text-primary hover:border-black"
          >
            {open ? 'Fewer filters' : 'More filters'}{count > 0 && ` (${count} on)`}
          </button>
          <SearchBox value={filters.search} onSearch={(search) => change({ search })} inputRef={searchInputRef} />
        </div>

        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 sm:flex-wrap sm:pb-0" role="group" aria-label="Roles">
          <span className="mr-1 font-mono text-xs font-bold text-text-secondary">Roles</span>
          {ROLES.map(({ value, label }) => (
            <Choice key={value} selected={filters.roles.includes(value)} onClick={() => toggleRole(value)}>{label}</Choice>
          ))}
        </div>

        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 sm:flex-wrap sm:pb-0" role="group" aria-label="Companies">
          <span className="mr-1 font-mono text-xs font-bold text-text-secondary">Companies</span>
          {TIERS.map(({ value, label, hint }) => (
            <Choice key={value || 'all'} title={hint} selected={filters.companyTier === value} onClick={() => change({ companyTier: value })}>{label}</Choice>
          ))}
        </div>

        {count > 0 && (
          <div className="flex flex-wrap items-center gap-1.5" role="group" aria-label="Filters that are on">
            {active.map(({ key, label, without }) => (
              <button key={key} type="button" aria-label={`Remove filter: ${label}`} onClick={() => onChange(without)}
                className="min-h-8 border border-black/30 bg-black/5 px-2 font-mono text-xs text-text-primary hover:border-black">
                {label} ✕
              </button>
            ))}
            {hideApplied && (
              <button type="button" aria-label="Remove filter: applied jobs hidden" onClick={() => onHideAppliedChange(false)}
                className="min-h-8 border border-black/30 bg-black/5 px-2 font-mono text-xs text-text-primary hover:border-black">
                Applied jobs hidden ✕
              </button>
            )}
            <button type="button" onClick={() => { onHideAppliedChange(false); if (active.length) onChange({ ...withoutFilters(filters), search: filters.search }); }}
              className="min-h-8 px-2 font-mono text-xs font-bold text-text-primary underline">
              Clear filters
            </button>
          </div>
        )}
      </div>
      {open && <FilterPanel key={filters.location} filters={filters} hideApplied={hideApplied} onChange={change} onHideAppliedChange={onHideAppliedChange} />}
    </div>
  );
}
