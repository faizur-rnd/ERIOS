import { test, expect } from '@playwright/test';

const SHOPMART_URL = process.env.SHOPMART_URL || 'http://localhost:3002';

test.describe('Shopmart Connected Commerce Storefront E2E', () => {
  test('health and readiness probes respond without 5xx', async ({ request }) => {
    const health = await request.get(`${SHOPMART_URL}/api/health`);
    expect(health.status()).toBe(200);
    const ready = await request.get(`${SHOPMART_URL}/api/ready`);
    expect([200, 503]).toContain(ready.status());
  });

  test('browse catalog, add item to cart, and navigate to checkout without 5xx', async ({ page }) => {
    const serverErrors: Array<{ url: string; status: number }> = [];
    const consoleErrors: string[] = [];

    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push({ url: res.url(), status: res.status() });
    });
    page.on('console', (msg) => {
      if (msg.type() === 'error') consoleErrors.push(msg.text());
    });

    await page.goto(`${SHOPMART_URL}/products`, { waitUntil: 'domcontentloaded' });
    await expect(page.locator('h1')).toContainText('Products');

    const firstAddButton = page.locator('button:has-text("Add to cart")').first();
    await expect(firstAddButton).toBeVisible();
    await firstAddButton.click();

    await page.goto(`${SHOPMART_URL}/cart`, { waitUntil: 'domcontentloaded' });
    await expect(page.locator('h1')).toContainText('Cart');
    await expect(page.getByRole('link', { name: /Proceed to checkout/i })).toBeVisible();

    await page.getByRole('link', { name: /Proceed to checkout/i }).click();
    await expect(page).toHaveURL(/\/checkout/);
    await expect(page.locator('h1')).toContainText('Checkout');

    expect(serverErrors).toEqual([]);
    expect(consoleErrors).toEqual([]);
  });
});
