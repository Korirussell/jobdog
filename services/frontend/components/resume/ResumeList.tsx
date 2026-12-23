import type { Resume } from '@/lib/api';

const STATUS: Record<string, { text: string; style: string }> = {
  UPLOADED: { text: 'Reading…', style: 'text-text-secondary' },
  PROCESSING: { text: 'Reading…', style: 'text-text-secondary' },
  PARSED: { text: 'Ready', style: 'text-emerald-700' },
  FAILED: { text: 'Could not be read', style: 'text-red-700' },
};

export function resumeName(resume: Resume): string {
  return resume.label && resume.label !== 'default' ? resume.label : resume.originalFilename;
}

interface ResumeListProps {
  resumes: Resume[];
  selectedId: string | null;
  onSelect: (resumeId: string) => void;
  onDelete: (resume: Resume) => void;
}

export default function ResumeList({ resumes, selectedId, onSelect, onDelete }: ResumeListProps) {
  return (
    <ul className="space-y-2" aria-label="Your resumes">
      {resumes.map((resume) => {
        const status = STATUS[resume.status] ?? STATUS.PROCESSING;
        const name = resumeName(resume);
        return (
          <li key={resume.resumeId} className={`flex items-stretch border-2 bg-white ${resume.resumeId === selectedId ? 'border-black' : 'border-black/15'}`}>
            <button type="button" aria-current={resume.resumeId === selectedId} onClick={() => onSelect(resume.resumeId)} className="min-w-0 flex-1 px-3 py-2.5 text-left">
              <span className="block truncate font-mono text-sm font-bold text-text-primary">{name}</span>
              <span className={`block text-xs font-bold ${status.style}`}>{status.text}</span>
            </button>
            <button type="button" aria-label={`Delete ${name}`} onClick={() => onDelete(resume)} className="w-11 shrink-0 border-l border-black/10 text-text-secondary hover:text-red-700">
              ✕
            </button>
          </li>
        );
      })}
    </ul>
  );
}
