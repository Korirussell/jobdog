import type { Page } from '@playwright/test';
import { expect, mock, test } from './support/session';

const CLOSED_JOB = '00000000-0000-4000-8000-000000000009';

async function openAndComeBack(page: Page, job: string) {
  const posting = page.waitForEvent('popup');
  await page.getByRole('button', { name: new RegExp(`^Apply to ${job}`) }).click();
  await (await posting).close();
  await page.waitForTimeout(500);
  await page.evaluate(() => window.dispatchEvent(new Event('focus')));
}

for (const resumes of [0, 1, 3]) {
  test(`opening a job is tracked with ${resumes} resumes, and counts as applied only after a yes`, async ({ page, request }) => {
    await mock.reset(request, resumes);
    await page.goto('/');
    await openAndComeBack(page, 'Backend Engineer Intern');
    await expect(page.getByText('Opened', { exact: true })).toBeVisible();

    const prompt = page.getByRole('region', { name: 'About the job you opened' });
    await prompt.getByRole('button', { name: 'Yes, I applied' }).click();
    await expect(page.getByText('✓ Applied')).toBeVisible();
    await prompt.getByRole('button', { name: 'It works' }).click();
    await expect(prompt).toBeHidden();

    await page.reload();
    await expect(page.getByText('✓ Applied')).toBeVisible();
  });
}

test('"not yet" keeps the job as opened', async ({ page }) => {
  await page.goto('/');
  await openAndComeBack(page, 'Backend Engineer Intern');
  await page.getByRole('button', { name: 'Not yet' }).click();
  await page.goto('/applications');
  await expect(page.getByLabel('Status')).toHaveValue('OPENED');
  await expect(page.getByText('Interview rate').locator('..')).toContainText('–');
});

test('hiding applied jobs survives a reload', async ({ page }) => {
  await page.goto('/');
  await openAndComeBack(page, 'Backend Engineer Intern');
  await page.getByRole('button', { name: 'Yes, I applied' }).click();
  await page.getByRole('button', { name: /More filters/ }).click();
  await page.getByRole('button', { name: 'Hide jobs I applied to' }).click();
  await expect(page.getByRole('link', { name: 'Backend Engineer Intern', exact: true })).toBeHidden();

  await page.reload();
  await expect(page.getByText('1 on this page hidden because you applied')).toBeVisible();
  await expect(page.getByRole('link', { name: 'Backend Engineer Intern', exact: true })).toBeHidden();
});

test('an application from another site can be added, moved along and deleted', async ({ page, request }) => {
  await mock.reset(request, 2);
  await page.goto('/applications');
  await page.getByRole('button', { name: 'Add an application' }).click();
  const form = page.getByRole('form', { name: 'Add an application' });
  await form.getByLabel('Company').fill('Umbrella');
  await form.getByLabel('Job title').fill('Platform Intern');
  await form.getByLabel('Link (optional)').fill('https://umbrella.example/jobs/1');
  await form.getByRole('button', { name: 'Add application' }).click();

  const card = page.getByRole('listitem').filter({ hasText: 'Platform Intern' });
  await card.getByLabel('Resume').selectOption({ label: 'resume-2.pdf' });
  await card.getByLabel('Status').selectOption('INTERVIEWING');
  await expect(page.getByText('Interview rate').locator('..')).toContainText('100%');
  await card.getByLabel('Status').selectOption('REJECTED');
  await page.reload();
  await expect(page.getByText('Interview rate').locator('..')).toContainText('100%');
  await expect(card.getByLabel('Resume')).toHaveValue(/.+/);

  page.once('dialog', (dialog) => dialog.accept());
  await card.getByRole('button', { name: 'Delete Platform Intern at Umbrella' }).click();
  await expect(page.getByText('Nothing here yet')).toBeVisible();
});

test('a job that closes after being saved stays on the saved and applied pages', async ({ page, request }) => {
  await page.goto('/');
  await page.getByRole('button', { name: 'Save Frontend Engineer Intern at Contoso' }).click();
  await openAndComeBack(page, 'Frontend Engineer Intern');
  await mock.closeJob(request, 2);

  await page.goto('/saved');
  await expect(page.getByRole('heading', { name: 'Closed since you saved them' })).toBeVisible();
  await page.goto('/applications');
  await expect(page.getByText('This listing has closed.')).toBeVisible();
  await expect(page.getByRole('link', { name: 'Frontend Engineer Intern' })).toHaveAttribute('href', `/jobs/${CLOSED_JOB.replace(/9$/, '2')}`);
});

test('the page of a closed job explains itself', async ({ page }) => {
  await page.goto(`/jobs/${CLOSED_JOB}`);
  await expect(page.getByText('This job has closed.')).toBeVisible();
  await expect(page.getByRole('link', { name: 'Open the original page' })).toBeVisible();
});

test('a failed save says so and can be tried again', async ({ page, request }) => {
  await page.goto('/');
  const save = page.getByRole('button', { name: 'Save Backend Engineer Intern at Acme' });
  await mock.failNext(request, 'POST', '/api/v1/saved-jobs');
  await save.click();
  await expect(page.getByText('Could not save that job.')).toBeVisible();
  await expect(save).toHaveAttribute('aria-pressed', 'false');
  await page.getByRole('button', { name: 'Try again' }).click();
  await expect(save).toHaveAttribute('aria-pressed', 'true');
  await page.reload();
  await expect(save).toHaveAttribute('aria-pressed', 'true');
});
