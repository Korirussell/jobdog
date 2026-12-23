import { describe, expect, it } from 'vitest';
import { toCsv } from '@/lib/csv';

describe('toCsv', () => {
  it('doubles quotation marks so a cell cannot end early', () => {
    expect(toCsv([['Say "hi", ok']])).toBe('"Say ""hi"", ok"');
  });

  it.each(['=1+1', '+1', '-1', '@SUM(A1)', '\t=1', ' =HYPERLINK("x")'])('neutralizes the formula %j', (value) => {
    expect(toCsv([[value]]).startsWith(`"'`)).toBe(true);
  });

  it('leaves ordinary text and numbers alone', () => {
    expect(toCsv([['Acme', -5], ['—', '80/100']])).toBe('"Acme","-5"\r\n"—","80/100"');
  });
});
