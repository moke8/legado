#!/usr/bin/env node
/**
 * Render the 3D candy dual-screen reading icon to PNG sizes and build the preview board.
 * Requires Playwright + Chromium (same setup as doc/promo/scripts/render.sh).
 *
 * Node resolution for Playwright, e.g.:
 *   NODE_PATH=/tmp/mocktest/node_modules PLAYWRIGHT_BROWSERS_PATH=/tmp/pw-browsers \
 *   LD_LIBRARY_PATH=/tmp/xlibs/usr/lib64:/tmp/xlibs/usr/lib node render.cjs
 */
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const dir = __dirname;
const svg = fs.readFileSync(path.join(dir, 'icon.svg'), 'utf8');
const SIZES = [1024, 512, 256, 192, 144, 96, 72, 64, 48];

(async () => {
  const browser = await chromium.launch({ headless: true });

  for (const size of SIZES) {
    const page = await browser.newPage({
      viewport: { width: size, height: size },
      deviceScaleFactor: 1,
    });
    await page.setContent(
      `<style>html,body{margin:0;width:100%;height:100%;background:transparent}` +
      `svg{display:block;width:${size}px;height:${size}px}</style>${svg}`
    );
    await page.screenshot({
      path: path.join(dir, `icon-${size}.png`),
      omitBackground: true,
    });
    await page.close();
  }

  const preview = await browser.newPage({
    viewport: { width: 1600, height: 1000 },
    deviceScaleFactor: 1,
  });
  await preview.goto('file://' + path.join(dir, 'preview.html'));
  await preview.waitForLoadState('networkidle');
  await preview.evaluate(() => document.fonts.ready);
  await preview.screenshot({ path: path.join(dir, 'preview.png') });
  await preview.close();

  await browser.close();
})();
