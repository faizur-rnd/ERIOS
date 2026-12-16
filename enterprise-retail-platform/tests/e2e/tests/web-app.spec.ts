import { test, expect, Page } from '@playwright/test';

const WEB_APP_URL = 'http://localhost:3000';
const ADMIN_EMAIL = process.env.E2E_ADMIN_EMAIL || 'admin@retail.local';
const ADMIN_PASSWORD = process.env.E2E_ADMIN_PASSWORD || 'TestPass123!';

interface ErrorMonitors {
  consoleErrors: string[];
  serverErrors: Array<{ url: string; status: number }>;
}

function attachErrorMonitors(page: Page): ErrorMonitors {
  const consoleErrors: string[] = [];
  const serverErrors: Array<{ url: string; status: number }> = [];

  page.on('console', (msg) => {
    if (msg.type() === 'error') {
      consoleErrors.push(msg.text());
    }
  });

  page.on('response', (res) => {
    if (res.status() >= 500) {
      serverErrors.push({ url: res.url(), status: res.status() });
    }
  });

  return { consoleErrors, serverErrors };
}

test.describe('Web App E2E (Real Backend Integration)', () => {
  test('unauthenticated /stores redirects to /login without 5xx errors', async ({ page }) => {
    const monitors = attachErrorMonitors(page);

    await page.goto(`${WEB_APP_URL}/stores`, { waitUntil: 'domcontentloaded' });
    // Unauthenticated access should redirect to login
    await expect(page).toHaveURL(/\/login/);
    // After redirect to /login, the React app hydrates client-side.
    // Wait for the page to settle and body to be visible.
    await expect(page.locator('body')).toBeVisible();
    expect(monitors.serverErrors, 'Expected no 5xx responses').toEqual([]);
    expect(monitors.consoleErrors, 'Expected no console errors').toEqual([]);
  });

  test('login, store switcher, core pages (/stores, /suppliers, /settings), and logout', async ({ page }) => {
    const monitors = attachErrorMonitors(page);

    // 1. Log in on /login
    // The login page uses Username (placeholder "e.g. ahmed, superadmin, rashid")
    // and Password (placeholder "Enter password") with a "Sign in to Dashboard" button
    await page.goto(`${WEB_APP_URL}/login`, { waitUntil: 'domcontentloaded' });
    await expect(page.locator('body')).toBeVisible();

    // Wait for React hydration
    await page.waitForTimeout(1000);

    // Fill the login form using label text selectors
    await page.locator('label:has-text("Username")').locator('..').locator('input').fill('superadmin');
    await page.locator('label:has-text("Password")').locator('..').locator('input').fill('TestPass123!');
    await page.locator('button:has-text("Sign in to Dashboard")').click();

    // Wait for dashboard redirect after login
    await expect(page).toHaveURL(/\/dashboard/);
    await expect(page.locator('main')).toBeVisible();

    // 2. Verify Store Switcher has both DXB-MALL-01 and DXB-MOE-02 and switching works
    const storeSelect = page.locator('select[aria-label="Select active store"]');
    await expect(storeSelect).toBeVisible();

    const options = await storeSelect.locator('option').evaluateAll((els) =>
      els.map((el) => ({
        value: (el as HTMLOptionElement).value,
        text: el.textContent?.trim() || '',
      })),
    );

    const mallStore = options.find((opt) => opt.text.includes('DXB-MALL-01'));
    const moeStore = options.find((opt) => opt.text.includes('DXB-MOE-02'));

    expect(mallStore, `Expected DXB-MALL-01 in store options: ${JSON.stringify(options)}`).toBeTruthy();
    expect(moeStore, `Expected DXB-MOE-02 in store options: ${JSON.stringify(options)}`).toBeTruthy();

    const currentValue = await storeSelect.inputValue();
    const targetStore = currentValue === moeStore!.value ? mallStore! : moeStore!;

    await storeSelect.selectOption(targetStore.value);
    await expect(storeSelect).toHaveValue(targetStore.value);
    await expect(storeSelect).toBeEnabled();

    // Switch back to DXB-MALL-01
    if (targetStore.value !== mallStore!.value) {
      await storeSelect.selectOption(mallStore!.value);
      await expect(storeSelect).toHaveValue(mallStore!.value);
      await expect(storeSelect).toBeEnabled();
    }

    // 3. Visit /stores, /suppliers, and /settings and verify UI renders cleanly
    for (const route of ['/stores', '/suppliers', '/settings']) {
      await page.goto(`${WEB_APP_URL}${route}`, { waitUntil: 'domcontentloaded' });
      await expect(page).toHaveURL(new RegExp(`${route}(?:\\?|$)`));
      await expect(page.locator('main')).toBeVisible();
      await expect(page.locator('main')).not.toBeEmpty();
    }

    // 4. Log out and verify redirect back to /login
    const logoutButton = page.locator('aside button:has(svg.lucide-log-out)');
    await expect(logoutButton).toBeVisible();
    await logoutButton.click();

    await expect(page).toHaveURL(/\/login/);
    // After logout, the page rehydrates - wait for body
    await expect(page.locator('body')).toBeVisible();

    expect(monitors.serverErrors, 'Expected no 5xx responses').toEqual([]);
    expect(monitors.consoleErrors, 'Expected no console errors').toEqual([]);
  });
});
