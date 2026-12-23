const MINUTE = 60_000;
const HOUR = 60 * MINUTE;
const DAY = 24 * HOUR;

export function timeAgo(value: string | null | undefined, now = Date.now()): string {
  const elapsed = value ? now - new Date(value).getTime() : NaN;
  if (Number.isNaN(elapsed)) return '';
  if (elapsed < MINUTE) return 'just now';
  if (elapsed < HOUR) return `${Math.floor(elapsed / MINUTE)}m ago`;
  if (elapsed < DAY) return `${Math.floor(elapsed / HOUR)}h ago`;
  if (elapsed < 7 * DAY) return `${Math.floor(elapsed / DAY)}d ago`;
  if (elapsed < 30 * DAY) return `${Math.floor(elapsed / (7 * DAY))}w ago`;
  return `${Math.floor(elapsed / (30 * DAY))}mo ago`;
}

export function isWithinADay(value: string | null | undefined, now = Date.now()): boolean {
  return !!value && now - new Date(value).getTime() < DAY;
}
