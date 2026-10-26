import { test, expect } from '@playwright/test'

test('search finds the sample tumbler and shows why it matched', async ({ page }) => {
  await page.goto('/browse')
  const box = page.getByRole('searchbox', { name: 'Search reports' })
  const results = page.getByRole('main').getByRole('list').last().getByRole('link')

  await box.fill('tumbler')
  await expect(results).toHaveCount(1)
  await expect(results.first()).toContainText('Vacuum tumbler, black')
  await expect(results.first()).toContainText(/Exact word · tumbler/i)

  // more words: every partial match shows, the full match ranks first
  await box.fill('black tumbler')
  await expect(results.first()).toContainText('Vacuum tumbler, black')
  await expect(results.first()).toContainText(/Exact words · black, tumbler/i)
  await expect(page).toHaveURL(/q=black\+tumbler/)
})

test('type, building and floor filters live in the URL and survive reload', async ({ page }, info) => {
  await page.goto('/browse')
  await page.getByRole('button', { name: 'Found', exact: true }).click()
  if (info.project.name.startsWith('mobile')) await page.getByRole('button', { name: /More filters/ }).click()
  await page.getByLabel('Building').selectOption('cics')
  await page.getByRole('button', { name: /^3rd floor/ }).click()
  await expect(page).toHaveURL(/type=found/)
  await expect(page).toHaveURL(/building=cics/)
  await expect(page).toHaveURL(/floor=3/)
  await page.reload()
  await expect(page.getByRole('heading', { name: '1 report' })).toBeVisible()
  await expect(page.getByRole('link', { name: /Blue lunch box with stickers/ })).toBeVisible()
  await page.getByRole('button', { name: 'Clear filters' }).click()
  await expect(page).toHaveURL(/\/browse$/)
})

test('pagination splits 13 sample reports into two pages', async ({ page }) => {
  await page.goto('/browse')
  await expect(page.getByRole('heading', { name: '13 reports' })).toBeVisible()
  await page.getByRole('button', { name: 'Older' }).click()
  await expect(page).toHaveURL(/page=2/)
  await expect(page.getByRole('navigation', { name: 'Result pages' })).toContainText('02 / 02')
})

test('item page shows the found tag, return path, and no reporter identity', async ({ page }) => {
  await page.goto('/browse')
  await page.getByRole('link', { name: /Wireless earbuds/ }).click()
  await expect(page.getByRole('heading', { level: 1, name: 'Wireless earbuds, white case' })).toBeVisible()
  const tag = page.locator('.found-tag')
  await expect(tag).toContainText('Sparta Gymnasium')
  await expect(tag).toContainText('Claim pending')
  const path = page.getByRole('list', { name: 'Return path' })
  await expect(path.locator('[aria-current="step"]')).toContainText('Claimed')
  await expect(page.getByText('Reported by a verified student')).toBeVisible()
  await page.getByRole('link', { name: 'Back to results' }).click()
  await expect(page).toHaveURL(/\/browse/)
})

test('guests are asked to sign in before claiming', async ({ page }) => {
  await page.goto('/item/sample-01')
  await page.getByRole('link', { name: 'Sign in to claim' }).click()
  await expect(page).toHaveURL(/\/auth\?next=%2Fitem%2Fsample-01/)
})
