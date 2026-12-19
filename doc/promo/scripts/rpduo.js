/* RP DUO H5 renderer: device shell + app screens.
 * No dependencies. Everything is plain HTML, CSS and inline SVG so the same
 * source renders both the interactive H5 viewer and the exported promo images.
 */
(function (global) {
  'use strict';

  let uid = 0;
  const nid = (prefix) => `${prefix}${++uid}`;

  /* ------------------------------------------------------------------ */
  /* Icons                                                              */
  /* ------------------------------------------------------------------ */

  const ICONS = {
    book: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H20v15H6.5A2.5 2.5 0 0 0 4 20.5z"/><path d="M4 5.5v15M8 7h8M8 10.5h5"/></svg>',
    discover: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="m15.5 8.5-2 5-5 2 2-5z"/></svg>',
    subscribe: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M6 4h12v17l-6-4-6 4z"/><path d="M9 8h6"/></svg>',
    manage: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="4" width="6" height="6" rx="1.5"/><rect x="14" y="4" width="6" height="6" rx="1.5"/><rect x="4" y="14" width="6" height="6" rx="1.5"/><rect x="14" y="14" width="6" height="6" rx="1.5"/></svg>',
    settings: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .34 1.88l.06.06-2.83 2.83-.06-.06a1.7 1.7 0 0 0-1.88-.34 1.7 1.7 0 0 0-1.03 1.56V21h-4v-.09A1.7 1.7 0 0 0 8.94 19.4a1.7 1.7 0 0 0-1.88.34l-.06.06-2.83-2.83.06-.06A1.7 1.7 0 0 0 4.6 15a1.7 1.7 0 0 0-1.56-1.03H3v-4h.09A1.7 1.7 0 0 0 4.6 8.94a1.7 1.7 0 0 0-.34-1.88l-.06-.06 2.83-2.83.06.06a1.7 1.7 0 0 0 1.88.34A1.7 1.7 0 0 0 10 3.09V3h4v.09a1.7 1.7 0 0 0 1.03 1.56 1.7 1.7 0 0 0 1.88-.34l.06-.06 2.83 2.83-.06.06a1.7 1.7 0 0 0-.34 1.88A1.7 1.7 0 0 0 20.91 10H21v4h-.09A1.7 1.7 0 0 0 19.4 15z"/></svg>',
    search: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"><circle cx="10.5" cy="10.5" r="6.5"/><path d="m15.5 15.5 4.5 4.5"/></svg>',
    check: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="m5 12.5 4.5 4.5L19 7"/></svg>',
    list: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round"><path d="M4 6h16M4 12h16M4 18h16"/></svg>',
    headphones: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 14v-2a8 8 0 0 1 16 0v2"/><rect x="3" y="13" width="4" height="7" rx="2"/><rect x="17" y="13" width="4" height="7" rx="2"/></svg>',
    aa: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="m2.5 18 4.2-11 4.2 11M4 14.2h5.5"/><path d="M14.5 18h7M14.7 14.6c.5-2 1.6-3.2 3.4-3.2 2.1 0 3.4 1.3 3.4 3.6V18M21.3 14.9c-1.2-.4-2.6-.4-3.7.2-1.2.6-1.7 2.8.5 2.8 1.3 0 2.4-.7 3.2-1.9"/></svg>',
    bars: '<svg viewBox="0 0 24 24" fill="currentColor"><rect x="4" y="10" width="3" height="9" rx="1.5"/><rect x="9.5" y="6" width="3" height="13" rx="1.5"/><rect x="15" y="12" width="3" height="7" rx="1.5"/><rect x="20" y="8" width="3" height="11" rx="1.5"/></svg>',
    back: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 12H5M11 6l-6 6 6 6"/></svg>',
    pause: '<svg viewBox="0 0 24 24" fill="currentColor"><rect x="6.5" y="4.5" width="3.8" height="15" rx="1.2"/><rect x="13.7" y="4.5" width="3.8" height="15" rx="1.2"/></svg>',
    grid: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"><rect x="4" y="4" width="16" height="16" rx="3"/><path d="M4 12h16M12 4v16"/></svg>',
    down: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 4v15M6 13l6 6 6-6"/></svg>',
    touch: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 11V6a2 2 0 1 1 4 0v7"/><path d="M13 10.5a2 2 0 0 1 4 0v1.2a2 2 0 0 1 3.4 1.4V17c0 3-2.3 5-5.4 5h-1.8c-2.2 0-3.6-.9-4.8-2.7L5 14.8a1.8 1.8 0 0 1 2.8-2.1L9 14"/></svg>',
    screens: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="9" rx="2"/><rect x="6" y="15" width="12" height="6" rx="2"/></svg>',
    bookOpen: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 6.5C10 5 7.5 4.5 4.5 5v13c3-.5 5.5 0 7.5 1.5 2-1.5 4.5-2 7.5-1.5V5c-3-.5-5.5 0-7.5 1.5z"/><path d="M12 6.5v13"/></svg>',
    vinyl: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="4.5"/><circle cx="12" cy="12" r="1.2" fill="currentColor"/></svg>',
    controller: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M7 8h10a4.5 4.5 0 0 1 4.3 5.8l-.8 2.9a2.7 2.7 0 0 1-4.5 1L14.3 16H9.7L8 17.7a2.7 2.7 0 0 1-4.5-1l-.8-2.9A4.5 4.5 0 0 1 7 8z"/><path d="M8 11v4M6 13h4M15.5 12h.01M18 14h.01"/></svg>',
  };

  function icon(name, cls = '') {
    return `<span class="ic${cls ? ' ' + cls : ''}">${ICONS[name] || ''}</span>`;
  }

  /* ------------------------------------------------------------------ */
  /* Covers                                                             */
  /* ------------------------------------------------------------------ */

  const BOOKS = {
    chishen: {
      title: '序列：吃神者', coverTitle: ['吃神者'], seal: '序列',
      author: '不要大脑要小脑', style: 'monster',
      c1: '#123f3d', c2: '#031011', accent: '#ff5a45', ink: '#f8f4ea',
    },
    shentong: {
      title: '神通者', coverTitle: ['神通者'], seal: '新书',
      author: '天蚕土豆', style: 'flame',
      c1: '#4a210a', c2: '#080201', accent: '#ffb13b', ink: '#fff6df',
    },
    shiri: {
      title: '十日终焉', coverTitle: ['十日终焉'], seal: '悬疑',
      author: '杀虫队队员', style: 'clock',
      c1: '#7a1914', c2: '#190404', accent: '#ffe9d9', ink: '#fff8f1',
    },
    yiyi: {
      title: '带着一亿现金重生了', coverTitle: ['带着一亿', '现金重生了'], seal: '都市',
      author: '三九音域', style: 'city',
      c1: '#70c9e6', c2: '#225b85', accent: '#ffe277', ink: '#ffffff',
    },
    wufu: {
      title: '你一个武夫，谁教你练剑的', coverTitle: ['你一个武夫', '谁教你练剑的'], seal: '玄幻',
      author: '芝士雪豹', style: 'blade',
      c1: '#1d2f5e', c2: '#050912', accent: '#84d2ff', ink: '#eef8ff',
    },
    shuangxiu: {
      title: '双修就变强，苦练不如双修', coverTitle: ['双修就变强', '苦练不如双修'], seal: '仙侠',
      author: '山水墨色图', style: 'bamboo', light: true,
      c1: '#e8e8dd', c2: '#b8c7b6', accent: '#315a43', ink: '#1f3527',
    },
    guimi: {
      title: '诡秘之主', coverTitle: ['诡秘之主'], seal: '克苏鲁',
      author: '爱潜水的乌贼', style: 'tarot',
      c1: '#31185e', c2: '#0a0520', accent: '#c9a6ff', ink: '#f3edff',
    },
    fanren: {
      title: '凡人修仙传', coverTitle: ['凡人', '修仙传'], seal: '修仙',
      author: '忘语', style: 'mountain',
      c1: '#1e5d48', c2: '#051714', accent: '#b9f4d5', ink: '#edfff7',
    },
    santi: {
      title: '三体', coverTitle: ['三体'], seal: '科幻',
      author: '刘慈欣', style: 'orbit',
      c1: '#0f2e5c', c2: '#020610', accent: '#7fc8ff', ink: '#edf7ff',
    },
    huozhe: {
      title: '活着', coverTitle: ['活着'], seal: '文学',
      author: '余华', style: 'field',
      c1: '#7a431e', c2: '#1a0b04', accent: '#ffd07a', ink: '#fff3e1',
    },
    maoshan: {
      title: '茅山鬼术', coverTitle: ['茅山', '鬼术'], seal: '灵异',
      author: '湘西鬼王', style: 'talisman',
      c1: '#1d4a14', c2: '#040a03', accent: '#d7ff5e', ink: '#f5ffd8',
    },
    longzu: {
      title: '龙族：终无遗憾的结局', coverTitle: ['龙族'], seal: '幻想',
      author: '江南', style: 'dragon',
      c1: '#751717', c2: '#140303', accent: '#ffb37b', ink: '#fff1e6',
    },
    bushi: {
      title: '不是道友？你又悟了', coverTitle: ['不是道友？', '你又悟了'], seal: '搞笑',
      author: 'C8', style: 'ink', light: true,
      c1: '#e2e3dd', c2: '#9ea59e', accent: '#222623', ink: '#171a18',
    },
    piniang: {
      title: '皮囊', coverTitle: ['皮囊'], seal: '散文',
      author: '蔡崇达', style: 'face', light: true,
      c1: '#d8c2a3', c2: '#6f5b46', accent: '#2c4356', ink: '#241c15',
    },
    gaosan: {
      title: '让你读高三，你把志愿全填了', coverTitle: ['让你读高三', '你把志愿全填了'], seal: '校园',
      author: '高山我梦', style: 'window', light: true,
      c1: '#c9e8ff', c2: '#5e98c2', accent: '#25496b', ink: '#12334f',
    },
    meici: {
      title: '每次死亡，觉醒一次', coverTitle: ['每次死亡', '觉醒一次'], seal: '无限',
      author: '我以我歌', style: 'skull',
      c1: '#321b52', c2: '#080411', accent: '#b58bff', ink: '#f1e9ff',
    },
    lunyi: {
      title: '都玩轮椅号了，还要什么操作', coverTitle: ['都玩轮椅号了'], seal: '游戏',
      author: '闲来无事', style: 'moon',
      c1: '#16305e', c2: '#040914', accent: '#ffd36b', ink: '#eef5ff',
    },
    huomai: {
      title: '被活埋那天', coverTitle: ['被活埋那天'], seal: '悬疑',
      author: '十三', style: 'dust',
      c1: '#6d4a1d', c2: '#110c04', accent: '#ffcf75', ink: '#fff5df',
    },
  };

  function coverMotif(style, u, b) {
    const id = (p) => `${p}${u}`;
    const A = b.accent;
    const sun = `url(#${id('sun')})`;
    switch (style) {
      case 'monster':
        return `
          <circle cx="148" cy="54" r="48" fill="${sun}" opacity=".7"/>
          <g opacity=".96">
            <path d="M54 108 C38 94 30 76 33 54 C44 71 55 85 72 94Z" fill="#020809"/>
            <path d="M152 93 C171 80 184 60 187 38 C173 56 160 73 146 84Z" fill="#020809"/>
            <path d="M34 131 C46 96 64 70 92 62 L95 36 L105 55 L117 30 L125 62 C152 67 169 96 182 138 C163 147 148 166 139 201 L84 201 C78 167 64 149 34 131 Z" fill="#020809"/>
            <path d="M82 95 L101 101" stroke="${A}" stroke-width="5" fill="none" stroke-linecap="round"/>
            <path d="M112 94 L131 100" stroke="${A}" stroke-width="5" fill="none" stroke-linecap="round"/>
            <circle cx="92" cy="98" r="2.2" fill="#ffd2a6"/><circle cx="121" cy="97" r="2.2" fill="#ffd2a6"/>
            <path d="M88 139 L98 132 L107 145 L117 133 L127 141" stroke="#020809" stroke-width="4" fill="none" stroke-linejoin="round"/>
            <path d="M70 152 C60 166 54 184 52 201 M79 158 C72 174 68 188 66 201 M130 152 C140 168 146 184 148 201 M121 157 C128 173 132 188 134 201" stroke="#020809" stroke-width="5" stroke-linecap="round" fill="none"/>
            <path d="M97 202 Q114 184 131 202Z" fill="#020809"/>
          </g>
          <circle cx="114" cy="192" r="5" fill="#020809"/>
          <path d="M106 198 h16 l4 17 h-8 l-2 16 h-6 l-2-16 h-8z" fill="#020809"/>
          <g fill="${A}" opacity=".88">
            <circle cx="35" cy="202" r="3"/><circle cx="52" cy="214" r="2"/><circle cx="166" cy="206" r="2.5"/><circle cx="148" cy="221" r="1.8"/>
          </g>`;
      case 'flame':
        return `
          <circle cx="130" cy="91" r="72" fill="${sun}" opacity=".9"/>
          <circle cx="130" cy="91" r="47" fill="none" stroke="${A}" stroke-width="7" opacity=".92"/>
          <path d="M62 132 C83 62 142 45 169 84 C187 112 167 155 132 158 C104 161 89 132 108 113 C123 98 147 107 145 128" fill="none" stroke="#ffe6b0" stroke-width="6" stroke-linecap="round" opacity=".96"/>
          <path d="M74 154 C100 129 139 155 161 120 C155 155 133 171 104 167 C90 165 80 161 74 154 Z" fill="#ff6a2b" opacity=".55"/>
          <g fill="#ffe7b2">
            <circle cx="54" cy="86" r="1.6"/><circle cx="72" cy="54" r="1.2"/><circle cx="178" cy="166" r="1.8"/><circle cx="159" cy="195" r="1.2"/><circle cx="48" cy="170" r="1.4"/>
          </g>`;
      case 'clock':
        return `
          <circle cx="132" cy="112" r="68" fill="#130303" opacity=".55"/>
          <circle cx="132" cy="112" r="64" fill="none" stroke="${b.ink}" stroke-width="11" opacity=".93"/>
          <path d="M132 74v40l26 17" stroke="${b.ink}" stroke-width="7" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
          <path d="M42 188 C74 152 116 180 152 146 C172 128 186 122 200 116" stroke="#ffb7a2" stroke-width="3" fill="none" opacity=".5"/>
          <path d="M28 62 C62 34 92 32 119 44" stroke="#ffd9c7" stroke-width="2" fill="none" opacity=".35"/>`;
      case 'city':
        return `
          <circle cx="154" cy="59" r="35" fill="#fff5c9" opacity=".65"/>
          <g fill="#123a53" opacity=".78">
            <rect x="18" y="122" width="26" height="66" rx="2"/><rect x="52" y="100" width="22" height="88" rx="2"/>
            <rect x="82" y="132" width="30" height="56" rx="2"/><rect x="120" y="114" width="20" height="74" rx="2"/>
            <rect x="148" y="138" width="30" height="50" rx="2"/>
          </g>
          <g fill="#14283a">
            <circle cx="97" cy="186" r="11"/><path d="M80 227v-29c0-9 8-16 17-16s17 7 17 16v29z"/>
            <circle cx="132" cy="195" r="9"/><path d="M118 236v-26c0-8 6-14 14-14s14 6 14 14v26z"/>
          </g>
          <path d="M0 230 C52 206 124 210 200 222 L200 290 L0 290Z" fill="#17384d" opacity=".7"/>`;
      case 'blade':
        return `
          <circle cx="146" cy="68" r="42" fill="${sun}" opacity=".65"/>
          <path d="M42 193 L164 45" stroke="${A}" stroke-width="7" stroke-linecap="round"/>
          <path d="M42 193 L82 179 L68 165 Z" fill="#d8edff"/>
          <path d="M123 92 L159 119 M148 62 L176 86" stroke="#8cd5ff" stroke-width="2" stroke-linecap="round" opacity=".55"/>
          <path d="M28 220 C72 184 122 205 173 174 C155 212 122 240 84 238 C58 237 40 231 28 220Z" fill="#0a1326" opacity=".85"/>`;
      case 'bamboo':
        return `
          <g stroke="${b.accent}" fill="none" opacity=".55">
            <path d="M128 20 C126 78 130 138 128 200" stroke-width="7"/>
            <path d="M157 34 C155 86 159 135 156 185" stroke-width="4"/>
            <path d="M99 58 C97 108 101 152 100 190" stroke-width="3"/>
            <path d="M126 68 C148 58 166 58 182 66 M127 110 C104 96 88 94 72 98 M130 140 C150 130 166 131 181 138 M157 80 C142 70 130 66 118 68" stroke-width="2.2"/>
          </g>
          <g fill="#fff" opacity=".45"><circle cx="40" cy="62" r="22"/><circle cx="66" cy="46" r="16"/></g>`;
      case 'tarot':
        return `
          <g fill="none" stroke="${b.accent}">
            <circle cx="131" cy="100" r="60" stroke-width="2" opacity=".65"/>
            <circle cx="131" cy="100" r="43" stroke-width="1.2" opacity=".55"/>
            <path d="M131 28 L156 100 L131 172 L106 100 Z" stroke-width="1.5" opacity=".6"/>
            <path d="M59 100 H203 M131 28 V172" stroke-width="1" opacity=".35"/>
          </g>
          <circle cx="131" cy="100" r="17" fill="${b.accent}" opacity=".36"/>
          <g fill="#f7f1ff">
            <circle cx="43" cy="45" r="1.6"/><circle cx="76" cy="32" r="1.2"/><circle cx="179" cy="58" r="1.4"/><circle cx="188" cy="136" r="1.2"/><circle cx="29" cy="118" r="1.3"/>
          </g>`;
      case 'mountain':
        return `
          <circle cx="147" cy="63" r="35" fill="${sun}" opacity=".8"/>
          <path d="M0 208 L52 134 L90 172 L123 106 L162 164 L200 124 L200 290 L0 290Z" fill="#0a2922" opacity=".85"/>
          <path d="M0 234 L44 186 L82 216 L124 158 L168 216 L200 182 L200 290 L0 290Z" fill="#04120f" opacity=".92"/>
          <g fill="none" stroke="#d1fbe7" opacity=".35">
            <path d="M24 188 C70 170 112 184 150 164" stroke-width="2"/>
            <path d="M80 206 C116 191 150 196 184 184" stroke-width="1.4"/>
          </g>
          <circle cx="64" cy="54" r="18" fill="#ffffff" opacity=".08"/>
          <circle cx="54" cy="47" r="14" fill="#ffffff" opacity=".08"/>`;
      case 'orbit':
        return `
          <circle cx="110" cy="112" r="56" fill="url(#${id('r')})"/>
          <circle cx="112" cy="112" r="37" fill="#163f76" opacity=".85"/>
          <circle cx="112" cy="112" r="37" fill="none" stroke="${b.accent}" stroke-width="1.5" opacity=".55"/>
          <ellipse cx="112" cy="112" rx="84" ry="27" fill="none" stroke="${b.accent}" stroke-width="1.6" opacity=".55" transform="rotate(-24 112 112)"/>
          <ellipse cx="112" cy="112" rx="78" ry="22" fill="none" stroke="#b5dcff" stroke-width="1" opacity=".35" transform="rotate(28 112 112)"/>
          <g fill="#e8f6ff">
            <circle cx="36" cy="38" r="1.5"/><circle cx="172" cy="44" r="1.1"/><circle cx="184" cy="128" r="1.3"/><circle cx="48" cy="156" r="1.1"/><circle cx="150" cy="172" r="1.5"/><circle cx="82" cy="26" r="1"/>
          </g>`;
      case 'field':
        return `
          <circle cx="144" cy="70" r="42" fill="${sun}" opacity=".9"/>
          <path d="M0 170 C50 150 100 158 146 146 C174 139 190 140 200 136 L200 290 L0 290Z" fill="#2a1308" opacity=".85"/>
          <g fill="none" stroke="#ffd791" opacity=".45">
            <path d="M16 200 C64 184 112 188 158 174" stroke-width="2"/>
            <path d="M34 221 C80 203 126 209 174 194" stroke-width="1.6"/>
            <path d="M0 243 C52 225 100 231 148 216 C172 209 190 209 200 207" stroke-width="1.4"/>
          </g>
          <g fill="#1b0c05" opacity=".9">
            <ellipse cx="54" cy="214" rx="3.5" ry="14"/><ellipse cx="63" cy="212" rx="3" ry="11"/><ellipse cx="74" cy="216" rx="3.5" ry="13"/>
          </g>`;
      case 'talisman':
        return `
          <circle cx="136" cy="98" r="66" fill="${sun}" opacity=".35"/>
          <g transform="rotate(-4 115 115)">
            <rect x="86" y="42" width="60" height="128" rx="3" fill="#e8d38c" opacity=".92"/>
            <path d="M98 60h36M116 52v108M102 82c9 8 19 8 28 0M102 102c9 8 19 8 28 0M102 122c9 8 19 8 28 0M104 150h24" stroke="#8e1f1c" stroke-width="3" fill="none" stroke-linecap="round"/>
            <circle cx="116" cy="34" r="4" fill="none" stroke="#b6dc4c" stroke-width="2"/>
          </g>
          <g fill="#d7ff5e" opacity=".55">
            <circle cx="38" cy="54" r="1.4"/><circle cx="166" cy="72" r="1.2"/><circle cx="44" cy="164" r="1.3"/><circle cx="168" cy="178" r="1.5"/>
          </g>`;
      case 'dragon':
        return `
          <circle cx="134" cy="92" r="66" fill="${sun}" opacity=".55"/>
          <path d="M60 160 C86 88 146 56 172 96 C194 131 152 178 120 155 C97 138 106 103 132 100 C153 98 163 119 149 133" fill="none" stroke="${b.accent}" stroke-width="7" stroke-linecap="round" opacity=".9"/>
          <path d="M72 166 C98 110 144 82 166 106" fill="none" stroke="#ffe1c6" stroke-width="2" stroke-linecap="round" opacity=".55"/>
          <path d="M56 178 C94 150 136 164 164 142" fill="none" stroke="#a93422" stroke-width="5" opacity=".5" stroke-linecap="round"/>
          <g fill="#ffbf8b" opacity=".8"><circle cx="42" cy="52" r="1.7"/><circle cx="170" cy="48" r="1.3"/><circle cx="178" cy="162" r="1.4"/></g>`;
      case 'ink':
        return `
          <g fill="none" stroke="#222624" opacity=".78">
            <path d="M40 118 C34 66 80 28 128 34 C176 40 194 86 172 130 C154 166 108 184 72 164 C46 150 42 132 40 118Z" stroke-width="13" stroke-linecap="round"/>
            <path d="M52 136 C76 158 111 160 140 144 C160 133 173 113 178 92" stroke-width="5" stroke-linecap="round" opacity=".45"/>
          </g>
          <path d="M74 182 C82 162 98 154 114 154 C124 154 130 160 133 170 L140 205 L72 205Z" fill="#1d211f" opacity=".75"/>
          <circle cx="104" cy="142" r="10" fill="#1d211f" opacity=".8"/>`;
      case 'face':
        return `
          <circle cx="128" cy="95" r="58" fill="#f3e2c8" opacity=".55"/>
          <path d="M80 180 C74 130 96 70 140 62 C172 56 192 82 184 114 C177 142 150 158 124 162 L112 205 L68 205Z" fill="#2d4354" opacity=".62"/>
          <path d="M114 84 C126 78 140 81 148 92" fill="none" stroke="#f4e3ca" stroke-width="4" stroke-linecap="round" opacity=".75"/>
          <path d="M128 112 C138 117 148 116 157 108" fill="none" stroke="#f4e3ca" stroke-width="3" stroke-linecap="round" opacity=".55"/>
          <path d="M46 216 C78 194 118 198 154 214 C168 220 184 224 200 222" fill="none" stroke="#2c4356" stroke-width="2" opacity=".55"/>`;
      case 'window':
        return `
          <g opacity=".7">
            <rect x="52" y="46" width="116" height="150" rx="4" fill="#e6f4ff"/>
            <rect x="52" y="46" width="116" height="150" rx="4" fill="none" stroke="#244e73" stroke-width="6"/>
            <path d="M110 48v146M54 118h112" stroke="#244e73" stroke-width="5"/>
            <path d="M40 210 C70 192 118 190 160 202 L200 216 L200 242 L28 242Z" fill="#2c5d86" opacity=".65"/>
          </g>
          <path d="M20 230 L200 112 L200 135 L50 250Z" fill="#ffffff" opacity=".22"/>`;
      case 'skull':
        return `
          <circle cx="132" cy="104" r="66" fill="${sun}" opacity=".4"/>
          <g fill="#efe6ff" opacity=".9">
            <path d="M88 98 C88 62 110 42 138 42 C168 42 188 66 188 98 C188 117 180 131 166 140 L166 167 L110 167 L110 140 C95 130 88 116 88 98Z"/>
            <circle cx="117" cy="99" r="13" fill="#2a1746"/><circle cx="157" cy="99" r="13" fill="#2a1746"/>
            <path d="M133 116l-5 12h10z" fill="#2a1746"/>
            <path d="M120 150v30M131 150v30M142 150v30M153 150v30" stroke="#2a1746" stroke-width="4"/>
          </g>
          <path d="M58 194 C88 170 118 184 142 172 C160 164 178 162 200 166" fill="none" stroke="${b.accent}" stroke-width="2" opacity=".5"/>`;
      case 'moon':
        return `
          <circle cx="140" cy="83" r="49" fill="#ffe1a1" opacity=".9"/>
          <circle cx="123" cy="70" r="46" fill="#0d1b36"/>
          <path d="M30 208 C68 170 118 186 156 156 C176 140 190 132 200 130 L200 290 L0 290 L0 240Z" fill="#07112a" opacity=".85"/>
          <g stroke="#d6e6ff" opacity=".35">
            <path d="M28 74l3 8 8 3-8 3-3 8-3-8-8-3 8-3z" fill="#d6e6ff" stroke="none"/>
            <circle cx="178" cy="42" r="1.4" fill="#d6e6ff" stroke="none"/>
            <circle cx="188" cy="152" r="1.2" fill="#d6e6ff" stroke="none"/>
            <circle cx="62" cy="52" r="1" fill="#d6e6ff" stroke="none"/>
          </g>`;
      case 'dust':
        return `
          <circle cx="143" cy="76" r="48" fill="${sun}" opacity=".8"/>
          <path d="M0 182 C52 150 100 176 144 150 C170 136 188 138 200 134 L200 290 L0 290Z" fill="#2a1b09" opacity=".86"/>
          <g fill="none" stroke="#ffd58d" opacity=".45" stroke-linecap="round">
            <path d="M28 88 C74 74 110 82 146 66" stroke-width="2"/>
            <path d="M42 112 C82 98 118 106 158 88" stroke-width="1.4"/>
            <path d="M12 132 C60 118 102 126 144 108" stroke-width="1.1"/>
          </g>
          <g fill="#ffd58d" opacity=".6">
            <circle cx="66" cy="146" r="1.6"/><circle cx="92" cy="122" r="1.1"/><circle cx="156" cy="128" r="1.5"/><circle cx="180" cy="102" r="1"/>
          </g>`;
      default:
        return '';
    }
  }

  function coverSVG(key, cls = '') {
    const b = BOOKS[key] || BOOKS.chishen;
    const u = ++uid;
    const id = (p) => `${p}${u}`;
    const light = !!b.light;
    const titleColor = light ? b.ink : '#ffffff';
    const authorColor = light ? 'rgba(23,23,20,.68)' : 'rgba(255,255,255,.78)';
    const scrim = light
      ? `<linearGradient id="${id('sc')}" x1="0" y1="0" x2="0" y2="1"><stop offset=".46" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#fff" stop-opacity=".36"/></linearGradient>`
      : `<linearGradient id="${id('sc')}" x1="0" y1="0" x2="0" y2="1"><stop offset=".38" stop-color="#000" stop-opacity="0"/><stop offset=".72" stop-color="#000" stop-opacity=".3"/><stop offset="1" stop-color="#000" stop-opacity=".74"/></linearGradient>`;
    const lines = b.coverTitle || [b.title];
    const maxLen = Math.max(...lines.map((l) => l.length), 1);
    const size = Math.min(lines.length === 1 ? 46 : 34, Math.floor(166 / (maxLen * 1.02)));
    const lineHeight = Math.round(size * 1.08);
    const lastBaseline = lines.length === 1 ? 240 : 250;
    const firstBaseline = lastBaseline - (lines.length - 1) * lineHeight;
    const title = lines.map((line, i) =>
      `<text x="16" y="${firstBaseline + i * lineHeight}" font-size="${size}" font-weight="900" fill="${titleColor}" style="font-family:'Noto Serif SC','Songti SC',serif;letter-spacing:.01em">${line}</text>`
    ).join('');
    const seal = b.seal
      ? `<rect x="14" y="14" width="${Math.max(38, b.seal.length * 16 + 14)}" height="24" rx="4" fill="${light ? '#1c211d' : b.accent}" opacity=".95"/>
         <text x="${14 + Math.max(38, b.seal.length * 16 + 14) / 2}" y="31" text-anchor="middle" font-size="12" font-weight="700" fill="${light ? '#f7f3e8' : (light ? '#111' : '#140b09')}" style="font-family:'Noto Sans SC',sans-serif">${b.seal}</text>`
      : '';
    return `<svg class="cover-svg${cls ? ' ' + cls : ''}" viewBox="0 0 200 290" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
      <defs>
        <linearGradient id="${id('bg')}" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stop-color="${b.c1}"/><stop offset="1" stop-color="${b.c2}"/>
        </linearGradient>
        <radialGradient id="${id('r')}" cx=".22" cy=".14" r=".92">
          <stop offset="0" stop-color="${b.accent}" stop-opacity=".45"/><stop offset="1" stop-color="${b.accent}" stop-opacity="0"/>
        </radialGradient>
        <radialGradient id="${id('sun')}" cx=".5" cy=".5" r=".5">
          <stop offset="0" stop-color="${b.accent}" stop-opacity=".95"/><stop offset=".55" stop-color="${b.accent}" stop-opacity=".5"/><stop offset="1" stop-color="${b.accent}" stop-opacity="0"/>
        </radialGradient>
        ${scrim}
      </defs>
      <rect width="200" height="290" fill="url(#${id('bg')})"/>
      <rect width="200" height="290" fill="url(#${id('r')})"/>
      ${coverMotif(b.style, u, b)}
      <rect y="118" width="200" height="172" fill="url(#${id('sc')})"/>
      ${seal}
      ${title}
      <text x="16" y="277" font-size="10.5" font-weight="500" fill="${authorColor}" style="font-family:'Noto Sans SC',sans-serif;letter-spacing:.02em">${b.author}</text>
    </svg>`;
  }

  function albumSVG() {
    const u = ++uid;
    const id = (p) => `${p}${u}`;
    return `<svg class="album-svg" viewBox="0 0 260 260" preserveAspectRatio="xMidYMid slice" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
      <defs>
        <linearGradient id="${id('bg')}" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stop-color="#58656f"/><stop offset=".45" stop-color="#29333c"/><stop offset="1" stop-color="#0e1218"/>
        </linearGradient>
        <radialGradient id="${id('glow')}" cx=".76" cy=".2" r=".62">
          <stop offset="0" stop-color="#f3e4c9" stop-opacity=".65"/><stop offset=".55" stop-color="#c4b39f" stop-opacity=".16"/><stop offset="1" stop-color="#000" stop-opacity="0"/>
        </radialGradient>
        <linearGradient id="${id('fg')}" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="#0a0e14" stop-opacity="0"/><stop offset="1" stop-color="#06080c" stop-opacity=".92"/>
        </linearGradient>
      </defs>
      <rect width="260" height="260" fill="url(#${id('bg')})"/>
      <rect width="260" height="260" fill="url(#${id('glow')})"/>
      <circle cx="191" cy="68" r="33" fill="#f4e7d2" opacity=".65"/>
      <circle cx="203" cy="58" r="31" fill="#4e5a63" opacity=".55"/>
      <path d="M0 185 C48 154 96 166 137 150 C180 134 210 142 260 122 L260 260 L0 260Z" fill="#0b0f16" opacity=".72"/>
      <path d="M0 208 C56 180 98 190 142 176 C184 162 222 170 260 154 L260 260 L0 260Z" fill="#080b11" opacity=".8"/>
      <path d="M166 235 C164 197 176 178 197 168 C191 150 195 129 212 121 C228 113 244 122 246 139 C248 153 240 163 229 169 C248 176 259 198 260 235Z" fill="#070a0f" opacity=".88"/>
      <path d="M206 122 C214 116 228 114 240 121 C234 110 222 106 211 110 C203 113 202 119 206 122Z" fill="#070a0f" opacity=".88"/>
      <rect y="120" width="260" height="140" fill="url(#${id('fg')})"/>
      <text x="22" y="199" font-size="58" font-weight="900" fill="#fff" style="font-family:'Noto Serif SC','Songti SC',serif;letter-spacing:.06em">晚安</text>
      <text x="25" y="225" font-size="15" font-weight="600" fill="rgba(255,255,255,.9)" style="font-family:'Noto Sans SC',sans-serif;letter-spacing:.12em">颜人中</text>
      <text x="25" y="243" font-size="7.5" font-weight="500" fill="rgba(255,255,255,.45)" style="font-family:'Noto Sans SC',sans-serif;letter-spacing:.3em">GOOD NIGHT</text>
    </svg>`;
  }

  function appIcon() {
    const u = ++uid;
    const id = (p) => `${p}${u}`;
    return `<svg viewBox="0 0 64 64" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
      <defs>
        <linearGradient id="${id('g')}" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stop-color="#ff8a3d"/><stop offset=".55" stop-color="#ff4e4f"/><stop offset="1" stop-color="#e72f62"/>
        </linearGradient>
        <radialGradient id="${id('h')}" cx=".25" cy=".1" r=".8">
          <stop offset="0" stop-color="#fff" stop-opacity=".45"/><stop offset="1" stop-color="#fff" stop-opacity="0"/>
        </radialGradient>
      </defs>
      <rect width="64" height="64" rx="17" fill="url(#${id('g')})"/>
      <rect width="64" height="64" rx="17" fill="url(#${id('h')})"/>
      <path d="M13 20c6-2 11-2 17 1v22c-6-3-11-3-17-1z" fill="#fff"/>
      <path d="M51 20c-6-2-11-2-17 1v22c6-3 11-3 17-1z" fill="#fff" opacity=".86"/>
      <path d="M18 27h8M18 32h8M38 27h8M38 32h8" stroke="#e8442f" stroke-width="2.2" stroke-linecap="round"/>
      <circle cx="32" cy="21" r="2" fill="#fff" opacity=".9"/>
    </svg>`;
  }

  /* ------------------------------------------------------------------ */
  /* App screens                                                        */
  /* ------------------------------------------------------------------ */

  function topBookDetail() {
    return `<div class="scr scr-top bd">
      <div class="bd-bg">${coverSVG('chishen')}</div>
      <div class="bd-shade"></div>
      <div class="bd-word">吃神者</div>
      <div class="bd-label"><i></i>书架 · 当前选择</div>
      <div class="bd-main">
        <div class="bd-cover">${coverSVG('chishen')}</div>
        <div class="bd-info">
          <h2>序列：吃神者</h2>
          <div class="bd-author">不要大脑要小脑</div>
          <div class="bd-stats">
            <div><span>累计阅读</span><b>9 分钟</b></div>
            <div><span>上次阅读</span><b>1 分钟前</b></div>
          </div>
          <div class="bd-progress">
            <div class="bd-progress-head"><span>阅读进度</span><span>0%</span></div>
            <div class="bd-bar"><i></i></div>
            <div class="bd-chapter"><b>第 1 / 2123 章 · 0%</b><span>第1章 暗世纪元，觉醒吃神者序列</span></div>
          </div>
        </div>
      </div>
      <div class="bd-hints"><kbd>A</kbd><span>继续阅读</span><kbd>X</kbd><span>书籍详情</span><kbd>START</kbd><span>管理</span></div>
    </div>`;
  }

  function topDiscover() {
    return `<div class="scr scr-top bd bd--discover">
      <div class="bd-bg">${coverSVG('shentong')}</div>
      <div class="bd-shade"></div>
      <div class="bd-word">神通者</div>
      <div class="bd-label"><i></i>发现 · 新书榜</div>
      <div class="bd-main">
        <div class="bd-cover bd-cover--rank"><i>01</i>${coverSVG('shentong')}</div>
        <div class="bd-info">
          <h2>神通者</h2>
          <div class="bd-author">天蚕土豆</div>
          <div class="bd-tags"><span>东方玄幻</span><span>高武世界</span><span>热血</span></div>
          <div class="bd-desc">
            <p>世间生灵，皆生异骨，可铭刻承载诸般玄妙之法，执掌伟力，化火引风，吐雷叱电，吞日月精华。</p>
            <p>此为，神通骨。</p>
            <p>身具神骨者，谓之……神通者。</p>
          </div>
        </div>
      </div>
      <div class="bd-hints"><kbd>A</kbd><span>开始阅读</span><kbd>B</kbd><span>加入书架</span><kbd>X</kbd><span>返回</span></div>
    </div>`;
  }

  function topReader() {
    const lines = [
      ['依稀闪烁的星空。', '99+'],
      ['和星空下游荡的所谓“神明”。', '80'],
      ['“同学们，接下来，我们讲讲神明。这里也有考点，认真听，这是第一轮复习，正好查漏补缺。”', '70'],
      ['“永夜之后，蓝星出现一些诡异生物，外观千奇百怪。”', '42'],
      ['“但有个共通点，就是具有攻击性，且拥有不死之身。”', '99+'],
      ['“人类认为这些生物是暗世降临的神罚，惩处人类之前犯下的罪过，所以称之为神明……”', '99+'],
      ['不死之身的诡异生物，却被称颂为“神明”。', '99+'],
      ['听到这里，秦思洋忍不住挠了挠头。', '25'],
      ['总是如此。', '16'],
    ];
    return `<div class="scr scr-top reader">
      <div class="rd-text">${lines.map(([t, c]) => `<p>${t}<span class="cmt">${c}</span></p>`).join('')}</div>
      <div class="rd-fade"></div>
    </div>`;
  }

  function tabbar(active) {
    const tabs = [
      ['book', '书架'],
      ['discover', '发现'],
      ['subscribe', '订阅'],
      ['manage', '管理'],
      ['settings', '设置'],
    ];
    return `<div class="ptabs">
      <span class="pk">L</span>
      ${tabs.map(([ic, label]) => `<span class="ptab${label === active ? ' on' : ''}">${icon(ic)}<b>${label}</b></span>`).join('')}
      <span class="pk">R</span>
      <span class="ptab-count">10 本</span>
      <span class="ptab-ic">${icon('search')}</span>
      <span class="ptab-ic">${icon('check')}</span>
    </div>`;
  }

  function shelfItem(key, selected = false) {
    const b = BOOKS[key];
    return `<div class="shelf-item${selected ? ' sel' : ''}">
      <div class="shelf-cover">${coverSVG(key)}${selected ? '<span class="sel-a">A</span><span class="sel-t">继续阅读</span>' : ''}</div>
      <div class="shelf-name">${b.title}</div>
      <div class="shelf-meta">${b.author} · 0%</div>
    </div>`;
  }

  function bottomShelf() {
    const row1 = ['chishen', 'shiri', 'yiyi', 'wufu', 'shuangxiu'];
    const row2 = ['shentong', 'guimi', 'fanren', 'santi', 'huozhe'];
    return `<div class="scr scr-bottom shelf">
      ${tabbar('书架')}
      <div class="chips">
        <span class="chip on">全部</span><span class="chip">玄幻</span><span class="chip">都市</span><span class="chip">科幻</span><span class="chip">文学</span>
      </div>
      <div class="shelf-grid">
        ${row1.map((k, i) => shelfItem(k, i === 0)).join('')}
        ${row2.map((k) => shelfItem(k)).join('')}
      </div>
      <div class="phints"><kbd>方向键</kbd><span>选择</span><kbd>A</kbd><span>阅读</span><kbd>X</kbd><span>详情</span><kbd>Y</kbd><span>多选</span><kbd>START</kbd><span>管理</span></div>
    </div>`;
  }

  function discoverItem(key, rank) {
    const b = BOOKS[key];
    return `<div class="disc-item">
      <div class="disc-cover">${coverSVG(key)}${rank <= 3 ? `<span class="disc-rank">${rank}</span>` : ''}</div>
      <div class="disc-name">${b.title}</div>
      <div class="disc-author">${b.author}</div>
    </div>`;
  }

  function bottomDiscover() {
    const keys = ['shentong', 'shuangxiu', 'maoshan', 'longzu', 'bushi', 'piniang', 'gaosan', 'meici', 'lunyi', 'huomai', 'guimi', 'santi'];
    return `<div class="scr scr-bottom discover">
      ${tabbar('发现')}
      <div class="disc-head">
        <span class="disc-back">${icon('back')}</span><b>新书榜</b>
        <span class="disc-source"><i></i>大灰狼聚合 5.11.14</span>
      </div>
      <div class="disc-grid">${keys.map((k, i) => discoverItem(k, i + 1)).join('')}</div>
      <div class="phints"><kbd>方向键</kbd><span>选择</span><kbd>A</kbd><span>阅读</span><kbd>X</kbd><span>更多</span><kbd>B</kbd><span>返回</span></div>
    </div>`;
  }

  function bottomReading() {
    const funcs = [
      ['list', '目录'],
      ['headphones', '朗读'],
      ['aa', '界面'],
      ['settings', '设置'],
    ];
    return `<div class="scr scr-bottom readctl">
      <div class="rc-bg">${coverSVG('chishen')}</div>
      <div class="rc-word">吃神者</div>
      <div class="rc-shade"></div>
      <div class="rc-top"><span class="rc-back">${icon('back')}</span><b>正在阅读</b><span class="rc-page">第 3 / 15 页</span></div>
      <div class="rc-main">
        <div class="rc-cover">${coverSVG('chishen')}</div>
        <div class="rc-info">
          <h2>序列：吃神者</h2>
          <div class="rc-author">不要大脑要小脑</div>
          <div class="rc-meta"><span>累计阅读</span><b>9 分钟</b></div>
          <div class="rc-meta rc-meta--label"><span>阅读进度</span></div>
          <div class="rc-bar"><i></i></div>
          <div class="rc-chap"><b>第 1 / 2123 章 · 0%</b><span>第1章 暗世纪元，觉醒吃神者序列</span></div>
        </div>
      </div>
      <div class="dots rc-dots"><i class="on"></i><i></i></div>
      <div class="rc-funcs">
        ${funcs.map(([ic, label]) => `<div class="rc-btn">${icon(ic)}<span>${label}</span></div>`).join('')}
      </div>
    </div>`;
  }

  function bottomMusic() {
    return `<div class="scr scr-bottom music">
      <div class="mu-glow"></div>
      <div class="mu-pill">${icon('bars')}<span>正在播放</span></div>
      <div class="mu-art">${albumSVG()}</div>
      <div class="mu-vinyl">
        <div class="mu-grooves"></div>
        <div class="mu-label">${albumSVG()}</div>
        <div class="mu-shine"></div>
      </div>
      <div class="mu-arm"><i class="mu-pivot"></i><i class="mu-rod"></i><i class="mu-head"></i></div>
      <div class="mu-title">晚安</div>
      <div class="mu-artist">颜人中</div>
      <div class="mu-pause">${icon('pause')}</div>
      <div class="dots mu-dots"><i></i><i class="on"></i></div>
    </div>`;
  }

  /* ------------------------------------------------------------------ */
  /* Device shell                                                       */
  /* ------------------------------------------------------------------ */

  function shellHTML(topHTML, bottomHTML) {
    return `
      <div class="rpduo-device">
        <div class="rpduo-base">
          <div class="rpduo-base-back"></div>
          <div class="rpduo-edge rpduo-edge-front">
            <i class="rpduo-speaker s1"></i><i class="rpduo-speaker s2"></i><i class="rpduo-speaker s3"></i>
            <i class="rpduo-usbc"></i><i class="rpduo-jack"></i>
            <i class="rpduo-speaker s4"></i><i class="rpduo-speaker s5"></i><i class="rpduo-speaker s6"></i>
          </div>
          <div class="rpduo-edge rpduo-edge-left"><i class="rpduo-sidebtn b1"></i><i class="rpduo-sidebtn b2"></i></div>
          <div class="rpduo-edge rpduo-edge-right"><i class="rpduo-sidebtn b1"></i></div>
          <div class="rpduo-base-top">
            <div class="rpduo-screen-frame rpduo-bottom-frame">
              <div class="rpduo-screen rpduo-bottom-screen">${bottomHTML}</div>
            </div>
            <div class="rpduo-dpad"><i class="h"></i><i class="v"></i></div>
            <div class="rpduo-stick left"></div>
            <div class="rpduo-abxy"><b class="x">X</b><b class="y">Y</b><b class="a">A</b><b class="b">B</b></div>
            <div class="rpduo-stick right"></div>
            <div class="rpduo-mini m1">START</div>
            <div class="rpduo-mini m2">SELECT</div>
            <div class="rpduo-mini m3">SELECT</div>
            <div class="rpduo-mini m4">START</div>
            <div class="rpduo-speaker-top st1"></div>
            <div class="rpduo-speaker-top st2"></div>
            <div class="rpduo-speaker-top st3"></div>
            <div class="rpduo-speaker-top st4"></div>
            <div class="rpduo-wordmark">rpduo</div>
            <div class="rpduo-led"></div>
          </div>
          <div class="rpduo-hinge"><i></i><i></i></div>
          <div class="rpduo-lid">
            <div class="rpduo-lid-back"></div>
            <div class="rpduo-lid-edge top"></div>
            <div class="rpduo-lid-edge left"></div>
            <div class="rpduo-lid-edge right"></div>
            <div class="rpduo-lid-face">
              <div class="rpduo-screen-frame rpduo-top-frame">
                <div class="rpduo-screen rpduo-top-screen">${topHTML}</div>
              </div>
              <div class="rpduo-camera"></div>
            </div>
          </div>
        </div>
      </div>`;
  }

  const SCENES = {
    reading: {
      name: 'reading',
      label: '双屏阅读',
      eyebrow: 'RP DUO · 双屏阅读',
      title: '为双屏阅读而生',
      sub: '上屏沉浸阅读，下屏掌控全局。目录、朗读、界面、设置，都在触手可及的地方。',
      chips: [
        ['screens', '原生双屏'],
        ['bookOpen', '上屏阅读'],
        ['controller', '下屏掌控'],
        ['touch', '手柄直达'],
      ],
      top: topReader,
      bottom: bottomReading,
    },
    shelf: {
      name: 'shelf',
      label: '书架',
      eyebrow: 'RP DUO · 书架与发现',
      title: '两块屏，各司其职',
      sub: '上屏看书名、封面与进度，下屏用封面墙挑下一本。选书这件事，可以更顺手。',
      chips: [
        ['grid', '封面书架'],
        ['bookOpen', '实时详情'],
        ['check', '进度同步'],
        ['manage', '分组管理'],
      ],
      top: topBookDetail,
      bottom: bottomShelf,
    },
    discover: {
      name: 'discover',
      label: '发现',
      eyebrow: 'RP DUO · 发现好书',
      title: '好故事，一眼入迷',
      sub: '上屏是这本书的世界，下屏是整座书城。发现、预览、加入书架，一气呵成。',
      chips: [
        ['discover', '新书榜单'],
        ['bookOpen', '实时预览'],
        ['search', '书源发现'],
        ['subscribe', '一键入架'],
      ],
      top: topDiscover,
      bottom: bottomDiscover,
    },
    music: {
      name: 'music',
      label: '音乐',
      eyebrow: 'RP DUO · 阅读之外',
      title: '翻开书，也放下唱片',
      sub: '读到一半，切一首歌。双屏分得开阅读与音乐，也装得下你的两种心情。',
      chips: [
        ['vinyl', '封面唱片'],
        ['headphones', '音乐卡片'],
        ['pause', '暂停续播'],
        ['bookOpen', '阅读模式'],
      ],
      top: topReader,
      bottom: bottomMusic,
    },
  };

  function mount(container, sceneName) {
    const scene = SCENES[sceneName] || SCENES.reading;
    container.innerHTML = shellHTML(scene.top(), scene.bottom());
    container.dataset.scene = scene.name;
    return scene;
  }

  global.RPDUO = {
    mount, SCENES, BOOKS, coverSVG, albumSVG, appIcon, icon,
  };
})(window);
