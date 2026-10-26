import { test, expect } from '@playwright/test'
import AxeBuilder from '@axe-core/playwright'

// WCAG 2.2 AA; serious and critical issues fail the run
async function expectAccessible(page) {
  const { violations } = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa', 'wcag22aa']).analyze()
  const blocking = violations.filter((v) => ['serious', 'critical'].includes(v.impact))
  expect(blocking.map((v) => `${v.id}: ${v.nodes.map((n) => n.target).join(', ')}`)).toEqual([])
}

test('shell: header, skip link, one h1, theme follows the system', async ({ page }, info) => {
  await page.goto('/')
  await expect(page.getByRole('link', { name: 'CampusTrackr home' })).toBeVisible()
  await expect(page.getByRole('heading', { level: 1 })).toHaveCount(1)
  await page.keyboard.press('Tab')
  await expect(page.getByRole('link', { name: 'Skip to content' })).toBeFocused()
  const theme = await page.locator('html').getAttribute('data-theme')
  expect(theme).toBe(info.project.name.endsWith('dark') ? 'dark' : 'light')
  // no sideways scroll at 360px
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)
  expect(overflow).toBeLessThanOrEqual(0)
})

test('browse page is accessible', async ({ page }) => {
  await page.goto('/browse')
  await expect(page.getByRole('list').getByRole('link').first()).toBeVisible()
  await expectAccessible(page)
})

test('item page is accessible', async ({ page }) => {
  await page.goto('/item/sample-01')
  await expect(page.getByRole('heading', { level: 1, name: 'Vacuum tumbler, black' })).toBeVisible()
  await expectAccessible(page)
})

test('auth page is accessible and explains demo mode', async ({ page }) => {
  await page.goto('/auth')
  await expect(page.getByText('Accounts are off in this demo copy')).toBeVisible()
  await expectAccessible(page)
})

test('unknown routes show 404', async ({ page }) => {
  await page.goto('/nowhere')
  await expect(page.getByRole('heading', { level: 1, name: 'This page went missing' })).toBeVisible()
  await page.goto('/item/does-not-exist')
  await expect(page.getByRole('heading', { level: 1, name: 'This report went missing' })).toBeVisible()
})
