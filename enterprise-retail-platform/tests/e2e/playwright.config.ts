import { defineConfig, devices } from '@playwright/test';

export default defineConfig({
  testDir: './tests',
  timeout: 60_000,
  expect: {
    timeout: 15_000,
  },
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 1 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
    actionTimeout: 15_000,
    navigationTimeout: 30_000,
  },
  projects: [
    {
      name: 'corporate-website',
      testMatch: /corporate-website|admin-auth-and-rbac|cms-flags-billing-analytics/,
      use: {
        ...devices['Desktop Chrome'],
        baseURL: process.env.CORP_URL || 'http://localhost:3001',
      },
    },
    {
      name: 'shopmart',
      testMatch: /shopmart-storefront/,
      use: {
        ...devices['Desktop Chrome'],
        baseURL: process.env.SHOPMART_URL || 'http://localhost:3002',
      },
    },
  ],
});
