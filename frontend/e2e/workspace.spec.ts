import { expect, test } from '@playwright/test';
import { randomUUID } from 'node:crypto';

test('catalog remote creates a product and reads it after reload', async ({ page }, testInfo) => {
  const errors: string[] = [];
  page.on('pageerror', error => errors.push(error.message));
  const remote = page.waitForResponse(response => response.url().includes('/remotes/catalog/remoteEntry.json') && response.ok());
  await page.goto('/catalog');
  await remote;
  await expect(page.getByRole('heading', { name: 'Product catalog' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Add product', exact: true })).toBeDisabled();
  const name = `Headphones ${randomUUID().slice(0, 8)}`;
  await page.getByLabel('Product name').fill(name);
  await page.getByLabel('Price (USD)').fill('49.95');
  await page.getByRole('button', { name: 'Add product', exact: true }).click();
  await expect(page.getByRole('status')).toHaveText('Product added.');
  await page.reload();
  await expect(page.getByRole('row').filter({ hasText: name })).toContainText('$49.95');
  await expect(page.locator('.catalog-footer img')).toBeVisible();
  await expect.poll(() => page.locator('.catalog-footer img').evaluate((image: HTMLImageElement) => image.naturalWidth)).toBeGreaterThan(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath('catalog.png'), fullPage: true });
  expect(errors).toEqual([]);
});

test('orders remote supports navigation, creation, and deep-link reload', async ({ page }, testInfo) => {
  await page.goto('/');
  await page.getByRole('link', { name: 'Orders', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Orders', exact: true })).toBeVisible();
  const customer = `Customer ${randomUUID().slice(0, 8)}`;
  await page.getByLabel('Customer', { exact: true }).fill(customer);
  await page.getByLabel('Order description').fill('Office equipment');
  await page.getByLabel('Quantity').fill('2');
  await page.getByRole('button', { name: 'Create order', exact: true }).click();
  await expect(page.getByRole('status')).toHaveText('Order created.');
  await page.reload();
  await expect(page.getByRole('row').filter({ hasText: customer })).toContainText('Office equipment');
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath('orders.png'), fullPage: true });
  await page.getByRole('link', { name: 'Catalog', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Product catalog' })).toBeVisible();
});

test('API rejects invalid input through the frontend proxy', async ({ request }) => {
  const product = await request.post('/api/catalog/products', { data: { name: 'Invalid', price: -1 } });
  expect(product.status()).toBe(400);
  const order = await request.post('/api/orders', { data: { customer: 'Invalid', description: 'Item', quantity: 0 } });
  expect(order.status()).toBe(400);
});

test('API outage shows an error and refresh recovers', async ({ page }) => {
  await page.route('**/api/catalog/products', route => route.fulfill({ status: 503, body: 'Unavailable' }));
  await page.goto('/catalog');
  await expect(page.getByRole('alert')).toContainText('Products could not be loaded');
  await page.unroute('**/api/catalog/products');
  await page.getByRole('button', { name: 'Refresh products' }).click();
  await expect(page.getByRole('alert')).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Refresh products' })).toBeEnabled();
});

test('a missing remote leaves shell navigation available', async ({ page }) => {
  await page.route('**/remotes/orders/**', route => route.abort());
  await page.goto('/orders');
  await expect(page.getByRole('heading', { name: 'Page unavailable' })).toBeVisible();
  await page.getByRole('link', { name: 'Catalog', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Product catalog' })).toBeVisible();
});