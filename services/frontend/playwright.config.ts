import { defineConfig, devices } from '@playwright/test';

const PORT = 3100;
const site = process.env.CI ? `npx next start -p ${PORT}` : `npx next dev -p ${PORT}`;

export default defineConfig({
  testDir: './e2e',
  workers: 1,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: 'list',
  use: {
    baseURL: `http://localhost:${PORT}`,
    trace: 'retain-on-failure',
    channel: process.env.PLAYWRIGHT_CHANNEL,
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: [
    { command: 'node e2e/support/mock-api.mjs', port: 8099 },
    {
      command: site,
      url: `http://localhost:${PORT}/privacy`,
      timeout: 120_000,
      env: { BACKEND_URL: 'http://localhost:8099', NEXT_PUBLIC_API_URL: 'http://localhost:8099' },
    },
  ],
});
