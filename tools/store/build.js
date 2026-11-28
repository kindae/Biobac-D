#!/usr/bin/env node
/*
 * Compose les visuels de la fiche Google Play à partir des captures brutes.
 *
 *   ./gradlew testDebugUnitTest -Pscreenshots --tests '*StoreScreenshotTest*'
 *   node tools/store/build.js
 *
 * Entrée  : app/build/store/*.png (captures 1080 x 1920 de l'application)
 * Sortie  : store/captures/*.png  (1080 x 1920, avec titre)
 *           store/image-illustration.png (1024 x 500, main tenant le téléphone)
 *
 * Nécessite Node.js et Playwright (npm i playwright && npx playwright install chromium).
 * Les textes et couleurs se modifient dans les tableaux ci-dessous.
 */
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');

const root = path.resolve(__dirname, '../..');
const raw = (name) => 'data:image/png;base64,' + fs.readFileSync(path.join(root, 'app/build/store', name + '.png')).toString('base64');
const icon = 'data:image/png;base64,' + fs.readFileSync(path.join(root, 'docs/play-store-icon.png')).toString('base64');

const SHOTS = [
  ['01-accueil', 'home', 'Toute la SVT du Bac D', 'Cours, QCM, exercices et annales corrigés'],
  ['02-cours', 'cours', 'Le programme complet', '43 leçons classées par chapitre'],
  ['03-lecon', 'lecon', 'Des leçons illustrées', 'Schémas à agrandir, texte réglable'],
  ['04-qcm', 'qcm', '25 QCM pour se tester', 'Cochez vos réponses puis validez'],
  ['05-note', 'qcm_resultat', 'Votre note tout de suite', 'Correction en couleur, meilleur score gardé'],
  ['06-questions', 'questions', 'Questions de cours', 'Révélez la réponse quand vous êtes prêt'],
  ['07-sujets', 'sujet', 'Sujets du Bac corrigés', 'Annales de 2013 à 2023'],
  ['08-sombre', 'lecon_sombre', 'Mode sombre', 'Révisez confortablement le soir'],
];

const FONT = `font-family: Inter, 'Noto Sans', Roboto, Arial, sans-serif;`;

function shotPage(src, title, subtitle, dark) {
  const bg = dark ? 'linear-gradient(160deg,#1B2A0B,#0E1407)' : 'linear-gradient(160deg,#C6EF8C,#8BC34A)';
  const ink = dark ? '#F1F8E4' : '#16260A';
  return `<html><body style="margin:0;width:1080px;height:1920px;background:${bg};overflow:hidden;${FONT}">
  <div style="padding:92px 70px 0;text-align:center;color:${ink}">
    <div style="font-size:74px;font-weight:800;letter-spacing:-1.5px;line-height:1.08">${title}</div>
    <div style="font-size:40px;font-weight:500;margin-top:22px;opacity:.82">${subtitle}</div>
  </div>
  <div style="position:absolute;left:150px;top:400px;width:780px;border-radius:64px;background:#111;
              box-shadow:0 40px 90px rgba(0,0,0,.35);padding:18px;box-sizing:border-box">
    <img src="${src}" style="width:744px;border-radius:48px;display:block">
  </div></body></html>`;
}

/* Main stylisée tenant le téléphone : formes simples, sans photo. */
function featurePage(src) {
  const skin = '#9C6B4A', shade = '#7E5236', nail = '#E8C4A8';
  return `<html><body style="margin:0;width:1024px;height:500px;overflow:hidden;${FONT}
      background:linear-gradient(120deg,#DDF5B5 0%,#A9D66A 55%,#7CB342 100%)">
  <div style="position:absolute;left:56px;top:70px;width:500px">
    <img src="${icon}" style="width:132px;height:132px;border-radius:30px;box-shadow:0 10px 26px rgba(0,0,0,.18)">
    <div style="font-size:54px;font-weight:800;color:#16260A;letter-spacing:-1.2px;line-height:1.05;margin-top:26px">
      Réussir la SVT<br>au Bac D</div>
    <div style="font-size:24px;font-weight:500;color:#26400F;margin-top:16px;line-height:1.3">
      Cours, QCM, exercices et sujets corrigés.<br>Terminale D · hors connexion</div>
  </div>
  <svg width="1024" height="500" viewBox="0 0 1024 500" style="position:absolute;left:0;top:0">
    <defs>
      <clipPath id="screen"><rect x="12" y="12" width="236" height="476" rx="26"/></clipPath>
      <filter id="shadow" x="-30%" y="-30%" width="160%" height="160%">
        <feDropShadow dx="0" dy="14" stdDeviation="14" flood-opacity=".28"/></filter>
    </defs>
    <g transform="translate(628,34) rotate(-7 130 250)">
      <!-- paume et avant-bras, derrière le téléphone -->
      <path d="M-18 300 Q-30 250 30 250 L250 236 Q300 240 304 300 L316 420 Q330 520 380 640 L120 660 Q60 560 10 470 Z"
            fill="${skin}" stroke="${skin}" stroke-width="18" stroke-linejoin="round"/>
      <path d="M250 300 Q300 420 380 640 L330 646 Q270 480 236 380 Z" fill="${shade}" opacity=".55"/>
      <!-- téléphone -->
      <g filter="url(#shadow)">
        <rect x="0" y="0" width="260" height="500" rx="36" fill="#15181A"/>
        <image href="${src}" x="12" y="12" width="236" height="420" preserveAspectRatio="xMidYMin slice" clip-path="url(#screen)"/>
        <rect x="12" y="430" width="236" height="58" fill="#EEEFE4" clip-path="url(#screen)"/>
        <rect x="96" y="466" width="68" height="6" rx="3" fill="#9aa08e" />
      </g>
      <!-- quatre doigts qui enveloppent le bord gauche -->
      ${[0, 1, 2, 3].map((i) => `
        <g transform="translate(-30,${262 + i * 52})">
          <rect x="0" y="0" width="${72 - i * 5}" height="44" rx="22" fill="${skin}"/>
          <rect x="0" y="30" width="${60 - i * 5}" height="14" rx="7" fill="${shade}" opacity=".35"/>
          <rect x="${44 - i * 5}" y="9" width="20" height="24" rx="10" fill="${nail}" opacity=".9"/>
        </g>`).join('')}
      <!-- pouce posé sur l'écran -->
      <g transform="translate(286,404) rotate(-132)">
        <circle cx="0" cy="26" r="46" fill="${skin}"/>
        <rect x="-6" y="0" width="150" height="52" rx="26" fill="${skin}"/>
        <rect x="0" y="36" width="120" height="14" rx="7" fill="${shade}" opacity=".35"/>
        <rect x="104" y="9" width="30" height="32" rx="14" fill="${nail}" opacity=".9"/>
      </g>
    </g>
  </svg></body></html>`;
}

(async () => {
  const browser = await chromium.launch();
  const out = path.join(root, 'store');
  fs.mkdirSync(path.join(out, 'captures'), { recursive: true });

  const page = await browser.newPage({ viewport: { width: 1080, height: 1920 }, deviceScaleFactor: 1 });
  for (const [file, source, title, subtitle] of SHOTS) {
    await page.setContent(shotPage(raw(source), title, subtitle, source.includes('sombre')));
    await page.screenshot({ path: path.join(out, 'captures', file + '.png') });
  }
  await page.setViewportSize({ width: 1024, height: 500 });
  await page.setContent(featurePage(raw('home')));
  await page.screenshot({ path: path.join(out, 'image-illustration.png') });
  await browser.close();
  console.log('visuels générés dans store/');
})();
