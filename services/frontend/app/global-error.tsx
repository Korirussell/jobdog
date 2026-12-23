'use client';

import './globals.css';
import ProblemPanel from '@/components/shell/ProblemPanel';

export default function GlobalError({ reset }: { reset: () => void }) {
  return (
    <html lang="en">
      <body>
        <ProblemPanel title="JobDog did not load" action={{ label: 'Try again', onClick: reset }}>
          Something went wrong on our side. Nothing you saved is lost.
        </ProblemPanel>
      </body>
    </html>
  );
}
