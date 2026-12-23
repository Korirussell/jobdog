'use client';

import Link from 'next/link';
import { useRef, useState } from 'react';
import { useAuth } from '@/contexts/AuthContext';

interface ResumeUploadProps {
  uploading: boolean;
  onUpload: (file: File) => void;
}

export default function ResumeUpload({ uploading, onUpload }: ResumeUploadProps) {
  const { user } = useAuth();
  const [dragging, setDragging] = useState(false);
  const input = useRef<HTMLInputElement>(null);
  const credits = user?.resumeCredits;
  const blocked = uploading || (credits !== undefined && credits <= 0);

  return (
    <div className="space-y-2">
      <button
        type="button"
        disabled={blocked}
        onClick={() => input.current?.click()}
        onDragOver={(event) => { event.preventDefault(); setDragging(true); }}
        onDragLeave={() => setDragging(false)}
        onDrop={(event) => {
          event.preventDefault();
          setDragging(false);
          if (!blocked && event.dataTransfer.files[0]) onUpload(event.dataTransfer.files[0]);
        }}
        className={`w-full border-2 border-dashed px-4 py-6 text-center font-mono disabled:cursor-not-allowed disabled:opacity-60 ${dragging ? 'border-black bg-black/5' : 'border-black/40 hover:border-black'}`}
      >
        <span className="block text-sm font-bold text-text-primary">
          {uploading ? 'Uploading…' : blocked ? 'No uploads left' : 'Upload a PDF resume'}
        </span>
        <span className="mt-1 block text-xs text-text-secondary">Drop a file here or choose one. 10 MB at most.</span>
      </button>
      <input ref={input} type="file" accept=".pdf,application/pdf" className="hidden" aria-label="Resume PDF"
        onChange={(event) => { const file = event.target.files?.[0]; if (file) onUpload(file); event.target.value = ''; }} />
      {credits !== undefined && (
        <p className="text-xs text-text-secondary">
          {credits} {credits === 1 ? 'upload' : 'uploads'} left. {user?.reportsToNextCredit !== undefined
            && `Tell us whether ${user.reportsToNextCredit} job ${user.reportsToNextCredit === 1 ? 'link works' : 'links work'} to earn one more. `}
          <Link href="/" className="font-bold underline">Browse jobs</Link>
        </p>
      )}
    </div>
  );
}
