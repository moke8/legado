#!/usr/bin/env node
/**
 * Render the two icon directions (silhouette + soft cartoon) and the comparison board.
 * Requires Playwright + Chromium.
 *
 * DSH build-machine defaults can be supplied via:
 *   NODE_PATH=/tmp/mocktest/node_modules PLAYWRIGHT_BROWSERS_PATH=/tmp/pw-browsers \
 *   LD_LIBRARY_PATH=/tmp/xlibs/usr/lib64:/tmp/xlibs/usr/lib node render.cjs
 */
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const dir = __dirname;
const SIZES = [1024, 512, 256, 192, 144, 96, 72, 64, 48];

const SETS = [
  { folder: 'silhouette', source: 'icon.svg', prefix: 'icon', sizes: SIZES },
  { folder: 'silhouette', source: 'icon-inverse.svg', prefix: 'icon-inverse', sizes: SIZES },
  { folder: 'cartoon', source: 'icon.svg', prefix: 'icon', sizes: SIZES },
  { folder: 'silhouette', source: 'icon-mono.svg', prefix: 'icon-mono', sizes: [1024] },
  { folder: 'cartoon/alternates', source: 'icon-dots.svg', prefix: 'icon-dots', sizes: [1024] },
];

async function renderSvg(browser, svg, size, outFile) {
  const page = await browser.newPage({
    viewport: { width: size, height: size },
    deviceScaleFactor: 1,
  });
  await page.setContent(
    `<style>html,body{margin:0;width:100%;height:100%;background:transparent}` +
    `svg{display:block;width:${size}px;height:${size}px}</style>${svg}`
  );
  await page.screenshot({ path: outFile, omitBackground: true });
  await page.close();
}

(async () => {
  const browser = await chromium.launch({ headless: true });

  for (const set of SETS) {
    const sourcePath = path.join(dir, set.folder, set.source);
    const svg = fs.readFileSync(sourcePath, 'utf8');
    for (const size of set.sizes) {
      await renderSvg(
        browser,
        svg,
        size,
        path.join(dir, set.folder, `${set.prefix}-${size}.png`)
      );
    }
  }

  const preview = await browser.newPage({
    viewport: { width: 1800, height: 1300 },
    deviceScaleFactor: 1,
  });
  await preview.goto('file://' + path.join(dir, 'preview.html'));
  await preview.waitForLoadState('networkidle');
  await preview.evaluate(() => document.fonts.ready);
  await preview.screenshot({ path: path.join(dir, 'preview.png') });
  await preview.close();

  await browser.close();
})();
