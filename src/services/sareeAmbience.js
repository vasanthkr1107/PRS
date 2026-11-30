// Dynamic Real Silk Saree Border Animation Engine for Pugazh Tex
// Uses the 7 authentic silk saree panels extracted from the boutique reference textile
// with automatic contrast matching:
//   - DARK silk borders (crimson peacock, deep burgundy floral, espresso bronze elephant, sindoor lotus)
//     on WHITE / CREAM / LIGHT pages & sections
//   - LIGHT silk borders (ivory champagne lotus, golden mustard temple, coral peach paisley)
//     on DARK BURGUNDY / DARK pages & sections

const SAREE_THEMES = {
  // ---- DARK SILK BORDERS (for light / white / champagne pages & sections) ----
  "dark-burgundy-floral": {
    id: "dark-burgundy-floral",
    tone: "dark",
    label: "Deep Burgundy · Gold Floral Brocade",
    primary: "#5A0D18",
    accent: "#3A070F",
    zari: "#D4AF37",
    imageUrl: "/images/saree-borders/dark-burgundy-floral.jpg"
  },
  "dark-bronze-elephant": {
    id: "dark-bronze-elephant",
    tone: "dark",
    label: "Espresso Bronze · Royal Elephant Zari",
    primary: "#47210D",
    accent: "#2C1206",
    zari: "#DFB864",
    imageUrl: "/images/saree-borders/dark-bronze-elephant.jpg"
  },
  "dark-crimson-peacock": {
    id: "dark-crimson-peacock",
    tone: "dark",
    label: "Ruby Crimson · Peacock Zari Border",
    primary: "#6F0815",
    accent: "#47040C",
    zari: "#E2BE68",
    imageUrl: "/images/saree-borders/dark-crimson-peacock.jpg"
  },
  "dark-sindoor-lotus": {
    id: "dark-sindoor-lotus",
    tone: "dark",
    label: "Sindoor Red · Golden Lotus Border",
    primary: "#8A0B14",
    accent: "#5A050B",
    zari: "#E5C169",
    imageUrl: "/images/saree-borders/dark-sindoor-lotus.jpg"
  },

  // ---- LIGHT SILK BORDERS (for dark burgundy / dark pages & sections) ----
  "light-ivory-lotus": {
    id: "light-ivory-lotus",
    tone: "light",
    label: "Ivory Champagne · Floral Vine & Lotus",
    primary: "#F3DEC0",
    accent: "#C98D3B",
    zari: "#C8923E",
    imageUrl: "/images/saree-borders/light-ivory-lotus.jpg"
  },
  "light-mustard-temple": {
    id: "light-mustard-temple",
    tone: "light",
    label: "Golden Mustard · Temple Leaf Zari",
    primary: "#D98A0C",
    accent: "#9E5C04",
    zari: "#F7DC88",
    imageUrl: "/images/saree-borders/light-mustard-temple.jpg"
  },
  "light-peach-paisley": {
    id: "light-peach-paisley",
    tone: "light",
    label: "Coral Peach · Mango Paisley Zari",
    primary: "#E98B6F",
    accent: "#B8553D",
    zari: "#F7D994",
    imageUrl: "/images/saree-borders/light-peach-paisley.jpg"
  }
};

const DARK_POOL = [
  "dark-burgundy-floral",
  "dark-bronze-elephant",
  "dark-crimson-peacock",
  "dark-sindoor-lotus"
];

const LIGHT_POOL = [
  "light-ivory-lotus",
  "light-mustard-temple",
  "light-peach-paisley"
];

// Give each page its own starting offset so navigating page-to-page always presents a fresh silk border
const ROUTE_OFFSETS = [
  { match: (p) => p === "/" || p === "", darkOffset: 0, lightOffset: 0 },
  { match: (p) => p.startsWith("/collections"), darkOffset: 1, lightOffset: 1 },
  { match: (p) => p.startsWith("/product/"), darkOffset: 2, lightOffset: 2 },
  { match: (p) => p === "/cart", darkOffset: 3, lightOffset: 0 },
  { match: (p) => p === "/checkout", darkOffset: 0, lightOffset: 1 },
  { match: (p) => p === "/about", darkOffset: 1, lightOffset: 1 },
  { match: (p) => p === "/story", darkOffset: 2, lightOffset: 2 },
  { match: (p) => p === "/reviews", darkOffset: 3, lightOffset: 0 },
  { match: (p) => p === "/contact", darkOffset: 1, lightOffset: 2 },
  { match: (p) => p.startsWith("/account"), darkOffset: 2, lightOffset: 0 },
  { match: (p) => p === "/login" || p === "/signup" || p === "/forgot-password" || p === "/reset-password", darkOffset: 0, lightOffset: 0 },
  { match: (p) => p.startsWith("/admin"), darkOffset: 0, lightOffset: 0 }
];

const DARK_SECTION_CLASSES = [
  "hero-section",
  "why-us-section",
  "info-hero-banner",
  "collections-hero",
  "account-banner-card",
  "admin-sidebar",
  "site-footer"
];

let stageEl = null;
let routeVeilEl = null;
let activeBufferIndex = 0;
let currentThemeId = null;
let lastRoutePath = null;
let observedSections = [];
let revealObserver = null;
let scrollRafId = null;
let initialized = false;

function prefersReducedMotion() {
  return typeof window !== "undefined"
    && window.matchMedia
    && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
}

function getRouteOffsets(pathname) {
  const clean = pathname || "/";
  const found = ROUTE_OFFSETS.find((entry) => entry.match(clean));
  return found || { darkOffset: 0, lightOffset: 0 };
}

/**
 * Determines whether a section/container has a dark surface background
 * so we can automatically contrast it with a LIGHT silk border (or DARK silk border on light pages).
 */
function isDarkSurface(el) {
  if (!el) return false;
  for (const cls of DARK_SECTION_CLASSES) {
    if (el.classList.contains(cls)) return true;
  }

  let node = el;
  while (node && node !== document.documentElement) {
    const bg = window.getComputedStyle(node).backgroundColor;
    const match = bg && bg.match(/rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)/);
    if (match) {
      const alpha = match[4] !== undefined ? parseFloat(match[4]) : 1;
      if (alpha >= 0.45) {
        const r = Number(match[1]);
        const g = Number(match[2]);
        const b = Number(match[3]);
        // Perceived luminance (Rec. 709)
        const luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b;
        return luminance < 130;
      }
    }
    node = node.parentElement;
  }
  return false;
}

function applyThemeToBuffer(bufferKey, theme) {
  if (!stageEl || !theme) return;
  const layers = stageEl.querySelectorAll(`.saree-layer--${bufferKey}`);
  layers.forEach((layer) => {
    layer.style.setProperty("--saree-border-img", `url("${theme.imageUrl}")`);
    layer.style.setProperty("--saree-primary", theme.primary);
    layer.style.setProperty("--saree-accent", theme.accent);
    layer.style.setProperty("--saree-zari", theme.zari);
  });
}

function transitionToTheme(themeId, immediate = false) {
  const theme = SAREE_THEMES[themeId] || SAREE_THEMES["dark-burgundy-floral"];
  if (!stageEl) return;
  if (currentThemeId === theme.id && !immediate) return;

  currentThemeId = theme.id;
  stageEl.dataset.activeSaree = theme.id;
  stageEl.dataset.sareeTone = theme.tone;
  stageEl.style.setProperty("--saree-active-primary", theme.primary);
  stageEl.style.setProperty("--saree-active-zari", theme.zari);

  const nextBufferIndex = immediate ? 0 : (activeBufferIndex === 0 ? 1 : 0);
  const nextKey = nextBufferIndex === 0 ? "a" : "b";
  const prevKey = nextBufferIndex === 0 ? "b" : "a";

  applyThemeToBuffer(nextKey, theme);

  stageEl.querySelectorAll(`.saree-layer--${nextKey}`).forEach((el) => {
    el.classList.add("is-visible");
  });
  stageEl.querySelectorAll(`.saree-layer--${prevKey}`).forEach((el) => {
    el.classList.remove("is-visible");
  });

  activeBufferIndex = nextBufferIndex;
}

function triggerPageDrapeSweep(theme) {
  if (!routeVeilEl || prefersReducedMotion() || !theme) return;
  routeVeilEl.style.setProperty("--veil-primary", theme.primary);
  routeVeilEl.style.setProperty("--veil-zari", theme.zari);
  routeVeilEl.classList.remove("is-sweeping");
  void routeVeilEl.offsetWidth;
  routeVeilEl.classList.add("is-sweeping");
}

function updateThemeFromScrollPosition() {
  if (!observedSections.length) return;
  const focusY = window.innerHeight * 0.42;
  let chosen = observedSections[0];
  let bestDist = Infinity;

  for (const sec of observedSections) {
    const rect = sec.getBoundingClientRect();
    if (rect.top <= focusY && rect.bottom >= focusY) {
      chosen = sec;
      bestDist = 0;
      break;
    }
    const dist = Math.min(Math.abs(rect.top - focusY), Math.abs(rect.bottom - focusY));
    if (dist < bestDist) {
      bestDist = dist;
      chosen = sec;
    }
  }

  if (chosen && chosen.dataset.sareeTheme) {
    transitionToTheme(chosen.dataset.sareeTheme, false);
  }
}

function handleScrollParallax() {
  scrollRafId = null;
  if (!stageEl) return;

  updateThemeFromScrollPosition();

  if (prefersReducedMotion()) return;
  const scrollY = window.scrollY || window.pageYOffset || 0;
  // Gentle continuous vertical silk glide proportional to scroll
  const borderShift = Math.round((scrollY * 0.16) % 280);
  stageEl.style.setProperty("--saree-scroll-y", `${-borderShift}px`);
}

function onWindowScroll() {
  if (scrollRafId !== null) return;
  scrollRafId = window.requestAnimationFrame(handleScrollParallax);
}

function cleanupObservers() {
  observedSections = [];
  if (revealObserver) {
    revealObserver.disconnect();
    revealObserver = null;
  }
}

function decorateAndObserveSections(pathname) {
  cleanupObservers();

  const mainEl = document.getElementById("main-content");
  if (!mainEl) return;

  let sections = Array.from(mainEl.querySelectorAll("section"));
  if (sections.length === 0) {
    sections = Array.from(
      mainEl.querySelectorAll(
        ".collections-controls-bar, .catalog-stage, .product-detail-container, .related-sarees-section, .cart-layout-grid, .checkout-step-block, .account-banner-card, .account-layout-grid, .auth-card-wrapper, .admin-layout"
      )
    );
  }
  if (sections.length === 0) {
    sections = [mainEl];
  }

  const isAdminRoute = pathname.startsWith("/admin");
  const reducedMotion = prefersReducedMotion();
  const offsets = getRouteOffsets(pathname);
  let darkCursor = offsets.darkOffset;
  let lightCursor = offsets.lightOffset;

  sections.forEach((sec, idx) => {
    const surfaceIsDark = isDarkSurface(sec);
    // Contrast rule: DARK surface -> LIGHT silk border; LIGHT/WHITE surface -> DARK silk border
    const themeId = surfaceIsDark
      ? LIGHT_POOL[lightCursor++ % LIGHT_POOL.length]
      : DARK_POOL[darkCursor++ % DARK_POOL.length];
    const theme = SAREE_THEMES[themeId];
    sec.dataset.sareeTheme = theme.id;

    if (!isAdminRoute && idx > 0 && !sec.classList.contains("hero-section")) {
      sec.classList.add("saree-themed-section");
      sec.style.setProperty("--section-saree-primary", theme.primary);
      sec.style.setProperty("--section-saree-zari", theme.zari);
      sec.style.setProperty("--section-saree-accent", theme.accent);
    }

    if (!reducedMotion && !isAdminRoute && idx > 0) {
      sec.classList.add("saree-reveal-ready");
    }
  });

  observedSections = sections;

  // Apply the top section's exact contrast-matched theme right away
  if (sections[0]?.dataset.sareeTheme) {
    const firstTheme = SAREE_THEMES[sections[0].dataset.sareeTheme];
    const isRouteChange = lastRoutePath !== null && lastRoutePath !== pathname;
    if (isRouteChange && !isAdminRoute) {
      triggerPageDrapeSweep(firstTheme);
    }
    transitionToTheme(firstTheme.id, !isRouteChange);
  }
  lastRoutePath = pathname;

  if (sections.length <= 1 || typeof IntersectionObserver === "undefined") {
    return;
  }

  if (!reducedMotion && !isAdminRoute) {
    revealObserver = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-saree-revealed");
            revealObserver?.unobserve(entry.target);
          }
        });
      },
      { rootMargin: "0px 0px -8% 0px", threshold: 0.06 }
    );

    sections.forEach((sec, idx) => {
      if (idx > 0) revealObserver.observe(sec);
    });
  }
}

export function initSareeAmbience() {
  if (typeof document === "undefined" || initialized) return;
  initialized = true;

  // Preload all 7 real silk border strips smoothly in the background so scroll transitions are instant
  Object.values(SAREE_THEMES).forEach((t) => {
    const img = new Image();
    img.src = t.imageUrl;
  });

  stageEl = document.createElement("div");
  stageEl.id = "saree-ambience";
  stageEl.className = "saree-ambience";
  stageEl.setAttribute("aria-hidden", "true");
  stageEl.innerHTML = `
    <div class="saree-edge saree-edge--left">
      <div class="saree-layer saree-layer--a is-visible"></div>
      <div class="saree-layer saree-layer--b"></div>
      <div class="saree-zari-glint"></div>
    </div>
    <div class="saree-edge saree-edge--right">
      <div class="saree-layer saree-layer--a is-visible"></div>
      <div class="saree-layer saree-layer--b"></div>
      <div class="saree-zari-glint"></div>
    </div>
  `;

  routeVeilEl = document.createElement("div");
  routeVeilEl.id = "saree-route-veil";
  routeVeilEl.className = "saree-route-veil";
  routeVeilEl.setAttribute("aria-hidden", "true");

  document.body.appendChild(stageEl);
  document.body.appendChild(routeVeilEl);

  transitionToTheme("light-ivory-lotus", true);

  window.addEventListener("scroll", onWindowScroll, { passive: true });
}

export function updateSareeAmbienceForRoute(pathname = "/") {
  if (!initialized) {
    initSareeAmbience();
  }
  if (!stageEl) return;

  const isAdminRoute = pathname.startsWith("/admin");
  stageEl.classList.toggle("saree-ambience--subtle", isAdminRoute);

  window.requestAnimationFrame(() => {
    decorateAndObserveSections(pathname);
    handleScrollParallax();
  });
}

export function getActiveSareeTheme() {
  return currentThemeId;
}
