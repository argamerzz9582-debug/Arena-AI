/* ==========================================================================
   Arena Ultra — in-page companion for arena.ai / lmarena.ai
   Injected by com.example.web.ArenaUltraInjector after the page is ready.

   Contract with the app:
   - The app appends `window.__ArenaUltra.apply(cssText)` to this file's source
     and evaluates the result with WebView.evaluateJavascript.
   - Every call is idempotent: one <style>, one panel, one observer.
   - Host validation happens here as well as in Kotlin (defence in depth), so
     a stray script evaluation on another host does nothing.
   - Nothing is intercepted: no fetch/XHR wrappers, no message rewriting, no
     synthetic events, no new bridge methods. Only presentation + navigation
     buttons that call the *existing* `AndroidApp` bridge.
   ========================================================================== */
(function () {
  'use strict';

  if (window.__ArenaUltra) return; // already installed in this document

  var VERSION = '1.0.0';
  var STYLE_ID = 'arena-ultra-styles';
  var PANEL_ID = 'arena-ultra-panel';
  var RAIL_ID = 'arena-ultra-rail';
  var FAB_ID = 'arena-ultra-fab';

  var ICONS = {
    back: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M15 5l-7 7 7 7"/></svg>',
    forward: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"/></svg>',
    reload: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 12a8 8 0 1 1-2.6-5.9"/><path d="M20 4v4.5h-4.5"/></svg>',
    home: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 11l8-6.5 8 6.5"/><path d="M6.5 10v9h11v-9"/></svg>',
    settings: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 7h14M5 12h14M5 17h14"/><circle cx="9" cy="7" r="2"/><circle cx="15" cy="12" r="2"/><circle cx="8" cy="17" r="2"/></svg>',
    sliders: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 7h14M5 12h14M5 17h14"/><circle cx="9" cy="7" r="2"/><circle cx="15" cy="12" r="2"/><circle cx="8" cy="17" r="2"/></svg>'
  };

  var ACTIONS = [
    { key: 'back', label: 'Back', icon: ICONS.back, bridge: 'goBack' },
    { key: 'forward', label: 'Forward', icon: ICONS.forward, bridge: 'goForward' },
    { key: 'reload', label: 'Reload', icon: ICONS.reload, bridge: 'reload' },
    { key: 'home', label: 'Home', icon: ICONS.home, bridge: 'goHome' },
    { key: 'settings', label: 'Settings', icon: ICONS.settings, bridge: 'openSettings' }
  ];

  var state = {
    css: '',
    observer: null,
    timer: 0,
    lastHref: '',
    ticks: 0,
    seenButtons: typeof WeakSet === 'function' ? new WeakSet() : null,
    bound: false
  };

  /* ---------------------------------------------------------------- guards */

  function hostAllowed() {
    var host = (location.hostname || '').toLowerCase();
    return /(^|\.)(arena\.ai|lmarena\.ai)$/.test(host);
  }

  function bridge(name) {
    var api = window.AndroidApp;
    if (!api) return;
    try {
      if (typeof api[name] === 'function') api[name]();
    } catch (error) {
      /* A bridge failure must never break the page. */
    }
  }

  /* ------------------------------------------------------------- DOM utils */

  function node(tag, className, html) {
    var element = document.createElement(tag);
    if (className) element.className = className;
    if (html) element.innerHTML = html;
    return element;
  }

  function actionButton(action) {
    var button = node('button', 'au-action');
    button.type = 'button';
    button.setAttribute('aria-label', action.label);
    button.title = action.label;
    button.innerHTML = action.icon + '<span>' + action.label + '</span>';
    button.addEventListener('click', function (event) {
      event.preventDefault();
      event.stopPropagation();
      bridge(action.bridge);
    });
    return button;
  }

  function rowOf(keys) {
    var row = node('div', 'au-row');
    for (var i = 0; i < keys.length; i++) {
      for (var j = 0; j < ACTIONS.length; j++) {
        if (ACTIONS[j].key === keys[i]) row.appendChild(actionButton(ACTIONS[j]));
      }
    }
    return row;
  }

  /* -------------------------------------------------------------- style tag */

  function ensureStyle() {
    if (!state.css) return;
    var head = document.head || document.documentElement;
    if (!head) return;
    var style = document.getElementById(STYLE_ID);
    if (!style) {
      style = document.createElement('style');
      style.id = STYLE_ID;
      head.appendChild(style);
    }
    if (style.textContent !== state.css) style.textContent = state.css;
  }

  /* ------------------------------------------------------------------ panel */

  function isVisible(element) {
    if (!element || !element.isConnected) return false;
    var rect = element.getBoundingClientRect();
    return rect.width > 0 && rect.height > 0;
  }

  function findSidebar() {
    var selectors = [
      '[class*="sidebar" i]',
      '[class*="chat-history" i]',
      'aside',
      'nav[aria-label*="hist" i]'
    ];
    for (var s = 0; s < selectors.length; s++) {
      var candidates = document.querySelectorAll(selectors[s]);
      for (var i = 0; i < candidates.length; i++) {
        var candidate = candidates[i];
        if (!candidate || candidate.id === PANEL_ID) continue;
        if (candidate.querySelector('#' + PANEL_ID)) continue;
        if (candidate.getAttribute('aria-hidden') === 'true') continue;
        var rect = candidate.getBoundingClientRect();
        // A drawer that is closed has no width: fall back to the floating FAB.
        if (rect.width >= 150 && rect.height >= 160) return candidate;
      }
    }
    return null;
  }

  function buildPanel() {
    var panel = node('div');
    panel.id = PANEL_ID;
    panel.setAttribute('role', 'group');
    panel.setAttribute('aria-label', 'Arena Ultra app actions');

    var head = node('div', 'au-head');
    head.appendChild(node('span', 'au-dot'));
    head.appendChild(node('span', null, 'Arena Ultra'));
    panel.appendChild(head);
    panel.appendChild(rowOf(['back', 'forward', 'reload']));
    panel.appendChild(rowOf(['home', 'settings']));
    return panel;
  }

  function remove(element) {
    if (element && element.parentNode) element.parentNode.removeChild(element);
  }

  function buildFab() {
    var fab = node('button');
    fab.id = FAB_ID;
    fab.type = 'button';
    fab.setAttribute('aria-label', 'Arena Ultra actions');
    fab.setAttribute('aria-expanded', 'false');
    fab.innerHTML = ICONS.sliders;

    var rail = node('div');
    rail.id = RAIL_ID;
    rail.setAttribute('role', 'group');
    rail.setAttribute('aria-label', 'Arena Ultra actions');
    rail.appendChild(rowOf(['back', 'forward', 'reload']));
    rail.appendChild(rowOf(['home', 'settings']));

    fab.addEventListener('click', function (event) {
      event.preventDefault();
      event.stopPropagation();
      var open = rail.classList.toggle('au-open');
      fab.setAttribute('aria-expanded', open ? 'true' : 'false');
    });

    return { fab: fab, rail: rail };
  }

  function ensureFab() {
    if (document.getElementById(FAB_ID)) return;
    if (!document.body) return;
    var built = buildFab();
    document.body.appendChild(built.rail);
    document.body.appendChild(built.fab);
  }

  function removeFab() {
    remove(document.getElementById(FAB_ID));
    remove(document.getElementById(RAIL_ID));
  }

  function ensurePanel() {
    var panel = document.getElementById(PANEL_ID);
    var sidebar = findSidebar();

    if (sidebar) {
      removeFab();
      if (panel && panel.parentNode === sidebar) return;
      remove(panel);
      // Insert at the top: visible even when the history list is long and
      // scrolled, and never inside a scroll-only child.
      sidebar.insertBefore(buildPanel(), sidebar.firstChild);
      return;
    }

    remove(panel);
    ensureFab();
  }

  /* ------------------------------------------- history row menu (three dots) */

  function shouldStopBubble(button) {
    // Only stop the click from reaching a row that also selects the chat.
    return !!button.closest('a, [class*="item" i], [class*="row" i]');
  }

  function patchRowMenus() {
    var scope = document.querySelectorAll('[class*="history" i], [class*="sidebar" i]');
    for (var s = 0; s < scope.length; s++) {
      var buttons = scope[s].querySelectorAll('button');
      for (var i = 0; i < buttons.length; i++) {
        var button = buttons[i];
        if (state.seenButtons) {
          if (state.seenButtons.has(button)) continue;
          state.seenButtons.add(button);
        } else if (button.getAttribute('data-au-menu') === '1') {
          continue;
        } else {
          button.setAttribute('data-au-menu', '1');
        }

        var label = (button.getAttribute('aria-label') || '').toLowerCase();
        var className = String(button.className || '').toLowerCase();
        var markup = button.innerHTML || '';
        var isMenu = label.indexOf('menu') >= 0 ||
          label.indexOf('option') >= 0 ||
          label.indexOf('more') >= 0 ||
          className.indexOf('menu') >= 0 ||
          className.indexOf('option') >= 0 ||
          className.indexOf('dots') >= 0 ||
          markup.indexOf('\u22ee') >= 0 ||
          markup.indexOf('...') >= 0;

        if (!isMenu) continue;
        button.setAttribute('data-au-menu', '1');

        if (shouldStopBubble(button)) {
          button.addEventListener('click', function (event) {
            event.stopPropagation();
          });
        }
      }
    }
  }

  /* --------------------------------------------------------------- refresh */

  function refresh() {
    if (!hostAllowed()) return;
    var root = document.documentElement;
    if (!root) return;

    root.setAttribute('data-arena-ultra', VERSION);
    ensureStyle();

    var href = location.href;
    var routeChanged = href !== state.lastHref;
    state.lastHref = href;
    state.ticks++;

    var panel = document.getElementById(PANEL_ID);
    var restored = false;
    if (panel && isVisible(panel)) {
      removeFab();
    } else {
      if (panel) remove(panel);
      ensurePanel();
      restored = true;
    }

    // Menu buttons change on route changes, when the sidebar is re-rendered and
    // when new history rows appear. The WeakSet keeps the rescan cheap: it
    // never rebuilds or moves DOM, it only marks newly seen buttons.
    if (routeChanged || restored || state.ticks % 8 === 0) patchRowMenus();
  }

  function schedule(delay) {
    if (state.timer) return;
    state.timer = window.setTimeout(function () {
      state.timer = 0;
      refresh();
    }, delay || 450);
  }

  function startObserver() {
    if (state.observer || typeof MutationObserver !== 'function') return;
    var root = document.documentElement;
    if (!root) return;
    state.observer = new MutationObserver(function () {
      schedule(450);
    });
    // childList only: attribute changes (streaming text, class toggles) are the
    // majority of mutations on a chat page and none of them need this code.
    state.observer.observe(root, { childList: true, subtree: true });
  }

  function bindWatchers() {
    if (state.bound) return;
    state.bound = true;
    window.addEventListener('popstate', function () {
      schedule(250);
    });
    window.addEventListener('hashchange', function () {
      schedule(250);
    });
    window.addEventListener('pageshow', function () {
      schedule(60);
    });
    document.addEventListener('visibilitychange', function () {
      if (!document.hidden) schedule(120);
    });
    // Close the floating rail when tapping elsewhere on the page.
    document.addEventListener(
      'click',
      function (event) {
        var rail = document.getElementById(RAIL_ID);
        var fab = document.getElementById(FAB_ID);
        if (!rail || !rail.classList.contains('au-open')) return;
        if (rail.contains(event.target) || (fab && fab.contains(event.target))) return;
        rail.classList.remove('au-open');
        if (fab) fab.setAttribute('aria-expanded', 'false');
      },
      true
    );
  }

  function destroy() {
    if (state.observer) {
      state.observer.disconnect();
      state.observer = null;
    }
    if (state.timer) {
      window.clearTimeout(state.timer);
      state.timer = 0;
    }
    remove(document.getElementById(PANEL_ID));
    removeFab();
    remove(document.getElementById(STYLE_ID));
    var root = document.documentElement;
    if (root) root.removeAttribute('data-arena-ultra');
    state.bound = false;
  }

  window.__ArenaUltra = {
    version: VERSION,
    apply: function (cssText) {
      if (typeof cssText === 'string' && cssText) state.css = cssText;
      if (!hostAllowed()) return false;
      refresh();
      startObserver();
      bindWatchers();
      return true;
    },
    refresh: refresh,
    destroy: destroy
  };
})();
