import { getCurrentUser, logout, updateProfile, uploadProfilePicture, removeProfilePicture } from "../services/auth.js";
import { getMyOrders } from "../services/orders.js";
import { getMyEnquiries, sendCustomerMessage } from "../services/enquiries.js";
import { getWishlist, removeFromWishlist, addToCart, getCartCount } from "../services/cart.js";
import { formatPrice } from "../data/products.js";
import { showToast } from "../components/toast.js";
import { escapeHtml } from "../utils/escapeHtml.js";

const ALLOWED_AVATAR_TYPES = new Set(["image/jpeg", "image/jpg", "image/png", "image/webp"]);
const MAX_AVATAR_BYTES = 5 * 1024 * 1024;

function validateAvatarFile(file) {
  if (!file) return "Please select an image file.";
  const ext = (file.name.split(".").pop() || "").toLowerCase();
  if (!["jpg", "jpeg", "png", "webp"].includes(ext) || (file.type && !ALLOWED_AVATAR_TYPES.has(file.type.toLowerCase()))) {
    return "Please select a JPG, PNG, or WEBP image from your computer.";
  }
  if (file.size > MAX_AVATAR_BYTES) {
    return "Profile picture must be 5 MB or smaller.";
  }
  return null;
}

function renderAccountAvatarContent(user, fallbackInitial) {
  if (user?.profileImage) {
    const safeName = escapeHtml(user.fullName || user.name || "Member");
    return `<img class="avatar-photo-img" src="${escapeHtml(user.profileImage)}" alt="${safeName}" />`;
  }
  return fallbackInitial;
}

export function renderAccountPage(activeTab = "overview") {
  const user = getCurrentUser();
  if (!user) {
    return `<div class="page-account"><p>Redirecting to login…</p></div>`;
  }

  const wishlist = getWishlist();
  const cartCount = getCartCount();
  const userInitial = escapeHtml(user.fullName ? user.fullName.charAt(0).toUpperCase() : (user.name ? user.name.charAt(0).toUpperCase() : "U"));
  const displayName = escapeHtml(user.fullName || user.name || "Silk Club Member");
  const avatarInner = renderAccountAvatarContent(user, userInitial);

  return `
    <div class="page-account" id="top">
      <div class="container account-container">
        <!-- Dashboard Top Banner -->
        <div class="account-banner-card">
          <div class="account-banner-avatar-wrap">
            <div class="account-avatar-large" id="account-banner-avatar">${avatarInner}</div>
            <input type="file" id="banner-avatar-input" class="is-hidden" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp" />
            <button type="button" class="account-avatar-quick-btn" id="banner-avatar-btn">Change Photo</button>
          </div>
          <div class="account-user-meta">
            <span class="account-badge-pill">Boutique Silk Club Member</span>
            <h1 class="account-welcome-name">Vanakkam, ${displayName}</h1>
            <p class="account-contact-line">${escapeHtml(user.email)} · +91 ${escapeHtml(user.phone)}</p>
          </div>
          <div class="account-banner-cta">
            <button class="button button--gold-outline account-logout-header-btn" id="account-logout-btn-header" type="button">
              Sign Out
            </button>
          </div>
        </div>

        <!-- Dashboard Layout: Sidebar + Content -->
        <div class="account-layout-grid">
          <!-- Navigation Tabs Column -->
          <aside class="account-nav-sidebar">
            <nav class="account-tabs-list" role="tablist">
              <button class="account-tab-link ${activeTab === "overview" ? "is-active" : ""}" type="button" data-tab="overview">
                <span class="tab-icon">◈</span>
                <span>Dashboard Overview</span>
              </button>
              <button class="account-tab-link ${activeTab === "orders" ? "is-active" : ""}" type="button" data-tab="orders">
                <span class="tab-icon">📦</span>
                <span>My Orders</span>
              </button>
              <button class="account-tab-link ${activeTab === "enquiries" ? "is-active" : ""}" type="button" data-tab="enquiries">
                <span class="tab-icon">💬</span>
                <span>My Enquiries</span>
              </button>
              <button class="account-tab-link ${activeTab === "wishlist" ? "is-active" : ""}" type="button" data-tab="wishlist">
                <span class="tab-icon">♥</span>
                <span>My Wishlist (${wishlist.length})</span>
              </button>
              <button class="account-tab-link ${activeTab === "profile" ? "is-active" : ""}" type="button" data-tab="profile">
                <span class="tab-icon">✎</span>
                <span>Profile &amp; Address</span>
              </button>
              <button class="account-tab-link account-tab-link--logout" type="button" id="sidebar-logout-btn">
                <span class="tab-icon">⇦</span>
                <span>Sign Out</span>
              </button>
            </nav>

            <div class="account-sidebar-help">
              <span class="help-spark">✳</span>
              <strong>Direct Boutique Assistance</strong>
              <p>For custom fall &amp; pico or matching blouse inquiries, call us at <strong>094431 18717</strong>.</p>
            </div>
          </aside>

          <!-- Content Panel -->
          <main class="account-content-panel">
            <div id="account-tab-content-loader" class="account-loading-box is-hidden">
              <div class="spinner"></div>
              <p>Loading your details from database…</p>
            </div>

            <div id="account-tab-body">
              <!-- Dynamically populated by JS according to activeTab -->
            </div>
          </main>
        </div>
      </div>
    </div>
  `;
}

export async function initAccountEvents(refreshFn) {
  const user = getCurrentUser();
  if (!user) return;

  // Tab switcher
  const tabs = document.querySelectorAll("[data-tab]");
  tabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      const target = tab.dataset.tab;
      window.location.hash = `#/account?tab=${target}`;
    });
  });

  // Logout buttons
  const logoutHeaderBtn = document.getElementById("account-logout-btn-header");
  const logoutSidebarBtn = document.getElementById("sidebar-logout-btn");

  function handleLogout() {
    logout();
    showToast("Signed out safely. Have a wonderful day!", "info");
    window.location.hash = "#/";
  }

  logoutHeaderBtn?.addEventListener("click", handleLogout);
  logoutSidebarBtn?.addEventListener("click", handleLogout);

  // Quick profile photo upload from top banner
  const bannerAvatarBtn = document.getElementById("banner-avatar-btn");
  const bannerAvatarInput = document.getElementById("banner-avatar-input");
  bannerAvatarBtn?.addEventListener("click", () => bannerAvatarInput?.click());
  bannerAvatarInput?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const validationErr = validateAvatarFile(file);
    if (validationErr) {
      showToast(validationErr, "error");
      bannerAvatarInput.value = "";
      return;
    }
    if (bannerAvatarBtn) {
      bannerAvatarBtn.disabled = true;
      bannerAvatarBtn.textContent = "Uploading…";
    }
    const res = await uploadProfilePicture(file);
    if (res.success) {
      showToast("Profile picture updated!", "success");
      refreshFn?.();
    } else {
      showToast(res.error || "Failed to upload profile picture", "error");
      if (bannerAvatarBtn) {
        bannerAvatarBtn.disabled = false;
        bannerAvatarBtn.textContent = "Change Photo";
      }
    }
    bannerAvatarInput.value = "";
  });

  // Read current tab
  const params = new URLSearchParams((window.location.hash.split("?")[1] || ""));
  const activeTab = params.get("tab") || "overview";

  const tabBody = document.getElementById("account-tab-body");
  const loader = document.getElementById("account-tab-content-loader");

  if (!tabBody) return;

  loader?.classList.remove("is-hidden");

  try {
    if (activeTab === "overview") {
      await renderOverviewTab(tabBody, user);
    } else if (activeTab === "orders") {
      await renderOrdersTab(tabBody, user);
    } else if (activeTab === "enquiries") {
      await renderEnquiriesTab(tabBody, user);
    } else if (activeTab === "wishlist") {
      renderWishlistTab(tabBody);
    } else if (activeTab === "profile") {
      renderProfileTab(tabBody, user, refreshFn);
    }
  } catch (err) {
    console.error("Account tab render error:", err);
    tabBody.innerHTML = `
      <div class="account-error-box">
        <p>Could not load account details. Please refresh the page.</p>
      </div>
    `;
  } finally {
    loader?.classList.add("is-hidden");
  }
}

// -----------------------------------------------------------------------------
// 1. OVERVIEW TAB
// -----------------------------------------------------------------------------
async function renderOverviewTab(container, user) {
  const [orders, enquiries] = await Promise.all([
    getMyOrders(),
    getMyEnquiries()
  ]);

  const wishlist = getWishlist();
  const cartCount = getCartCount();

  container.innerHTML = `
    <div class="account-tab-pane is-active" id="pane-overview">
      <h2 class="pane-title">Account Overview</h2>
      
      <!-- Quick Stats Grid -->
      <div class="account-stats-grid">
        <div class="stat-card">
          <span class="stat-icon">📦</span>
          <strong class="stat-val">${orders.length}</strong>
          <span class="stat-lbl">Placed Orders</span>
        </div>
        <div class="stat-card">
          <span class="stat-icon">💬</span>
          <strong class="stat-val">${enquiries.length}</strong>
          <span class="stat-lbl">Saree Enquiries</span>
        </div>
        <div class="stat-card">
          <span class="stat-icon">♥</span>
          <strong class="stat-val">${wishlist.length}</strong>
          <span class="stat-lbl">Wishlist Sarees</span>
        </div>
        <div class="stat-card">
          <span class="stat-icon">🛍</span>
          <strong class="stat-val">${cartCount}</strong>
          <span class="stat-lbl">Items in Bag</span>
        </div>
      </div>

      <!-- Recent Order Activity -->
      <div class="overview-section-box">
        <div class="box-header-row">
          <h3>Recent Order Activity</h3>
          <a class="box-link" href="#/account?tab=orders">View All Orders ↗</a>
        </div>

        ${
          orders.length === 0
            ? `
          <div class="empty-box-card">
            <p>You have not placed any orders yet.</p>
            <a class="button button--primary" href="#/collections">Browse Collections ↗</a>
          </div>
        `
            : `
          <div class="recent-order-card">
            <div class="roc-top">
              <div>
                <strong>Ref: ${escapeHtml(orders[0].orderReference || ("#" + orders[0].id))}</strong>
                <small>Placed on ${new Date(orders[0].createdAt).toLocaleDateString("en-IN", { dateStyle: "medium" })}</small>
              </div>
              <span class="status-badge status--${escapeHtml((orders[0].status || "pending").toLowerCase())}">${escapeHtml(orders[0].status)}</span>
            </div>
            <div class="roc-items">
              ${(orders[0].items || [])
                .map(
                  (item) => `
                <div class="roc-item-pill">
                  <img src="${escapeHtml(item.productImage || "/images/pugazh-royal-blue-copper-zari.jpg")}" alt="" />
                  <span>${escapeHtml(item.productName)} (×${escapeHtml(item.quantity)})</span>
                </div>
              `
                )
                .join("")}
            </div>
            <div class="roc-foot">
              <span>Total: <strong>₹${Number(orders[0].totalAmount || 0).toLocaleString("en-IN")}</strong></span>
              <a class="button button--secondary" href="#/account?tab=orders">Order Details ↗</a>
            </div>
          </div>
        `
        }
      </div>

      <!-- Recent Enquiry Activity -->
      <div class="overview-section-box">
        <div class="box-header-row">
          <h3>Recent Product Enquiries</h3>
          <a class="box-link" href="#/account?tab=enquiries">View All Enquiries ↗</a>
        </div>

        ${
          enquiries.length === 0
            ? `
          <div class="empty-box-card">
            <p>You have not submitted any saree enquiries yet.</p>
            <a class="button button--secondary" href="#/collections">Explore Sarees to Enquire ↗</a>
          </div>
        `
            : `
          <div class="recent-enq-card">
            <div class="roc-top">
              <div>
                <strong>Ref: ${escapeHtml(enquiries[0].enquiryReference)}</strong>
                <small>${escapeHtml(enquiries[0].productName)}</small>
              </div>
              <span class="status-badge status--${escapeHtml((enquiries[0].status || "submitted").toLowerCase())}">${escapeHtml(enquiries[0].status)}</span>
            </div>
            <p class="recent-enq-snippet">${escapeHtml(enquiries[0].messages?.[0]?.message || "Enquiry initiated")}</p>
            <div class="roc-foot">
              <small>Last updated: ${new Date(enquiries[0].updatedAt || enquiries[0].createdAt).toLocaleDateString("en-IN")}</small>
              <a class="button button--secondary" href="#/account?tab=enquiries">View Conversation ↗</a>
            </div>
          </div>
        `
        }
      </div>
    </div>
  `;
}

// -----------------------------------------------------------------------------
// 2. MY ORDERS TAB
// -----------------------------------------------------------------------------
async function renderOrdersTab(container, user) {
  const orders = await getMyOrders();

  container.innerHTML = `
    <div class="account-tab-pane is-active" id="pane-orders">
      <h2 class="pane-title">My Orders</h2>
      <p class="pane-subtitle">Track your boutique orders, delivery consignments, and showroom pickup reservations.</p>

      ${
        orders.length === 0
          ? `
        <div class="empty-tab-state">
          <span class="empty-tab-icon">📦</span>
          <h3>No Orders Placed Yet</h3>
          <p>When you select sarees and complete checkout, your order history and live dispatch tracking will appear here.</p>
          <a class="button button--primary" href="#/collections">Explore Collections ↗</a>
        </div>
      `
          : `
        <div class="orders-list">
          ${orders
            .map(
              (order) => `
            <article class="order-history-card">
              <div class="ohc-header">
                <div class="ohc-meta">
                  <span class="order-ref-code">Ref: ${escapeHtml(order.orderReference || ("PT-2026-" + order.id))}</span>
                  <span class="order-date">${order.createdAt ? new Date(order.createdAt).toLocaleString("en-IN", { dateStyle: "long", timeStyle: "short" }) : ""}</span>
                </div>
                <div class="ohc-status-wrap">
                  <span class="status-badge status--${escapeHtml((order.status || "pending").toLowerCase())}">${escapeHtml(order.status)}</span>
                </div>
              </div>

              <div class="ohc-fulfillment-note">
                <strong>Fulfillment:</strong> ${order.deliveryType === "DOORSTEP_DELIVERY" ? "Doorstep Delivery Enquiry" : "In-Store Showroom Pickup (Chinthamaniyur)"}
                ${order.shippingAddress ? `<div class="ohc-address-sub">Address: ${escapeHtml(order.shippingAddress)}</div>` : ""}
              </div>

              <div class="ohc-items-list">
                ${(order.items || [])
                  .map(
                    (item) => `
                  <div class="ohc-item-row">
                    <img src="${escapeHtml(item.productImage || "/images/pugazh-royal-blue-copper-zari.jpg")}" alt="${escapeHtml(item.productName)}" />
                    <div class="ohc-item-info">
                      <strong>${escapeHtml(item.productName)}</strong>
                      <small>Quantity: ${escapeHtml(item.quantity)} · Unit: ₹${Number(item.unitPrice || 0).toLocaleString("en-IN")}</small>
                    </div>
                    <span class="ohc-item-price">₹${Number(item.lineTotal || 0).toLocaleString("en-IN")}</span>
                  </div>
                `
                  )
                  .join("")}
              </div>

              <div class="ohc-footer">
                <div class="ohc-totals">
                  <span>Total Amount:</span>
                  <strong>₹${Number(order.totalAmount || 0).toLocaleString("en-IN")}</strong>
                </div>
                <div class="ohc-actions">
                  <a class="button button--secondary" href="tel:+919443118717">Call About This Order ↗</a>
                </div>
              </div>
            </article>
          `
            )
            .join("")}
        </div>
      `
      }
    </div>
  `;
}

// -----------------------------------------------------------------------------
// 3. MY ENQUIRIES TAB
// -----------------------------------------------------------------------------
async function renderEnquiriesTab(container, user) {
  const enquiries = await getMyEnquiries();

  container.innerHTML = `
    <div class="account-tab-pane is-active" id="pane-enquiries">
      <div style="display:flex; justify-content:space-between; align-items:flex-start; margin-bottom:16px;">
        <div>
          <h2 class="pane-title" style="margin-bottom:4px;">My Product Enquiries</h2>
          <p class="pane-subtitle" style="margin-bottom:0;">Direct communication with our boutique staff for stock availability, video draping, and custom tailoring.</p>
        </div>
        <span class="status-pill status-confirmed">${enquiries.length} ${enquiries.length === 1 ? "Thread" : "Threads"}</span>
      </div>

      ${
        enquiries.length === 0
          ? `
        <div class="empty-tab-state">
          <span class="empty-tab-icon">💬</span>
          <h3>No Enquiries Yet</h3>
          <p>Have questions about a specific saree? Click "Enquire About This Saree" on any product detail page.</p>
          <a class="button button--primary" href="#/collections">Browse Collections ↗</a>
        </div>
      `
          : `
        <div class="enquiries-list">
          ${enquiries
            .map((enq) => {
              const adminReplies = (enq.messages || []).filter((m) => m.senderRole === "ADMIN");
              const latestAdminReply = adminReplies.length > 0 ? adminReplies[adminReplies.length - 1] : null;
              const originalMessage = (enq.messages || []).find((m) => m.senderRole !== "ADMIN") || enq.messages?.[0];

              const isClosed = (enq.status || "").toUpperCase() === "CLOSED";
              const statusHint =
                isClosed
                  ? `Closed automatically${enq.closedAt ? ` on ${new Date(enq.closedAt).toLocaleDateString("en-IN", { dateStyle: "medium" })}` : ""} after 7 days without follow-up.`
                  : (enq.status || "").toUpperCase() === "REPLIED"
                  ? "Boutique team has replied. Send a follow-up within 7 days to continue this thread."
                  : "Awaiting boutique team response.";

              return `
            <article class="enquiry-card" data-enquiry-id="${escapeHtml(enq.id)}">
              <div class="enq-card-head" style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:12px;">
                <div style="display:flex; align-items:center; gap:14px;">
                  ${
                    enq.productImage
                      ? `
                    <a href="#/product/${encodeURIComponent(enq.productId)}" title="View ${escapeHtml(enq.productName)}">
                      <img src="${escapeHtml(enq.productImage)}" alt="${escapeHtml(enq.productName)}" style="width:48px; height:58px; object-fit:cover; border-radius:6px; border:1px solid rgba(0,0,0,0.12);" />
                    </a>
                  `
                      : ""
                  }
                  <div>
                    <span class="enq-ref-code">${escapeHtml(enq.enquiryReference)}</span>
                    <h3 class="enq-prod-name" style="margin:2px 0; font-size:16px;">
                      <a href="#/product/${encodeURIComponent(enq.productId)}" style="color:var(--burgundy); text-decoration:none;">${escapeHtml(enq.productName)}</a>
                    </h3>
                    <small class="enq-date" style="color:var(--brown-muted);">
                      Enquiry Date: ${new Date(enq.createdAt).toLocaleDateString("en-IN", { dateStyle: "medium" })} at ${new Date(enq.createdAt).toLocaleTimeString("en-IN", { hour: "2-digit", minute: "2-digit" })}
                    </small>
                  </div>
                </div>
                <div style="text-align:right;">
                  <span class="status-pill status-${escapeHtml((enq.status || "new").toLowerCase())}">${escapeHtml(enq.status)}</span>
                  <small style="display:block; margin-top:4px; font-size:11px; color:var(--brown-muted); max-width:240px;">${escapeHtml(statusHint)}</small>
                </div>
              </div>

              ${
                latestAdminReply
                  ? `
                <div class="latest-admin-reply-box" style="background:rgba(212, 175, 55, 0.12); border-left:4px solid var(--gold); padding:10px 14px; border-radius:4px; margin:12px 0;">
                  <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:4px;">
                    <strong style="color:var(--burgundy); font-size:12px;">🛡️ Latest Boutique Response (${escapeHtml(latestAdminReply.senderName || "Admin")})</strong>
                    <small style="color:var(--brown-muted);">${new Date(latestAdminReply.createdAt).toLocaleDateString("en-IN")} at ${new Date(latestAdminReply.createdAt).toLocaleTimeString("en-IN", { hour: "2-digit", minute: "2-digit" })}</small>
                  </div>
                  <p style="margin:0; font-size:13.5px; color:var(--brown);">${escapeHtml(latestAdminReply.message)}</p>
                </div>
              `
                  : `
                <div style="background:var(--champagne-light); padding:8px 12px; border-radius:4px; margin:10px 0; font-size:12.5px; color:var(--brown-muted);">
                  ⏳ Boutique team will review this enquiry and respond shortly.
                </div>
              `
              }

              <!-- Complete Conversation History -->
              <div class="enq-thread-box" style="margin-top:12px;">
                ${(enq.messages || [])
                  .map(
                    (msg) => `
                  <div class="enq-bubble enq-bubble--${msg.senderRole === "ADMIN" ? "admin" : "customer"}">
                    <div class="enq-bubble-header">
                      <strong>${msg.senderRole === "ADMIN" ? "🛡️ Boutique Team (Admin)" : "👤 You"}</strong>
                      <small>${new Date(msg.createdAt).toLocaleTimeString("en-IN", { hour: "2-digit", minute: "2-digit" })} · ${new Date(msg.createdAt).toLocaleDateString("en-IN")}</small>
                    </div>
                    <div class="enq-bubble-text">${escapeHtml(msg.message)}</div>
                  </div>
                `
                  )
                  .join("")}
              </div>

              ${
                isClosed
                  ? `
                <div class="enq-closed-lock-box" style="margin-top:12px;">
                  <div>
                    <strong>🔒 Enquiry Closed</strong>
                    <p style="margin:3px 0 0; font-size:12.5px;">This conversation was automatically closed after 7 days of inactivity and is permanently archived. Have a new question about this saree?</p>
                  </div>
                  <a class="button button--secondary button--sm" href="#/product/${encodeURIComponent(enq.productId)}" style="margin-top:8px;">Start New Enquiry ↗</a>
                </div>
              `
                  : `
                <!-- Follow-up reply inside the same conversation (automatically resets status to NEW) -->
                <form class="enq-reply-form" data-reply-enquiry-id="${escapeHtml(enq.id)}" style="margin-top:12px;">
                  <div class="enq-reply-input-row">
                    <input class="form-input" type="text" placeholder="Write a follow-up reply in this conversation…" required />
                    <button class="button button--primary" type="submit">Send Follow-up</button>
                  </div>
                </form>
              `
              }
            </article>
          `;
            })
            .join("")}
        </div>
      `
      }
    </div>
  `;

  // Attach reply handlers
  container.querySelectorAll(".enq-reply-form").forEach((form) => {
    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      const enqId = form.dataset.replyEnquiryId;
      const input = form.querySelector("input");
      const msg = input?.value.trim();
      if (!msg) return;

      const submitBtn = form.querySelector("button");
      if (submitBtn) submitBtn.disabled = true;

      const res = await sendCustomerMessage(enqId, msg);
      if (res.success) {
        showToast("Follow-up message added to conversation!", "success");
        await renderEnquiriesTab(container, user);
      } else {
        showToast(res.error || "Failed to send message", "error");
        if (submitBtn) submitBtn.disabled = false;
      }
    });
  });
}

// -----------------------------------------------------------------------------
// 4. WISHLIST TAB
// -----------------------------------------------------------------------------
function renderWishlistTab(container) {
  const wishlist = getWishlist();

  container.innerHTML = `
    <div class="account-tab-pane is-active" id="pane-wishlist">
      <h2 class="pane-title">Saved Wishlist (${wishlist.length})</h2>
      <p class="pane-subtitle">Your personal shortlist of sarees saved for upcoming celebrations.</p>

      ${
        wishlist.length === 0
          ? `
        <div class="empty-tab-state">
          <span class="empty-tab-icon">♥</span>
          <h3>Your Wishlist is Empty</h3>
          <p>Tap the heart icon on any saree in our collection to save it for easy access later.</p>
          <a class="button button--primary" href="#/collections">Explore Collections ↗</a>
        </div>
      `
          : `
        <div class="wishlist-grid" id="account-wishlist-grid">
          ${wishlist
            .map(
              (p) => `
            <article class="wishlist-item-card" data-product-id="${escapeHtml(p.id)}">
              <div class="wic-media">
                <img src="${escapeHtml(p.image)}" alt="${escapeHtml(p.name)}" />
                <span class="wic-tag">${escapeHtml(p.tag || "EXCLUSIVE")}</span>
              </div>
              <div class="wic-body">
                <span class="wic-cat">${escapeHtml(p.categoryLabel || "Pure Silk")}</span>
                <h4 class="wic-title"><a href="#/product/${encodeURIComponent(p.id)}">${escapeHtml(p.name)}</a></h4>
                <strong class="wic-price">${formatPrice(p.price)}</strong>
                
                <div class="wic-actions">
                  <button class="button button--primary wic-bag-btn" type="button" data-wish-add="${escapeHtml(p.id)}">
                    <span>Add to Bag</span>
                  </button>
                  <button class="wic-remove-btn" type="button" data-wish-remove="${escapeHtml(p.id)}">
                    Remove
                  </button>
                </div>
              </div>
            </article>
          `
            )
            .join("")}
        </div>
      `
      }
    </div>
  `;

  const wishlistGrid = document.getElementById("account-wishlist-grid");
  wishlistGrid?.addEventListener("click", async (e) => {
    const addBtn = e.target.closest("[data-wish-add]");
    if (addBtn) {
      const pid = addBtn.dataset.wishAdd;
      await addToCart(pid, 1);
      showToast("Moved saree to your shopping bag!", "success");
      return;
    }

    const removeBtn = e.target.closest("[data-wish-remove]");
    if (removeBtn) {
      const pid = removeBtn.dataset.wishRemove;
      await removeFromWishlist(pid);
      showToast("Removed from wishlist", "info");
      renderWishlistTab(container);
    }
  });
}

// -----------------------------------------------------------------------------
// 5. PROFILE & ADDRESS TAB
// -----------------------------------------------------------------------------
function renderProfileTab(container, user, refreshFn) {
  const name = escapeHtml(user.fullName || user.name || "");
  const phone = escapeHtml(user.phone || "");
  const email = escapeHtml(user.email || "");
  const userInitial = escapeHtml((user.fullName || user.name || "U").charAt(0).toUpperCase());
  const avatarInner = renderAccountAvatarContent(user, userInitial);

  container.innerHTML = `
    <div class="account-tab-pane is-active" id="pane-profile">
      <h2 class="pane-title">Profile &amp; Delivery Address</h2>
      <p class="pane-subtitle">Keep your profile picture and contact details up to date for smooth delivery and order verification.</p>

      <div class="profile-form-section profile-avatar-section">
        <h3>Profile Picture</h3>
        <div class="profile-avatar-uploader">
          <div class="profile-avatar-preview" id="profile-avatar-preview">${avatarInner}</div>
          <div class="profile-avatar-details">
            <p class="profile-avatar-hint">Choose an image from your computer (JPG, PNG, or WEBP · max 5 MB).</p>
            <div class="profile-avatar-actions">
              <input type="file" id="profile-avatar-input" class="is-hidden" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp" />
              <button class="button button--primary button--sm" id="btn-upload-profile-avatar" type="button">
                Upload Photo from Computer
              </button>
              ${user.profileImage ? `
                <button class="button button--secondary button--sm" id="btn-remove-profile-avatar" type="button">
                  Remove Photo
                </button>
              ` : ""}
            </div>
          </div>
        </div>
      </div>

      <form class="account-profile-form" id="profile-edit-form">
        <div class="profile-form-section">
          <h3>Personal Information</h3>
          
          <div class="form-row-2">
            <div class="form-group">
              <label class="form-label" for="prof-name">Full Name</label>
              <input class="form-input" id="prof-name" name="name" type="text" value="${name}" required />
            </div>

            <div class="form-group">
              <label class="form-label" for="prof-phone">Mobile Number</label>
              <input class="form-input" id="prof-phone" name="phone" type="tel" value="${phone}" required />
            </div>
          </div>

          <div class="form-group">
            <label class="form-label" for="prof-email">Email Address</label>
            <input class="form-input" id="prof-email" name="email" type="email" value="${email}" disabled />
            <small class="field-hint">Email address cannot be modified once registered.</small>
          </div>
        </div>

        <div class="profile-form-section">
          <h3>Default Delivery Address</h3>
          
          <div class="form-group">
            <label class="form-label" for="prof-street">Street Address / Door No.</label>
            <input class="form-input" id="prof-street" name="street" type="text" value="${escapeHtml(user.address?.street || "")}" placeholder="House / Flat No., Street Name" />
          </div>

          <div class="form-row-3">
            <div class="form-group">
              <label class="form-label" for="prof-city">City / District</label>
              <input class="form-input" id="prof-city" name="city" type="text" value="${escapeHtml(user.address?.city || "")}" placeholder="City" />
            </div>

            <div class="form-group">
              <label class="form-label" for="prof-state">State</label>
              <input class="form-input" id="prof-state" name="state" type="text" value="${escapeHtml(user.address?.state || "Tamil Nadu")}" placeholder="Tamil Nadu" />
            </div>

            <div class="form-group">
              <label class="form-label" for="prof-pincode">PIN Code</label>
              <input class="form-input" id="prof-pincode" name="pincode" type="text" maxlength="6" value="${escapeHtml(user.address?.pincode || "")}" placeholder="6-digit PIN" />
            </div>
          </div>
        </div>

        <button class="button button--primary profile-save-btn" id="save-profile-btn" type="submit">
          <span>Save Changes</span>
          <span>✓</span>
        </button>
      </form>
    </div>
  `;

  const profileAvatarInput = document.getElementById("profile-avatar-input");
  const uploadAvatarBtn = document.getElementById("btn-upload-profile-avatar");
  const removeAvatarBtn = document.getElementById("btn-remove-profile-avatar");

  uploadAvatarBtn?.addEventListener("click", () => profileAvatarInput?.click());
  profileAvatarInput?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const validationErr = validateAvatarFile(file);
    if (validationErr) {
      showToast(validationErr, "error");
      profileAvatarInput.value = "";
      return;
    }
    if (uploadAvatarBtn) {
      uploadAvatarBtn.disabled = true;
      uploadAvatarBtn.textContent = "Uploading…";
    }
    const res = await uploadProfilePicture(file);
    if (res.success) {
      showToast("Profile picture uploaded successfully!", "success");
      refreshFn?.();
    } else {
      showToast(res.error || "Failed to upload profile picture", "error");
      if (uploadAvatarBtn) {
        uploadAvatarBtn.disabled = false;
        uploadAvatarBtn.textContent = "Upload Photo from Computer";
      }
    }
    profileAvatarInput.value = "";
  });

  removeAvatarBtn?.addEventListener("click", async () => {
    removeAvatarBtn.disabled = true;
    const res = await removeProfilePicture();
    if (res.success) {
      showToast("Profile picture removed.", "info");
      refreshFn?.();
    } else {
      showToast(res.error || "Failed to remove profile picture", "error");
      removeAvatarBtn.disabled = false;
    }
  });

  const profileForm = document.getElementById("profile-edit-form");
  profileForm?.addEventListener("submit", (e) => {
    e.preventDefault();
    const updatedName = document.getElementById("prof-name")?.value.trim();
    const updatedPhone = document.getElementById("prof-phone")?.value.trim();
    const street = document.getElementById("prof-street")?.value.trim();
    const city = document.getElementById("prof-city")?.value.trim();
    const state = document.getElementById("prof-state")?.value.trim();
    const pincode = document.getElementById("prof-pincode")?.value.trim();

    const res = updateProfile({
      name: updatedName,
      phone: updatedPhone,
      address: { street, city, state, pincode }
    });

    if (res.success) {
      showToast("Profile details updated successfully!", "success");
      refreshFn?.();
    } else {
      showToast(res.error || "Failed to update profile", "error");
    }
  });
}
