import { expect, test } from './support/session';

test('an alert can be created from filters, managed and switched off', async ({ page }) => {
  await page.goto('/?roles=DATA_ML&hideNoSponsorship=true');
  await page.getByRole('button', { name: 'Email me new matches' }).click();
  await page.getByRole('link', { name: 'Alert on. Manage alerts' }).click();

  const name = 'Data & ML internships, US or remote, Hide jobs that say no sponsorship';
  await expect(page.getByText(name)).toBeVisible();
  await expect(page.getByLabel('Send me emails')).toBeChecked();
  await page.getByLabel('Tell me when a job I saved closes').click();
  await expect(page.getByLabel('Tell me when a job I saved closes')).not.toBeChecked();

  await page.goto('/unsubscribe#token=abc');
  await page.getByRole('button', { name: 'Stop all job emails' }).click();
  await expect(page.getByText('You will not get any more job emails')).toBeVisible();
  await page.goto('/alerts');
  await expect(page.getByLabel('Send me emails')).not.toBeChecked();

  await page.getByRole('button', { name: `Delete alert: ${name}` }).click();
  await expect(page.getByText('None yet.')).toBeVisible();
});

test('search engines get every open job and no empty page', async ({ request }) => {
  const sitemap = await (await request.get('/sitemap.xml')).text();
  expect(sitemap.match(/\/jobs\//g)).toHaveLength(4);
  expect(sitemap).not.toContain('/browse/');
  expect((await request.get('/browse/remote-software-internships')).status()).toBe(404);
  const robots = await (await request.get('/robots.txt')).text();
  expect(robots).toContain('/sitemap.xml');
  expect(robots).toContain('Disallow: /applications');
});
