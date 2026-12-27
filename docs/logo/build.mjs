// Generates the logo and the banners, animated and still. Run: node docs/logo/build.mjs
import { writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));

// The character is drawn on a 32 x 32 grid. The gaze sweeps a field; plants inside it gain detail in steps, like the mod's LOD.
const T = 10;
// [time, beam position (-2..2) or null while blinking]
const gaze = [[0, 0], [2.4, null], [2.6, -1], [2.72, -2], [4.9, null], [5.1, -1], [5.2, 0], [5.3, 1], [5.42, 2], [7.6, null], [7.8, 1], [7.92, 0], [T, 0]];
const pct = t => +(t / T * 100).toFixed(2) + '%';
let css = '', n = 0;
/** Class whose opacity follows [time, value] steps. */
function steps(list, prop = v => `opacity:${v}`) {
  const out = list.filter((k, i) => !i || k[1] !== list[i - 1][1]);
  const name = 'k' + n++;
  css += `.${name}{animation:${name} ${T}s step-end infinite}@keyframes ${name}{${out.map(([t, v]) => `${pct(t)}{${prop(v)}}`).join('')}}\n`;
  return name;
}
const rect = (x, y, w, h) => `M${x} ${y}h${w}v${h}h${-w}z`;
const cls = (animated, make) => animated ? ` class="${make()}"` : '';

const centre = p => 16 + p * 5;
/** Stepped beam from one eye (0 or 1) to the ground, rows from..to. */
function cone(p, eye, from, to) {
  // Leaves the pupil, which rests on the lower edge of the eye, and opens towards its own half of the lit grass.
  const pupil = (p < 0 ? [4, 18] : p > 0 ? [10, 24] : [8, 20])[eye], l0 = pupil, r0 = pupil + 4, l1 = centre(p) + (eye ? 1 : -13), r1 = l1 + 12;
  const at = (a, b, y) => Math.round(a + (b - a) * (y - 12) / 17);
  let d = '';
  for (let y = from; y < to; y++) { const l = at(l0, l1, y); d += rect(l, y, at(r0, r1, y) - l, 1); }
  return d;
}

const colours = { W: '#ffffff', L: '#e3ffc4', G: '#b4f78f', R: '#ff5a4f', Y: '#ffe45c', B: '#6fd6ff', P: '#ff9be0' };
// Each plant is 4 columns of blades (white tip, pale middle, green base), some with a flower.
function plant(heights, flower) {
  const rows = Array.from({ length: 8 }, (_, r) => heights.map(h => {
    const up = 8 - r; // height of this pixel above the ground
    return up > h ? '.' : up <= 2 ? 'G' : up > h - 2 ? 'W' : 'L';
  }));
  if (flower) { rows[0][1] = rows[1][0] = rows[1][2] = rows[2][1] = flower; rows[1][1] = flower === 'Y' ? 'W' : 'Y'; for (let r = 3; r < 6; r++) rows[r][1] = 'L'; }
  return rows;
}
const plants = [plant([5, 3, 7, 4]), plant([3, 5, 2, 4], 'R'), plant([6, 4, 7, 3]), plant([4, 5, 3, 5], 'Y'),
  plant([3, 7, 4, 6]), plant([4, 5, 2, 5], 'B'), plant([6, 3, 5, 7]), plant([3, 5, 4, 3], 'P')];
const pixels = (art, x, y, from, to) => Object.entries(colours).map(([k, c]) => {
  let d = '';
  for (let r = from; r < to; r++) for (let i = 0; i < 4; i++) if (art[r][i] === k) d += rect(x + i, y + r, 1, 1);
  return d && `<path fill="${c}" d="${d}"/>`;
}).join('');

function levels(i) {
  // Times at which this plant changes level: 0 full, 1 simple, 2 far.
  const seen = p => p !== null && Math.abs(i * 4 + 2 - centre(p)) <= 12;
  const out = [[0, seen(0) ? 0 : 2]];
  let now = seen(0);
  for (const [t, p] of gaze.slice(1)) {
    if (p === null) continue;
    if (seen(p) !== now) { now = seen(p); out.push([t, 1], [t + .16, now ? 0 : 2]); }
  }
  return out.filter(([t]) => t < T).sort((a, b) => a[0] - b[0]);
}

const BIG = { C: '01110 10001 10000 10000 10000 10001 01110', U: '10001 10001 10001 10001 10001 10001 01110', L: '10000 10000 10000 10000 10000 10000 11111',
  I: '111 010 010 010 010 010 111', F: '11111 10000 10000 11110 10000 10000 10000', Y: '10001 10001 01010 00100 00100 00100 00100' };
const SMALL = { P: '111 101 111 100 100', L: '100 100 100 100 111', A: '010 101 111 101 101', N: '1001 1101 1011 1001 1001', T: '111 010 010 010 010', E: '111 100 110 100 111',
  V: '101 101 101 101 010', O: '111 101 101 101 111', F: '111 100 110 100 100', D: '110 101 101 101 110', I: '1 1 1 1 1', ' ': '00 00 00 00 00' };
/** Pixel lettering: path and width of a text at (x, y), each dot `size` cells wide. */
function letters(font, text, x, y, size) {
  let d = '', at = x;
  for (const letter of text) {
    const rows = font[letter].split(' ');
    rows.forEach((row, j) => [...row].forEach((dot, i) => { if (dot === '1') d += rect(at + i * size, y + j * size, size, size); }));
    at += (rows[0].length + 1) * size;
  }
  return { d, width: at - x - size };
}

/**
 * The scene on a width x height grid, with the character's 32 x 32 square at (ox, height - 32).
 * `title(letters)` returns extra drawing for the banners.
 */
function svg({ animated, width = 32, height = 32, ox = 0, title }) {
  const oy = height - 32, left = -ox, top = -oy, right = width - ox;
  css = ''; n = 0;
  let seed = 5; const random = () => (seed = seed * 16807 % 2147483647) / 2147483647;
  let light = '', dark = '';
  for (let y = top; y < 30; y += 2) for (let x = left; x < right; x += 2) { const r = random(); if (r < .1) light += rect(x, y, 2, 2); else if (r > .92) dark += rect(x, y, 2, 2); }

  const beams = [-2, -1, 0, 1, 2].filter(p => animated || p === 0).map(p => {
    const sparks = [[-6, 20], [5, 18], [7, 23], [-2, 24], [2, 21]].map(([x, y], i) => rect(16 + x + Math.round(p * 5 * (y - 11) / 18), y - (i % 2), 1, 1)).join('');
    return `<g${cls(animated, () => steps(gaze.map(([t, v]) => [t, v === p ? 1 : 0])))}><path fill="url(#light)" d="${cone(p, 0, 11, 30)}"/><path fill="url(#light)" d="${cone(p, 1, 11, 30)}"/><path${animated ? ' class="spark"' : ''} fill="#fff" opacity=".8" d="${sparks}"/></g>`;
  }).join('\n');

  const first = Math.floor(left / 4);
  const field = Array.from({ length: Math.ceil(right / 4) - first }, (_, k) => k + first).map(i => {
    const art = plants[(i % 8 + 8) % 8], x = i * 4, y = 22, at = levels(i);
    const show = l => animated ? ` class="${steps(at.map(([t, v]) => [t, v === l ? 1 : 0]))}"` : '';
    const flower = i % 2 !== 0;
    const full = `<g${show(0)}>${pixels(art, x, y, 3, 8)}<g${animated && flower ? ` class="sway" style="animation-delay:-${(Math.abs(i) * .37).toFixed(2)}s"` : ''}>${pixels(art, x, y, 0, 3)}</g></g>`;
    const simple = `<path${show(1)} fill="#e3ffc4" d="${rect(x, y + 4, 1, 4)}${rect(x + 2, y + 2, 1, 6)}"/>`;
    const far = `<g${show(2)}><path fill="#fff" opacity=".28" d="${rect(x + 1, y + 5, 1, 3)}${rect(x + 3, y + 6, 1, 2)}"/></g>`;
    return animated ? full + simple + far : at[0][1] === 0 ? full : far;
  }).join('\n');

  const lids = gaze.filter(g => g[1] === null).map(g => g[0]);
  const blink = [[0, 1]]; for (const t of lids) blink.push([t - .06, .6], [t, .2], [t + .2, .6], [t + .28, 1]);
  const pupil = (rest, left, right) => cls(animated, () => steps(gaze.map(([t, v], i) => [t, v === null ? (i ? gaze[i - 1][1] : 0) : v]).map(([t, v]) => [t, v < 0 ? left - rest : v > 0 ? right - rest : 0]), v => `transform:translate(${v}px,0)`));
  const body = `<clipPath id="eyes"><path${cls(animated, () => { const k = steps(blink, v => `transform:scaleY(${v})`); css += `.${k}{transform-origin:0 12px}\n`; return k; })} d="M4 2h10v10H4zM18 2h10v10H18z"/></clipPath>
<path fill="url(#green)" d="${rect(left, top, width, height)}"/><path fill="#fff" opacity=".07" d="${light}"/><path fill="#006b12" opacity=".07" d="${dark}"/>
${title ? title() : ''}
${beams}
<path fill="#e3ffc4" d="${rect(left, 30, width, 1)}"/><path fill="#b4f78f" d="${rect(left, 31, width, 1)}"/>
${field}
<g clip-path="url(#eyes)"><path fill="#fff" d="M4 2h24v10H4z"/><path${pupil(8, 4, 10)} d="M8 8h4v4H8z"/><path${pupil(20, 18, 24)} d="M20 8h4v4h-4z"/></g>
<path${pupil(0, -1, 1)} fill="#fff" d="M10 16h12v2H10z"/>`;
  const extra = `.sway{animation:sway 1.6s step-end infinite}@keyframes sway{0%{transform:none}50%{transform:translate(1px,0)}}
.spark{animation:spark 1.2s step-end infinite}@keyframes spark{0%{transform:none}33%{transform:translate(0,-1px)}66%{transform:translate(0,-2px)}}
@media (prefers-reduced-motion:reduce){*{animation-play-state:paused!important}}`;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="${left} ${top} ${width} ${height}" shape-rendering="crispEdges" role="img" aria-label="Cullify">
${animated ? `<style>\n${css}${extra}\n</style>\n` : ''}<linearGradient id="green" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#88ff8c"/><stop offset="1" stop-color="#00a31a"/></linearGradient>
<linearGradient id="light" gradientUnits="userSpaceOnUse" x1="0" y1="12" x2="0" y2="30"><stop stop-color="#fffbb0" stop-opacity=".8"/><stop offset="1" stop-color="#fffbb0" stop-opacity=".22"/></linearGradient>
${body}
</svg>
`;
}
/** Name and tagline, centred on `cx` or starting at `x`, with a hard one-cell shadow. */
const heading = ({ x, cx, y }) => () => {
  const place = w => x ?? Math.round(cx - w / 2);
  const name = letters(BIG, 'CULLIFY', place(letters(BIG, 'CULLIFY', 0, 0, 2).width), y, 2);
  const line = letters(SMALL, 'PLANT LEVEL OF DETAIL', place(letters(SMALL, 'PLANT LEVEL OF DETAIL', 0, 0, 1).width), y + 18, 1);
  return `<path fill="#008d17" opacity=".55" transform="translate(1 1)" d="${name.d}"/><path fill="#fff" d="${name.d}"/><path fill="#fff" d="${line.d}"/>`;
};

const files = {
  logo: {},
  // 4:1, for the top of a description
  'banner-wide': { width: 160, height: 40, ox: 14, title: heading({ x: 46, y: -1 }) },
  // 16:9, for galleries
  'banner-gallery': { width: 128, height: 72, ox: 48, title: heading({ cx: 16, y: -33 }) },
};
for (const [name, scene] of Object.entries(files)) {
  writeFileSync(join(here, `${name}.svg`), svg({ ...scene, animated: true }));
  writeFileSync(join(here, `${name}-static.svg`), svg({ ...scene, animated: false }));
}
