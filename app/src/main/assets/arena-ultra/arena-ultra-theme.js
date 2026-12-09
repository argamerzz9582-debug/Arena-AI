/* ==========================================================================
   Arena Ultra — appearance sync for the rendered Arena page
   Injected by com.example.web.ArenaUltraInjector.

   Preserves the original 1.1.x behaviour, in this order:
   1. Ask the site for its *own* palette by writing the theme keys it already
      uses (next-themes & friends read them at boot).
   2. Mirror the polarity on <html> (data attributes + light/dark class) —
      done before probing, so Arena Ultra's palette is already applied.
   3. Invert the page only if its polarity still does not match the request
      (a site without a usable light theme), guarded by sessionStorage so it
      never loops.
   4. Return 'reload' when the page must boot again with the new palette; the
      Kotlin caller performs the single guarded reload.
   ========================================================================== */
(function () {
  'use strict';

  if (window.__ArenaUltraTheme) return;

  window.__ArenaUltraTheme = function (mode) {
    try {
      var host = (location.hostname || '').toLowerCase();
      // Never touch external auth / verification pages loaded in the WebView.
      if (!/(^|\.)(arena\.ai|lmarena\.ai)$/.test(host)) return 'ok';

      var root = document.documentElement;
      if (!root) return 'ok';

      var media = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;
      var requested = mode === 'light' || mode === 'dark' || mode === 'system' ? mode : 'system';
      var resolved = requested === 'system' ? (media && media.matches ? 'dark' : 'light') : requested;

      // --- 1. Publish the polarity first (Arena Ultra CSS keys on it) -------
      root.setAttribute('data-arena-theme', resolved);
      root.setAttribute('data-color-mode', resolved);
      root.style.colorScheme = resolved;
      if (resolved === 'dark') {
        root.classList.add('dark');
        root.classList.remove('light');
      } else {
        root.classList.add('light');
        root.classList.remove('dark');
      }

      // --- 2. Ask the site for its native palette --------------------------
      try {
        var keys = ['theme', 'arena-theme', 'arena_theme', 'color-theme', 'color-theme-mode'];
        for (var i = 0; i < localStorage.length; i++) {
          var storedKey = localStorage.key(i);
          if (storedKey && /theme/i.test(storedKey) && keys.indexOf(storedKey) < 0) {
            keys.push(storedKey);
          }
        }
        for (var k = 0; k < keys.length; k++) {
          var name = keys[k];
          var value = localStorage.getItem(name);
          if (value === null && name !== 'theme') continue;
          if (value !== requested) localStorage.setItem(name, requested);
        }
      } catch (storageError) {
        /* private mode / storage disabled: the attribute + CSS still work */
      }
      try {
        window.dispatchEvent(new StorageEvent('storage', { key: 'theme', newValue: requested }));
      } catch (eventError) {
        /* StorageEvent constructor is missing on very old WebViews */
      }

      // --- 3. Does the page actually follow the requested polarity? --------
      var pageIsDark = true;
      try {
        var probe = getComputedStyle(document.body).backgroundColor;
        var rgb = probe.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)/);
        if (rgb) {
          var luminance =
            0.2126 * parseInt(rgb[1], 10) + 0.7152 * parseInt(rgb[2], 10) + 0.0722 * parseInt(rgb[3], 10);
          pageIsDark = luminance < 128;
        }
      } catch (probeError) {
        pageIsDark = true;
      }
      var mismatch = resolved === 'light' ? pageIsDark : !pageIsDark;

      var inversion = document.getElementById('android-app-theme');
      if (mismatch) {
        if (!inversion) {
          inversion = document.createElement('style');
          inversion.id = 'android-app-theme';
          (document.head || root).appendChild(inversion);
        }
        inversion.textContent = [
          'html { background: #FFFFFF !important; filter: invert(1) hue-rotate(180deg) !important; }',
          'img, picture, video, canvas, iframe, svg image { filter: invert(1) hue-rotate(180deg) !important; }'
        ].join('\n');
      } else if (inversion) {
        inversion.textContent = '';
      }

      // --- 4. One reload per resolved theme, and only when needed ----------
      var guardKey = 'arena-theme-sync';
      var previous = null;
      try {
        previous = sessionStorage.getItem(guardKey);
      } catch (guardError) {
        previous = null;
      }
      if (previous !== resolved) {
        try {
          sessionStorage.setItem(guardKey, resolved);
        } catch (guardError) {
          /* ignore */
        }
        if (mismatch) return 'reload';
      }
      return 'ok';
    } catch (error) {
      return 'ok';
    }
  };
})();
