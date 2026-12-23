'use client';

import { useEffect } from 'react';

export interface NoticeMessage {
  text: string;
  retry?: () => void;
}

const SHOWN_FOR_MS = 5000;

export default function Notice({ message, onClose }: { message: NoticeMessage | null; onClose: () => void }) {
  useEffect(() => {
    if (!message || message.retry) return;
    const timer = setTimeout(onClose, SHOWN_FOR_MS);
    return () => clearTimeout(timer);
  }, [message, onClose]);

  if (!message) return null;
  return (
    <div role={message.retry ? 'alert' : 'status'}
      className="fixed bottom-6 left-1/2 z-[300] flex w-max max-w-[calc(100vw-2rem)] -translate-x-1/2 items-center gap-3 border-2 border-black bg-primary px-4 py-2 font-mono text-sm font-bold shadow-[3px_3px_0px_0px_rgba(0,0,0,1)]">
      <span>{message.text}</span>
      {message.retry && (
        <>
          <button type="button" className="min-h-9 underline" onClick={() => { onClose(); message.retry?.(); }}>Try again</button>
          <button type="button" className="min-h-9 min-w-9" aria-label="Dismiss" onClick={onClose}>✕</button>
        </>
      )}
    </div>
  );
}
