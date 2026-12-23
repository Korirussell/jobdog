import type { ResumeAnalysis } from '@/lib/api';

export default function SectionNotes({ analysis }: { analysis: ResumeAnalysis }) {
  const notes = analysis.recruiterTake ?? [];
  return (
    <div className="space-y-3">
      {analysis.strengths.length > 0 && (
        <section className="border border-black/15 bg-white p-4 text-sm">
          <h3 className="font-mono font-bold text-text-primary">What works</h3>
          <ul className="mt-2 list-disc space-y-1 pl-5 text-text-primary">{analysis.strengths.map((strength) => <li key={strength}>{strength}</li>)}</ul>
        </section>
      )}
      {notes.map(({ section, comment, red_flags: problems }) => (
        <section key={section} className="border border-black/15 bg-white p-4 text-sm">
          <h3 className="font-mono font-bold text-text-primary">{section}</h3>
          <p className="mt-1 text-text-primary">{comment}</p>
          {!!problems?.length && (
            <ul className="mt-2 list-disc space-y-1 pl-5 text-text-secondary">{problems.map((problem) => <li key={problem}>{problem}</li>)}</ul>
          )}
        </section>
      ))}
    </div>
  );
}
