'use client';

import { useEffect, useRef, useState } from 'react';

const TYPING_PAUSE_MS = 400;

interface SearchBoxProps {
  value: string;
  onSearch: (value: string) => void;
  inputRef: React.RefObject<HTMLInputElement | null>;
}

export default function SearchBox({ value, onSearch, inputRef }: SearchBoxProps) {
  const [text, setText] = useState(value);
  const [shownFor, setShownFor] = useState(value);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);

  if (shownFor !== value) {
    setShownFor(value);
    setText(value);
  }

  useEffect(() => () => { if (timer.current) clearTimeout(timer.current); }, []);

  const change = (next: string, delay = TYPING_PAUSE_MS) => {
    setText(next);
    if (timer.current) clearTimeout(timer.current);
    timer.current = setTimeout(() => onSearch(next.trim()), delay);
  };

  return (
    <form role="search" className="relative w-full sm:ml-auto sm:w-64" onSubmit={(event) => { event.preventDefault(); change(text, 0); }}>
      <input
        ref={inputRef}
        type="search"
        aria-label="Search job titles and companies"
        value={text}
        onChange={(event) => change(event.target.value)}
        placeholder="Search title or company"
        className="min-h-10 w-full border border-black/30 bg-white px-3 font-mono text-sm text-text-primary placeholder-text-tertiary focus:border-black"
      />
    </form>
  );
}
