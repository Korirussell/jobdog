'use client';

import { useState } from 'react';
import { LEVELS, TARGET_ROLES, type CandidateLevel } from '@/lib/resume/targets';

export interface ReviewTarget {
  level: CandidateLevel;
  role: string;
}

interface ReviewSetupProps {
  last?: ReviewTarget;
  running: boolean;
  onReview: (target: ReviewTarget) => void;
}

export default function ReviewSetup({ last, running, onReview }: ReviewSetupProps) {
  const [level, setLevel] = useState<CandidateLevel | ''>(last?.level ?? '');
  const [role, setRole] = useState(last?.role ?? '');
  const field = 'mt-1 min-h-10 w-full border-2 border-black/30 bg-white px-2 font-mono text-sm text-text-primary focus:border-black';

  return (
    <form
      className="grid gap-3 border-2 border-black/15 bg-white p-4 sm:grid-cols-[1fr_1.4fr_auto] sm:items-end"
      onSubmit={(event) => { event.preventDefault(); if (level && role) onReview({ level, role }); }}
    >
      <label className="font-mono text-xs font-bold text-text-primary">
        I am applying for
        <select required value={level} onChange={(event) => setLevel(event.target.value as CandidateLevel)} className={field}>
          <option value="" disabled>Choose one</option>
          {LEVELS.map((option) => <option key={option.value} value={option.value}>{option.label}</option>)}
        </select>
      </label>
      <label className="font-mono text-xs font-bold text-text-primary">
        Target role
        <select required value={role} onChange={(event) => setRole(event.target.value)} className={field}>
          <option value="" disabled>Choose one</option>
          {TARGET_ROLES.map(({ group, roles }) => (
            <optgroup key={group} label={group}>{roles.map((name) => <option key={name}>{name}</option>)}</optgroup>
          ))}
        </select>
      </label>
      <button type="submit" disabled={running} className="min-h-10 border-2 border-black bg-primary px-5 font-mono text-sm font-bold shadow-[2px_2px_0px_0px_rgba(0,0,0,1)] disabled:opacity-60">
        {running ? 'Reviewing…' : last ? 'Review again' : 'Review my resume'}
      </button>
    </form>
  );
}
