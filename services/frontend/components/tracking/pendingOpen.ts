export interface OpenedJob {
  jobId: string;
  title: string;
  company: string;
}

const KEY = 'jobdog_opened_job';

export const pendingOpen = {
  read(): OpenedJob | null {
    try {
      return JSON.parse(sessionStorage.getItem(KEY) ?? 'null');
    } catch {
      return null;
    }
  },
  write(job: OpenedJob | null) {
    try {
      if (job) sessionStorage.setItem(KEY, JSON.stringify(job));
      else sessionStorage.removeItem(KEY);
    } catch {
      return;
    }
  },
};
