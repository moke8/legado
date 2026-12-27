/* Renders the 3:4 RP DUO "Turbo Pulp" cover. */
const path = require('path');
const fs = require('fs');

let chromium;
try {
  ({ chromium } = require('playwright'));
} catch (err) {
  ({ chromium } = require('/tmp/mocktest/node_modules/playwright'));
}

const root = path.resolve(__dirname, '..');
const outDir = path.join(root, 'renders');
fs.mkdirSync(outDir, { recursive: true });
const pageUrl = new URL(`file://${path.join(root, 'turbo-poster.html')}`).href;
const outFile = path.join(outDir, 'promo-turbo.png');

(async () => {
  const browser = await chromium.launch({
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--force-color-profile=srgb'],
  });
  const page = await browser.newPage({
    viewport: { width: 1440, height: 1920 },
    deviceScaleFactor: 1,
  });
  const errors = [];
  page.on('pageerror', (err) => errors.push(`pageerror: ${err.message}`));
  page.on('console', (msg) => {
    if (msg.type() === 'error') errors.push(`console: ${msg.text()}`);
  });

  await page.goto(pageUrl, { waitUntil: 'load' });
  await page.waitForFunction(() => document.documentElement.dataset.ready === '1');
  await page.evaluate(() => document.fonts.ready);
  await page.waitForFunction(() => {
    const imgs = Array.from(document.images);
    return imgs.every((img) => img.complete && img.naturalWidth > 0);
  });
  await page.waitForTimeout(450);
  await page.screenshot({ path: outFile });
  console.log('wrote', path.relative(root, outFile));
  await browser.close();
  if (errors.length) {
    console.error(errors.join('\n'));
    process.exitCode = 1;
  }
})().catch((err) => {
  console.error(err);
  process.exit(1);
});
