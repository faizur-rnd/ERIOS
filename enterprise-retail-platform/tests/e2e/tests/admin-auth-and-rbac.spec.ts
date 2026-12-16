import { test, expect, Page } from '@playwright/test';

const CORP_URL = process.env.CORP_URL || 'http://localhost:3001';
const ADMIN_USERNAME = process.env.E2E_ADMIN_USERNAME || 'admin';
const ADMIN_PASSWORD = process.env.E2E_ADMIN_PASSWORD || 'admin';

function attachServerErrorMonitor(page: Page) {
  const serverErrors: Array<{ url: string; status: number }> = [];
  page.on('response', (res) => {
    if (res.status() >= 500) {
      serverErrors.push({ url: res.url(), status: res.status() });
    }
  });
  return serverErrors;
}

test.describe('Admin Native IAM Auth, Cookie Session & RBAC E2E', () => {
  test('unauthenticated /admin/dashboard redirects cleanly to /admin/login', async ({ page }) => {
    const serverErrors = attachServerErrorMonitor(page);
    await page.goto(`${CORP_URL}/admin/dashboard`, { waitUntil: 'domcontentloaded' });
    await expect(page).toHaveURL(/\/admin\/login/);
    expect(serverErrors).toEqual([]);
  });

  test('login stores zero tokens in Web Storage, blocks open redirects, and signs out cleanly', async ({
    page,
  }) => {
    const serverErrors = attachServerErrorMonitor(page);

    await page.goto(`${CORP_URL}/admin/login?next=https://evil.example/phish`, {
      waitUntil: 'domcontentloaded',
    });

    await page.locator('#username').fill(ADMIN_USERNAME);
    await page.locator('#password').fill(ADMIN_PASSWORD);
    await page.locator('button[type="submit"]').click();

    await expect(page).toHaveURL(/\/admin\/dashboard/);

    const storageAudit = await page.evaluate(() => ({
      localKeys: Object.keys(window.localStorage),
      sessionKeys: Object.keys(window.sessionStorage),
    }));
    expect(storageAudit.localKeys.join(',').toLowerCase()).not.toContain('token');
    expect(storageAudit.sessionKeys.join(',').toLowerCase()).not.toContain('token');

    for (const route of ['/admin/users', '/admin/roles', '/admin/compliance']) {
      await page.goto(`${CORP_URL}${route}`, { waitUntil: 'domcontentloaded' });
      await expect(page).toHaveURL(new RegExp(route));
      await expect(page.locator('main')).toBeVisible();
    }

    await page.getByRole('button', { name: 'Sign out' }).click();
    await expect(page).toHaveURL(/\/admin\/login/);
    expect(serverErrors).toEqual([]);
  });
});
