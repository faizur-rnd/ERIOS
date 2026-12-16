import { test, expect, Page } from '@playwright/test';

const CORP_URL = process.env.CORP_URL || 'http://localhost:3001';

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

const VIEWPORTS = [
  { name: 'desktop', width: 1280, height: 800 },
  { name: 'mobile', width: 390, height: 844 },
] as const;

const PUBLIC_ROUTES = ['/en', '/en/businesses', '/en/brands', '/en/contact'] as const;

test.describe('Corporate Website Public & Health E2E', () => {
  for (const viewport of VIEWPORTS) {
    test(`public routes load cleanly on ${viewport.name}`, async ({ page }) => {
      await page.setViewportSize({ width: viewport.width, height: viewport.height });
      const monitors = attachErrorMonitors(page);

      for (const route of PUBLIC_ROUTES) {
        const response = await page.goto(`${CORP_URL}${route}`, {
          waitUntil: 'domcontentloaded',
        });

        expect(response, `Expected response for ${route}`).not.toBeNull();
        expect(response!.status()).toBeLessThan(400);
        await expect(page.locator('body')).toBeVisible();
      }

      expect(monitors.serverErrors, 'Expected no 5xx responses').toEqual([]);
      expect(monitors.consoleErrors, 'Expected no console errors').toEqual([]);
    });
  }

  test('health and readiness probes respond without 5xx', async ({ request }) => {
    const health = await request.get(`${CORP_URL}/api/health`);
    expect(health.status()).toBe(200);
    const ready = await request.get(`${CORP_URL}/api/ready`);
    expect([200, 503]).toContain(ready.status());
  });

  test('/admin/login renders Native IAM form cleanly', async ({ page }) => {
    const monitors = attachErrorMonitors(page);
    await page.goto(`${CORP_URL}/admin/login`, { waitUntil: 'domcontentloaded' });

    await expect(page.locator('h1')).toContainText('Command Centre Login');
    await expect(page.locator('#username')).toBeVisible();
    await expect(page.locator('#password')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeVisible();

    expect(monitors.serverErrors).toEqual([]);
    expect(monitors.consoleErrors).toEqual([]);
  });
});
