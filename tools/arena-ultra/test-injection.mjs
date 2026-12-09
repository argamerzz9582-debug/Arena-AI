// Local verification harness for the Arena Ultra in-page assets.
// Run: node tools/arena-ultra/test-injection.mjs
// Requires: jsdom (npm i jsdom) — dev-only, not shipped in the APK.
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';
import { JSDOM } from 'jsdom';

const here = dirname(fileURLToPath(import.meta.url));
const assets = join(here, '..', '..', 'app', 'src', 'main', 'assets', 'arena-ultra');
const CSS = readFileSync(join(assets, 'arena-ultra.css'), 'utf8');
const JS = readFileSync(join(assets, 'arena-ultra.js'), 'utf8');
const THEME_JS = readFileSync(join(assets, 'arena-ultra-theme.js'), 'utf8');

let failures = 0;
const check = (name, condition, extra = '') => {
  if (condition) {
    console.log(`  ok   ${name}`);
  } else {
    failures++;
    console.log(`  FAIL ${name} ${extra}`);
  }
};

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

/** Mirrors ArenaUltraInjector: asset source + apply(css) as the last expression. */
const injectScript = () => `${JS}\n;window.__ArenaUltra && window.__ArenaUltra.apply(${JSON.stringify(CSS)});`;
const injectTheme = (mode) => `${THEME_JS}\n;window.__ArenaUltraTheme && window.__ArenaUltraTheme(${JSON.stringify(mode)});`;

function arenaPage({ url = 'https://arena.ai/', sidebar = true } = {}) {
  const dom = new JSDOM(
    `<!doctype html><html><head><title>Arena</title></head><body>
      <header><button aria-label="Open menu">menu</button></header>
      ${sidebar
        ? `<aside class="sidebar" style="width:280px;height:800px">
             <div class="history-list">
               <a class="history-item" href="/c/1"><span>Chat one</span>
                 <button aria-label="Chat options">⋮</button></a>
             </div>
           </aside>`
        : ''}
      <main style="height:800px"><div class="prose"><p>Hello</p></div>
        <div contenteditable="true" aria-label="Message"></div></main>
    </body></html>`,
    { url, runScripts: 'dangerously', pretendToBeVisual: true }
  );
  // jsdom has no layout engine: give every element a synthetic box so the
  // injector's visibility checks behave like on a phone.
  const { window } = dom;
  window.Element.prototype.getBoundingClientRect = function () {
    const style = this.getAttribute && this.getAttribute('style');
    const w = style && /width:(\d+)px/.exec(style);
    const h = style && /height:(\d+)px/.exec(style);
    const width = w ? Number(w[1]) : 320;
    const height = h ? Number(h[1]) : 40;
    return { width, height, top: 0, left: 0, right: width, bottom: height, x: 0, y: 0 };
  };
  window.__bridgeCalls = [];
  window.AndroidApp = {
    goBack() { window.__bridgeCalls.push('goBack'); },
    goForward() { window.__bridgeCalls.push('goForward'); },
    reload() { window.__bridgeCalls.push('reload'); },
    goHome() { window.__bridgeCalls.push('goHome'); },
    openSettings() { window.__bridgeCalls.push('openSettings'); }
  };
  return dom;
}

async function testSidebarInjection() {
  console.log('sidebar injection / idempotency');
  const dom = arenaPage();
  const { window } = dom;
  window.eval(injectScript());

  check('style injected once', window.document.querySelectorAll('#arena-ultra-styles').length === 1);
  check('panel injected once', window.document.querySelectorAll('#arena-ultra-panel').length === 1);
  check('panel is inside the sidebar', !!window.document.querySelector('aside #arena-ultra-panel'));
  check('panel has 5 actions', window.document.querySelectorAll('#arena-ultra-panel .au-action').length === 5);
  check('html marked', window.document.documentElement.getAttribute('data-arena-ultra') === '1.0.0');

  // Re-inject several times (repeated onPageFinished / SPA route events).
  window.eval(injectScript());
  window.eval(injectScript());
  check('re-injection keeps a single style', window.document.querySelectorAll('#arena-ultra-styles').length === 1);
  check('re-injection keeps a single panel', window.document.querySelectorAll('#arena-ultra-panel').length === 1);

  // Sidebar re-render (React replaces the node).
  window.document.querySelector('aside').innerHTML = '<div class="history-list"><a class="history-item" href="/c/2"><span>Chat two</span><button aria-label="Chat options">⋮</button></a></div>';
  await sleep(700);
  check('panel restored after sidebar re-render', window.document.querySelectorAll('#arena-ultra-panel').length === 1);

  // Old inline "App Options" markup must never be produced any more.
  check('legacy panel gone', !window.document.getElementById('android-app-options-wrapper'));

  // Bridge wiring.
  window.document.querySelector('#arena-ultra-panel .au-action[aria-label="Reload"]').click();
  window.document.querySelector('#arena-ultra-panel .au-action[aria-label="Settings"]').click();
  check('reload reaches the bridge', window.__bridgeCalls.includes('reload'), JSON.stringify(window.__bridgeCalls));
  check('settings reaches the bridge', window.__bridgeCalls.includes('openSettings'));

  // The three-dots guard must not swallow clicks on menu buttons that are not
  // nested in a selectable row.
  check('history menu button marked', !!window.document.querySelector('.history-item button[data-au-menu="1"]'));

  window.__ArenaUltra.destroy();
  check('destroy removes style', !window.document.getElementById('arena-ultra-styles'));
  check('destroy removes panel', !window.document.getElementById('arena-ultra-panel'));
  dom.window.close();
}

async function testDrawerFallback() {
  console.log('drawer fallback (no visible sidebar)');
  const dom = arenaPage({ sidebar: false });
  const { window } = dom;
  window.eval(injectScript());
  check('no sidebar panel', !window.document.getElementById('arena-ultra-panel'));
  check('floating button present', !!window.document.getElementById('arena-ultra-fab'));
  check('rail starts closed', !window.document.getElementById('arena-ultra-rail').classList.contains('au-open'));
  window.document.getElementById('arena-ultra-fab').click();
  check('rail opens on tap', window.document.getElementById('arena-ultra-rail').classList.contains('au-open'));
  check('rail has 5 actions', window.document.querySelectorAll('#arena-ultra-rail .au-action').length === 5);
  window.document.getElementById('arena-ultra-fab').click();
  check('rail closes on second tap', !window.document.getElementById('arena-ultra-rail').classList.contains('au-open'));

  // Drawer opens later: the panel must move into the sidebar and the FAB go.
  const aside = window.document.createElement('aside');
  aside.className = 'sidebar';
  aside.setAttribute('style', 'width:280px;height:800px');
  aside.innerHTML = '<div class="history-list"></div>';
  window.document.body.appendChild(aside);
  await sleep(700);
  check('panel appears when the drawer opens', !!window.document.querySelector('aside #arena-ultra-panel'));
  check('floating button removed', !window.document.getElementById('arena-ultra-fab'));
  dom.window.close();
}

async function testHostGating() {
  console.log('host gating');
  const dom = arenaPage({ url: 'https://example.com/' });
  const { window } = dom;
  const result = window.eval(injectScript());
  check('apply returns false off-domain', result === false, String(result));
  check('no style off-domain', !window.document.getElementById('arena-ultra-styles'));
  check('no panel off-domain', !window.document.getElementById('arena-ultra-panel'));
  check('no marker off-domain', !window.document.documentElement.getAttribute('data-arena-ultra'));

  const lookalike = arenaPage({ url: 'https://notarena.ai/' });
  lookalike.window.eval(injectScript());
  check('lookalike host rejected', !lookalike.window.document.getElementById('arena-ultra-styles'));

  const sub = arenaPage({ url: 'https://beta.arena.ai/chat' });
  sub.window.eval(injectScript());
  check('subdomain accepted', !!sub.window.document.getElementById('arena-ultra-styles'));

  const lm = arenaPage({ url: 'https://lmarena.ai/' });
  lm.window.eval(injectScript());
  check('lmarena.ai accepted', !!lm.window.document.getElementById('arena-ultra-styles'));
}

async function testThemeSync() {
  console.log('appearance sync');
  const dom = arenaPage();
  const { window } = dom;
  // Styles first (same order as the injector), then the theme pass.
  window.eval(injectScript());
  const dark = window.eval(injectTheme('dark'));
  const root = window.document.documentElement;
  check('dark: returns ok', dark === 'ok', String(dark));
  check('dark: attribute set', root.getAttribute('data-arena-theme') === 'dark');
  check('dark: class set', root.classList.contains('dark') && !root.classList.contains('light'));
  check('dark: no inversion', (window.document.getElementById('android-app-theme')?.textContent || '') === '');

  const again = window.eval(injectTheme('dark'));
  check('dark: idempotent', again === 'ok');

  const light = window.eval(injectTheme('light'));
  check('light: attribute set', root.getAttribute('data-arena-theme') === 'light');
  check('light: class swapped', root.classList.contains('light') && !root.classList.contains('dark'));
  check('light: returns a string', light === 'ok' || light === 'reload', String(light));

  const foreign = arenaPage({ url: 'https://accounts.google.com/signin' });
  const guarded = foreign.window.eval(injectTheme('dark'));
  check('auth host untouched', guarded === 'ok');
  check('auth host has no theme attribute', !foreign.window.document.documentElement.getAttribute('data-arena-theme'));
  check('auth host has no storage write', foreign.window.localStorage.getItem('theme') === null);
}

async function main() {
  // Fail loudly on a syntax error instead of silently passing.
  for (const [name, src] of [['arena-ultra.js', JS], ['arena-ultra-theme.js', THEME_JS], ['injection wrapper', injectScript()]]) {
    new Function(src); // throws on syntax error
    console.log(`  ok   ${name} parses`);
  }
  await testSidebarInjection();
  await testDrawerFallback();
  await testHostGating();
  await testThemeSync();
  console.log(failures === 0 ? '\nall checks passed' : `\n${failures} check(s) failed`);
  process.exit(failures === 0 ? 0 : 1);
}

main();
