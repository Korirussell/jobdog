'use client';

import { useEffect, useState } from 'react';
import { api, type ExtractedText } from '@/lib/api';
import { messageFrom } from '@/lib/errors';

export default function ExtractedTextPanel({ resumeId }: { resumeId: string }) {
  const [result, setResult] = useState<ExtractedText | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let current = true;
    api.getResumeText(resumeId)
      .then((text) => { if (current) setResult(text); })
      .catch((failure) => { if (current) setError(messageFrom(failure)); });
    return () => { current = false; };
  }, [resumeId]);

  if (error) return <p role="alert" className="text-sm font-bold text-red-700">{error}</p>;
  if (!result) return <p className="text-sm text-text-secondary">Reading the text of your PDF…</p>;

  return (
    <div className="space-y-4">
      <p className="text-sm text-text-secondary">
        This is the text we read from your PDF, and what the review is based on. Applicant tracking systems read files in their own way, so theirs may differ.
      </p>
      <ul className="space-y-1.5 border border-black/15 bg-white p-4 text-sm">
        {result.checks.map(({ label, passed, advice }) => (
          <li key={label} className={passed ? 'text-text-primary' : 'font-bold text-red-700'}>{passed ? `✓ ${label}` : `✕ ${advice}`}</li>
        ))}
      </ul>
      <pre tabIndex={0} aria-label="Extracted text" className="max-h-[32rem] overflow-auto whitespace-pre-wrap border border-black/15 bg-white p-4 font-mono text-xs text-text-primary">{result.text}</pre>
    </div>
  );
}
