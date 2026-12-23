const FORMULA_START = /^[\s]*[=+\-@\t\r]/;

function toCell(value: string | number): string {
  const text = String(value);
  const safe = typeof value === 'string' && FORMULA_START.test(text) ? `'${text}` : text;
  return `"${safe.replace(/"/g, '""')}"`;
}

export function toCsv(rows: Array<Array<string | number>>): string {
  return rows.map((row) => row.map(toCell).join(',')).join('\r\n');
}
