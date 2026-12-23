const KEY = 'jobdog_hide_applied';
const listeners = new Set<() => void>();
let unsaved = false;

export const hideAppliedChoice = {
  read(): boolean {
    try {
      return localStorage.getItem(KEY) === 'true';
    } catch {
      return unsaved;
    }
  },
  write(hide: boolean) {
    unsaved = hide;
    try {
      localStorage.setItem(KEY, String(hide));
    } catch {
      unsaved = hide;
    }
    listeners.forEach((listener) => listener());
  },
  subscribe(listener: () => void) {
    listeners.add(listener);
    return () => { listeners.delete(listener); };
  },
};
