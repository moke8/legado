/* Renders transparent-ready screen plates used by compose-device.py.
 * Output: assets/device/screens/{scene}-{top|bottom}.png at 2x design size.
 */
const path = require('path');
const fs = require('fs');

let chromium;
try {
  ({ chromium } = require('playwright'));
} catch (err) {
  ({ chromium } = require('/tmp/mocktest/node_modules/playwright'));
}

const root = path.resolve(__dirname, '..');
const outDir = path.join(root, 'assets/device/screens');
fs.mkdirSync(outDir, { recursive: true });

const fileUrl = (name, query) => {
  const url = new URL(`file://${path.join(root, name)}`);
  for (const [k, v] of Object.entries(query || {})) url.searchParams.set(k, String(v));
  return url.href;
};

(async () => {
  const browser = await chromium.launch({ args: ['--no-sandbox', '--disable-dev-shm-usage'] });
  const page = await browser.newPage({ viewport: { width: 1100, height: 700 }, deviceScaleFactor: 2 });
  page.on('pageerror', (e) => console.error('pageerror', e.message));
  for (const scene of ['reading', 'shelf', 'discover', 'music']) {
    for (const part of ['top', 'bottom']) {
      await page.goto(fileUrl('screen.html', { scene, part }), { waitUntil: 'load' });
      await page.evaluate(() => document.fonts.ready);
      await page.waitForFunction(() => document.documentElement.dataset.ready === '1', null, { timeout: 15000 });
      await page.waitForTimeout(150);
      const frame = page.locator('#frame');
      const out = path.join(outDir, `${scene}-${part}.png`);
      await frame.screenshot({ path: out, omitBackground: true });
      console.log('wrote', path.relative(root, out));
    }
  }
  await browser.close();
})().catch((err) => { console.error(err); process.exit(1); });
