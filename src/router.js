import { isAuthenticated, isAdmin, getCurrentUser } from "./services/auth.js";
import { showToast } from "./components/toast.js";
import { updateSareeAmbienceForRoute } from "./services/sareeAmbience.js";

import { renderNavbar, initNavbarEvents } from "./components/navbar.js";
import { renderFooter } from "./components/footer.js";

import { renderHomePage, initHomeEvents } from "./pages/home.js";
import { renderCollectionsPage, initCollectionsEvents } from "./pages/collections.js";
import { renderProductDetailPage, initProductDetailEvents } from "./pages/productDetail.js";
import { renderCartPage, initCartEvents } from "./pages/cart.js";
import { renderCheckoutPage, initCheckoutEvents } from "./pages/checkout.js";
import { renderLoginPage, initLoginEvents, renderSignupPage, initSignupEvents, renderForgotPasswordPage, initForgotPasswordEvents, renderResetPasswordPage, initResetPasswordEvents } from "./pages/auth.js";
import { renderAccountPage, initAccountEvents } from "./pages/account.js";
import { renderAboutPage, renderStoryPage, renderReviewsPage, initReviewsEvents, renderContactPage } from "./pages/info.js";
import { renderAdminPage, initAdminEvents } from "./pages/admin.js";

const MEMBER_PROTECTED_PREFIXES = [
  "/collections",
  "/product",
  "/cart",
  "/checkout",
  "/account",
  "/wishlist",
  "/orders",
  "/enquiries"
];

function isMemberRouteProtected(path) {
  return MEMBER_PROTECTED_PREFIXES.some(
    (prefix) => path === prefix || path.startsWith(`${prefix}/`) || path.startsWith(`${prefix}?`)
  );
}

function parseHash(hashString) {
  const clean = (hashString || "").replace(/^#/, "").trim();
  const [pathAndQuery] = clean.split("#");
  const [pathname, queryString] = (pathAndQuery || "/").split("?");

  const params = {};
  if (queryString) {
    const searchParams = new URLSearchParams(queryString);
    for (const [k, v] of searchParams.entries()) {
      params[k] = v;
    }
  }

  return {
    pathname: pathname.startsWith("/") ? pathname : `/${pathname}`,
    params,
    fullHash: `#${clean}`
  };
}

export class AppRouter {
  constructor(mountElement) {
    this.mount = mountElement;
    this.currentRoute = null;
    this.init();
  }

  init() {
    window.addEventListener("hashchange", () => this.handleRoute());
    // Initial route handling
    this.handleRoute();
  }

  navigate(hash) {
    window.location.hash = hash;
  }

  handleRoute() {
    const rawHash = window.location.hash || "#/";
    const { pathname, params, fullHash } = parseHash(rawHash);

    // 1. ADMIN ROUTE GUARD
    if (pathname === "/admin" || pathname.startsWith("/admin/")) {
      if (!isAuthenticated() || !isAdmin()) {
        showToast("Administrator access required. Please sign in with admin credentials.", "error");
        const loginUrl = `#/login?role=admin&returnUrl=${encodeURIComponent(fullHash)}`;
        window.location.hash = loginUrl;
        return;
      }
    }

    // 2. MEMBER PROTECTED ROUTE GUARD
    if (isMemberRouteProtected(pathname)) {
      if (!isAuthenticated()) {
        showToast("Please sign in to access boutique collections and shopping features.", "info");
        const loginUrl = `#/login?returnUrl=${encodeURIComponent(fullHash)}`;
        window.location.hash = loginUrl;
        return;
      }

      // If an authenticated ADMIN visits customer shopping pages, redirect to admin dashboard
      if (isAdmin()) {
        showToast("Redirected to Admin Dashboard.", "info");
        window.location.hash = "#/admin";
        return;
      }
    }

    // 3. AUTH PAGES GUARD: Redirect away if already logged in
    if (pathname === "/login" || pathname === "/signup") {
      if (isAuthenticated()) {
        if (isAdmin()) {
          window.location.hash = "#/admin";
          return;
        }
        const dest = params.returnUrl ? decodeURIComponent(params.returnUrl) : "#/collections";
        window.location.hash = dest;
        return;
      }
    }

    // 4. SHORTCUTS & REDIRECTS
    if (pathname === "/wishlist") {
      window.location.hash = "#/account?tab=wishlist";
      return;
    }
    if (pathname === "/orders") {
      window.location.hash = "#/account?tab=orders";
      return;
    }
    if (pathname === "/enquiries") {
      window.location.hash = "#/account?tab=enquiries";
      return;
    }

    this.render(pathname, params);
  }

  render(pathname, params) {
    // Reset scroll lock and ensure all modal backdrops/drawer overlays are closed
    document.body.style.overflow = "";
    document.querySelectorAll(".drawer-overlay, .admin-modal-backdrop, .enquiry-modal-backdrop").forEach((el) => {
      el.classList.remove("is-open");
      el.classList.add("is-hidden");
      el.setAttribute("aria-hidden", "true");
    });

    let mainContentHtml = "";
    let afterRenderHook = () => {};
    let isAdminView = false;

    if (pathname === "/" || pathname === "") {
      mainContentHtml = renderHomePage();
      afterRenderHook = () => initHomeEvents();
    } else if (pathname === "/collections") {
      mainContentHtml = renderCollectionsPage(params);
      afterRenderHook = () => initCollectionsEvents(params);
    } else if (pathname.startsWith("/product/")) {
      const productId = pathname.replace("/product/", "").trim();
      mainContentHtml = renderProductDetailPage(productId);
      afterRenderHook = () => initProductDetailEvents(productId);
    } else if (pathname === "/cart") {
      mainContentHtml = renderCartPage();
      afterRenderHook = () => initCartEvents(() => this.render(pathname, params));
    } else if (pathname === "/checkout") {
      mainContentHtml = renderCheckoutPage();
      afterRenderHook = () => initCheckoutEvents();
    } else if (pathname === "/login") {
      const returnUrl = params.returnUrl ? decodeURIComponent(params.returnUrl) : "";
      mainContentHtml = renderLoginPage(returnUrl);
      afterRenderHook = () => initLoginEvents(returnUrl);
    } else if (pathname === "/signup") {
      const returnUrl = params.returnUrl ? decodeURIComponent(params.returnUrl) : "";
      mainContentHtml = renderSignupPage(returnUrl);
      afterRenderHook = () => initSignupEvents(returnUrl);
    } else if (pathname === "/forgot-password") {
      mainContentHtml = renderForgotPasswordPage();
      afterRenderHook = () => initForgotPasswordEvents();
    } else if (pathname === "/reset-password") {
      const token = params.token || "";
      mainContentHtml = renderResetPasswordPage(token);
      afterRenderHook = () => initResetPasswordEvents(token);
    } else if (pathname === "/account") {
      const tab = params.tab || "overview";
      mainContentHtml = renderAccountPage(tab);
      afterRenderHook = () => initAccountEvents(() => this.render(pathname, params));
    } else if (pathname === "/admin" || pathname.startsWith("/admin/")) {
      isAdminView = true;
      const subtab = pathname.replace("/admin", "").replace(/^\//, "").trim() || "dashboard";
      mainContentHtml = renderAdminPage(subtab);
      afterRenderHook = () => initAdminEvents(subtab, () => this.render(pathname, params));
    } else if (pathname === "/about") {
      mainContentHtml = renderAboutPage();
    } else if (pathname === "/story") {
      mainContentHtml = renderStoryPage();
    } else if (pathname === "/reviews") {
      mainContentHtml = renderReviewsPage();
      afterRenderHook = () => initReviewsEvents(() => this.render(pathname, params));
    } else if (pathname === "/contact") {
      mainContentHtml = renderContactPage();
    } else {
      // 404 Fallback
      mainContentHtml = `
        <div class="page-404">
          <div class="container not-found-container">
            <span class="nf-icon">✳</span>
            <h2>Page Not Found</h2>
            <p>The page you requested does not exist or may have been relocated.</p>
            <a class="button button--primary" href="#/">Return to Homepage ↗</a>
          </div>
        </div>
      `;
    }

    // Assemble page:
    // If Admin view, we provide a full-screen administrative workspace
    if (isAdminView) {
      this.mount.innerHTML = `
        ${renderNavbar(pathname)}
        <main id="main-content" role="main" class="admin-main-wrapper">
          ${mainContentHtml}
        </main>
      `;
    } else {
      this.mount.innerHTML = `
        ${renderNavbar(pathname)}
        <main id="main-content" role="main">
          ${mainContentHtml}
        </main>
        ${renderFooter()}
      `;
    }

    // Initialize Navbar interactions
    initNavbarEvents();

    // Execute view-specific scripts
    try {
      afterRenderHook();
    } catch (err) {
      console.error("View initialization error:", err);
    }

    // Smooth scroll to top on page transition
    window.scrollTo({ top: 0, behavior: "instant" });

    // Trigger page-to-page & scroll-based saree fabric transitions
    updateSareeAmbienceForRoute(pathname);
  }
}
