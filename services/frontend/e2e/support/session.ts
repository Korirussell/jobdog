import { test as base, type APIRequestContext } from '@playwright/test';

const MOCK_API = 'http://localhost:8099';

export const mock = {
  reset: (request: APIRequestContext, resumes = 0) => request.post(`${MOCK_API}/test/reset`, { data: { resumes } }),
  closeJob: (request: APIRequestContext, job: number) => request.post(`${MOCK_API}/test/close`, { data: { job } }),
  failNext: (request: APIRequestContext, method: string, path: string) => request.post(`${MOCK_API}/test/fail-next`, { data: { method, path } }),
};

export const test = base.extend({
  page: async ({ page, request }, provide) => {
    await mock.reset(request);
    await page.addInitScript(() => localStorage.setItem('jobdog_signed_in', '1'));
    await provide(page);
  },
});

export { expect } from '@playwright/test';
