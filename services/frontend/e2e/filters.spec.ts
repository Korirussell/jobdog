import { expect, test } from './support/session';

test('changing filters shows new results without reloading the page', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('link', { name: 'Backend Engineer Intern', exact: true })).toBeVisible();
  await page.evaluate(() => { (window as unknown as { samePage: boolean }).samePage = true; });

  await page.getByRole('button', { name: 'New Grad', exact: true }).click();
  await expect(page.getByRole('link', { name: 'Software Engineer, New Grad 2027', exact: true })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Backend Engineer Intern', exact: true })).toBeHidden();
  await expect(page.getByText('Software new grad and entry-level jobs, US or remote')).toBeVisible();

  await page.getByRole('button', { name: 'Internships', exact: true }).click();
  await page.getByRole('button', { name: 'Data & ML' }).click();
  await expect(page.getByRole('link', { name: 'Data Science Intern', exact: true })).toBeVisible();

  await page.goBack();
  await expect(page.getByRole('link', { name: 'Data Science Intern', exact: true })).toBeHidden();
  await expect(page.getByRole('link', { name: 'Backend Engineer Intern', exact: true })).toBeVisible();
  expect(await page.evaluate(() => (window as unknown as { samePage?: boolean }).samePage)).toBe(true);
});

test('searching and clearing', async ({ page }) => {
  await page.goto('/');
  await page.getByRole('searchbox').fill('contoso');
  await expect(page.getByRole('link', { name: 'Backend Engineer Intern', exact: true })).toBeHidden();
  await expect(page).toHaveURL(/search=contoso/);
  await page.getByRole('searchbox').fill('nothing like this');
  await expect(page.getByText('Nothing matches “nothing like this” right now')).toBeVisible();
  await page.getByRole('button', { name: 'Clear filters' }).click();
  await expect(page.getByRole('link', { name: 'Backend Engineer Intern', exact: true })).toBeVisible();
  await expect(page.getByRole('searchbox')).toHaveValue('');
});
