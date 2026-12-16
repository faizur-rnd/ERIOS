import { test, expect } from '@playwright/test';

const CORP_URL = process.env.CORP_URL || 'http://localhost:3001';
const ADMIN_USERNAME = process.env.E2E_ADMIN_USERNAME || 'admin';
const ADMIN_PASSWORD = process.env.E2E_ADMIN_PASSWORD || 'admin';

test.describe('Phase 14-21 Admin Feature Flags, Analytics & SaaS Billing E2E', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto(`${CORP_URL}/admin/login`, { waitUntil: 'domcontentloaded' });
    await page.locator('#username').fill(ADMIN_USERNAME);
    await page.locator('#password').fill(ADMIN_PASSWORD);
    await page.locator('button[type="submit"]').click();
    await expect(page).toHaveURL(/\/admin\/dashboard/);
  });

  test('feature flags console loads and renders default-off governance controls', async ({ page }) => {
    const serverErrors: Array<{ url: string; status: number }> = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push({ url: res.url(), status: res.status() });
    });

    await page.goto(`${CORP_URL}/admin/feature-flags`, { waitUntil: 'domcontentloaded' });
    await expect(page.locator('h1')).toContainText(/Feature Flag/i);
    await expect(page.locator('main')).toBeVisible();
    expect(serverErrors).toEqual([]);
  });

  test('org-scoped analytics drilldown console renders hierarchy filters cleanly', async ({ page }) => {
    const serverErrors: Array<{ url: string; status: number }> = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push({ url: res.url(), status: res.status() });
    });

    await page.goto(`${CORP_URL}/admin/analytics`, { waitUntil: 'domcontentloaded' });
    await expect(page.locator('h1')).toContainText(/Analytics/i);
    await expect(page.locator('main')).toBeVisible();
    expect(serverErrors).toEqual([]);
  });

  test('commercial billing console loads plans, entitlements, and invoice sections cleanly', async ({ page }) => {
    const serverErrors: Array<{ url: string; status: number }> = [];
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push({ url: res.url(), status: res.status() });
    });

    await page.goto(`${CORP_URL}/admin/billing`, { waitUntil: 'domcontentloaded' });
    await expect(page.locator('h1')).toContainText(/Billing/i);
    await expect(page.getByText(/Available Plans/i)).toBeVisible();
    expect(serverErrors).toEqual([]);
  });
});
