#!/usr/bin/env node
/**
 * split-css.js
 * Splits css/main.css into semantic modules under css/modules/
 * and replaces main.css with @import barrel.
 * 
 * Split boundaries (by line ranges, 1-indexed):
 *   variables.css       : 1   – 97   (CSS vars + light theme vars)
 *   reset-base.css      : 98  – 128  (reset * + body + input/textarea)
 *   layout-responsive.css: 129 – 343  (sidebar, nav, content-area, header) 
 *                                       + lines 2344–2712 (media queries all)
 *   components.css      : 344 – 507  (tabs, unit-hero, section-subtitle)
 *                       + 688 – 967  (social, quiz, socratic-card, options)
 *                       + 1148–1291  (profile, shop, inventory)
 *                       + 1293–1371  (leaderboard)
 *                       + 1940–1966  (achievements)
 *                       + 2206–2303  (toast, backdrop)
 *   view-study.css      : 509 – 687  (hub-grid, game-cards, modal-study, node-btn, SVG trail)
 *                       + 968 –1147  (word game, timeline)
 *   view-games.css      : 1372–1504  (TCG duel arena, cards, faith gems)
 *                       + 1505–1939  (clan-war, online lobby, bible-chat)
 *   animations.css      : 2057–2205  (keyframes, loader, confetti, shake)
 *                       + 2304–2343  (light theme overrides)
 *                       + 2546–2592  (scrollbar, misc polish)
 *                       + 2713–end   (Phase V2 polish block)
 */

const fs = require('fs');
const path = require('path');

const SRC = path.join(__dirname, '..', 'css', 'main.css');
const OUT = path.join(__dirname, '..', 'css', 'modules');

const raw = fs.readFileSync(SRC, 'utf8');
const lines = raw.split('\n');
const total = lines.length;

function extract(ranges) {
  return ranges.map(([s, e]) => {
    // 1-indexed to 0-indexed
    return lines.slice(s - 1, e).join('\n');
  }).join('\n\n');
}

const modules = {
  'variables.css': extract([[1, 97]]),
  'reset-base.css': extract([[98, 128]]),
  'layout-responsive.css': extract([[129, 343], [2344, 2712]]),
  'components.css': extract([
    [344, 508],
    [688, 967],
    [1148, 1292],
    [1293, 1371],
    [1940, 1966],
    [2206, 2303],
  ]),
  'view-study.css': extract([
    [509, 687],
    [968, 1147],
  ]),
  'view-games.css': extract([
    [1372, 1504],
    [1505, 1939],
  ]),
  'animations.css': extract([
    [2057, 2205],
    [2304, 2343],
    [2546, 2592],
    [total - 115, total],  // Phase V2 polish appended at end
  ]),
};

let allGood = true;
Object.entries(modules).forEach(([name, content]) => {
  const outPath = path.join(OUT, name);
  fs.writeFileSync(outPath, content + '\n', 'utf8');
  const lineCount = content.split('\n').length;
  const status = lineCount > 600 ? '⚠️ OVER' : '✅';
  console.log(`  ${status} ${name}: ${lineCount} lines`);
  if (lineCount > 600) allGood = false;
});

// Write barrel main.css
const barrel = `/* ==========================================================================
   VERBUM — Main CSS Barrel
   Imports all modular CSS sub-files for the complete design system.
   ========================================================================== */

@import url('https://fonts.googleapis.com/css2?family=Cinzel:wght@700;900&family=Plus+Jakarta+Sans:wght@400;600;700;800&family=Outfit:wght@400;600;700&display=swap');

@import './modules/variables.css';
@import './modules/reset-base.css';
@import './modules/layout-responsive.css';
@import './modules/components.css';
@import './modules/view-study.css';
@import './modules/view-games.css';
@import './modules/animations.css';
`;

fs.writeFileSync(SRC, barrel, 'utf8');
console.log(`  ✅ main.css → barrel (${barrel.split('\n').length} lines)`);

if (allGood) {
  console.log('\n✅ All CSS modules within 600-line limit.');
} else {
  console.log('\n⚠️  Some modules exceed 600 lines — manual review needed.');
}
