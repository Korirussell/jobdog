'use client';

import ProblemPanel from '@/components/shell/ProblemPanel';

export default function PageError({ reset }: { reset: () => void }) {
  return (
    <ProblemPanel title="This page did not load" action={{ label: 'Try again', onClick: reset }}>
      Something went wrong on our side. Nothing you saved is lost.
    </ProblemPanel>
  );
}
