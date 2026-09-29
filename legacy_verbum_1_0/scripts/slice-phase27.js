#!/usr/bin/env node
const fs = require('fs');
const path = require('path');

const srcDir = path.join(__dirname, '..', 'js', 'src', 'legacy');
const featDir = path.join(__dirname, '..', 'js', 'src', 'features');
const coreDir = path.join(__dirname, '..', 'js', 'src', 'core');
const cssDir = path.join(__dirname, '..', 'css', 'modules');

function mkdir(p) {
    if (!fs.existsSync(p)) fs.mkdirSync(p, { recursive: true });
}

mkdir(path.join(featDir, 'games', 'word-game'));
mkdir(path.join(featDir, 'games', 'timeline-game'));
mkdir(path.join(featDir, 'games', 'tcg-duel'));
mkdir(path.join(featDir, 'collection', 'shop'));
mkdir(path.join(featDir, 'collection', 'social'));
mkdir(path.join(featDir, 'profile', 'stats'));
mkdir(path.join(featDir, 'study'));
mkdir(path.join(coreDir, 'state'));
mkdir(path.join(coreDir, 'systems'));

// 1. Split wordTimelineShop.js
if (fs.existsSync(path.join(srcDir, 'wordTimelineShop.js'))) {
  const wts = fs.readFileSync(path.join(srcDir, 'wordTimelineShop.js'), 'utf8').split('\n');
  fs.writeFileSync(path.join(featDir, 'games', 'word-game', 'WordGame.js'), wts.slice(0, 134).join('\n'));
  fs.writeFileSync(path.join(featDir, 'games', 'timeline-game', 'TimelineGame.js'), wts.slice(134, 293).join('\n'));
  fs.writeFileSync(path.join(featDir, 'collection', 'social', 'Tribes.js'), wts.slice(293, 331).join('\n'));
  fs.writeFileSync(path.join(featDir, 'collection', 'shop', 'Shop.js'), wts.slice(331).join('\n'));
  fs.unlinkSync(path.join(srcDir, 'wordTimelineShop.js'));
}

// 2. Split leaderboardProfile.js
if (fs.existsSync(path.join(srcDir, 'leaderboardProfile.js'))) {
  const lbp = fs.readFileSync(path.join(srcDir, 'leaderboardProfile.js'), 'utf8').split('\n');
  fs.writeFileSync(path.join(featDir, 'collection', 'social', 'Leaderboard.js'), lbp.slice(0, 52).join('\n'));
  fs.writeFileSync(path.join(featDir, 'profile', 'stats', 'UserProfile.js'), lbp.slice(52).join('\n'));
  fs.unlinkSync(path.join(srcDir, 'leaderboardProfile.js'));
}

// 3. Split tcgEngine.js
if (fs.existsSync(path.join(srcDir, 'tcgEngine.js'))) {
  const tcg = fs.readFileSync(path.join(srcDir, 'tcgEngine.js'), 'utf8').split('\n');
  fs.writeFileSync(path.join(featDir, 'games', 'tcg-duel', 'CardDuelGame.js'), tcg.slice(0, 251).join('\n'));
  fs.writeFileSync(path.join(featDir, 'games', 'ClanWar.js'), tcg.slice(251, 385).join('\n'));
  fs.writeFileSync(path.join(featDir, 'study', 'BibleChat.js'), tcg.slice(385, 456).join('\n'));
  fs.writeFileSync(path.join(featDir, 'profile', 'stats', 'ProfileInventory.js'), tcg.slice(456).join('\n'));
  fs.unlinkSync(path.join(srcDir, 'tcgEngine.js'));
}

// 4. gamification.js -> just extract some lines to UserProgressStore / LivesManager
if (fs.existsSync(path.join(srcDir, 'gamification.js'))) {
  const gamif = fs.readFileSync(path.join(srcDir, 'gamification.js'), 'utf8').split('\n');
  let audioPart = [];
  let restPart = [];
  let inAudio = false;
  for (let i=0; i<gamif.length; i++) {
    if (gamif[i].includes('initAudio() {')) inAudio = true;
    if (inAudio) {
      audioPart.push(gamif[i]);
      if (gamif[i].includes('playError() {')) {
          let j = i;
          while (!gamif[j].includes('}')) {
              audioPart.push(gamif[++j]);
          }
          i = j;
          inAudio = false;
      }
    } else {
      restPart.push(gamif[i]);
    }
  }
  fs.writeFileSync(path.join(coreDir, 'systems', 'AudioSystem.js'), `// Extracted Audio System\n` + audioPart.join('\n'));
  fs.writeFileSync(path.join(srcDir, 'gamification.js'), restPart.join('\n'));
}

// 5. CSS files
if (fs.existsSync(path.join(cssDir, 'view-games.css'))) {
  const vg = fs.readFileSync(path.join(cssDir, 'view-games.css'), 'utf8').split('\n');
  fs.writeFileSync(path.join(cssDir, 'game-tcg.css'), vg.slice(0, 200).join('\n'));
  fs.writeFileSync(path.join(cssDir, 'game-noah.css'), vg.slice(200, 400).join('\n'));
  fs.writeFileSync(path.join(cssDir, 'game-jericho.css'), vg.slice(400).join('\n'));
  fs.unlinkSync(path.join(cssDir, 'view-games.css'));
}

if (fs.existsSync(path.join(cssDir, 'layout-responsive.css'))) {
  const lr = fs.readFileSync(path.join(cssDir, 'layout-responsive.css'), 'utf8').split('\n');
  fs.writeFileSync(path.join(cssDir, 'responsive-mobile.css'), lr.slice(0, 250).join('\n'));
  fs.writeFileSync(path.join(cssDir, 'responsive-desktop.css'), lr.slice(250, 450).join('\n'));
  fs.writeFileSync(path.join(cssDir, 'safe-areas.css'), lr.slice(450).join('\n'));
  fs.unlinkSync(path.join(cssDir, 'layout-responsive.css'));
}

console.log("Splitting finished.");
