export default function TopEdits({ edits }: { edits: Array<{ edit: string; reason: string }> }) {
  if (!edits.length) return null;
  return (
    <section aria-labelledby="top-edits" className="border-2 border-black bg-white p-5 shadow-[4px_4px_0px_0px_rgba(0,0,0,1)]">
      <h2 id="top-edits" className="font-mono text-base font-bold text-text-primary">Change these first</h2>
      <ol className="mt-3 space-y-4">
        {edits.map(({ edit, reason }, index) => (
          <li key={edit} className="flex gap-3">
            <span className="flex h-7 w-7 shrink-0 items-center justify-center border-2 border-black bg-primary font-mono text-sm font-bold">{index + 1}</span>
            <div>
              <p className="text-sm font-bold text-text-primary">{edit}</p>
              {reason && <p className="mt-0.5 text-sm text-text-secondary">{reason}</p>}
            </div>
          </li>
        ))}
      </ol>
    </section>
  );
}
