interface ChoiceProps {
  selected: boolean;
  onClick: () => void;
  title?: string;
  children: React.ReactNode;
}

export default function Choice({ selected, onClick, title, children }: ChoiceProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      title={title}
      aria-pressed={selected}
      className={`min-h-9 border px-3 py-1.5 font-mono text-xs font-bold transition-colors ${selected
        ? 'border-black bg-primary text-[#3E2723]!'
        : 'border-black/20 bg-white text-text-secondary hover:border-black/50 hover:text-text-primary'}`}
    >
      {children}
    </button>
  );
}
