/* Renders the promo posters and the transparent RP DUO device cutout.
 *
 * Usage (from legado/doc/promo):
 *   node scripts/render.cjs
 *
 * Requires Playwright + Chromium. On the build host they live under
 * /tmp/mocktest/node_modules and /tmp/pw-browsers; override with NODE_PATH
 * and PLAYWRIGHT_BROWSERS_PATH as needed.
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
const outDir = path.join(root, 'renders');
fs.mkdirSync(outDir, { recursive: true });

const fileUrl = (name, query) => {
  const url = new URL(`file://${path.join(root, name)}`);
  for (const [k, v] of Object.entries(query || {})) url.searchParams.set(k, String(v));
  return url.href;
};

async function waitReady(page) {
  await page.evaluate(() => document.fonts.ready);
  await page.waitForFunction(() => document.documentElement.dataset.ready === '1', null, { timeout: 15000 });
  await page.waitForFunction(
    () => Array.from(document.images)
      .filter((img) => img.getAttribute('src'))
      .every((img) => img.complete && img.naturalWidth > 0),
    null,
    { timeout: 15000 }
  );
  await page.waitForTimeout(250);
}

(async () => {
  const browser = await chromium.launch({
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--force-color-profile=srgb'],
  });
  const errors = [];

  // 1440x1800 feature posters
  const posterPage = await browser.newPage({
    viewport: { width: 1440, height: 1800 },
    deviceScaleFactor: 1,
  });
  posterPage.on('pageerror', (e) => errors.push(`pageerror: ${e.message}`));
  posterPage.on('console', (m) => { if (m.type() === 'error') errors.push(`console: ${m.text()}`); });

  for (const scene of ['reading', 'shelf', 'discover', 'music']) {
    await posterPage.goto(fileUrl('poster.html', { export: 1, scene }), { waitUntil: 'load' });
    await waitReady(posterPage);
    const out = path.join(outDir, `promo-${scene}.png`);
    await posterPage.screenshot({ path: out });
    console.log('wrote', path.relative(root, out));
  }
  await posterPage.close();

  // 1600x1400 device renders
  const devicePage = await browser.newPage({
    viewport: { width: 1600, height: 1400 },
    deviceScaleFactor: 1,
  });
  devicePage.on('pageerror', (e) => errors.push(`pageerror: ${e.message}`));
  devicePage.on('console', (m) => { if (m.type() === 'error') errors.push(`console: ${m.text()}`); });

  await devicePage.goto(fileUrl('device.html', { export: 1, scene: 'reading' }), { waitUntil: 'load' });
  await waitReady(devicePage);
  let out = path.join(outDir, 'rpduo-studio.png');
  await devicePage.screenshot({ path: out });
  console.log('wrote', path.relative(root, out));

  await devicePage.goto(fileUrl('device.html', { export: 1, scene: 'reading', bg: 'transparent' }), { waitUntil: 'load' });
  await waitReady(devicePage);
  out = path.join(outDir, 'rpduo-device.png');
  await devicePage.screenshot({ path: out, omitBackground: true });
  console.log('wrote', path.relative(root, out));

  await browser.close();
  if (errors.length) {
    console.error('Render reported errors:');
    for (const e of errors) console.error(' -', e);
    process.exitCode = 1;
  }
})().catch((err) => {
  console.error(err);
  process.exit(1);
});
