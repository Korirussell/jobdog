export interface Pay {
  min: number;
  max: number;
  currency: string;
  period: string;
}

const PERIODS: Record<string, string> = { HOUR: 'hr', DAY: 'day', WEEK: 'wk', MONTH: 'mo', YEAR: 'yr' };

export function formatPay(pay: Pay | null | undefined, original?: string | null): string | null {
  if (!pay) return original || null;
  const amount = (value: number) => {
    const thousands = value >= 10000;
    return new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency: pay.currency || 'USD',
      minimumFractionDigits: 0,
      maximumFractionDigits: thousands ? 1 : 2,
    }).format(thousands ? value / 1000 : value) + (thousands ? 'k' : '');
  };
  const range = pay.max > pay.min ? `${amount(pay.min)}–${amount(pay.max)}` : amount(pay.min);
  return `${range}/${PERIODS[pay.period] ?? pay.period.toLowerCase()}`;
}
