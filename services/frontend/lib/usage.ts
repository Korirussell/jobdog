type UsageEvent = 'VISIT' | 'APPLY_CLICK' | 'SHARE';

const COUNTED = 'jobdog_visit_counted';

export function countUsage(event: UsageEvent) {
  fetch(`${process.env.NEXT_PUBLIC_API_URL ?? ''}/api/v1/public/usage/${event}`, { method: 'POST', keepalive: true, credentials: 'omit' }).catch(() => {});
}

export function countVisitOnce() {
  try {
    if (sessionStorage.getItem(COUNTED)) return;
    sessionStorage.setItem(COUNTED, '1');
  } catch {
    return;
  }
  countUsage('VISIT');
}
