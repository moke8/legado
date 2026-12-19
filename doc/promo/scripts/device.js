/* Device viewer. Default mode uses the official product render with H5-built
 * screen plates; device=css switches back to the pure HTML/CSS 3D shell.
 *
 * Export a transparent 1600x1400 device with:
 *   device.html?export=1&scene=reading&bg=transparent
 * Add device=css for the H5-drawn shell variant.
 */
(function () {
  'use strict';

  const params = new URLSearchParams(location.search);
  const ORDER = ['reading', 'shelf', 'discover', 'music'];
  const initial = ORDER.includes(params.get('scene')) ? params.get('scene') : 'reading';
  const isExport = params.get('export') === '1';
  let deviceMode = params.get('device') === 'css' ? 'css' : 'real';
  const artboard = document.getElementById('deviceArtboard');
  const device = document.getElementById('device');
  const photo = document.getElementById('devicePhoto');
  const tabs = document.getElementById('sceneTabs');
  const scaleWrap = document.getElementById('deviceScale');
  const uiMark = document.getElementById('uiMark');
  const bgToggle = document.getElementById('bgToggle');
  const modeToggle = document.getElementById('deviceModeToggle');
  if (uiMark) uiMark.innerHTML = RPDUO.appIcon();
  if (params.get('bg') === 'transparent' || params.get('cutout') === '1') {
    artboard.classList.add('cutout');
  }
  if (isExport) {
    document.documentElement.classList.add('device-export');
    document.body.classList.add('export');
  }

  function setBackgroundButton() {
    if (!bgToggle) return;
    const on = artboard.classList.contains('cutout');
    bgToggle.classList.toggle('on', on);
    bgToggle.textContent = on ? '透明底：开' : '透明底：关';
  }

  function fit() {
    if (isExport) return;
    const s = Math.min((innerWidth - 48) / 1600, (innerHeight - 124) / 1400);
    scaleWrap.style.width = `${1600 * s}px`;
    scaleWrap.style.height = `${1400 * s}px`;
    artboard.style.transform = `scale(${s})`;
  }

  function render(sceneName, updateUrl) {
    const scene = RPDUO.mount(device, sceneName);
    if (deviceMode === 'real') {
      photo.src = `assets/device/rpduo-${scene.name}.png`;
    }
    artboard.dataset.device = deviceMode;
    tabs.querySelectorAll('button').forEach((b) => {
      b.classList.toggle('on', b.dataset.scene === scene.name);
    });
    if (modeToggle) {
      modeToggle.textContent = deviceMode === 'css' ? '当前：H5 绘制' : '当前：官方底图';
      modeToggle.classList.toggle('on', deviceMode === 'css');
    }
    document.documentElement.dataset.scene = scene.name;
    document.documentElement.dataset.device = deviceMode;
    if (updateUrl) {
      const url = new URL(location.href);
      url.searchParams.set('scene', scene.name);
      if (deviceMode === 'css') url.searchParams.set('device', 'css');
      else url.searchParams.delete('device');
      history.replaceState(null, '', url);
    }
    fit();
  }

  tabs.innerHTML = ORDER.map((key) => `<button type="button" data-scene="${key}">${RPDUO.SCENES[key].label}</button>`).join('');
  tabs.addEventListener('click', (e) => {
    const btn = e.target.closest('button[data-scene]');
    if (btn) render(btn.dataset.scene, true);
  });
  if (bgToggle) {
    bgToggle.addEventListener('click', () => {
      artboard.classList.toggle('cutout');
      setBackgroundButton();
    });
  }
  if (modeToggle) {
    modeToggle.addEventListener('click', () => {
      deviceMode = deviceMode === 'css' ? 'real' : 'css';
      render(document.documentElement.dataset.scene || initial, true);
    });
  }
  addEventListener('resize', fit);

  setBackgroundButton();
  render(initial, false);
  document.fonts.ready.then(async () => {
    if (deviceMode === 'real' && photo.decode) {
      try { await photo.decode(); } catch (err) { /* image can still paint */ }
    }
    fit();
    document.documentElement.dataset.ready = '1';
  });
})();
