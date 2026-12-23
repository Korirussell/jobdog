import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { expect, it } from 'vitest';

const UNSUPPORTED = /FAANG-|top \d+% of|exactly what an ATS|recruiter's perspective|guarantee[ds]?\b|\d+% (more|better|accurate)/i;

function sources(folder: string): string[] {
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) =>
    entry.isDirectory() ? sources(join(folder, entry.name)) : /\.(tsx?|json)$/.test(entry.name) ? [join(folder, entry.name)] : []);
}

it('makes no claim the product cannot support', () => {
  const found = ['app', 'components', 'lib', 'public'].flatMap(sources)
    .filter((file) => UNSUPPORTED.test(readFileSync(file, 'utf8')));
  expect(found).toEqual([]);
});
