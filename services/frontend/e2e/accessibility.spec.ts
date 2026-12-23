import AxeBuilder from '@axe-core/playwright';
import type { Page } from '@playwright/test';
import { expect, mock, test } from './support/session';

const JOB = '/jobs/00000000-0000-4000-8000-00000000000';
const PAGES: Record<string, string> = {
  jobs: '/', 'new-grad': '/?tab=newgrad&hideNoSponsorship=true', job: `${JOB}1`, 'closed-job': `${JOB}9`, 'no-job': `${JOB}8`, saved: '/saved',
  applications: '/applications', review: '/vault', alerts: '/alerts', settings: '/settings', admin: '/admin', login: '/login',
  privacy: '/privacy', 'forgot-password': '/forgot-password', unsubscribe: '/unsubscribe',
};
const SCREENS = [{ width: 375, height: 800 }, { width: 1440, height: 900 }];

async function open(page: Page, name: string, theme: string) {
  await page.addInitScript(([choice, signedOut]) => {
    localStorage.setItem('theme', choice);
    if (signedOut) localStorage.removeItem('jobdog_signed_in');
  }, [theme, name === 'login' ? 'yes' : ''] as const);
  await page.goto(PAGES[name]);
  await page.waitForLoadState('networkidle');
  if (name === 'jobs' || name === 'new-grad') await page.getByRole('button', { name: /More filters/ }).click();
}

for (const { width, height } of SCREENS) {
  for (const theme of ['light', 'dark']) {
    test(`every main page is accessible and fits at ${width}px, ${theme}`, async ({ page, request }) => {
      test.setTimeout(120_000);
      await mock.reset(request, 1);
      await request.post('http://localhost:8099/api/v1/saved-jobs', { data: { jobId: '00000000-0000-4000-8000-000000000009' } });
      await request.post('http://localhost:8099/api/v1/applications', { data: { jobTitle: 'Platform Intern', company: 'Umbrella', status: 'INTERVIEWING' } });
      await request.post('http://localhost:8099/api/v1/alerts', { data: { name: 'Software internships' } });
      await page.setViewportSize({ width, height });

      for (const name of Object.keys(PAGES)) {
        await open(page, name, theme);
        const { violations } = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa']).exclude('nextjs-portal').analyze();
        const problems = violations.flatMap(({ id, nodes }) => nodes.map((node) => `${name}: ${id}: ${node.html.slice(0, 120)} ${node.any[0]?.message ?? ''}`));
        expect.soft(problems).toEqual([]);
        expect.soft(await page.evaluate(() => document.documentElement.scrollWidth), `${name} is wider than the screen`).toBeLessThanOrEqual(width);
        if (process.env.SCREENSHOTS) await page.screenshot({ path: `${process.env.SCREENSHOTS}/${name}-${width}-${theme}.png`, fullPage: true });
      }
    });
  }
}

test('the menu and filters work from the keyboard', async ({ page }) => {
  await page.goto('/');
  const menu = page.getByRole('button', { name: 'Sam' });
  await menu.focus();
  await page.keyboard.press('Enter');
  await page.keyboard.press('Tab');
  await expect(page.getByRole('link', { name: 'Email alerts' })).toBeFocused();
  await page.keyboard.press('Escape');
  await expect(menu).toBeFocused();

  await page.getByRole('button', { name: 'New Grad', exact: true }).focus();
  await page.keyboard.press('Space');
  await expect(page.getByRole('link', { name: 'Software Engineer, New Grad 2027', exact: true })).toBeVisible();
});
