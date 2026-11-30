package com.example.tools.htmlpreviewer

object SampleHtml {
    val DEFAULT_RESPONSIVE_PAGE: String = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Monolith — Responsive Grid &amp; External Asset Test</title>
  <!-- External Google Fonts to verify online stylesheet & font loading -->
  <link rel="preconnect" href="https://fonts.googleapis.com" />
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin />
  <link href="https://fonts.googleapis.com/css2?family=Space+Grotesk:wght@500;700&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet" />
  <style>
    :root {
      --bg: #ffffff;
      --panel: #f6f6f6;
      --border: #e5e5e5;
      --ink: #111111;
      --muted: #666666;
    }

    * { box-sizing: border-box; margin: 0; padding: 0; }

    body {
      font-family: "Space Grotesk", -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
      background: var(--bg);
      color: var(--ink);
      line-height: 1.5;
      -webkit-font-smoothing: antialiased;
    }

    .mono {
      font-family: "JetBrains Mono", ui-monospace, SFMono-Regular, Menlo, monospace;
    }

    /* Responsive Navbar */
    .navbar {
      position: sticky;
      top: 0;
      z-index: 20;
      background: #ffffff;
      border-bottom: 1px solid var(--border);
    }

    .nav-inner {
      max-width: 1200px;
      margin: 0 auto;
      padding: 0 20px;
      height: 60px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 16px;
    }

    .brand {
      display: flex;
      align-items: center;
      gap: 10px;
      font-weight: 700;
      font-size: 16px;
      letter-spacing: -0.02em;
    }

    .brand-mark {
      width: 24px;
      height: 24px;
      border-radius: 5px;
      background: var(--ink);
      color: #ffffff;
      display: grid;
      place-items: center;
      font-size: 12px;
    }

    .nav-links {
      display: none;
      align-items: center;
      gap: 24px;
      list-style: none;
    }

    .nav-links a {
      text-decoration: none;
      color: var(--muted);
      font-size: 14px;
      font-weight: 500;
      transition: color 0.15s ease;
    }

    .nav-links a:hover { color: var(--ink); }

    .nav-actions {
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .bp-pill {
      font-size: 11px;
      font-weight: 500;
      padding: 4px 9px;
      border: 1px solid var(--border);
      background: var(--panel);
      border-radius: 4px;
      color: var(--ink);
      white-space: nowrap;
    }

    .bp-pill::before { content: "MOBILE"; }

    .menu-btn {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 36px;
      height: 36px;
      border: 1px solid var(--border);
      border-radius: 6px;
      background: var(--bg);
      color: var(--ink);
      cursor: pointer;
      font-size: 16px;
    }

    .cta-btn {
      display: none;
      padding: 8px 14px;
      background: var(--ink);
      color: #ffffff;
      border: 1px solid var(--ink);
      border-radius: 6px;
      font-size: 13px;
      font-weight: 500;
      cursor: pointer;
    }

    .mobile-menu {
      display: none;
      border-top: 1px solid var(--border);
      background: var(--panel);
      padding: 12px 20px 16px;
    }

    .mobile-menu.open { display: block; }

    .mobile-menu a {
      display: block;
      padding: 10px 0;
      color: var(--ink);
      text-decoration: none;
      font-size: 14px;
      border-bottom: 1px solid var(--border);
    }

    .mobile-menu a:last-child { border-bottom: none; }

    /* Main Container */
    .container {
      max-width: 1200px;
      margin: 0 auto;
      padding: 32px 20px 56px;
    }

    /* Hero + Online Architectural Media Showcase */
    .hero {
      padding: 24px;
      border: 1px solid var(--border);
      background: var(--panel);
      border-radius: 8px;
      margin-bottom: 28px;
      display: grid;
      grid-template-columns: 1fr;
      gap: 20px;
      align-items: center;
    }

    .eyebrow {
      font-size: 11px;
      letter-spacing: 0.08em;
      text-transform: uppercase;
      color: var(--muted);
      margin-bottom: 10px;
    }

    .hero h1 {
      font-size: clamp(26px, 3.6vw, 46px);
      line-height: 1.08;
      letter-spacing: -0.03em;
      font-weight: 700;
      margin-bottom: 12px;
    }

    .hero p {
      color: var(--muted);
      font-size: 15px;
      max-width: 54ch;
      margin-bottom: 18px;
    }

    .metrics-box {
      border: 1px solid var(--border);
      background: var(--bg);
      border-radius: 6px;
      padding: 12px 14px;
      font-size: 12px;
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 10px;
    }

    .metric-label {
      color: var(--muted);
      font-size: 10px;
      text-transform: uppercase;
      letter-spacing: 0.06em;
      display: block;
      margin-bottom: 2px;
    }

    .metric-val {
      font-weight: 500;
      font-size: 13px;
      color: var(--ink);
    }

    /* External Image Card with clean fallback surface */
    .media-frame {
      position: relative;
      border: 1px solid var(--border);
      border-radius: 6px;
      overflow: hidden;
      background: linear-gradient(135deg, #ececec 0%, #dcdcdc 100%);
      aspect-ratio: 16 / 10;
    }

    .media-frame img {
      width: 100%;
      height: 100%;
      object-fit: cover;
      display: block;
    }

    .media-caption {
      position: absolute;
      left: 10px;
      bottom: 10px;
      background: rgba(17, 17, 17, 0.86);
      color: #ffffff;
      font-size: 10px;
      padding: 4px 8px;
      border-radius: 4px;
      letter-spacing: 0.03em;
    }

    /* Section Header */
    .section-head {
      display: flex;
      align-items: baseline;
      justify-content: space-between;
      margin-bottom: 14px;
      gap: 12px;
    }

    .section-head h2 {
      font-size: 15px;
      font-weight: 700;
      letter-spacing: -0.01em;
    }

    .grid-hint {
      font-size: 11px;
      color: var(--muted);
    }

    .grid-hint::after { content: "1 column (< 640px)"; }

    /* Responsive Card Grid */
    .card-grid {
      display: grid;
      grid-template-columns: 1fr;
      gap: 16px;
    }

    .card {
      border: 1px solid var(--border);
      border-radius: 8px;
      background: var(--bg);
      padding: 20px;
      display: flex;
      flex-direction: column;
      justify-content: space-between;
      min-height: 164px;
    }

    .card-top {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 14px;
    }

    .card-index {
      font-size: 11px;
      color: var(--muted);
    }

    .card-tag {
      font-size: 10px;
      padding: 2px 7px;
      border: 1px solid var(--border);
      border-radius: 4px;
      background: var(--panel);
      color: var(--ink);
    }

    .card h3 {
      font-size: 16px;
      font-weight: 700;
      letter-spacing: -0.015em;
      margin-bottom: 6px;
    }

    .card p {
      font-size: 13px;
      color: var(--muted);
    }

    .card-foot {
      margin-top: 18px;
      padding-top: 12px;
      border-top: 1px solid var(--border);
      display: flex;
      justify-content: space-between;
      font-size: 11px;
      color: var(--muted);
    }

    /* Footer */
    footer {
      margin-top: 40px;
      padding-top: 18px;
      border-top: 1px solid var(--border);
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      gap: 10px;
      font-size: 11px;
      color: var(--muted);
    }

    /* Tablet Breakpoint (>= 640px) */
    @media (min-width: 640px) {
      .bp-pill::before { content: "TABLET"; }
      .grid-hint::after { content: "2 columns (640px – 1023px)"; }
      .card-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
      .nav-links { display: flex; }
      .menu-btn { display: none; }
      .mobile-menu.open { display: none; }
      .cta-btn { display: inline-flex; }
      .hero { padding: 32px; }
    }

    /* Desktop Breakpoint (>= 1024px) */
    @media (min-width: 1024px) {
      .bp-pill::before { content: "DESKTOP"; }
      .grid-hint::after { content: "3 columns (>= 1024px)"; }
      .card-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
      .hero {
        grid-template-columns: 1.25fr 1fr;
        padding: 40px;
        gap: 32px;
      }
      .container { padding: 44px 28px 64px; }
    }
  </style>
</head>
<body>
  <header class="navbar">
    <div class="nav-inner">
      <div class="brand">
        <span class="brand-mark mono">M</span>
        <span>Monolith UI</span>
      </div>
      <ul class="nav-links">
        <li><a href="#grid">Components</a></li>
        <li><a href="#grid">Breakpoints</a></li>
        <li><a href="#grid">Typography</a></li>
        <li><a href="#grid">Assets</a></li>
      </ul>
      <div class="nav-actions">
        <span class="bp-pill mono"></span>
        <button class="cta-btn" type="button">Inspect</button>
        <button class="menu-btn" type="button" aria-label="Toggle Menu" onclick="toggleMenu()">&#9776;</button>
      </div>
    </div>
    <nav id="mobileMenu" class="mobile-menu">
      <a href="#grid" onclick="toggleMenu()">Components</a>
      <a href="#grid" onclick="toggleMenu()">Breakpoints</a>
      <a href="#grid" onclick="toggleMenu()">Typography</a>
      <a href="#grid" onclick="toggleMenu()">Assets</a>
    </nav>
  </header>

  <main class="container">
    <section class="hero">
      <div>
        <div class="eyebrow mono">SPACE GROTESK · RESPONSIVE SANDBOX</div>
        <h1>Test CSS breakpoints and live CDN assets.</h1>
        <p>Switch presets or scrub the width slider to inspect media queries, Space Grotesk from Google Fonts, and external photography inside an isolated viewport.</p>
        <div class="metrics-box mono">
          <div>
            <span class="metric-label">Viewport</span>
            <span class="metric-val" id="liveViewport">—</span>
          </div>
          <div>
            <span class="metric-label">Media Query</span>
            <span class="metric-val" id="liveQuery">—</span>
          </div>
          <div>
            <span class="metric-label">Orientation</span>
            <span class="metric-val" id="liveOrient">—</span>
          </div>
          <div>
            <span class="metric-label">Image Asset</span>
            <span class="metric-val" id="assetStatus">Loading…</span>
          </div>
        </div>
      </div>

      <figure class="media-frame">
        <img
          src="https://images.unsplash.com/photo-1513694203232-719a280e022f?auto=format&fit=crop&w=800&q=75"
          alt="Minimalist architectural interior"
          loading="lazy"
          decoding="async"
          onload="markAssetStatus('Loaded (HTTPS)')"
          onerror="markAssetStatus('Offline fallback')"
        />
        <figcaption class="media-caption mono">unsplash.com · no-referrer</figcaption>
      </figure>
    </section>

    <div id="grid" class="section-head">
      <h2>Responsive Grid Modules</h2>
      <span class="grid-hint mono"></span>
    </div>

    <section class="card-grid">
      <article class="card">
        <div>
          <div class="card-top">
            <span class="card-index mono">01</span>
            <span class="card-tag mono">Google Fonts</span>
          </div>
          <h3>External Webfonts</h3>
          <p>Loads Space Grotesk and JetBrains Mono directly from fonts.googleapis.com with zero CSP or referrer blocks.</p>
        </div>
        <div class="card-foot mono"><span>fonts.googleapis.com</span><span>live</span></div>
      </article>

      <article class="card">
        <div>
          <div class="card-top">
            <span class="card-index mono">02</span>
            <span class="card-tag mono">CSS Grid</span>
          </div>
          <h3>Multi-Column Tracks</h3>
          <p>Transitions cleanly from 1 column on Phone to 2 columns on Tablet and 3 balanced columns on Desktop displays.</p>
        </div>
        <div class="card-foot mono"><span>repeat(1|2|3, 1fr)</span><span>fluid</span></div>
      </article>

      <article class="card">
        <div>
          <div class="card-top">
            <span class="card-index mono">03</span>
            <span class="card-tag mono">no-referrer</span>
          </div>
          <h3>Online Images &amp; CDNs</h3>
          <p>Protocol-relative URLs auto-upgrade to HTTPS and a no-referrer meta policy prevents hotlink 403 errors.</p>
        </div>
        <div class="card-foot mono"><span>https:// normalized</span><span>verified</span></div>
      </article>
    </section>

    <footer class="mono">
      <span>Monolith Sample · DevKit HTML Previewer</span>
      <span>External assets + local sandbox</span>
    </footer>
  </main>

  <script>
    function toggleMenu() {
      const el = document.getElementById('mobileMenu');
      if (el) el.classList.toggle('open');
    }

    function markAssetStatus(label) {
      const el = document.getElementById('assetStatus');
      if (el) el.textContent = label;
    }

    function updateMetrics() {
      const w = window.innerWidth;
      const h = window.innerHeight;
      const vp = document.getElementById('liveViewport');
      const or = document.getElementById('liveOrient');
      const mq = document.getElementById('liveQuery');
      if (vp) vp.textContent = w + ' × ' + h;
      if (or) or.textContent = w >= h ? 'Landscape' : 'Portrait';
      if (mq) mq.textContent = w >= 1024 ? '>= 1024px' : (w >= 640 ? '>= 640px' : '< 640px');
    }

    window.addEventListener('resize', updateMetrics);
    updateMetrics();
  </script>
</body>
</html>
    """.trimIndent()
}
