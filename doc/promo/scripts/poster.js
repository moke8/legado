/* Promo poster renderer. Open poster.html?scene=reading for an interactive
 * preview; add export=1 when capturing a full-size 1440x1800 image.
 */
(function () {
  'use strict';

  const params = new URLSearchParams(location.search);
  const ORDER = ['reading', 'shelf', 'discover', 'music'];
  const initial = ORDER.includes(params.get('scene')) ? params.get('scene') : 'reading';
  const isExport = params.get('export') === '1';
  let deviceMode = params.get('device') === 'css' ? 'css' : 'real';
  const poster = document.getElementById('poster');
  const tabs = document.getElementById('sceneTabs');
  const scaleWrap = document.getElementById('posterScale');
  const uiMark = document.getElementById('uiMark');
  const deviceToggle = document.getElementById('deviceToggle');
  if (uiMark) uiMark.innerHTML = RPDUO.appIcon();

  function artReading() {
    return `<svg class="scene-svg" viewBox="0 0 1280 1000" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
      <defs>
        <linearGradient id="rd-sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#07151d"/><stop offset=".34" stop-color="#132c35"/>
          <stop offset=".62" stop-color="#4a2a1d"/><stop offset=".8" stop-color="#20110d"/><stop offset="1" stop-color="#07080a"/>
        </linearGradient>
        <radialGradient id="rd-sun" cx=".5" cy=".5" r=".5">
          <stop offset="0" stop-color="#ffb072" stop-opacity=".9"/><stop offset=".32" stop-color="#ff6a3a" stop-opacity=".46"/>
          <stop offset="1" stop-color="#ff5a2a" stop-opacity="0"/>
        </radialGradient>
        <linearGradient id="rd-table" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#3a2820"/><stop offset=".25" stop-color="#1b1412"/><stop offset="1" stop-color="#050506"/>
        </linearGradient>
        <linearGradient id="rd-ray" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stop-color="#ffd1a8" stop-opacity=".2"/><stop offset="1" stop-color="#ffd1a8" stop-opacity="0"/>
        </linearGradient>
        <filter id="rd-blur" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="18"/></filter>
        <filter id="rd-blur-s" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="7"/></filter>
      </defs>
      <rect width="1280" height="1000" fill="url(#rd-sky)"/>
      <circle cx="930" cy="360" r="460" fill="url(#rd-sun)"/>
      <circle cx="930" cy="360" r="112" fill="#ffb070" opacity=".48" filter="url(#rd-blur)"/>
      <g fill="#f8d2a8" opacity=".32" filter="url(#rd-blur)">
        <ellipse cx="240" cy="228" rx="190" ry="28"/><ellipse cx="414" cy="300" rx="240" ry="24"/><ellipse cx="1100" cy="206" rx="200" ry="26"/>
      </g>
      <path d="M0 650 C160 590 290 640 430 600 C570 560 670 640 810 610 C930 584 1050 630 1280 560 L1280 830 L0 830Z" fill="#0b2329" opacity=".72"/>
      <path d="M0 740 C180 670 350 720 520 675 C690 630 850 705 1000 680 C1120 660 1210 678 1280 660 L1280 880 L0 880Z" fill="#061216" opacity=".9"/>
      <g fill="#fff" opacity=".075" filter="url(#rd-blur-s)">
        <rect x="150" y="200" width="46" height="30" rx="2" transform="rotate(-18 150 200)"/>
        <rect x="1010" y="170" width="38" height="26" rx="2" transform="rotate(22 1010 170)"/>
        <rect x="1150" y="390" width="30" height="20" rx="2" transform="rotate(-12 1150 390)"/>
        <rect x="80" y="420" width="36" height="24" rx="2" transform="rotate(14 80 420)"/>
      </g>
      <g fill="#ffcf99" opacity=".62">
        <circle cx="120" cy="130" r="1.6"/><circle cx="340" cy="90" r="1.2"/><circle cx="520" cy="180" r="1.4"/>
        <circle cx="820" cy="90" r="1.2"/><circle cx="1180" cy="310" r="1.5"/><circle cx="1100" cy="540" r="1.2"/><circle cx="160" cy="520" r="1.1"/>
      </g>
      <text x="46" y="872" font-size="310" font-weight="900" fill="rgba(255,255,255,.035)" style="font-family:'Noto Serif SC',serif">神</text>
      <path d="M0 842 C240 814 420 860 640 844 C860 828 1080 852 1280 822 L1280 1000 L0 1000Z" fill="url(#rd-table)"/>
      <path d="M0 842 C240 814 420 860 640 844 C860 828 1080 852 1280 822" fill="none" stroke="#ffbd8c" stroke-opacity=".24" stroke-width="2"/>
      <path d="M-90 0 L250 0 L760 1000 L340 1000Z" fill="url(#rd-ray)" opacity=".55"/>
    </svg>`;
  }

  function artShelf() {
    return `<svg class="scene-svg" viewBox="0 0 1280 1000" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
      <defs>
        <linearGradient id="sh-sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#061720"/><stop offset=".33" stop-color="#113b48"/>
          <stop offset=".58" stop-color="#4d7d7e"/><stop offset=".76" stop-color="#c9b78f"/>
          <stop offset=".84" stop-color="#3d3125"/><stop offset="1" stop-color="#080b0e"/>
        </linearGradient>
        <radialGradient id="sh-sun" cx=".5" cy=".5" r=".5">
          <stop offset="0" stop-color="#fff2d1" stop-opacity=".95"/><stop offset=".35" stop-color="#ffdca1" stop-opacity=".45"/>
          <stop offset="1" stop-color="#ffd18a" stop-opacity="0"/>
        </radialGradient>
        <linearGradient id="sh-table" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#776a56"/><stop offset=".18" stop-color="#393229"/><stop offset="1" stop-color="#07080a"/>
        </linearGradient>
        <linearGradient id="sh-ray" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stop-color="#fff2cf" stop-opacity=".26"/><stop offset=".65" stop-color="#fff2cf" stop-opacity=".04"/><stop offset="1" stop-color="#fff2cf" stop-opacity="0"/>
        </linearGradient>
        <filter id="sh-blur" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="22"/></filter>
        <filter id="sh-blur-s" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="7"/></filter>
      </defs>
      <rect width="1280" height="1000" fill="url(#sh-sky)"/>
      <circle cx="260" cy="330" r="430" fill="url(#sh-sun)"/>
      <g fill="#fff6e2" opacity=".34" filter="url(#sh-blur)">
        <ellipse cx="230" cy="270" rx="180" ry="42"/><ellipse cx="420" cy="332" rx="240" ry="36"/>
        <ellipse cx="1040" cy="222" rx="230" ry="52"/><ellipse cx="870" cy="300" rx="160" ry="28"/>
      </g>
      <g opacity=".5" fill="#fff3d7">
        <circle cx="670" cy="100" r="1.4"/><circle cx="900" cy="140" r="1.1"/><circle cx="1130" cy="90" r="1.3"/><circle cx="420" cy="70" r="1.2"/>
      </g>
      <g opacity=".7">
        <path d="M92 724 C132 648 190 606 262 606 C334 606 390 648 434 724Z" fill="#11363c"/>
        <path d="M214 606 C236 560 278 542 318 548 C302 570 290 592 286 616Z" fill="#16454a"/>
        <path d="M980 716 C1022 650 1072 620 1130 620 C1190 620 1240 650 1280 704 L1280 760 L960 760Z" fill="#0f3339"/>
        <path d="M1060 626 C1086 588 1118 574 1152 578 C1138 598 1130 614 1126 634Z" fill="#16454a"/>
      </g>
      <path d="M0 716 C180 654 350 706 520 664 C690 622 850 698 1000 670 C1120 648 1210 668 1280 648 L1280 870 L0 870Z" fill="#0a262d" opacity=".86"/>
      <path d="M0 788 C200 730 380 782 560 744 C740 706 900 768 1060 742 C1160 726 1230 734 1280 724 L1280 900 L0 900Z" fill="#06171c" opacity=".95"/>
      <path d="M-100 0 L170 0 L770 1000 L430 1000Z" fill="url(#sh-ray)" opacity=".65"/>
      <path d="M120 0 L230 0 L850 1000 L750 1000Z" fill="url(#sh-ray)" opacity=".32"/>
      <text x="930" y="860" font-size="300" font-weight="900" fill="rgba(255,255,255,.045)" style="font-family:'Noto Serif SC',serif">阅</text>
      <path d="M0 846 C220 814 420 856 640 838 C880 818 1080 848 1280 818 L1280 1000 L0 1000Z" fill="url(#sh-table)"/>
      <path d="M0 846 C220 814 420 856 640 838 C880 818 1080 848 1280 818" fill="none" stroke="#fff0c8" stroke-opacity=".32" stroke-width="2"/>
      <g fill="#fff2c6" opacity=".55" filter="url(#sh-blur-s)">
        <circle cx="132" cy="420" r="3"/><circle cx="210" cy="520" r="2"/><circle cx="1050" cy="420" r="2.4"/><circle cx="1160" cy="330" r="1.6"/>
      </g>
    </svg>`;
  }

  function artDiscover() {
    return `<svg class="scene-svg" viewBox="0 0 1280 1000" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
      <defs>
        <linearGradient id="di-sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#0b0504"/><stop offset=".32" stop-color="#2b1208"/>
          <stop offset=".62" stop-color="#7e3a0f"/><stop offset=".82" stop-color="#261008"/><stop offset="1" stop-color="#090504"/>
        </linearGradient>
        <radialGradient id="di-sun" cx=".5" cy=".5" r=".5">
          <stop offset="0" stop-color="#ffe9aa" stop-opacity=".95"/><stop offset=".24" stop-color="#ffc24f" stop-opacity=".76"/>
          <stop offset=".58" stop-color="#ff7b21" stop-opacity=".28"/><stop offset="1" stop-color="#ff5a16" stop-opacity="0"/>
        </radialGradient>
        <linearGradient id="di-table" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#49301a"/><stop offset=".2" stop-color="#22140b"/><stop offset="1" stop-color="#060403"/>
        </linearGradient>
        <linearGradient id="di-ray" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stop-color="#ffd88f" stop-opacity=".25"/><stop offset="1" stop-color="#ffd88f" stop-opacity="0"/>
        </linearGradient>
        <filter id="di-blur" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="20"/></filter>
      </defs>
      <rect width="1280" height="1000" fill="url(#di-sky)"/>
      <circle cx="860" cy="390" r="470" fill="url(#di-sun)"/>
      <circle cx="860" cy="390" r="150" fill="none" stroke="#ffe3a2" stroke-opacity=".34" stroke-width="2"/>
      <circle cx="860" cy="390" r="212" fill="none" stroke="#ffd37e" stroke-opacity=".18" stroke-width="1.5"/>
      <circle cx="860" cy="390" r="276" fill="none" stroke="#ffd37e" stroke-opacity=".12" stroke-width="1.2"/>
      <path d="M620 610 C600 430 710 300 860 300 C990 300 1090 390 1100 520 C1110 630 1010 740 880 748 C770 755 680 690 670 600 C662 530 710 480 780 476 C842 472 890 512 890 566 C890 610 858 640 820 638" fill="none" stroke="#ffda91" stroke-opacity=".18" stroke-width="34" stroke-linecap="round" filter="url(#di-blur)"/>
      <path d="M0 736 L142 606 L248 684 L392 566 L542 706 L694 616 L838 730 L990 624 L1120 712 L1280 636 L1280 880 L0 880Z" fill="#1c0c07" opacity=".92"/>
      <path d="M0 800 L180 704 L330 768 L502 690 L680 790 L858 710 L1030 788 L1190 718 L1280 744 L1280 900 L0 900Z" fill="#0b0604" opacity=".95"/>
      <g fill="#ffd071" opacity=".6">
        <circle cx="130" cy="130" r="1.8"/><circle cx="320" cy="200" r="1.2"/><circle cx="580" cy="110" r="1.5"/><circle cx="1020" cy="140" r="1.7"/>
        <circle cx="1180" cy="420" r="1.4"/><circle cx="170" cy="480" r="1.2"/><circle cx="460" cy="500" r="1.1"/>
      </g>
      <g fill="#ffb14d" opacity=".6" filter="url(#di-blur)">
        <circle cx="1040" cy="560" r="4"/><circle cx="280" cy="590" r="3"/><circle cx="1160" cy="250" r="3"/><circle cx="410" cy="340" r="2.4"/>
      </g>
      <text x="50" y="886" font-size="320" font-weight="900" fill="rgba(255,236,190,.05)" style="font-family:'Noto Serif SC',serif">神</text>
      <path d="M-90 0 L250 0 L730 1000 L330 1000Z" fill="url(#di-ray)" opacity=".5"/>
      <path d="M0 846 C220 812 420 858 640 838 C880 816 1080 850 1280 818 L1280 1000 L0 1000Z" fill="url(#di-table)"/>
      <path d="M0 846 C220 812 420 858 640 838 C880 816 1080 850 1280 818" fill="none" stroke="#ffd18a" stroke-opacity=".34" stroke-width="2"/>
    </svg>`;
  }

  function artMusic() {
    return `<svg class="scene-svg" viewBox="0 0 1280 1000" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
      <defs>
        <linearGradient id="mu-sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#05050f"/><stop offset=".36" stop-color="#160f26"/>
          <stop offset=".64" stop-color="#422035"/><stop offset=".82" stop-color="#1a0d18"/><stop offset="1" stop-color="#07050b"/>
        </linearGradient>
        <radialGradient id="mu-glow" cx=".5" cy=".5" r=".5">
          <stop offset="0" stop-color="#f6b47a" stop-opacity=".6"/><stop offset=".45" stop-color="#db6e8a" stop-opacity=".28"/><stop offset="1" stop-color="#8f4dff" stop-opacity="0"/>
        </radialGradient>
        <radialGradient id="mu-glow2" cx=".5" cy=".5" r=".5">
          <stop offset="0" stop-color="#8e7cff" stop-opacity=".40"/><stop offset="1" stop-color="#8e7cff" stop-opacity="0"/>
        </radialGradient>
        <linearGradient id="mu-floor" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#3b2030"/><stop offset=".24" stop-color="#1a101a"/><stop offset="1" stop-color="#06050a"/>
        </linearGradient>
        <linearGradient id="mu-beam" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#ffd8aa" stop-opacity=".22"/><stop offset="1" stop-color="#ffd8aa" stop-opacity="0"/>
        </linearGradient>
        <radialGradient id="mu-vinyl" cx=".5" cy=".5" r=".5">
          <stop offset="0" stop-color="#221a24"/><stop offset=".55" stop-color="#18131b"/><stop offset=".82" stop-color="#2b2028"/><stop offset="1" stop-color="#0c090f"/>
        </radialGradient>
        <filter id="mu-blur" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="24"/></filter>
        <filter id="mu-blur-s" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="8"/></filter>
      </defs>
      <rect width="1280" height="1000" fill="url(#mu-sky)"/>
      <circle cx="270" cy="330" r="420" fill="url(#mu-glow2)"/>
      <circle cx="930" cy="380" r="420" fill="url(#mu-glow)"/>
      <g opacity=".5">
        <circle cx="1010" cy="336" r="286" fill="url(#mu-vinyl)"/>
        <g fill="none" stroke="#ffe9d1" stroke-opacity=".1">
          <circle cx="1010" cy="336" r="262"/><circle cx="1010" cy="336" r="238"/><circle cx="1010" cy="336" r="214"/>
          <circle cx="1010" cy="336" r="190"/><circle cx="1010" cy="336" r="166"/><circle cx="1010" cy="336" r="142"/>
        </g>
        <circle cx="1010" cy="336" r="286" fill="none" stroke="#ffb47a" stroke-opacity=".25" stroke-width="5"/>
        <circle cx="1010" cy="336" r="82" fill="#c58b5c" fill-opacity=".12" stroke="#ffd19c" stroke-opacity=".34" stroke-width="2"/>
      </g>
      <g fill="#ffd9ae" opacity=".5" filter="url(#mu-blur-s)">
        <ellipse cx="250" cy="250" rx="190" ry="26"/><ellipse cx="1000" cy="208" rx="180" ry="22"/>
      </g>
      <path d="M0 752 C200 692 380 742 560 710 C740 678 900 742 1060 718 C1160 702 1230 710 1280 700 L1280 900 L0 900Z" fill="#0d0914" opacity=".86"/>
      <path d="M0 808 C220 760 420 806 640 780 C860 754 1060 794 1280 764 L1280 1000 L0 1000Z" fill="#05040a"/>
      <path d="M1248 0 L1280 0 L700 1000 L470 1000Z" fill="url(#mu-beam)" opacity=".75"/>
      <g fill="none" stroke="#ffd3b0" stroke-opacity=".18" stroke-width="2">
        <path d="M80 620 C160 560 160 460 100 400"/><path d="M122 672 C226 590 223 440 128 352"/>
        <path d="M168 720 C290 616 282 424 156 312"/>
      </g>
      <g fill="#ffd6b0" opacity=".6">
        <circle cx="160" cy="130" r="1.6"/><circle cx="430" cy="90" r="1.2"/><circle cx="700" cy="150" r="1.4"/><circle cx="1180" cy="140" r="1.3"/>
        <circle cx="1120" cy="520" r="1.5"/><circle cx="230" cy="520" r="1.1"/>
      </g>
      <text x="900" y="900" font-size="330" font-weight="900" fill="rgba(255,225,200,.045)" style="font-family:'Noto Serif SC',serif">晚</text>
      <path d="M0 842 C220 812 420 856 640 836 C860 816 1080 848 1280 820 L1280 1000 L0 1000Z" fill="url(#mu-floor)"/>
      <path d="M0 842 C220 812 420 856 640 836 C860 816 1080 848 1280 820" fill="none" stroke="#ffd0a2" stroke-opacity=".26" stroke-width="2"/>
    </svg>`;
  }

  const ART = { reading: artReading, shelf: artShelf, discover: artDiscover, music: artMusic };

  function render(sceneName, updateUrl) {
    const scene = RPDUO.SCENES[sceneName] || RPDUO.SCENES.reading;
    poster.dataset.scene = scene.name;
    const deviceMarkup = deviceMode === 'css'
      ? `<div id="device" class="rpduo-viewport"></div>`
      : `<img class="device-photo" src="assets/device/rpduo-${scene.name}.png" alt="RP DUO 双屏掌机">`;
    poster.innerHTML = `
      <div class="poster-bg"></div>
      <div class="poster-head">
        <div class="brand-row">
          <div class="app-mark">${RPDUO.appIcon()}</div>
          <div class="brand-copy"><b>阅读·DUO</b><span>Legado 双屏版</span></div>
          <div class="brand-pill"><i></i>RP DUO</div>
        </div>
        <div class="eyebrow"><i></i>${scene.eyebrow}</div>
        <h1>${scene.title}</h1>
        <p class="sub">${scene.sub}</p>
      </div>
      <div class="scene-card">
        <div class="scene-art">${ART[scene.name]()}</div>
        <div class="scene-shade"></div>
        <div class="scene-shadow"></div>
        ${deviceMarkup}
        <div class="scene-glass"></div>
      </div>
      <div class="feature-chips">
        ${scene.chips.map(([ic, label]) => `<span class="feature-chip">${RPDUO.icon(ic)}<b>${label}</b></span>`).join('')}
      </div>
      <div class="poster-note"><span>原生双屏</span><i></i><span>上屏阅读 · 下屏掌控</span><i></i><span>手柄优先</span></div>
      <footer class="poster-foot">
        <span>阅读·DUO · 原生双屏阅读器</span>
        <span>rpduo / Android</span>
      </footer>`;
    if (deviceMode === 'css') RPDUO.mount(document.getElementById('device'), scene.name);
    tabs.querySelectorAll('button').forEach((b) => {
      b.classList.toggle('on', b.dataset.scene === scene.name);
    });
    if (deviceToggle) {
      deviceToggle.textContent = deviceMode === 'css' ? '当前：H5 绘制' : '当前：官方底图';
      deviceToggle.classList.toggle('on', deviceMode === 'css');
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
    fitPreview();
  }

  function fitPreview() {
    if (isExport || !scaleWrap) return;
    const padTop = 96;
    const availableW = innerWidth - 48;
    const availableH = innerHeight - padTop - 32;
    const s = Math.min(availableW / 1440, availableH / 1800);
    scaleWrap.style.width = `${1440 * s}px`;
    scaleWrap.style.height = `${1800 * s}px`;
    poster.style.transform = `scale(${s})`;
  }

  if (tabs) {
    tabs.innerHTML = ORDER.map((key) => `<button type="button" data-scene="${key}">${RPDUO.SCENES[key].label}</button>`).join('');
    tabs.addEventListener('click', (e) => {
      const btn = e.target.closest('button[data-scene]');
      if (btn) render(btn.dataset.scene, true);
    });
  }
  if (deviceToggle) {
    deviceToggle.addEventListener('click', () => {
      deviceMode = deviceMode === 'css' ? 'real' : 'css';
      render(poster.dataset.scene || initial, true);
    });
  }
  if (isExport) document.body.classList.add('export');
  addEventListener('resize', fitPreview);

  render(initial, false);
  document.fonts.ready.then(async () => {
    if (deviceMode === 'real') {
      const photo = poster.querySelector('.device-photo');
      if (photo && photo.decode) {
        try { await photo.decode(); } catch (err) { /* image can still paint */ }
      }
    }
    fitPreview();
    document.documentElement.dataset.ready = '1';
  });
})();
