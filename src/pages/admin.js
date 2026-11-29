import { 
  getDashboardStatistics, 
  getRecentOrders, 
  getRecentEnquiries, 
  getRecentMembers, 
  getAllCustomers, 
  getAllNotifications,
  createAdminProduct,
  updateAdminProduct,
  deleteAdminProduct,
  getProductImages,
  uploadProductImages,
  setPrimaryProductImage,
  deleteProductImage,
  createAdminCategory,
  updateAdminCategory,
  deleteAdminCategory,
  getQaSummary,
  getQaRuns,
  getQaResults,
  recordManualQaResult
} from "../services/admin.js";
import { getAllOrders, updateOrderStatus } from "../services/orders.js";
import { getAllEnquiries, adminReply } from "../services/enquiries.js";
import { getCurrentUser, changePassword, logout, uploadProfilePicture, removeProfilePicture } from "../services/auth.js";
import { showToast } from "../components/toast.js";
import { PRODUCTS, CATEGORIES, formatPrice } from "../data/products.js";
import { apiGet, getAuthToken, resolveApiUrl } from "../services/api.js";
import { escapeHtml } from "../utils/escapeHtml.js";

const ALLOWED_AVATAR_TYPES = new Set(["image/jpeg", "image/jpg", "image/png", "image/webp"]);
const MAX_AVATAR_BYTES = 5 * 1024 * 1024;

function validateAdminAvatarFile(file) {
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

function renderAdminAvatarInner(user) {
  if (user?.profileImage) {
    const safeName = escapeHtml(user.fullName || "Administrator");
    return `<img class="avatar-photo-img" src="${escapeHtml(user.profileImage)}" alt="${safeName}" />`;
  }
  return escapeHtml((user?.fullName || "V").charAt(0).toUpperCase());
}

export function renderAdminPage(currentSubtab = "dashboard") {
  const user = getCurrentUser();
  const avatarInner = renderAdminAvatarInner(user);

  return `
    <div class="page-admin" id="admin-top">
      <div class="admin-layout">
        <!-- Admin Sidebar -->
        <aside class="admin-sidebar" aria-label="Admin Navigation">
          <div class="admin-sidebar-header">
            <span class="admin-shield-icon" aria-hidden="true">🛡️</span>
            <div>
              <strong class="admin-portal-title">PUGAZH TEX</strong>
              <small class="admin-portal-sub">Admin Control Center</small>
            </div>
          </div>

          <div class="admin-sidebar-user">
            <span class="admin-avatar" id="admin-sidebar-avatar">${avatarInner}</span>
            <div class="admin-sidebar-user-meta">
              <strong>${escapeHtml(user ? user.fullName : "Vasanthakumar")}</strong>
              <small>Administrator</small>
              <input type="file" id="admin-sidebar-avatar-input" class="is-hidden" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp" />
              <button type="button" class="admin-avatar-quick-btn" id="admin-sidebar-photo-btn">Change Photo</button>
            </div>
          </div>

          <nav class="admin-nav-menu">
            <a class="admin-nav-item ${currentSubtab === "dashboard" ? "is-active" : ""}" href="#/admin">
              <span class="nav-icon">📊</span>
              <span>Overview</span>
            </a>
            <a class="admin-nav-item ${currentSubtab === "products" ? "is-active" : ""}" href="#/admin/products">
              <span class="nav-icon">📦</span>
              <span>Products &amp; Sarees</span>
            </a>
            <a class="admin-nav-item ${currentSubtab === "categories" ? "is-active" : ""}" href="#/admin/categories">
              <span class="nav-icon">🏷️</span>
              <span>Categories</span>
            </a>
            <a class="admin-nav-item ${currentSubtab === "orders" ? "is-active" : ""}" href="#/admin/orders">
              <span class="nav-icon">🛍️</span>
              <span>Customer Orders</span>
            </a>
            <a class="admin-nav-item ${currentSubtab === "enquiries" ? "is-active" : ""}" href="#/admin/enquiries">
              <span class="nav-icon">💬</span>
              <span>Product Enquiries</span>
            </a>
            <a class="admin-nav-item ${currentSubtab === "customers" ? "is-active" : ""}" href="#/admin/customers">
              <span class="nav-icon">👥</span>
              <span>Registered Members</span>
            </a>
            <a class="admin-nav-item ${currentSubtab === "notifications" ? "is-active" : ""}" href="#/admin/notifications">
              <span class="nav-icon">📲</span>
              <span>Mobile Notifications</span>
            </a>
            <a class="admin-nav-item ${currentSubtab === "qa" ? "is-active" : ""}" href="#/admin/qa">
              <span class="nav-icon">🧪</span>
              <span>QA Audit Dashboard</span>
            </a>
            <a class="admin-nav-item ${currentSubtab === "settings" ? "is-active" : ""}" href="#/admin/settings">
              <span class="nav-icon">⚙️</span>
              <span>Admin Settings</span>
            </a>
          </nav>

          <div class="admin-sidebar-footer">
            <a class="admin-view-store-link" href="#/" target="_blank">View Live Storefront ↗</a>
            <button class="button button--outline-burgundy button--block admin-logout-btn" id="admin-logout-btn" type="button">
              Sign Out of Portal
            </button>
          </div>
        </aside>

        <!-- Main Content Area -->
        <main class="admin-main" id="admin-main-stage">
          <div class="admin-loading-state" id="admin-stage-loading">
            <div class="spinner"></div>
            <p>Loading database records from MySQL…</p>
          </div>
          <div id="admin-subtab-container" class="is-hidden"></div>
        </main>
      </div>

      <!-- Modal Container -->
      <div class="admin-modal-backdrop is-hidden" id="admin-modal-backdrop" aria-hidden="true">
        <div class="admin-modal" id="admin-modal-content" role="dialog" aria-modal="true">
          <!-- Dynamic Modal Content Injected Here -->
        </div>
      </div>
    </div>
  `;
}

export async function initAdminEvents(currentSubtab = "dashboard", refreshFn = null) {
  document.getElementById("admin-logout-btn")?.addEventListener("click", () => {
    logout();
  });

  // Quick profile photo upload from Admin Sidebar
  const sidebarPhotoBtn = document.getElementById("admin-sidebar-photo-btn");
  const sidebarPhotoInput = document.getElementById("admin-sidebar-avatar-input");
  sidebarPhotoBtn?.addEventListener("click", () => sidebarPhotoInput?.click());
  sidebarPhotoInput?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const validationErr = validateAdminAvatarFile(file);
    if (validationErr) {
      showToast(validationErr, "error");
      sidebarPhotoInput.value = "";
      return;
    }
    if (sidebarPhotoBtn) {
      sidebarPhotoBtn.disabled = true;
      sidebarPhotoBtn.textContent = "Uploading…";
    }
    const res = await uploadProfilePicture(file);
    if (res.success) {
      showToast("Administrator profile picture updated!", "success");
      const sidebarAvatar = document.getElementById("admin-sidebar-avatar");
      if (sidebarAvatar) sidebarAvatar.innerHTML = renderAdminAvatarInner(res.user);
      if (currentSubtab === "settings") {
        loadAdminSettings(document.getElementById("admin-subtab-container"), refreshFn);
      }
    } else {
      showToast(res.error || "Failed to upload profile picture", "error");
    }
    if (sidebarPhotoBtn) {
      sidebarPhotoBtn.disabled = false;
      sidebarPhotoBtn.textContent = "Change Photo";
    }
    sidebarPhotoInput.value = "";
  });

  // Modal Backdrop Click & Escape Key Listeners
  const backdrop = document.getElementById("admin-modal-backdrop");
  backdrop?.addEventListener("click", (e) => {
    if (e.target === backdrop) closeModal();
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") closeModal();
  });

  const loadingEl = document.getElementById("admin-stage-loading");
  const stageEl = document.getElementById("admin-subtab-container");

  try {
    if (currentSubtab === "dashboard") {
      await loadDashboardOverview(stageEl);
    } else if (currentSubtab === "products") {
      await loadProductsManagement(stageEl);
    } else if (currentSubtab === "categories") {
      await loadCategoriesManagement(stageEl);
    } else if (currentSubtab === "orders") {
      await loadOrdersManagement(stageEl);
    } else if (currentSubtab === "enquiries") {
      await loadEnquiriesManagement(stageEl);
    } else if (currentSubtab === "customers") {
      await loadCustomersList(stageEl);
    } else if (currentSubtab === "notifications") {
      await loadNotificationsLog(stageEl);
    } else if (currentSubtab === "qa") {
      await loadQaDashboard(stageEl);
    } else if (currentSubtab === "settings") {
      loadAdminSettings(stageEl, refreshFn);
    }
  } catch (err) {
    console.error("Admin render error:", err);
    if (stageEl) {
      stageEl.innerHTML = `
        <div class="admin-error-box">
          <h3>Failed to load administrator records</h3>
          <p>${escapeHtml(err.message || "Please check backend connection.")}</p>
        </div>
      `;
    }
  } finally {
    loadingEl?.classList.add("is-hidden");
    stageEl?.classList.remove("is-hidden");
  }
}

// -----------------------------------------------------------------------------
// 1. DASHBOARD OVERVIEW SUBTAB
// -----------------------------------------------------------------------------
async function loadDashboardOverview(container) {
  const [stats, recentOrders, recentEnquiries, recentMembers] = await Promise.all([
    getDashboardStatistics(),
    getRecentOrders(),
    getRecentEnquiries(),
    getRecentMembers()
  ]);

  const s = stats || {
    totalMembers: 0,
    totalProducts: 0,
    totalCategories: 0,
    totalOrders: 0,
    pendingOrders: 0,
    confirmedOrders: 0,
    completedOrders: 0,
    cancelledOrders: 0,
    totalRevenue: 0,
    totalEnquiries: 0,
    unansweredEnquiries: 0
  };

  container.innerHTML = `
    <div class="admin-subtab-page">
      <div class="admin-page-header">
        <div>
          <span class="admin-eyebrow">LIVE MYSQL METRICS</span>
          <h1 class="admin-heading">Storefront Overview</h1>
        </div>
        <div class="admin-header-actions">
          <span class="admin-live-pill">● Database Connected</span>
          <a class="button button--primary" href="#/admin/products">Add Saree Product +</a>
        </div>
      </div>

      <!-- Metric Cards Grid -->
      <div class="admin-metrics-grid">
        <div class="admin-metric-card">
          <div class="metric-top">
            <span class="metric-label">Total Saree Orders</span>
            <span class="metric-icon">🛍️</span>
          </div>
          <strong class="metric-value">${s.totalOrders}</strong>
          <div class="metric-breakdown">
            <span class="badge-pending">${s.pendingOrders} pending</span>
            <span class="badge-confirmed">${s.confirmedOrders} confirmed</span>
          </div>
        </div>

        <div class="admin-metric-card">
          <div class="metric-top">
            <span class="metric-label">Total Revenue</span>
            <span class="metric-icon">₹</span>
          </div>
          <strong class="metric-value">₹${Number(s.totalRevenue || 0).toLocaleString("en-IN")}</strong>
          <small class="metric-sub">${s.completedOrders} completed deliveries</small>
        </div>

        <div class="admin-metric-card">
          <div class="metric-top">
            <span class="metric-label">Customer Enquiries</span>
            <span class="metric-icon">💬</span>
          </div>
          <strong class="metric-value">${s.totalEnquiries}</strong>
          <div class="metric-breakdown">
            <span class="badge-alert">${s.unansweredEnquiries} awaiting reply</span>
          </div>
        </div>

        <div class="admin-metric-card">
          <div class="metric-top">
            <span class="metric-label">Registered Members</span>
            <span class="metric-icon">👥</span>
          </div>
          <strong class="metric-value">${s.totalMembers}</strong>
          <small class="metric-sub">${s.totalProducts} active sarees in catalog</small>
        </div>
      </div>

      <!-- Quick Action Panels: Recent Orders & Recent Enquiries -->
      <div class="admin-grid-2-col">
        <!-- Recent Orders -->
        <div class="admin-panel">
          <div class="admin-panel-head">
            <h3>Recent Customer Orders</h3>
            <a class="admin-panel-link" href="#/admin/orders">View All ↗</a>
          </div>
          <div class="admin-table-wrap">
            ${
              recentOrders.length === 0
                ? `<p class="admin-empty-text">No orders recorded in database yet.</p>`
                : `
              <table class="admin-table">
                <thead>
                  <tr>
                    <th>Order Ref</th>
                    <th>Customer</th>
                    <th>Amount</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  ${recentOrders
                    .map(
                      (o) => `
                    <tr>
                      <td><strong>${escapeHtml(o.orderReference)}</strong></td>
                      <td>${escapeHtml(o.customerName)}<br/><small style="color:var(--brown-muted);">${escapeHtml(o.customerPhone)}</small></td>
                      <td>₹${Number(o.totalAmount).toLocaleString("en-IN")}</td>
                      <td><span class="status-pill status-${escapeHtml((o.status || "").toLowerCase())}">${escapeHtml(o.status)}</span></td>
                    </tr>
                  `
                    )
                    .join("")}
                </tbody>
              </table>
            `
            }
          </div>
        </div>

        <!-- Recent Enquiries -->
        <div class="admin-panel">
          <div class="admin-panel-head">
            <h3>Recent Product Enquiries</h3>
            <a class="admin-panel-link" href="#/admin/enquiries">View All ↗</a>
          </div>
          <div class="admin-table-wrap">
            ${
              recentEnquiries.length === 0
                ? `<p class="admin-empty-text">No customer enquiries received yet.</p>`
                : `
              <table class="admin-table">
                <thead>
                  <tr>
                    <th>Ref</th>
                    <th>Product</th>
                    <th>Customer</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  ${recentEnquiries
                    .map(
                      (e) => `
                    <tr>
                      <td><strong>${escapeHtml(e.enquiryReference)}</strong></td>
                      <td>${escapeHtml(e.productName)}</td>
                      <td>${escapeHtml(e.customerName)}</td>
                      <td><span class="status-pill status-${escapeHtml((e.status || "").toLowerCase())}">${escapeHtml(e.status)}</span></td>
                    </tr>
                  `
                    )
                    .join("")}
                </tbody>
              </table>
            `
            }
          </div>
        </div>
      </div>
    </div>
  `;
}

const ADMIN_PAGE_SIZE = 20;

function renderAdminPagination(pageData) {
  const page = Number(pageData?.page ?? 0);
  const totalPages = Math.max(1, Number(pageData?.totalPages ?? 1));
  const totalElements = Number(pageData?.totalElements ?? 0);
  if (totalElements === 0) return "";

  const buttons = [];
  for (let i = 0; i < totalPages; i++) {
    buttons.push(`
      <button type="button" class="button ${i === page ? "button--primary" : "button--secondary"} button--sm btn-admin-page" data-page="${i}">
        ${i + 1}
      </button>
    `);
  }

  return `
    <div class="admin-pagination-bar" style="display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px; padding:14px 16px; border-top:1px solid rgba(0,0,0,0.08);">
      <small style="color:var(--brown-muted);">Page <strong>${page + 1}</strong> of <strong>${totalPages}</strong> (${totalElements} total)</small>
      <div style="display:flex; gap:6px; flex-wrap:wrap;">
        <button type="button" class="button button--secondary button--sm btn-admin-page" data-page="${page - 1}" ${page <= 0 ? "disabled" : ""}>← Prev</button>
        ${buttons.join("")}
        <button type="button" class="button button--secondary button--sm btn-admin-page" data-page="${page + 1}" ${page + 1 >= totalPages ? "disabled" : ""}>Next →</button>
      </div>
    </div>
  `;
}

function bindAdminPagination(container, onPageChange) {
  container.querySelectorAll(".btn-admin-page").forEach((btn) => {
    btn.addEventListener("click", () => {
      if (btn.disabled) return;
      const targetPage = Number(btn.dataset.page);
      if (!Number.isNaN(targetPage) && targetPage >= 0) {
        onPageChange(targetPage);
      }
    });
  });
}

// -----------------------------------------------------------------------------
// 2. PRODUCT MANAGEMENT SUBTAB
// -----------------------------------------------------------------------------
async function loadProductsManagement(container, page = 0) {
  let products = [];
  let pageData = { page: 0, size: ADMIN_PAGE_SIZE, totalElements: 0, totalPages: 1 };
  try {
    const res = await apiGet(`/api/products?page=${page}&size=${ADMIN_PAGE_SIZE}`);
    if (Array.isArray(res)) {
      products = res;
      pageData = { page: 0, size: res.length || ADMIN_PAGE_SIZE, totalElements: res.length, totalPages: 1 };
    } else {
      products = Array.isArray(res?.content) ? res.content : [];
      pageData = {
        page: Number(res?.page ?? page),
        size: Number(res?.size ?? ADMIN_PAGE_SIZE),
        totalElements: Number(res?.totalElements ?? products.length),
        totalPages: Number(res?.totalPages ?? 1)
      };
    }
  } catch (e) {
    products = PRODUCTS;
    pageData = { page: 0, size: PRODUCTS.length, totalElements: PRODUCTS.length, totalPages: 1 };
  }

  container.innerHTML = `
    <div class="admin-subtab-page">
      <div class="admin-page-header">
        <div>
          <span class="admin-eyebrow">CATALOG ARCHITECTURE</span>
          <h1 class="admin-heading">Saree Product Management</h1>
          <p>Add, edit, change pricing, and manage live inventory in MySQL.</p>
        </div>
        <button class="button button--primary" id="btn-open-add-product" type="button">
          <span>Add New Saree +</span>
        </button>
      </div>

      <div class="admin-panel">
        <div class="admin-table-wrap">
          <table class="admin-table">
            <thead>
              <tr>
                <th>Image</th>
                <th>Saree Name</th>
                <th>Category</th>
                <th>Price</th>
                <th>Tag</th>
                <th>Stock</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              ${products
                .map(
                  (p) => `
                <tr data-product-id="${escapeHtml(p.id)}">
                  <td>
                    <img src="${escapeHtml(p.image)}" alt="${escapeHtml(p.name)}" class="admin-thumb-img" onerror="this.src='/images/pure-silk-crimson.jpg'" />
                  </td>
                  <td>
                    <strong>${escapeHtml(p.name)}</strong>
                    <br/><small style="color:var(--brown-muted);">${escapeHtml(p.id)}</small>
                  </td>
                  <td><span class="cat-pill-small">${escapeHtml(p.categoryLabel || p.categoryId)}</span></td>
                  <td>
                    <strong>₹${Number(p.price).toLocaleString("en-IN")}</strong>
                    ${p.discountPrice ? `<br/><del style="color:var(--brown-muted); font-size:0.8rem;">₹${Number(p.discountPrice).toLocaleString("en-IN")}</del>` : ""}
                  </td>
                  <td><span class="badge-tag">${escapeHtml(p.tag || "Standard")}</span></td>
                  <td>${p.stockQuantity !== undefined ? escapeHtml(p.stockQuantity) : 10}</td>
                  <td>
                    <span class="status-pill ${p.inStock !== false ? "status-confirmed" : "status-cancelled"}">
                      ${p.inStock !== false ? "In Stock" : "Out of Stock"}
                    </span>
                  </td>
                  <td>
                    <button class="button button--outline-burgundy button--sm btn-edit-product" data-id="${escapeHtml(p.id)}" type="button">Edit</button>
                    <button class="button button--outline-burgundy button--sm btn-delete-product" data-id="${escapeHtml(p.id)}" style="color:#c0392b; border-color:#c0392b;" type="button">Delete</button>
                  </td>
                </tr>
              `
                )
                .join("")}
            </tbody>
          </table>
        </div>
        ${renderAdminPagination(pageData)}
      </div>
    </div>
  `;

  bindAdminPagination(container, (nextPage) => loadProductsManagement(container, nextPage));

  // Bind Add Product
  document.getElementById("btn-open-add-product")?.addEventListener("click", () => {
    openAddProductModal();
  });

  // Bind Edit Product
  document.querySelectorAll(".btn-edit-product").forEach((btn) => {
    btn.addEventListener("click", () => {
      const id = btn.getAttribute("data-id");
      const prod = products.find((x) => x.id === id);
      if (prod) openEditProductModal(prod);
    });
  });

  // Bind Delete Product
  document.querySelectorAll(".btn-delete-product").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const id = btn.getAttribute("data-id");
      if (confirm(`Are you sure you want to delete saree '${id}' from MySQL?`)) {
        const res = await deleteAdminProduct(id);
        if (res.success) {
          showToast("Product deleted successfully", "success");
          loadProductsManagement(container);
        } else {
          showToast(res.error || "Delete failed", "error");
        }
      }
    });
  });
}

// Product Image Upload Constants & Client-Side Validator (Backend enforces identical + magic-byte checks)
const MAX_PRODUCT_IMAGES = 5;
const MAX_IMAGE_SIZE_BYTES = 5 * 1024 * 1024; // 5 MB
const ALLOWED_IMAGE_MIME_TYPES = new Set(["image/jpeg", "image/jpg", "image/png", "image/webp"]);
const ALLOWED_IMAGE_EXTS = new Set(["jpg", "jpeg", "png", "webp"]);

function validateSelectedImageFile(file) {
  if (!file || file.size === 0) {
    return `"${file?.name || "File"}" is empty and cannot be uploaded.`;
  }
  if (file.size > MAX_IMAGE_SIZE_BYTES) {
    return `"${file.name}" exceeds the 5 MB per-image size limit (${(file.size / (1024 * 1024)).toFixed(2)} MB).`;
  }
  const ext = (file.name.split(".").pop() || "").toLowerCase();
  if (!ALLOWED_IMAGE_EXTS.has(ext)) {
    return `"${file.name}" has unsupported format (.${ext}). Allowed: JPG, JPEG, PNG, WEBP.`;
  }
  if (file.type && !ALLOWED_IMAGE_MIME_TYPES.has(file.type.toLowerCase())) {
    return `"${file.name}" has unsupported MIME type (${file.type}). Allowed: JPG, JPEG, PNG, WEBP.`;
  }
  return null;
}

async function fetchCategoryOptions(selectedId = "silk") {
  let cats = [];
  try {
    const res = await apiGet("/api/categories");
    if (Array.isArray(res) && res.length > 0) cats = res;
  } catch {
    cats = CATEGORIES.filter((c) => c.id !== "all");
  }
  if (cats.length === 0) {
    cats = [
      { id: "silk", label: "Pure Silk" },
      { id: "handloom", label: "Handloom" },
      { id: "trending", label: "Trending Now" },
      { id: "wedding", label: "Wedding Edit" }
    ];
  }
  return cats
    .map((c) => `<option value="${escapeHtml(c.id)}" ${c.id === selectedId ? "selected" : ""}>${escapeHtml(c.label)}</option>`)
    .join("");
}

async function openAddProductModal() {
  const backdrop = document.getElementById("admin-modal-backdrop");
  const modal = document.getElementById("admin-modal-content");
  if (!backdrop || !modal) return;

  const categoryOptionsHtml = await fetchCategoryOptions("silk");
  let stagedFiles = []; // [{ file, previewUrl }]
  let primaryStagedIndex = 0;

  modal.innerHTML = `
    <div class="admin-modal-header">
      <h2>Add New Saree to Showroom</h2>
      <button class="admin-modal-close" id="modal-close-btn" type="button">✕</button>
    </div>
    <form class="admin-form" id="form-add-product">
      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label">Saree Name *</label>
          <input class="form-input" name="name" required placeholder="e.g. Kanchipuram Gold Brocade Silk" />
        </div>
        <div class="form-group">
          <label class="form-label">Category *</label>
          <select class="form-input" name="categoryId" required>
            ${categoryOptionsHtml}
          </select>
        </div>
      </div>

      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label">Price (₹) *</label>
          <input class="form-input" type="number" min="1" step="0.01" name="price" required placeholder="14500" />
        </div>
        <div class="form-group">
          <label class="form-label">Tag Badge</label>
          <input class="form-input" name="tag" placeholder="e.g. SHOWROOM EXCLUSIVE / BESTSELLER" />
        </div>
      </div>

      <!-- Local Product Image Uploader (Replaces manual Image URL input) -->
      <div class="form-group">
        <label class="form-label">Product Images * (Up to ${MAX_PRODUCT_IMAGES} photos)</label>
        <div class="product-uploader-box" id="add-uploader-box">
          <div class="uploader-toolbar">
            <input type="file" id="add-product-images-input" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp" multiple class="sr-only" />
            <button class="button button--secondary" id="btn-trigger-add-upload" type="button">📷 Upload Product Images</button>
            <span class="uploader-hint">JPG, JPEG, PNG, WEBP · Max 5 MB each · <strong id="add-img-counter">0 / ${MAX_PRODUCT_IMAGES}</strong> selected</span>
          </div>
          <div class="uploader-error is-hidden" id="add-upload-error" role="alert"></div>
          <div class="primary-image-spotlight is-hidden" id="add-primary-spotlight"></div>
          <div class="uploader-preview-grid" id="add-preview-grid"></div>
          <div class="upload-progress-wrap is-hidden" id="add-upload-progress-wrap">
            <div class="upload-progress-track"><div class="upload-progress-fill" id="add-upload-progress-fill" style="width:0%"></div></div>
            <small id="add-upload-progress-label">Uploading images: 0%</small>
          </div>
        </div>
      </div>

      <div class="form-group">
        <label class="form-label">Description</label>
        <textarea class="form-input" name="description" rows="3" placeholder="Saree description, weave craftsmanship, motifs..."></textarea>
      </div>

      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label">Fabric Specification</label>
          <input class="form-input" name="fabric" placeholder="100% Pure Mulberry Silk (Silk Mark Certified)" />
        </div>
        <div class="form-group">
          <label class="form-label">Zari Specification</label>
          <input class="form-input" name="zari" placeholder="Pure Gold Tested Zari Korvai Brocade" />
        </div>
      </div>

      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label">Stock Quantity</label>
          <input class="form-input" type="number" min="0" name="stockQuantity" value="8" />
        </div>
        <div class="form-group">
          <label class="form-label">Color Scheme</label>
          <input class="form-input" name="color" placeholder="e.g. Royal Blue with Rose Gold Zari" />
        </div>
      </div>

      <div class="admin-modal-actions">
        <button class="button button--secondary" id="modal-cancel-btn" type="button">Cancel</button>
        <button class="button button--primary" id="btn-submit-add-product" type="submit">Save Saree &amp; Upload Photos</button>
      </div>
    </form>
  `;

  backdrop.classList.remove("is-hidden");
  backdrop.setAttribute("aria-hidden", "false");

  const fileInput = document.getElementById("add-product-images-input");
  const errorBox = document.getElementById("add-upload-error");
  const counterEl = document.getElementById("add-img-counter");
  const spotlightEl = document.getElementById("add-primary-spotlight");
  const gridEl = document.getElementById("add-preview-grid");

  function showUploadError(msg) {
    if (!errorBox) return;
    if (!msg) {
      errorBox.classList.add("is-hidden");
      errorBox.textContent = "";
    } else {
      errorBox.textContent = msg;
      errorBox.classList.remove("is-hidden");
    }
  }

  function renderStagedPreviews() {
    if (counterEl) counterEl.textContent = `${stagedFiles.length} / ${MAX_PRODUCT_IMAGES}`;
    if (stagedFiles.length === 0) {
      spotlightEl?.classList.add("is-hidden");
      if (spotlightEl) spotlightEl.innerHTML = "";
      if (gridEl) gridEl.innerHTML = `<p class="uploader-empty-note">No images selected yet. Click "Upload Product Images" to choose photos from your computer.</p>`;
      return;
    }

    if (primaryStagedIndex >= stagedFiles.length) primaryStagedIndex = 0;
    const primaryItem = stagedFiles[primaryStagedIndex];
    if (spotlightEl && primaryItem) {
      spotlightEl.classList.remove("is-hidden");
      spotlightEl.innerHTML = `
        <img src="${primaryItem.previewUrl}" alt="Primary saree preview" />
        <div>
          <span class="primary-pill">★ Primary Product Image</span>
          <strong>${escapeHtml(primaryItem.file.name)}</strong>
          <small>${(primaryItem.file.size / 1024).toFixed(1)} KB · Displayed on storefront cards &amp; gallery cover</small>
        </div>
      `;
    }

    if (gridEl) {
      gridEl.innerHTML = stagedFiles
        .map(
          (item, idx) => `
        <div class="uploader-thumb-card ${idx === primaryStagedIndex ? "is-primary" : ""}">
          <img src="${item.previewUrl}" alt="Preview ${idx + 1}" />
          <div class="uploader-thumb-actions">
            ${
              idx === primaryStagedIndex
                ? `<span class="primary-badge-mini">★ Primary</span>`
                : `<button type="button" class="btn-thumb-primary" data-idx="${idx}">Set Primary</button>`
            }
            <button type="button" class="btn-thumb-remove" data-idx="${idx}" title="Remove image">✕</button>
          </div>
        </div>
      `
        )
        .join("");

      gridEl.querySelectorAll(".btn-thumb-primary").forEach((b) => {
        b.addEventListener("click", () => {
          primaryStagedIndex = Number(b.dataset.idx);
          renderStagedPreviews();
        });
      });

      gridEl.querySelectorAll(".btn-thumb-remove").forEach((b) => {
        b.addEventListener("click", () => {
          const idx = Number(b.dataset.idx);
          URL.revokeObjectURL(stagedFiles[idx].previewUrl);
          stagedFiles.splice(idx, 1);
          if (primaryStagedIndex === idx) primaryStagedIndex = 0;
          else if (primaryStagedIndex > idx) primaryStagedIndex--;
          showUploadError("");
          renderStagedPreviews();
        });
      });
    }
  }

  renderStagedPreviews();

  document.getElementById("btn-trigger-add-upload")?.addEventListener("click", () => fileInput?.click());

  fileInput?.addEventListener("change", () => {
    showUploadError("");
    const incoming = Array.from(fileInput.files || []);
    fileInput.value = "";
    if (incoming.length === 0) return;

    if (stagedFiles.length + incoming.length > MAX_PRODUCT_IMAGES) {
      showUploadError(`Maximum ${MAX_PRODUCT_IMAGES} images allowed per saree (you already selected ${stagedFiles.length}).`);
      return;
    }

    for (const file of incoming) {
      const err = validateSelectedImageFile(file);
      if (err) {
        showUploadError(err);
        return;
      }
    }

    incoming.forEach((file) => {
      stagedFiles.push({ file, previewUrl: URL.createObjectURL(file) });
    });
    renderStagedPreviews();
  });

  function cleanupAndClose() {
    stagedFiles.forEach((s) => URL.revokeObjectURL(s.previewUrl));
    closeModal();
  }

  document.getElementById("modal-close-btn")?.addEventListener("click", cleanupAndClose);
  document.getElementById("modal-cancel-btn")?.addEventListener("click", cleanupAndClose);

  document.getElementById("form-add-product")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    showUploadError("");

    if (stagedFiles.length === 0) {
      showUploadError("Please upload at least one saree image from your computer before saving.");
      return;
    }

    const submitBtn = document.getElementById("btn-submit-add-product");
    const progressWrap = document.getElementById("add-upload-progress-wrap");
    const progressFill = document.getElementById("add-upload-progress-fill");
    const progressLabel = document.getElementById("add-upload-progress-label");

    if (submitBtn) submitBtn.disabled = true;

    const fd = new FormData(e.target);
    const payload = {
      name: fd.get("name"),
      categoryId: fd.get("categoryId"),
      price: parseFloat(fd.get("price")),
      tag: fd.get("tag"),
      description: fd.get("description"),
      fabric: fd.get("fabric"),
      zari: fd.get("zari"),
      color: fd.get("color"),
      stockQuantity: parseInt(fd.get("stockQuantity") || "10", 10),
      inStock: true
    };

    const createRes = await createAdminProduct(payload);
    if (!createRes.success || !createRes.product?.id) {
      showUploadError(createRes.error || "Failed to save saree details.");
      showToast(createRes.error || "Save failed", "error");
      if (submitBtn) submitBtn.disabled = false;
      return;
    }

    // Upload selected local images to backend multipart API with live progress
    progressWrap?.classList.remove("is-hidden");
    const uploadRes = await uploadProductImages(
      createRes.product.id,
      stagedFiles.map((s) => s.file),
      primaryStagedIndex,
      (pct) => {
        if (progressFill) progressFill.style.width = `${pct}%`;
        if (progressLabel) progressLabel.textContent = `Uploading product images: ${pct}%`;
      }
    );

    if (uploadRes.success) {
      showToast(`Saree added with ${uploadRes.images.length} uploaded photo(s)!`, "success");
      cleanupAndClose();
      loadProductsManagement(document.getElementById("admin-subtab-container"));
    } else {
      // Rollback product if initial image upload failed validation on backend
      await deleteAdminProduct(createRes.product.id);
      progressWrap?.classList.add("is-hidden");
      showUploadError(uploadRes.error || "Image upload failed. Please check file format & size.");
      showToast(uploadRes.error || "Image upload failed", "error");
      if (submitBtn) submitBtn.disabled = false;
    }
  });
}

async function openEditProductModal(product) {
  const backdrop = document.getElementById("admin-modal-backdrop");
  const modal = document.getElementById("admin-modal-content");
  if (!backdrop || !modal) return;

  const [categoryOptionsHtml, initialImages] = await Promise.all([
    fetchCategoryOptions(product.categoryId || "silk"),
    getProductImages(product.id)
  ]);

  let existingImages = initialImages || [];
  let stagedFiles = []; // Newly selected files to upload on save
  let stagedPrimaryOverride = null; // index inside stagedFiles if admin marks a newly staged photo as primary

  modal.innerHTML = `
    <div class="admin-modal-header">
      <h2>Edit Saree: ${escapeHtml(product.name)}</h2>
      <button class="admin-modal-close" id="modal-close-btn" type="button">✕</button>
    </div>
    <form class="admin-form" id="form-edit-product">
      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label">Saree Name *</label>
          <input class="form-input" name="name" required value="${escapeHtml(product.name)}" />
        </div>
        <div class="form-group">
          <label class="form-label">Category *</label>
          <select class="form-input" name="categoryId" required>
            ${categoryOptionsHtml}
          </select>
        </div>
      </div>

      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label">Price (₹) *</label>
          <input class="form-input" type="number" min="1" step="0.01" name="price" required value="${product.price}" />
        </div>
        <div class="form-group">
          <label class="form-label">Tag Badge</label>
          <input class="form-input" name="tag" value="${escapeHtml(product.tag || "")}" />
        </div>
      </div>

      <!-- Existing & New Local Image Manager (Zero Image URL inputs) -->
      <div class="form-group">
        <label class="form-label">Product Images (Up to ${MAX_PRODUCT_IMAGES} photos total)</label>
        <div class="product-uploader-box" id="edit-uploader-box">
          <div class="uploader-toolbar">
            <input type="file" id="edit-product-images-input" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp" multiple class="sr-only" />
            <button class="button button--secondary" id="btn-trigger-edit-upload" type="button">📷 Upload Product Images</button>
            <span class="uploader-hint">JPG, JPEG, PNG, WEBP · Max 5 MB each · <strong id="edit-img-counter">0 / ${MAX_PRODUCT_IMAGES}</strong></span>
          </div>
          <div class="uploader-error is-hidden" id="edit-upload-error" role="alert"></div>
          <div class="primary-image-spotlight" id="edit-primary-spotlight"></div>
          <div class="uploader-preview-grid" id="edit-preview-grid"></div>
          <div class="upload-progress-wrap is-hidden" id="edit-upload-progress-wrap">
            <div class="upload-progress-track"><div class="upload-progress-fill" id="edit-upload-progress-fill" style="width:0%"></div></div>
            <small id="edit-upload-progress-label">Uploading new images: 0%</small>
          </div>
        </div>
      </div>

      <div class="form-group">
        <label class="form-label">Description</label>
        <textarea class="form-input" name="description" rows="3">${escapeHtml(product.description || "")}</textarea>
      </div>

      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label">Fabric Specification</label>
          <input class="form-input" name="fabric" value="${escapeHtml(product.fabric || "")}" />
        </div>
        <div class="form-group">
          <label class="form-label">Zari Specification</label>
          <input class="form-input" name="zari" value="${escapeHtml(product.zari || "")}" />
        </div>
      </div>

      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label">Stock Quantity</label>
          <input class="form-input" type="number" min="0" name="stockQuantity" value="${product.stockQuantity !== undefined ? product.stockQuantity : 10}" />
        </div>
        <div class="form-group">
          <label class="form-label">Availability</label>
          <select class="form-input" name="inStock">
            <option value="true" ${product.inStock !== false ? "selected" : ""}>In Stock (Live on Store)</option>
            <option value="false" ${product.inStock === false ? "selected" : ""}>Out of Stock</option>
          </select>
        </div>
      </div>

      <div class="admin-modal-actions">
        <button class="button button--secondary" id="modal-cancel-btn" type="button">Cancel</button>
        <button class="button button--primary" id="btn-submit-edit-product" type="submit">Update Saree in MySQL</button>
      </div>
    </form>
  `;

  backdrop.classList.remove("is-hidden");
  backdrop.setAttribute("aria-hidden", "false");

  const fileInput = document.getElementById("edit-product-images-input");
  const errorBox = document.getElementById("edit-upload-error");
  const counterEl = document.getElementById("edit-img-counter");
  const spotlightEl = document.getElementById("edit-primary-spotlight");
  const gridEl = document.getElementById("edit-preview-grid");

  function showUploadError(msg) {
    if (!errorBox) return;
    if (!msg) {
      errorBox.classList.add("is-hidden");
      errorBox.textContent = "";
    } else {
      errorBox.textContent = msg;
      errorBox.classList.remove("is-hidden");
    }
  }

  function renderEditImageManager() {
    const totalCount = existingImages.length + stagedFiles.length;
    if (counterEl) counterEl.textContent = `${totalCount} / ${MAX_PRODUCT_IMAGES}`;

    // Determine current primary image for spotlight
    let primaryUrl = product.image;
    let primaryLabel = "Current Stored Primary Image";
    if (stagedPrimaryOverride !== null && stagedFiles[stagedPrimaryOverride]) {
      primaryUrl = stagedFiles[stagedPrimaryOverride].previewUrl;
      primaryLabel = `${stagedFiles[stagedPrimaryOverride].file.name} (Pending Upload)`;
    } else {
      const existingPrimary = existingImages.find((img) => img.isPrimary) || existingImages[0];
      if (existingPrimary) {
        primaryUrl = existingPrimary.imageUrl;
        primaryLabel = existingPrimary.fileName || "Saved Showroom Photo";
      }
    }

    if (spotlightEl) {
      if (primaryUrl) {
        spotlightEl.classList.remove("is-hidden");
        spotlightEl.innerHTML = `
          <img src="${escapeHtml(primaryUrl)}" alt="Primary saree image" />
          <div>
            <span class="primary-pill">★ Primary Product Image</span>
            <strong>${escapeHtml(primaryLabel)}</strong>
            <small>Shown on boutique collections &amp; product cover. Existing photos stay intact unless removed.</small>
          </div>
        `;
      } else {
        spotlightEl.classList.add("is-hidden");
      }
    }

    if (!gridEl) return;
    if (totalCount === 0) {
      gridEl.innerHTML = `<p class="uploader-empty-note">No product images stored. Upload at least one photo from your computer.</p>`;
      return;
    }

    const existingHtml = existingImages
      .map((img) => {
        const isPrimary = stagedPrimaryOverride === null && Boolean(img.isPrimary);
        return `
        <div class="uploader-thumb-card ${isPrimary ? "is-primary" : ""}">
          <img src="${escapeHtml(img.imageUrl)}" alt="Stored photo" />
          <div class="uploader-thumb-actions">
            ${
              isPrimary
                ? `<span class="primary-badge-mini">★ Primary</span>`
                : `<button type="button" class="btn-existing-primary" data-img-id="${escapeHtml(img.id)}">Set Primary</button>`
            }
            <button type="button" class="btn-existing-remove" data-img-id="${escapeHtml(img.id)}" title="Remove existing image">✕</button>
          </div>
        </div>
      `;
      })
      .join("");

    const stagedHtml = stagedFiles
      .map((item, idx) => {
        const isPrimary = stagedPrimaryOverride === idx;
        return `
        <div class="uploader-thumb-card uploader-thumb-card--staged ${isPrimary ? "is-primary" : ""}">
          <span class="staged-chip">New</span>
          <img src="${item.previewUrl}" alt="New upload preview" />
          <div class="uploader-thumb-actions">
            ${
              isPrimary
                ? `<span class="primary-badge-mini">★ Primary</span>`
                : `<button type="button" class="btn-staged-primary" data-idx="${idx}">Set Primary</button>`
            }
            <button type="button" class="btn-staged-remove" data-idx="${idx}" title="Remove pending image">✕</button>
          </div>
        </div>
      `;
      })
      .join("");

    gridEl.innerHTML = existingHtml + stagedHtml;

    gridEl.querySelectorAll(".btn-existing-primary").forEach((b) => {
      b.addEventListener("click", async () => {
        const imgId = Number(b.dataset.imgId);
        const res = await setPrimaryProductImage(product.id, imgId);
        if (res.success) {
          existingImages = res.images;
          stagedPrimaryOverride = null;
          showToast("Primary saree photo updated!", "success");
          renderEditImageManager();
        } else {
          showUploadError(res.error);
        }
      });
    });

    gridEl.querySelectorAll(".btn-existing-remove").forEach((b) => {
      b.addEventListener("click", async () => {
        if (!window.confirm("Remove this uploaded photo from the saree gallery?")) return;
        const imgId = Number(b.dataset.imgId);
        const res = await deleteProductImage(product.id, imgId);
        if (res.success) {
          existingImages = res.images;
          showToast("Product image removed!", "success");
          renderEditImageManager();
        } else {
          showUploadError(res.error);
        }
      });
    });

    gridEl.querySelectorAll(".btn-staged-primary").forEach((b) => {
      b.addEventListener("click", () => {
        stagedPrimaryOverride = Number(b.dataset.idx);
        renderEditImageManager();
      });
    });

    gridEl.querySelectorAll(".btn-staged-remove").forEach((b) => {
      b.addEventListener("click", () => {
        const idx = Number(b.dataset.idx);
        URL.revokeObjectURL(stagedFiles[idx].previewUrl);
        stagedFiles.splice(idx, 1);
        if (stagedPrimaryOverride === idx) stagedPrimaryOverride = null;
        else if (stagedPrimaryOverride !== null && stagedPrimaryOverride > idx) stagedPrimaryOverride--;
        showUploadError("");
        renderEditImageManager();
      });
    });
  }

  renderEditImageManager();

  document.getElementById("btn-trigger-edit-upload")?.addEventListener("click", () => fileInput?.click());

  fileInput?.addEventListener("change", () => {
    showUploadError("");
    const incoming = Array.from(fileInput.files || []);
    fileInput.value = "";
    if (incoming.length === 0) return;

    const totalAfter = existingImages.length + stagedFiles.length + incoming.length;
    if (totalAfter > MAX_PRODUCT_IMAGES) {
      showUploadError(`Maximum ${MAX_PRODUCT_IMAGES} images allowed per saree (currently ${existingImages.length + stagedFiles.length}).`);
      return;
    }

    for (const file of incoming) {
      const err = validateSelectedImageFile(file);
      if (err) {
        showUploadError(err);
        return;
      }
    }

    incoming.forEach((file) => {
      stagedFiles.push({ file, previewUrl: URL.createObjectURL(file) });
    });
    renderEditImageManager();
  });

  function cleanupAndClose() {
    stagedFiles.forEach((s) => URL.revokeObjectURL(s.previewUrl));
    closeModal();
  }

  document.getElementById("modal-close-btn")?.addEventListener("click", cleanupAndClose);
  document.getElementById("modal-cancel-btn")?.addEventListener("click", cleanupAndClose);

  document.getElementById("form-edit-product")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    showUploadError("");

    const submitBtn = document.getElementById("btn-submit-edit-product");
    const progressWrap = document.getElementById("edit-upload-progress-wrap");
    const progressFill = document.getElementById("edit-upload-progress-fill");
    const progressLabel = document.getElementById("edit-upload-progress-label");
    if (submitBtn) submitBtn.disabled = true;

    const fd = new FormData(e.target);
    const payload = {
      name: fd.get("name"),
      categoryId: fd.get("categoryId"),
      price: parseFloat(fd.get("price")),
      tag: fd.get("tag"),
      description: fd.get("description"),
      fabric: fd.get("fabric"),
      zari: fd.get("zari"),
      color: product.color || "",
      stockQuantity: parseInt(fd.get("stockQuantity") || "10", 10),
      inStock: fd.get("inStock") === "true"
    };

    const res = await updateAdminProduct(product.id, payload);
    if (!res.success) {
      showUploadError(res.error || "Update failed");
      showToast(res.error || "Update failed", "error");
      if (submitBtn) submitBtn.disabled = false;
      return;
    }

    if (stagedFiles.length > 0) {
      progressWrap?.classList.remove("is-hidden");
      const upRes = await uploadProductImages(
        product.id,
        stagedFiles.map((s) => s.file),
        stagedPrimaryOverride,
        (pct) => {
          if (progressFill) progressFill.style.width = `${pct}%`;
          if (progressLabel) progressLabel.textContent = `Uploading new photos: ${pct}%`;
        }
      );
      if (!upRes.success) {
        progressWrap?.classList.add("is-hidden");
        showUploadError(upRes.error || "Image upload failed");
        showToast(upRes.error || "Image upload failed", "error");
        if (submitBtn) submitBtn.disabled = false;
        return;
      }
    }

    showToast("Product & gallery updated successfully in MySQL!", "success");
    cleanupAndClose();
    loadProductsManagement(document.getElementById("admin-subtab-container"));
  });
}

function closeModal() {
  const backdrop = document.getElementById("admin-modal-backdrop");
  const modal = document.getElementById("admin-modal-content");
  if (backdrop) {
    backdrop.classList.add("is-hidden");
    backdrop.setAttribute("aria-hidden", "true");
  }
  if (modal) {
    modal.innerHTML = "";
  }
  document.body.style.overflow = "";
}

// -----------------------------------------------------------------------------
// 3. CATEGORIES MANAGEMENT SUBTAB
// -----------------------------------------------------------------------------
async function loadCategoriesManagement(container) {
  let categories = [];
  try {
    categories = await apiGet("/api/categories");
  } catch (e) {
    categories = CATEGORIES;
  }

  container.innerHTML = `
    <div class="admin-subtab-page">
      <div class="admin-page-header">
        <div>
          <span class="admin-eyebrow">STORE ORGANIZATION</span>
          <h1 class="admin-heading">Categories Management</h1>
          <p>Organize sarees into boutique collections. Adding or updating categories immediately updates the public storefront.</p>
        </div>
        <button class="button button--primary" id="btn-add-category" type="button">
          <span>Add Category +</span>
        </button>
      </div>

      <div class="admin-panel">
        <table class="admin-table">
          <thead>
            <tr>
              <th>ID (Slug)</th>
              <th>Category Label</th>
              <th>Description</th>
              <th>Display Order</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            ${categories
              .map(
                (c) => `
              <tr>
                <td><code>${escapeHtml(c.id)}</code></td>
                <td><strong>${escapeHtml(c.label)}</strong></td>
                <td>${escapeHtml(c.description || "-")}</td>
                <td><span class="badge-confirmed">${escapeHtml(c.displayOrder || 0)}</span></td>
                <td>
                  <div class="admin-action-btn-group">
                    <button class="admin-btn-action btn-edit-category" data-cat-id="${escapeHtml(c.id)}" type="button">Edit</button>
                    <button class="admin-btn-action admin-btn-action--danger btn-delete-category" data-cat-id="${escapeHtml(c.id)}" data-cat-label="${escapeHtml(c.label)}" type="button">Delete</button>
                  </div>
                </td>
              </tr>
            `
              )
              .join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;

  // Attach Add Category button
  document.getElementById("btn-add-category")?.addEventListener("click", () => {
    openAddCategoryModal(container);
  });

  // Attach Edit Category buttons
  container.querySelectorAll(".btn-edit-category").forEach((btn) => {
    btn.addEventListener("click", () => {
      const catId = btn.dataset.catId;
      const cat = categories.find((c) => c.id === catId);
      if (cat) openEditCategoryModal(cat, container);
    });
  });

  // Attach Delete Category buttons
  container.querySelectorAll(".btn-delete-category").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const catId = btn.dataset.catId;
      const catLabel = btn.dataset.catLabel || catId;
      if (confirm(`Are you sure you want to delete category "${catLabel}" (${catId})? Any sarees linked to this category should be reassigned first.`)) {
        btn.disabled = true;
        const res = await deleteAdminCategory(catId);
        if (res.success) {
          showToast(`Category "${catLabel}" deleted successfully!`, "success");
          loadCategoriesManagement(container);
        } else {
          showToast(res.error || "Failed to delete category", "error");
          btn.disabled = false;
        }
      }
    });
  });
}

function openAddCategoryModal(parentContainer) {
  const backdrop = document.getElementById("admin-modal-backdrop");
  const modal = document.getElementById("admin-modal-content");
  if (!backdrop || !modal) return;

  modal.innerHTML = `
    <div class="admin-modal-header">
      <h2>Add New Boutique Category</h2>
      <button class="admin-modal-close" id="cat-modal-close-btn" type="button">✕</button>
    </div>
    <form class="admin-form" id="form-add-category">
      <div class="form-group">
        <label class="form-label" for="cat-label">Category Label *</label>
        <input class="form-input" id="cat-label" name="label" type="text" required placeholder="e.g. Tussar Silk, Festive Drapes" />
      </div>

      <div class="form-group">
        <label class="form-label" for="cat-id">Category Identifier (Slug) *</label>
        <input class="form-input" id="cat-id" name="id" type="text" required placeholder="e.g. tussar-silk" />
        <small class="field-hint">Used in URLs and filters (lowercase, numbers, and hyphens).</small>
      </div>

      <div class="form-group">
        <label class="form-label" for="cat-desc">Description</label>
        <textarea class="form-textarea" id="cat-desc" name="description" rows="3" placeholder="Brief summary of fabrics and occasions in this collection…"></textarea>
      </div>

      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label" for="cat-order">Display Order</label>
          <input class="form-input" id="cat-order" name="displayOrder" type="number" value="10" min="0" />
        </div>
        <div class="form-group">
          <label class="form-label" for="cat-banner">Banner Image URL (Optional)</label>
          <input class="form-input" id="cat-banner" name="bannerImage" type="text" placeholder="/images/pure-silk-crimson.jpg" />
        </div>
      </div>

      <div class="admin-modal-actions">
        <button class="button button--secondary" id="cat-modal-cancel-btn" type="button">Cancel</button>
        <button class="button button--primary" id="cat-modal-submit-btn" type="submit">Save Category to MySQL</button>
      </div>
    </form>
  `;

  backdrop.classList.remove("is-hidden");
  backdrop.setAttribute("aria-hidden", "false");

  // Slug generator helper
  const labelInput = document.getElementById("cat-label");
  const idInput = document.getElementById("cat-id");
  let userEditedSlug = false;

  idInput?.addEventListener("input", () => {
    userEditedSlug = true;
  });

  labelInput?.addEventListener("input", () => {
    if (!userEditedSlug && idInput) {
      idInput.value = labelInput.value
        .toLowerCase()
        .trim()
        .replace(/[^\w\s-]/g, "")
        .replace(/[\s_-]+/g, "-")
        .replace(/^-+|-+$/g, "");
    }
  });

  document.getElementById("cat-modal-close-btn")?.addEventListener("click", () => closeModal());
  document.getElementById("cat-modal-cancel-btn")?.addEventListener("click", () => closeModal());

  document.getElementById("form-add-category")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const submitBtn = document.getElementById("cat-modal-submit-btn");
    if (submitBtn) submitBtn.disabled = true;

    const fd = new FormData(e.target);
    const id = fd.get("id")?.toString().trim().toLowerCase();
    const label = fd.get("label")?.toString().trim();
    const description = fd.get("description")?.toString().trim();
    const bannerImage = fd.get("bannerImage")?.toString().trim();
    const displayOrder = parseInt(fd.get("displayOrder")?.toString() || "0", 10);

    if (!id || !label) {
      showToast("Category ID and Label are required.", "error");
      if (submitBtn) submitBtn.disabled = false;
      return;
    }

    const res = await createAdminCategory({ id, label, description, bannerImage, displayOrder });
    if (res.success) {
      showToast(`Category "${label}" added to MySQL successfully!`, "success");
      closeModal();
      loadCategoriesManagement(parentContainer || document.getElementById("admin-subtab-container"));
    } else {
      showToast(res.error || "Failed to create category", "error");
      if (submitBtn) submitBtn.disabled = false;
    }
  });
}

function openEditCategoryModal(category, parentContainer) {
  const backdrop = document.getElementById("admin-modal-backdrop");
  const modal = document.getElementById("admin-modal-content");
  if (!backdrop || !modal) return;

  modal.innerHTML = `
    <div class="admin-modal-header">
      <h2>Edit Category: ${escapeHtml(category.label)}</h2>
      <button class="admin-modal-close" id="edit-cat-close-btn" type="button">✕</button>
    </div>
    <form class="admin-form" id="form-edit-category">
      <div class="form-group">
        <label class="form-label" for="edit-cat-id">Category Identifier (Slug)</label>
        <input class="form-input" id="edit-cat-id" name="id" type="text" value="${escapeHtml(category.id)}" readonly disabled />
        <small class="field-hint">Identifier cannot be changed once created to preserve product references.</small>
      </div>

      <div class="form-group">
        <label class="form-label" for="edit-cat-label">Category Label *</label>
        <input class="form-input" id="edit-cat-label" name="label" type="text" value="${escapeHtml(category.label)}" required />
      </div>

      <div class="form-group">
        <label class="form-label" for="edit-cat-desc">Description</label>
        <textarea class="form-textarea" id="edit-cat-desc" name="description" rows="3">${escapeHtml(category.description || "")}</textarea>
      </div>

      <div class="form-row-2">
        <div class="form-group">
          <label class="form-label" for="edit-cat-order">Display Order</label>
          <input class="form-input" id="edit-cat-order" name="displayOrder" type="number" value="${escapeHtml(category.displayOrder || 0)}" min="0" />
        </div>
        <div class="form-group">
          <label class="form-label" for="edit-cat-banner">Banner Image URL</label>
          <input class="form-input" id="edit-cat-banner" name="bannerImage" type="text" value="${escapeHtml(category.bannerImage || "")}" />
        </div>
      </div>

      <div class="admin-modal-actions">
        <button class="button button--secondary" id="edit-cat-cancel-btn" type="button">Cancel</button>
        <button class="button button--primary" id="edit-cat-submit-btn" type="submit">Update Category</button>
      </div>
    </form>
  `;

  backdrop.classList.remove("is-hidden");
  backdrop.setAttribute("aria-hidden", "false");

  document.getElementById("edit-cat-close-btn")?.addEventListener("click", () => closeModal());
  document.getElementById("edit-cat-cancel-btn")?.addEventListener("click", () => closeModal());

  document.getElementById("form-edit-category")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const submitBtn = document.getElementById("edit-cat-submit-btn");
    if (submitBtn) submitBtn.disabled = true;

    const fd = new FormData(e.target);
    const label = fd.get("label")?.toString().trim();
    const description = fd.get("description")?.toString().trim();
    const bannerImage = fd.get("bannerImage")?.toString().trim();
    const displayOrder = parseInt(fd.get("displayOrder")?.toString() || "0", 10);

    if (!label) {
      showToast("Category Label is required.", "error");
      if (submitBtn) submitBtn.disabled = false;
      return;
    }

    const res = await updateAdminCategory(category.id, {
      id: category.id,
      label,
      description,
      bannerImage,
      displayOrder
    });

    if (res.success) {
      showToast(`Category "${label}" updated in MySQL successfully!`, "success");
      closeModal();
      loadCategoriesManagement(parentContainer || document.getElementById("admin-subtab-container"));
    } else {
      showToast(res.error || "Failed to update category", "error");
      if (submitBtn) submitBtn.disabled = false;
    }
  });
}

// -----------------------------------------------------------------------------
// 4. ORDERS MANAGEMENT SUBTAB
// -----------------------------------------------------------------------------
async function loadOrdersManagement(container, page = 0) {
  const pageData = await getAllOrders(null, page, ADMIN_PAGE_SIZE);
  const orders = pageData.content || [];

  container.innerHTML = `
    <div class="admin-subtab-page">
      <div class="admin-page-header">
        <div>
          <span class="admin-eyebrow">ORDER FULFILLMENT</span>
          <h1 class="admin-heading">Customer Order Management</h1>
          <p>Review customer saree orders, inspect delivery choices, and update order statuses.</p>
        </div>
      </div>

      <div class="admin-panel">
        <div class="admin-table-wrap">
          ${
            orders.length === 0
              ? `<p class="admin-empty-text">No orders currently in MySQL database.</p>`
              : `
            <table class="admin-table">
              <thead>
                <tr>
                  <th>Order Reference</th>
                  <th>Customer Details</th>
                  <th>Type</th>
                  <th>Amount</th>
                  <th>Order Date</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                ${orders
                  .map(
                    (o) => `
                  <tr>
                    <td><strong>${escapeHtml(o.orderReference)}</strong></td>
                    <td>
                      <strong>${escapeHtml(o.customerName)}</strong><br/>
                      <small style="color:var(--brown-muted);">${escapeHtml(o.customerPhone)} · ${escapeHtml(o.customerEmail)}</small>
                    </td>
                    <td>${o.deliveryType === "SHOWROOM_PICKUP" ? "Showroom Pickup" : "Doorstep Delivery"}</td>
                    <td><strong>₹${Number(o.totalAmount).toLocaleString("en-IN")}</strong></td>
                    <td>${new Date(o.createdAt).toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" })}</td>
                    <td>
                      <span class="status-pill status-${escapeHtml((o.status || "").toLowerCase())}">${escapeHtml(o.status)}</span>
                    </td>
                    <td>
                      <button class="button button--primary button--sm btn-view-order" data-id="${escapeHtml(o.id)}" type="button">Inspect</button>
                    </td>
                  </tr>
                `
                  )
                  .join("")}
              </tbody>
            </table>
          `
          }
        </div>
        ${renderAdminPagination(pageData)}
      </div>
    </div>
  `;

  bindAdminPagination(container, (nextPage) => loadOrdersManagement(container, nextPage));

  document.querySelectorAll(".btn-view-order").forEach((btn) => {
    btn.addEventListener("click", () => {
      const orderId = btn.getAttribute("data-id");
      const order = orders.find((x) => String(x.id) === String(orderId));
      if (order) openOrderDetailsModal(order);
    });
  });
}

const ALLOWED_ORDER_TRANSITIONS = {
  PENDING: ["CONFIRMED", "CANCELLED"],
  CONFIRMED: ["PROCESSING", "CANCELLED"],
  PROCESSING: ["READY_FOR_PICKUP", "CANCELLED"],
  READY_FOR_PICKUP: ["SHIPPED", "CANCELLED"],
  SHIPPED: ["DELIVERED", "CANCELLED"],
  DELIVERED: [],
  CANCELLED: []
};

function openOrderDetailsModal(order) {
  const backdrop = document.getElementById("admin-modal-backdrop");
  const modal = document.getElementById("admin-modal-content");
  if (!backdrop || !modal) return;

  const allowedNext = ALLOWED_ORDER_TRANSITIONS[order.status] || [];
  const isTerminal = order.status === "DELIVERED" || order.status === "CANCELLED" || allowedNext.length === 0;

  modal.innerHTML = `
    <div class="admin-modal-header">
      <h2>Order Details: ${escapeHtml(order.orderReference)}</h2>
      <button class="admin-modal-close" id="modal-close-btn" type="button">✕</button>
    </div>
    <div class="admin-modal-body">
      <div class="order-modal-grid">
        <div>
          <h4>Customer &amp; Delivery</h4>
          <p><strong>Name:</strong> ${escapeHtml(order.customerName)}</p>
          <p><strong>Phone:</strong> ${escapeHtml(order.customerPhone)}</p>
          <p><strong>Email:</strong> ${escapeHtml(order.customerEmail)}</p>
          <p><strong>Fulfillment:</strong> ${escapeHtml(order.deliveryType)}</p>
          ${order.shippingAddress ? `<p><strong>Address:</strong> ${escapeHtml(order.shippingAddress)}</p>` : ""}
          ${order.orderNotes ? `<p><strong>Notes:</strong> ${escapeHtml(order.orderNotes)}</p>` : ""}
        </div>
        <div>
          <h4>Update Status (Strict Step-by-Step Lifecycle)</h4>
          <form id="form-update-order-status">
            <div class="form-group">
              <label class="form-label">Order Status</label>
              ${
                isTerminal
                  ? `
                  <select class="form-input" id="order-status-select" disabled>
                    <option value="${escapeHtml(order.status)}" selected>${escapeHtml(order.status)} (Permanently Locked)</option>
                  </select>
                  <p class="field-hint" style="color:var(--burgundy); font-weight:700; margin-top:6px;">
                    ⚠️ This order is in terminal state '${escapeHtml(order.status)}' and cannot be transitioned further.
                  </p>
                `
                  : `
                  <select class="form-input" id="order-status-select" required>
                    <option value="${escapeHtml(order.status)}" selected>Current: ${escapeHtml(order.status)} (Keep Current)</option>
                    ${allowedNext
                      .map((st) => `<option value="${escapeHtml(st)}">${st === "CANCELLED" ? "❌ Cancel Order" : "→ Advance to " + escapeHtml(st)}</option>`)
                      .join("")}
                  </select>
                  <p class="field-hint" style="color:var(--brown-muted); margin-top:4px;">
                    Allowed next steps from ${escapeHtml(order.status)}: ${escapeHtml(allowedNext.join(", "))}
                  </p>
                `
              }
            </div>
            <div class="form-group">
              <label class="form-label">Internal Administrator Notes</label>
              <textarea class="form-input" id="order-admin-notes" rows="2" placeholder="e.g. Saree wrapped in muslin cloth, ready for pickup.">${escapeHtml(order.adminNotes || "")}</textarea>
            </div>
            <button class="button button--primary button--block" id="btn-save-order-status" type="submit">Save Status Update</button>
          </form>
        </div>
      </div>

      <h4>Order Line Items</h4>
      <div class="admin-table-wrap">
        <table class="admin-table">
          <thead>
            <tr>
              <th>Saree</th>
              <th>Unit Price</th>
              <th>Qty</th>
              <th>Line Total</th>
            </tr>
          </thead>
          <tbody>
            ${(order.items || [])
              .map(
                (item) => `
              <tr>
                <td>
                  <strong>${escapeHtml(item.productName)}</strong>
                </td>
                <td>₹${Number(item.unitPrice).toLocaleString("en-IN")}</td>
                <td>${escapeHtml(item.quantity)}</td>
                <td><strong>₹${Number(item.lineTotal).toLocaleString("en-IN")}</strong></td>
              </tr>
            `
              )
              .join("")}
          </tbody>
        </table>
      </div>
    </div>
  `;

  backdrop.classList.remove("is-hidden");
  backdrop.setAttribute("aria-hidden", "false");

  document.getElementById("modal-close-btn")?.addEventListener("click", () => closeModal());

  document.getElementById("form-update-order-status")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const selectEl = document.getElementById("order-status-select");
    const status = selectEl?.value;
    const adminNotes = document.getElementById("order-admin-notes")?.value;
    const saveBtn = document.getElementById("btn-save-order-status");

    // Check cancellation confirmation
    if (status === "CANCELLED" && order.status !== "CANCELLED") {
      const confirmed = window.confirm("Are you sure you want to cancel this order? This action cannot be undone.");
      if (!confirmed) {
        if (selectEl) selectEl.value = order.status;
        return;
      }
    }

    if (saveBtn) saveBtn.disabled = true;

    const res = await updateOrderStatus(order.id, status, adminNotes);
    if (res.success) {
      showToast(`Order #${order.orderReference} status updated to ${status} in MySQL!`, "success");
      closeModal();
      loadOrdersManagement(document.getElementById("admin-subtab-container"));
    } else {
      showToast(res.error || "Update failed", "error");
      if (selectEl) selectEl.value = order.status;
      if (saveBtn) saveBtn.disabled = false;
    }
  });
}

// -----------------------------------------------------------------------------
// 5. ENQUIRIES MANAGEMENT SUBTAB
// -----------------------------------------------------------------------------
let adminEnquiryFilterState = "ALL";

async function loadEnquiriesManagement(container, page = 0) {
  let pageData = { content: [], page: 0, size: ADMIN_PAGE_SIZE, totalElements: 0, totalPages: 0 };
  try {
    pageData = await getAllEnquiries(adminEnquiryFilterState, page, ADMIN_PAGE_SIZE);
  } catch (err) {
    console.error("loadEnquiriesManagement error:", err);
  }
  const enquiries = pageData.content || [];

  container.innerHTML = `
    <div class="admin-subtab-page">
      <div class="admin-page-header">
        <div>
          <span class="admin-eyebrow">CUSTOMER COMMUNICATIONS</span>
          <h1 class="admin-heading">Product Enquiry Threads</h1>
          <p>Reply to customer questions regarding pure silk sarees, custom colors, and bridal orders.</p>
        </div>
      </div>

      <!-- Automated Enquiry Filters (Strictly NEW, REPLIED, CLOSED) -->
      <div class="admin-filters-bar" style="display:flex; gap:8px; margin-bottom:20px; flex-wrap:wrap;">
        <button class="button ${adminEnquiryFilterState === "ALL" ? "button--primary" : "button--secondary"} btn-enq-filter" data-filter="ALL" type="button">All Enquiries</button>
        <button class="button ${adminEnquiryFilterState === "NEW" ? "button--primary" : "button--secondary"} btn-enq-filter" data-filter="NEW" type="button">NEW</button>
        <button class="button ${adminEnquiryFilterState === "REPLIED" ? "button--primary" : "button--secondary"} btn-enq-filter" data-filter="REPLIED" type="button">REPLIED</button>
        <button class="button ${adminEnquiryFilterState === "CLOSED" ? "button--primary" : "button--secondary"} btn-enq-filter" data-filter="CLOSED" type="button">CLOSED</button>
      </div>

      <div class="admin-panel">
        <div class="admin-table-wrap">
          ${
            enquiries.length === 0
              ? `<p class="admin-empty-text">No product enquiries found matching filter '${escapeHtml(adminEnquiryFilterState)}'.</p>`
              : `
            <table class="admin-table">
              <thead>
                <tr>
                  <th>Enquiry Ref</th>
                  <th>Product</th>
                  <th>Customer Details</th>
                  <th>Initial Query</th>
                  <th>Status</th>
                  <th>Date</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                ${enquiries
                  .map(
                    (e) => `
                  <tr>
                    <td><strong>${escapeHtml(e.enquiryReference)}</strong></td>
                    <td>
                      <div style="display:flex; align-items:center; gap:10px;">
                        ${e.productImage ? `<img src="${escapeHtml(e.productImage)}" alt="${escapeHtml(e.productName)}" style="width:38px; height:46px; object-fit:cover; border-radius:4px; border:1px solid rgba(0,0,0,0.1);" />` : ""}
                        <div>
                          <strong>${escapeHtml(e.productName)}</strong><br/>
                          <small style="color:var(--brown-muted);">Code: <code>${escapeHtml(e.productId)}</code></small>
                        </div>
                      </div>
                    </td>
                    <td>
                      <strong>${escapeHtml(e.customerName || "Customer")}</strong><br/>
                      <small style="color:var(--brown-muted);">${escapeHtml(e.customerPhone || "-")} · ${escapeHtml(e.customerEmail || "-")}</small>
                    </td>
                    <td>
                      <p style="margin:0; font-size:12.5px; max-width:220px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;" title="${escapeHtml(e.messages?.[0]?.message || "")}">
                        ${escapeHtml(e.messages?.[0]?.message || "Enquiry initiated")}
                      </p>
                    </td>
                    <td>
                      <span class="status-pill status-${escapeHtml((e.status || "new").toLowerCase())}">${escapeHtml(e.status)}</span>
                    </td>
                    <td>${new Date(e.createdAt).toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" })}</td>
                    <td>
                      <button class="button button--primary button--sm btn-open-enquiry" data-id="${escapeHtml(e.id)}" type="button">
                        Open Conversation
                      </button>
                    </td>
                  </tr>
                `
                  )
                  .join("")}
              </tbody>
            </table>
          `
          }
        </div>
        ${renderAdminPagination(pageData)}
      </div>
    </div>
  `;

  bindAdminPagination(container, (nextPage) => loadEnquiriesManagement(container, nextPage));

  // Attach filter buttons
  container.querySelectorAll(".btn-enq-filter").forEach((btn) => {
    btn.addEventListener("click", () => {
      adminEnquiryFilterState = btn.dataset.filter;
      loadEnquiriesManagement(container, 0);
    });
  });

  // Attach open enquiry buttons
  container.querySelectorAll(".btn-open-enquiry").forEach((btn) => {
    btn.addEventListener("click", () => {
      const enqId = btn.getAttribute("data-id");
      const enq = enquiries.find((x) => String(x.id) === String(enqId));
      if (enq) openEnquiryThreadModal(enq);
    });
  });
}

function getEnquiryLifecycleSummary(enquiry) {
  const st = (enquiry.status || "NEW").toUpperCase();
  if (st === "CLOSED") {
    const closedStr = enquiry.closedAt
      ? new Date(enquiry.closedAt).toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short" })
      : "";
    return {
      title: "CLOSED — Permanently archived after 7 days without customer follow-up.",
      detail: closedStr ? `Closed automatically on ${closedStr}. Full conversation history preserved.` : "Full conversation history preserved."
    };
  }
  if (st === "REPLIED") {
    const replyStr = enquiry.lastAdminReplyAt
      ? new Date(enquiry.lastAdminReplyAt).toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short" })
      : "";
    return {
      title: "REPLIED — Admin has responded; waiting for customer follow-up.",
      detail: replyStr
        ? `Latest admin reply: ${replyStr}. Automatically closes 7 days after this timestamp if no customer follow-up arrives.`
        : "Automatically closes 7 days after latest admin reply if no customer follow-up arrives."
    };
  }
  return {
    title: "NEW — New customer message awaiting admin attention.",
    detail: "Replying below will automatically update this enquiry status to REPLIED."
  };
}

function openEnquiryThreadModal(enquiry) {
  const backdrop = document.getElementById("admin-modal-backdrop");
  const modal = document.getElementById("admin-modal-content");
  if (!backdrop || !modal) return;

  const isClosed = (enquiry.status || "").toUpperCase() === "CLOSED";
  const lifecycle = getEnquiryLifecycleSummary(enquiry);

  modal.innerHTML = `
    <div class="admin-modal-header">
      <div style="display:flex; align-items:center; gap:12px;">
        ${enquiry.productImage ? `<img src="${escapeHtml(enquiry.productImage)}" alt="${escapeHtml(enquiry.productName)}" style="width:44px; height:52px; object-fit:cover; border-radius:4px;" />` : ""}
        <div>
          <h2>Thread: ${escapeHtml(enquiry.enquiryReference)} · ${escapeHtml(enquiry.productName)}</h2>
          <small style="color:var(--champagne-dark);">Customer: ${escapeHtml(enquiry.customerName || "Customer")} (${escapeHtml(enquiry.customerPhone || "-")} · ${escapeHtml(enquiry.customerEmail || "-")})</small>
        </div>
      </div>
      <button class="admin-modal-close" id="modal-close-btn" type="button">✕</button>
    </div>
    <div class="admin-modal-body">
      <!-- Read-Only Automated Lifecycle Indicator (Manual status editing removed) -->
      <div class="enq-lifecycle-banner enq-lifecycle-banner--${escapeHtml((enquiry.status || "new").toLowerCase())}">
        <div style="display:flex; align-items:center; gap:10px; flex-wrap:wrap; margin-bottom:4px;">
          <span class="status-pill status-${escapeHtml((enquiry.status || "new").toLowerCase())}">${escapeHtml(enquiry.status)}</span>
          <strong>${escapeHtml(lifecycle.title)}</strong>
        </div>
        <small style="color:var(--brown-muted); display:block;">${escapeHtml(lifecycle.detail)}</small>
      </div>

      <!-- Conversation History -->
      <div class="enquiry-chat-history" id="enquiry-chat-history">
        ${(enquiry.messages || [])
          .map(
            (msg) => `
          <div class="enquiry-chat-bubble ${msg.senderRole === "ADMIN" ? "chat-bubble--admin" : "chat-bubble--customer"}">
            <div class="bubble-meta">
              <strong>${escapeHtml(msg.senderName)}</strong>
              <small>${new Date(msg.createdAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })} · ${new Date(msg.createdAt).toLocaleDateString("en-IN")}</small>
            </div>
            <div class="bubble-message">${escapeHtml(msg.message)}</div>
          </div>
        `
          )
          .join("")}
      </div>

      ${
        isClosed
          ? `
        <div class="enq-closed-lock-box">
          <strong>🔒 Conversation Permanently Closed</strong>
          <p style="margin:4px 0 0; font-size:13px;">Closed enquiries cannot be reopened or modified. If the customer has a new question, they can submit a fresh enquiry from the saree page.</p>
          <div class="admin-modal-actions" style="margin-top:12px;">
            <button class="button button--primary" id="modal-cancel-btn" type="button">Close</button>
          </div>
        </div>
      `
          : `
        <!-- Admin Reply Box (Submitting automatically sets status to REPLIED) -->
        <form class="admin-reply-form" id="form-admin-reply" style="margin-top:15px;">
          <div class="form-group">
            <label class="form-label" for="admin-reply-text">Administrator Reply (Status automatically updates to REPLIED)</label>
            <textarea 
              class="form-input" 
              id="admin-reply-text" 
              rows="3" 
              required 
              placeholder="Type your reply to ${escapeHtml(enquiry.customerName || "customer")} here… (e.g. Yes, we have this silk saree in showroom stock and can arrange video trial.)"
            ></textarea>
          </div>
          <div class="admin-modal-actions">
            <button class="button button--secondary" id="modal-cancel-btn" type="button">Close</button>
            <button class="button button--primary" id="btn-send-admin-reply" type="submit">Send Reply ✉</button>
          </div>
        </form>
      `
      }
    </div>
  `;

  backdrop.classList.remove("is-hidden");
  backdrop.setAttribute("aria-hidden", "false");

  document.getElementById("modal-close-btn")?.addEventListener("click", () => closeModal());
  document.getElementById("modal-cancel-btn")?.addEventListener("click", () => closeModal());

  // Handle sending reply (Backend automatically transitions status to REPLIED and records timestamp)
  document.getElementById("form-admin-reply")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const replyText = document.getElementById("admin-reply-text")?.value.trim();
    if (!replyText) return;

    const replyBtn = document.getElementById("btn-send-admin-reply");
    if (replyBtn) replyBtn.disabled = true;

    const res = await adminReply(enquiry.id, replyText);
    if (res.success) {
      showToast("Reply sent! Status automatically updated to REPLIED.", "success");
      closeModal();
      loadEnquiriesManagement(document.getElementById("admin-subtab-container"));
    } else {
      showToast(res.error || "Failed to send reply", "error");
      if (replyBtn) replyBtn.disabled = false;
    }
  });
}

// -----------------------------------------------------------------------------
// 6. CUSTOMERS LIST SUBTAB
// -----------------------------------------------------------------------------
async function loadCustomersList(container, page = 0) {
  const pageData = await getAllCustomers(page, ADMIN_PAGE_SIZE);
  const customers = pageData.content || [];

  container.innerHTML = `
    <div class="admin-subtab-page">
      <div class="admin-page-header">
        <div>
          <span class="admin-eyebrow">MEMBERSHIP ROSTER</span>
          <h1 class="admin-heading">Registered Customer Accounts</h1>
          <p>Live accounts stored in MySQL <code>users</code> table with BCrypt hashed credentials.</p>
        </div>
      </div>

      <div class="admin-panel">
        <div class="admin-table-wrap">
          ${
            customers.length === 0
              ? `<p class="admin-empty-text">No registered customers in database yet.</p>`
              : `
            <table class="admin-table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Full Name</th>
                  <th>Email</th>
                  <th>Mobile Number</th>
                  <th>Role</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                ${customers
                  .map(
                    (c) => `
                  <tr>
                    <td><code>#${escapeHtml(c.id)}</code></td>
                    <td><strong>${escapeHtml(c.fullName)}</strong></td>
                    <td>${escapeHtml(c.email)}</td>
                    <td>${escapeHtml(c.phone)}</td>
                    <td><span class="status-pill status-confirmed">MEMBER</span></td>
                    <td><span class="status-pill status-confirmed">${escapeHtml(c.accountStatus || "ACTIVE")}</span></td>
                  </tr>
                `
                  )
                  .join("")}
              </tbody>
            </table>
          `
          }
        </div>
        ${renderAdminPagination(pageData)}
      </div>
    </div>
  `;
  bindAdminPagination(container, (nextPage) => loadCustomersList(container, nextPage));
}

// -----------------------------------------------------------------------------
// 7. NOTIFICATIONS DISPATCH LOG SUBTAB
// -----------------------------------------------------------------------------
async function loadNotificationsLog(container, page = 0) {
  const pageData = await getAllNotifications(page, ADMIN_PAGE_SIZE);
  const notifications = pageData.content || [];

  container.innerHTML = `
    <div class="admin-subtab-page">
      <div class="admin-page-header">
        <div>
          <span class="admin-eyebrow">ORDER ALERTS TO MOBILE</span>
          <h1 class="admin-heading">Mobile Notification Log</h1>
          <p>Dispatched to Administrator mobile <code>9003728704</code> whenever an order is submitted.</p>
        </div>
      </div>

      <div class="admin-panel">
        <div class="admin-table-wrap">
          ${
            notifications.length === 0
              ? `<p class="admin-empty-text">No order notifications dispatched yet.</p>`
              : `
            <table class="admin-table">
              <thead>
                <tr>
                  <th>Time</th>
                  <th>Type</th>
                  <th>Recipient Mobile</th>
                  <th>Status</th>
                  <th>Message Preview</th>
                </tr>
              </thead>
              <tbody>
                ${notifications
                  .map(
                    (n) => `
                  <tr>
                    <td>${new Date(n.createdAt).toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}</td>
                    <td><code>${escapeHtml(n.type)}</code></td>
                    <td><strong>${escapeHtml(n.recipient)}</strong></td>
                    <td><span class="status-pill status-confirmed">${escapeHtml(n.status)}</span></td>
                    <td><pre style="margin:0; font-family:monospace; font-size:0.8rem; white-space:pre-wrap;">${escapeHtml(n.content)}</pre></td>
                  </tr>
                `
                  )
                  .join("")}
              </tbody>
            </table>
          `
          }
        </div>
        ${renderAdminPagination(pageData)}
      </div>
    </div>
  `;
  bindAdminPagination(container, (nextPage) => loadNotificationsLog(container, nextPage));
}

// -----------------------------------------------------------------------------
// 8. ADMIN SETTINGS SUBTAB
// -----------------------------------------------------------------------------
function loadAdminSettings(container, refreshFn = null) {
  if (!container) return;
  const admin = getCurrentUser();
  const avatarInner = renderAdminAvatarInner(admin);

  container.innerHTML = `
    <div class="admin-subtab-page">
      <div class="admin-page-header">
        <div>
          <span class="admin-eyebrow">PORTAL SECURITY</span>
          <h1 class="admin-heading">Administrator Settings</h1>
        </div>
      </div>

      <div class="admin-panel" style="margin-bottom: 24px;">
        <h3>Administrator Profile Picture</h3>
        <div class="profile-avatar-uploader">
          <div class="profile-avatar-preview" id="admin-avatar-preview">${avatarInner}</div>
          <div class="profile-avatar-details">
            <p class="profile-avatar-hint">Upload a profile photo from your computer (JPG, PNG, or WEBP · max 5 MB). Shown in the admin sidebar and navigation bar.</p>
            <div class="profile-avatar-actions">
              <input type="file" id="admin-avatar-input" class="is-hidden" accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp" />
              <button class="button button--primary button--sm" id="btn-upload-admin-avatar" type="button">
                Upload Photo from Computer
              </button>
              ${admin?.profileImage ? `
                <button class="button button--secondary button--sm" id="btn-remove-admin-avatar" type="button">
                  Remove Photo
                </button>
              ` : ""}
            </div>
          </div>
        </div>
      </div>

      <div class="admin-grid-2-col">
        <div class="admin-panel">
          <h3>Single Authorized Administrator Information</h3>
          <div class="admin-info-fields">
            <p><strong>Name:</strong> ${escapeHtml(admin?.fullName || "Vasanthakumar")}</p>
            <p><strong>Registered Email:</strong> ${escapeHtml(admin?.email || "svasanthakumars183@gmail.com")}</p>
            <p><strong>Registered Mobile Phone:</strong> ${escapeHtml(admin?.phone || "9003728704")}</p>
            <p><strong>Role:</strong> ADMIN (Enforced by MySQL single-admin constraint)</p>
            <p><strong>Location:</strong> Pugazh Tex, Chinthamaniyur, Salem</p>
          </div>
        </div>

        <div class="admin-panel">
          <h3>Change Administrator Password</h3>
          <form id="form-admin-change-pw">
            <div class="form-group">
              <label class="form-label" for="admin-current-pw">Current Password *</label>
              <input class="form-input" id="admin-current-pw" type="password" required />
            </div>
            <div class="form-group">
              <label class="form-label" for="admin-new-pw">New Password *</label>
              <input class="form-input" id="admin-new-pw" type="password" required minlength="6" />
            </div>
            <div class="form-group">
              <label class="form-label" for="admin-confirm-pw">Confirm New Password *</label>
              <input class="form-input" id="admin-confirm-pw" type="password" required minlength="6" />
            </div>
            <button class="button button--primary button--block" type="submit">Update Password in MySQL</button>
          </form>
        </div>
      </div>
    </div>
  `;

  const adminAvatarInput = document.getElementById("admin-avatar-input");
  const uploadAdminAvatarBtn = document.getElementById("btn-upload-admin-avatar");
  const removeAdminAvatarBtn = document.getElementById("btn-remove-admin-avatar");

  uploadAdminAvatarBtn?.addEventListener("click", () => adminAvatarInput?.click());
  adminAvatarInput?.addEventListener("change", async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const validationErr = validateAdminAvatarFile(file);
    if (validationErr) {
      showToast(validationErr, "error");
      adminAvatarInput.value = "";
      return;
    }
    if (uploadAdminAvatarBtn) {
      uploadAdminAvatarBtn.disabled = true;
      uploadAdminAvatarBtn.textContent = "Uploading…";
    }
    const res = await uploadProfilePicture(file);
    if (res.success) {
      showToast("Administrator profile picture uploaded!", "success");
      const sidebarAvatar = document.getElementById("admin-sidebar-avatar");
      if (sidebarAvatar) sidebarAvatar.innerHTML = renderAdminAvatarInner(res.user);
      loadAdminSettings(container, refreshFn);
    } else {
      showToast(res.error || "Failed to upload profile picture", "error");
      if (uploadAdminAvatarBtn) {
        uploadAdminAvatarBtn.disabled = false;
        uploadAdminAvatarBtn.textContent = "Upload Photo from Computer";
      }
    }
    adminAvatarInput.value = "";
  });

  removeAdminAvatarBtn?.addEventListener("click", async () => {
    removeAdminAvatarBtn.disabled = true;
    const res = await removeProfilePicture();
    if (res.success) {
      showToast("Administrator profile picture removed.", "info");
      const sidebarAvatar = document.getElementById("admin-sidebar-avatar");
      if (sidebarAvatar) sidebarAvatar.innerHTML = renderAdminAvatarInner(res.user);
      loadAdminSettings(container, refreshFn);
    } else {
      showToast(res.error || "Failed to remove profile picture", "error");
      removeAdminAvatarBtn.disabled = false;
    }
  });

  document.getElementById("form-admin-change-pw")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const cur = document.getElementById("admin-current-pw")?.value;
    const n = document.getElementById("admin-new-pw")?.value;
    const c = document.getElementById("admin-confirm-pw")?.value;

    if (n !== c) {
      showToast("New passwords do not match", "error");
      return;
    }

    const res = await changePassword(cur, n, c);
    if (res.success) {
      showToast("Administrator password updated successfully!", "success");
      e.target.reset();
    } else {
      showToast(res.error || "Password update failed", "error");
    }
  });
}

// -----------------------------------------------------------------------------
// 9. QA AUDIT DASHBOARD SUBTAB (ADMIN ONLY — REAL TEST RUNNER DATA)
// -----------------------------------------------------------------------------
async function loadQaDashboard(container, selectedRunId = null) {
  const [runs, summary, initialResults] = await Promise.all([
    getQaRuns(),
    getQaSummary(selectedRunId),
    getQaResults({ runId: selectedRunId })
  ]);

  const s = summary || {
    runId: null,
    runReference: "NO-RUNS-YET",
    suiteName: "No test runs recorded yet",
    passCount: 0,
    failCount: 0,
    blockedCount: 0,
    notTestedCount: 0,
    totalCount: 0,
    passPercentage: 0,
    coveragePercentage: 0,
    categoryBreakdown: {}
  };

  const categories = Object.keys(s.categoryBreakdown || {}).sort();

  container.innerHTML = `
    <div class="admin-subtab-page">
      <div class="admin-page-header">
        <div>
          <span class="admin-eyebrow">QUALITY ASSURANCE &amp; SECURITY AUDIT</span>
          <h1 class="admin-heading">End-to-End QA Dashboard</h1>
          <p>Live results ingested strictly from isolated test-runner executions against <code>pugazhtex_test</code>. Zero fabricated metrics.</p>
        </div>
        <div style="display:flex; gap:10px; flex-wrap:wrap; align-items:center;">
          <select id="qa-run-selector" class="form-input" style="width:auto; min-width:210px;" aria-label="Select QA Run">
            ${
              runs.length === 0
                ? `<option value="">No recorded runs</option>`
                : runs
                    .map(
                      (r) =>
                        `<option value="${r.runId}" ${String(r.runId) === String(s.runId) ? "selected" : ""}>${escapeHtml(r.runReference)} (${r.passCount}/${r.totalCount} PASS)</option>`
                    )
                    .join("")
            }
          </select>
          <button class="button button--secondary" id="btn-qa-export-csv" type="button">⬇ Export CSV</button>
        </div>
      </div>

      <div class="qa-banner-notice">
        <div>
          <strong>Isolated Runner Architecture:</strong> To protect production security, tests never execute inside live web requests. Run <code>.\\qa\\run-all.ps1</code> locally or in CI to execute against <code>pugazhtex_test</code> and ingest fresh results.
        </div>
        <div><strong>Active Run:</strong> <code>${escapeHtml(s.runReference)}</code></div>
      </div>

      <div class="qa-metrics-row">
        <div class="qa-stat-card qa-stat-card--primary">
          <span class="qa-stat-label">Pass % (PASS / Executed)</span>
          <span class="qa-stat-value">${Number(s.passPercentage || 0).toFixed(2)}%</span>
        </div>
        <div class="qa-stat-card qa-stat-card--primary">
          <span class="qa-stat-label">Coverage % (Executed / Total)</span>
          <span class="qa-stat-value">${Number(s.coveragePercentage || 0).toFixed(2)}%</span>
        </div>
        <div class="qa-stat-card qa-stat-card--pass">
          <span class="qa-stat-label">PASS</span>
          <span class="qa-stat-value" style="color:#15803D;">${s.passCount}</span>
        </div>
        <div class="qa-stat-card qa-stat-card--fail">
          <span class="qa-stat-label">FAIL</span>
          <span class="qa-stat-value" style="color:#B91C1C;">${s.failCount}</span>
        </div>
        <div class="qa-stat-card qa-stat-card--blocked">
          <span class="qa-stat-label">BLOCKED</span>
          <span class="qa-stat-value" style="color:#B45309;">${s.blockedCount}</span>
        </div>
        <div class="qa-stat-card">
          <span class="qa-stat-label">NOT TESTED</span>
          <span class="qa-stat-value" style="color:#4B5563;">${s.notTestedCount}</span>
        </div>
      </div>

      <div class="qa-filter-bar">
        <select id="qa-filter-status" aria-label="Filter by Status">
          <option value="ALL">All Statuses</option>
          <option value="PASS">PASS</option>
          <option value="FAIL">FAIL</option>
          <option value="BLOCKED">BLOCKED</option>
          <option value="NOT_TESTED">NOT TESTED</option>
        </select>
        <select id="qa-filter-priority" aria-label="Filter by Priority">
          <option value="ALL">All Priorities</option>
          <option value="P0">P0 (Security &amp; Money)</option>
          <option value="P1">P1 (Core Business Flows)</option>
          <option value="P2">P2 (UI / A11y / Perf / API)</option>
        </select>
        <select id="qa-filter-category" aria-label="Filter by Category">
          <option value="ALL">All Categories</option>
          ${categories.map((c) => `<option value="${escapeHtml(c)}">${escapeHtml(c)}</option>`).join("")}
        </select>
        <input id="qa-filter-search" type="search" placeholder="Search test ID, name, or failure message..." aria-label="Search tests" />
      </div>

      <div class="admin-panel">
        <div class="admin-table-wrap" id="qa-results-table-wrap"></div>
      </div>
    </div>
  `;

  let currentResults = initialResults || [];

  function renderResultsTable(rows) {
    const wrap = document.getElementById("qa-results-table-wrap");
    if (!wrap) return;
    if (!rows || rows.length === 0) {
      wrap.innerHTML = `<p class="admin-empty-text">No QA test results match the selected filters.</p>`;
      return;
    }

    wrap.innerHTML = `
      <table class="admin-table">
        <thead>
          <tr>
            <th>Test ID</th>
            <th>Test Name</th>
            <th>Category</th>
            <th>Priority</th>
            <th>Severity</th>
            <th>Status</th>
            <th>Time</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          ${rows
            .map(
              (r) => `
            <tr>
              <td><code><strong>${escapeHtml(r.testId)}</strong></code></td>
              <td>
                <strong>${escapeHtml(r.name)}</strong>
                ${r.errorMessage ? `<br/><small style="color:var(--brown-muted);">${escapeHtml(r.errorMessage.slice(0, 110))}${r.errorMessage.length > 110 ? "…" : ""}</small>` : ""}
              </td>
              <td>${escapeHtml(r.category)}</td>
              <td><strong>${escapeHtml(r.priority)}</strong></td>
              <td>${escapeHtml(r.severity)}</td>
              <td><span class="qa-status-pill qa-status-pill--${escapeHtml(r.status.toLowerCase())}">${escapeHtml(r.status.replace("_", " "))}</span></td>
              <td>${r.durationMs || 0} ms</td>
              <td style="white-space:nowrap;">
                <button class="btn-sm btn-sm--edit btn-qa-inspect" data-testid="${escapeHtml(r.testId)}" type="button">Inspect</button>
                ${
                  r.testType === "MANUAL" || r.status === "NOT_TESTED"
                    ? `<button class="btn-sm btn-qa-manual" data-testid="${escapeHtml(r.testId)}" type="button">Record</button>`
                    : ""
                }
              </td>
            </tr>
          `
            )
            .join("")}
        </tbody>
      </table>
    `;

    wrap.querySelectorAll(".btn-qa-inspect").forEach((btn) => {
      btn.addEventListener("click", () => {
        const tid = btn.getAttribute("data-testid");
        const row = rows.find((x) => x.testId === tid);
        if (row) openQaDetailModal(row);
      });
    });

    wrap.querySelectorAll(".btn-qa-manual").forEach((btn) => {
      btn.addEventListener("click", () => {
        const tid = btn.getAttribute("data-testid");
        const row = rows.find((x) => x.testId === tid);
        if (row) openManualQaModal(row, s.runId, () => loadQaDashboard(container, s.runId));
      });
    });
  }

  renderResultsTable(currentResults);

  async function applyFilters() {
    const status = document.getElementById("qa-filter-status")?.value || "ALL";
    const priority = document.getElementById("qa-filter-priority")?.value || "ALL";
    const category = document.getElementById("qa-filter-category")?.value || "ALL";
    const search = document.getElementById("qa-filter-search")?.value || "";
    currentResults = await getQaResults({ runId: s.runId, status, priority, category, search });
    renderResultsTable(currentResults);
  }

  document.getElementById("qa-filter-status")?.addEventListener("change", applyFilters);
  document.getElementById("qa-filter-priority")?.addEventListener("change", applyFilters);
  document.getElementById("qa-filter-category")?.addEventListener("change", applyFilters);
  document.getElementById("qa-filter-search")?.addEventListener("input", applyFilters);

  document.getElementById("qa-run-selector")?.addEventListener("change", (e) => {
    const newRunId = e.target.value;
    if (newRunId) loadQaDashboard(container, newRunId);
  });

  document.getElementById("btn-qa-export-csv")?.addEventListener("click", async () => {
    try {
      const token = getAuthToken();
      const query = s.runId ? `?runId=${encodeURIComponent(s.runId)}` : "";
      const resp = await fetch(resolveApiUrl(`/api/admin/qa/export/csv${query}`), {
        headers: token ? { Authorization: `Bearer ${token}` } : {}
      });
      if (!resp.ok) throw new Error("Failed to export QA CSV");
      const blob = await resp.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `pugazhtex-qa-${s.runReference || "latest"}.csv`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
      showToast("Exported QA audit results CSV", "success");
    } catch (err) {
      showToast(err.message || "CSV export failed", "error");
    }
  });
}

function openQaDetailModal(row) {
  const backdrop = document.getElementById("admin-modal-backdrop");
  const modal = document.getElementById("admin-modal-content");
  if (!backdrop || !modal) return;

  modal.innerHTML = `
    <div class="admin-modal-inner">
      <div class="enquiry-modal-header">
        <div>
          <span class="enq-badge">${escapeHtml(row.category)} · ${escapeHtml(row.priority)} · ${escapeHtml(row.severity)}</span>
          <h2>${escapeHtml(row.testId)} — ${escapeHtml(row.name)}</h2>
        </div>
        <button class="modal-close-btn" id="qa-modal-close" type="button">×</button>
      </div>
      <div style="margin-bottom:14px; display:flex; gap:10px; align-items:center; flex-wrap:wrap;">
        <span class="qa-status-pill qa-status-pill--${escapeHtml(row.status.toLowerCase())}">${escapeHtml(row.status.replace("_", " "))}</span>
        <span><strong>Type:</strong> ${escapeHtml(row.testType)}</span>
        <span><strong>Duration:</strong> ${row.durationMs || 0} ms</span>
      </div>
      <div class="form-group">
        <label class="form-label">Execution Output / Details</label>
        <pre class="qa-evidence-pre">${escapeHtml(row.errorMessage || "No details recorded.")}</pre>
      </div>
      ${
        row.stackTrace
          ? `<div class="form-group"><label class="form-label">Stack Trace (Redacted)</label><pre class="qa-evidence-pre">${escapeHtml(row.stackTrace)}</pre></div>`
          : ""
      }
      ${
        row.evidenceJson
          ? `<div class="form-group"><label class="form-label">Redacted Evidence Metadata</label><pre class="qa-evidence-pre">${escapeHtml(row.evidenceJson)}</pre></div>`
          : ""
      }
      <div class="admin-modal-actions">
        <button class="button button--primary" id="qa-modal-done" type="button">Close</button>
      </div>
    </div>
  `;

  backdrop.classList.remove("is-hidden");
  backdrop.setAttribute("aria-hidden", "false");
  document.getElementById("qa-modal-close")?.addEventListener("click", closeModal);
  document.getElementById("qa-modal-done")?.addEventListener("click", closeModal);
}

function openManualQaModal(row, runId, onSaved) {
  const backdrop = document.getElementById("admin-modal-backdrop");
  const modal = document.getElementById("admin-modal-content");
  if (!backdrop || !modal) return;

  modal.innerHTML = `
    <div class="admin-modal-inner">
      <div class="enquiry-modal-header">
        <div>
          <span class="enq-badge">MANUAL QA RECORDING</span>
          <h2>${escapeHtml(row.testId)} — ${escapeHtml(row.name)}</h2>
        </div>
        <button class="modal-close-btn" id="qa-manual-close" type="button">×</button>
      </div>
      <form id="form-qa-manual">
        <div class="form-group">
          <label class="form-label" for="qa-manual-status">Observed Status *</label>
          <select class="form-input" id="qa-manual-status" required>
            <option value="PASS" ${row.status === "PASS" ? "selected" : ""}>PASS</option>
            <option value="FAIL" ${row.status === "FAIL" ? "selected" : ""}>FAIL</option>
            <option value="BLOCKED" ${row.status === "BLOCKED" ? "selected" : ""}>BLOCKED</option>
            <option value="NOT_TESTED" ${row.status === "NOT_TESTED" ? "selected" : ""}>NOT TESTED</option>
          </select>
        </div>
        <div class="form-group">
          <label class="form-label" for="qa-manual-notes">Verification Notes / Defect Summary *</label>
          <textarea class="form-input" id="qa-manual-notes" rows="3" required placeholder="Describe what was verified and the observed result...">${escapeHtml(row.errorMessage || "")}</textarea>
        </div>
        <div class="form-group">
          <label class="form-label" for="qa-manual-evidence">Evidence (Screenshot path, browser, viewport)</label>
          <input class="form-input" id="qa-manual-evidence" type="text" placeholder="e.g. Verified on Chrome 1920x1080 & 375x812" />
        </div>
        <div class="admin-modal-actions">
          <button class="button button--secondary" id="qa-manual-cancel" type="button">Cancel</button>
          <button class="button button--primary" type="submit">Save Manual Result</button>
        </div>
      </form>
    </div>
  `;

  backdrop.classList.remove("is-hidden");
  backdrop.setAttribute("aria-hidden", "false");
  document.getElementById("qa-manual-close")?.addEventListener("click", closeModal);
  document.getElementById("qa-manual-cancel")?.addEventListener("click", closeModal);

  document.getElementById("form-qa-manual")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const status = document.getElementById("qa-manual-status")?.value;
    const notes = document.getElementById("qa-manual-notes")?.value.trim();
    const evidence = document.getElementById("qa-manual-evidence")?.value.trim();

    const res = await recordManualQaResult({ runId, testId: row.testId, status, notes, evidence });
    if (res.success) {
      showToast(`Recorded ${status} for ${row.testId}`, "success");
      closeModal();
      if (onSaved) onSaved();
    } else {
      showToast(res.error || "Failed to save manual result", "error");
    }
  });
}
