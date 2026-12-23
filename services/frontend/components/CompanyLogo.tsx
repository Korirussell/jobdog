'use client';

import Image from 'next/image';
import { useState } from 'react';
import { domainOf } from '@/lib/companies/domains';

export default function CompanyLogo({ company }: { company: string }) {
  const [failed, setFailed] = useState(false);
  const domain = domainOf(company);

  return (
    <div aria-hidden="true" className="flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden border border-black/15 bg-background-secondary font-mono text-sm font-bold text-text-secondary">
      {domain && !failed
        ? <Image src={`/logo/${domain}`} alt="" width={28} height={28} unoptimized onError={() => setFailed(true)} />
        : company.trim().charAt(0).toUpperCase()}
    </div>
  );
}
