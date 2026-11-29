import { getCurrentUser, isAdmin, isMember, subscribeAuth, logout } from "../services/auth.js";
import { getCartCount, subscribeCart } from "../services/cart.js";
import { escapeHtml } from "../utils/escapeHtml.js";

const PHONE = "+919443118717";
const PHONE_DISPLAY = "094431 18717";

let unsubscribeNavbarCart = null;
let unsubscribeNavbarAuth = null;

function renderAvatarInner(user, adminUser, safeUserInitial) {
  if (user && user.profileImage) {
    const safeAlt = escapeHtml(user.fullName || user.name || (adminUser ? "Admin" : "Member"));
    return `<img class="avatar-photo-img" src="${escapeHtml(user.profileImage)}" alt="${safeAlt}" />`;
  }
  return adminUser ? "🛡️" : safeUserInitial;
}

export function renderNavbar(currentPath = "") {
  const user = getCurrentUser();
  const cartCount = getCartCount();
  const adminUser = isAdmin();

  const isAuth = !!user;
  const displayName = user ? (user.fullName || user.name || "Member") : "";
  const userInitial = displayName ? displayName.charAt(0).toUpperCase() : "U";
  const firstName = displayName ? displayName.split(" ")[0] : "";
  const safeDisplayName = escapeHtml(displayName);
  const safeUserInitial = escapeHtml(userInitial);
  const safeFirstName = escapeHtml(firstName);
  const safeUserEmail = escapeHtml(user?.email || "");
  const avatarInner = renderAvatarInner(user, adminUser, safeUserInitial);

  return `
    <div class="announcement-bar">
      <span class="announcement-spark">✳</span>
      <span>Authentic Kanchipuram Silk &amp; Handloom Sarees · Chinthamaniyur, Tamil Nadu</span>
      <span class="announcement-divider">·</span>
      <a class="announcement-tel" href="tel:${PHONE}">Direct Enquiry: ${PHONE_DISPLAY}</a>
    </div>

    <header class="site-header" id="site-header">
      <div class="header-inner">
        <a class="brand-lockup" href="#/" aria-label="Pugazh Tex Home">
          <span class="brand-medallion" aria-hidden="true">
            <span></span><span></span><span></span><i></i>
          </span>
          <div class="brand-text">
            <strong class="brand-title">PUGAZH TEX</strong>
            <small class="brand-tagline">SAREES TO TREASURE</small>
          </div>
        </a>

        <nav class="nav-links" id="desktop-nav" aria-label="Primary Navigation">
          <a class="nav-link ${currentPath === "" || currentPath === "/" ? "is-active" : ""}" href="#/">Home</a>
          ${!adminUser ? `<a class="nav-link ${currentPath.startsWith("/collections") ? "is-active" : ""}" href="#/collections">Collections</a>` : ""}
          <a class="nav-link ${currentPath === "/about" ? "is-active" : ""}" href="#/about">About Us</a>
          <a class="nav-link ${currentPath === "/story" ? "is-active" : ""}" href="#/story">Our Story</a>
          <a class="nav-link ${currentPath === "/reviews" ? "is-active" : ""}" href="#/reviews">Reviews</a>
          <a class="nav-link ${currentPath === "/contact" ? "is-active" : ""}" href="#/contact">Contact</a>
          ${adminUser ? `<a class="nav-link nav-link--admin-badge ${currentPath.startsWith("/admin") ? "is-active" : ""}" href="#/admin">🛡️ Admin Dashboard</a>` : ""}
        </nav>

        <div class="header-actions">
          <a class="nav-tel-pill" href="tel:${PHONE}" aria-label="Call Pugazh Tex">
            <span class="nav-tel-icon" aria-hidden="true">↗</span>
            <span class="nav-tel-text">Call Store</span>
          </a>

          ${!adminUser ? `
          <a class="nav-icon-btn nav-bag-btn ${currentPath === "/cart" ? "is-active" : ""}" href="#/cart" aria-label="Shopping Bag, ${cartCount} items">
            <span class="bag-icon-svg" aria-hidden="true">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4Z"/><path d="M3 6h18"/><path d="M16 10a4 4 0 0 1-8 0"/>
              </svg>
            </span>
            <span class="bag-badge" id="navbar-bag-count">${cartCount}</span>
          </a>
          ` : ""}

          ${
            isAuth
              ? (adminUser
                ? `
                <div class="nav-auth-cluster">
                  <a class="nav-account-btn nav-account-btn--admin ${currentPath.startsWith("/admin") ? "is-active" : ""}" href="#/admin" aria-label="Admin Dashboard">
                    <span class="account-avatar account-avatar--admin" id="navbar-user-avatar">${avatarInner}</span>
                    <span class="account-name-short">Admin Dashboard</span>
                  </a>
                  <button class="nav-logout-btn" id="nav-logout-trigger" type="button" title="Sign Out">
                    <span class="logout-icon" aria-hidden="true">🚪</span>
                    <span>Sign Out</span>
                  </button>
                </div>
              `
                : `
                <div class="nav-auth-cluster">
                  <a class="nav-account-btn ${currentPath.startsWith("/account") ? "is-active" : ""}" href="#/account" aria-label="My Account, signed in as ${safeDisplayName}">
                    <span class="account-avatar" id="navbar-user-avatar">${avatarInner}</span>
                    <span class="account-name-short">${safeFirstName}</span>
                  </a>
                  <button class="nav-logout-btn" id="nav-logout-trigger" type="button" title="Sign Out">
                    <span class="logout-icon" aria-hidden="true">🚪</span>
                    <span>Sign Out</span>
                  </button>
                </div>
              `)
              : `
              <div class="nav-guest-btns">
                <a class="nav-auth-btn ${currentPath === "/login" ? "is-active" : ""}" href="#/login">
                  <span>Login</span>
                </a>
                <a class="nav-signup-pill ${currentPath === "/signup" ? "is-active" : ""}" href="#/signup">
                  <span>Sign Up</span>
                </a>
              </div>
            `
          }

          <button class="menu-toggle-btn" id="menu-toggle" type="button" aria-label="Open mobile navigation" aria-expanded="false" aria-controls="mobile-drawer">
            <span></span>
            <span></span>
            <span></span>
          </button>
        </div>
      </div>
    </header>

    <!-- Mobile Drawer Overlay -->
    <div class="drawer-overlay" id="drawer-overlay" aria-hidden="true"></div>

    <!-- Mobile Drawer Menu -->
    <aside class="mobile-drawer" id="mobile-drawer" aria-label="Mobile Navigation" aria-hidden="true">
      <div class="drawer-header">
        <div class="brand-lockup">
          <span class="brand-medallion" aria-hidden="true">
            <span></span><span></span><span></span><i></i>
          </span>
          <div class="brand-text">
            <strong class="brand-title">PUGAZH TEX</strong>
            <small class="brand-tagline">CHINTHAMANIYUR</small>
          </div>
        </div>
        <button class="drawer-close-btn" id="drawer-close" type="button" aria-label="Close menu">✕</button>
      </div>

      <nav class="drawer-nav">
        <a class="drawer-link ${currentPath === "" || currentPath === "/" ? "is-active" : ""}" href="#/">Home</a>
        ${!adminUser ? `
          <a class="drawer-link ${currentPath.startsWith("/collections") ? "is-active" : ""}" href="#/collections">Collections</a>
          <a class="drawer-link ${currentPath === "/cart" ? "is-active" : ""}" href="#/cart">Shopping Bag (<span id="drawer-bag-count">${cartCount}</span>)</a>
          <a class="drawer-link ${currentPath === "/account" ? "is-active" : ""}" href="#/account">My Account &amp; Orders</a>
          <a class="drawer-link ${currentPath === "/enquiries" ? "is-active" : ""}" href="#/enquiries">My Enquiries</a>
        ` : ""}
        ${adminUser ? `
          <a class="drawer-link drawer-link--admin ${currentPath.startsWith("/admin") ? "is-active" : ""}" href="#/admin">🛡️ Admin Dashboard</a>
          <a class="drawer-link" href="#/admin/products">📦 Product Management</a>
          <a class="drawer-link" href="#/admin/orders">🛍️ Order Management</a>
          <a class="drawer-link" href="#/admin/enquiries">💬 Customer Enquiries</a>
        ` : ""}
        <a class="drawer-link ${currentPath === "/about" ? "is-active" : ""}" href="#/about">About Us</a>
        <a class="drawer-link ${currentPath === "/story" ? "is-active" : ""}" href="#/story">Our Story</a>
        <a class="drawer-link ${currentPath === "/reviews" ? "is-active" : ""}" href="#/reviews">Customer Reviews</a>
        <a class="drawer-link ${currentPath === "/contact" ? "is-active" : ""}" href="#/contact">Contact &amp; Location</a>
      </nav>

      <div class="drawer-footer">
        ${
          isAuth
            ? `
          <div class="drawer-user-info">
            <span class="account-avatar" id="drawer-user-avatar">${avatarInner}</span>
            <div>
              <strong>${safeDisplayName}</strong>
              <small>${adminUser ? "Authorized Administrator" : safeUserEmail}</small>
            </div>
          </div>
          <button class="button button--outline-burgundy button--block drawer-logout-btn" id="drawer-logout-trigger" type="button">
            Sign Out
          </button>
        `
            : `
          <div class="drawer-auth-btns">
            <a class="button button--primary button--block drawer-link" href="#/login">Sign In</a>
            <a class="button button--secondary button--block drawer-link" href="#/signup">Create Account</a>
          </div>
        `
        }
        <div class="drawer-store-meta">
          <p><strong>Pugazh Tex Saree Boutique</strong></p>
          <p>2/3/1, Raja Veethi Road, Omalur VIA, Chinthamaniyur, Tamil Nadu</p>
          <p><a href="tel:${PHONE}">${PHONE_DISPLAY}</a></p>
        </div>
      </div>
    </aside>
  `;
}

export function initNavbarEvents() {
  const toggleBtn = document.getElementById("menu-toggle");
  const closeBtn = document.getElementById("drawer-close");
  const drawer = document.getElementById("mobile-drawer");
  const overlay = document.getElementById("drawer-overlay");

  function openDrawer() {
    drawer?.classList.add("is-open");
    drawer?.setAttribute("aria-hidden", "false");
    overlay?.classList.add("is-open");
    overlay?.setAttribute("aria-hidden", "false");
    toggleBtn?.setAttribute("aria-expanded", "true");
    document.body.style.overflow = "hidden";
  }

  function closeDrawer() {
    drawer?.classList.remove("is-open");
    drawer?.setAttribute("aria-hidden", "true");
    overlay?.classList.remove("is-open");
    overlay?.setAttribute("aria-hidden", "true");
    toggleBtn?.setAttribute("aria-expanded", "false");
    document.body.style.overflow = "";
  }

  toggleBtn?.addEventListener("click", openDrawer);
  closeBtn?.addEventListener("click", closeDrawer);
  overlay?.addEventListener("click", closeDrawer);

  document.querySelectorAll(".drawer-link").forEach((link) => {
    link.addEventListener("click", closeDrawer);
  });

  // Logout Handlers
  document.getElementById("nav-logout-trigger")?.addEventListener("click", () => {
    logout();
  });
  document.getElementById("drawer-logout-trigger")?.addEventListener("click", () => {
    closeDrawer();
    logout();
  });

  // Live Shopping Bag badge sync (updates immediately on Add to Bag, qty update, remove, clear, or login)
  function syncBagCount() {
    const count = getCartCount();
    const navBadge = document.getElementById("navbar-bag-count");
    if (navBadge) {
      navBadge.textContent = String(count);
    }
    const drawerBadge = document.getElementById("drawer-bag-count");
    if (drawerBadge) {
      drawerBadge.textContent = String(count);
    }
    const bagBtn = document.querySelector(".nav-bag-btn");
    if (bagBtn) {
      bagBtn.setAttribute("aria-label", `Shopping Bag, ${count} items`);
    }
  }

  unsubscribeNavbarCart?.();
  unsubscribeNavbarCart = subscribeCart(() => {
    syncBagCount();
  });
  syncBagCount();

  // Live Navbar Avatar sync when profile picture is uploaded or removed
  unsubscribeNavbarAuth?.();
  unsubscribeNavbarAuth = subscribeAuth((updatedUser) => {
    if (!updatedUser) return;
    const isAdminUser = updatedUser.role === "ADMIN";
    const nameStr = updatedUser.fullName || updatedUser.name || "Member";
    const initial = escapeHtml(nameStr.charAt(0).toUpperCase() || "U");
    const html = renderAvatarInner(updatedUser, isAdminUser, initial);
    const navAvatar = document.getElementById("navbar-user-avatar");
    if (navAvatar) navAvatar.innerHTML = html;
    const drawerAvatar = document.getElementById("drawer-user-avatar");
    if (drawerAvatar) drawerAvatar.innerHTML = html;
  });
}
