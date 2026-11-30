import { getProductById, PRODUCTS, formatPrice } from "../data/products.js";
import { addToCart, isInWishlist, toggleWishlist } from "../services/cart.js";
import { getCurrentUser, isAuthenticated } from "../services/auth.js";
import { createEnquiry } from "../services/enquiries.js";
import { apiGet } from "../services/api.js";
import { showToast } from "../components/toast.js";
import { escapeHtml } from "../utils/escapeHtml.js";

const PHONE = "+919443118717";
const PHONE_DISPLAY = "094431 18717";

function normalizeDetailProduct(p) {
  if (!p) return null;
  const rawGallery =
    Array.isArray(p.gallery) && p.gallery.length > 0
      ? p.gallery
      : p.image
      ? [p.image]
      : [];
  const galleryList = [...new Set(rawGallery.filter((url) => typeof url === "string" && url.trim().length > 0))];
  return {
    ...p,
    category: p.categoryId || p.category || "silk",
    categoryLabel: p.categoryLabel || p.categoryId || "Boutique Saree",
    tag: p.tag || "BOUTIQUE EDIT",
    image: p.image || galleryList[0] || "/images/pugazh-royal-blue-copper-zari.jpg",
    gallery: galleryList,
    description: p.description || "Authentic handcrafted saree from Pugazh Tex Chinthamaniyur.",
    fabric: p.fabric || "Pure Mulberry Silk / Handloom",
    zari: p.zari || "Tested Zari Weave",
    color: p.color || "Traditional Heritage Palette",
    blousePiece: p.blousePiece || "Includes matching unstitched blouse piece",
    length: p.length || "6.2 meters (including blouse piece)",
    care: p.care || "Dry clean recommended",
    origin: p.origin || "Pugazh Tex Master Weaves, Tamil Nadu"
  };
}

function buildProductDetailHtml(product) {
  const inWish = isInWishlist(product.id);
  const relatedProducts = PRODUCTS.filter(
    (p) => p.category === product.category && p.id !== product.id
  ).slice(0, 3);

  const currentUser = getCurrentUser();
  const safeName = escapeHtml(product.name);
  const safeCategoryLabel = escapeHtml(product.categoryLabel);
  const safeImage = escapeHtml(product.image);
  const safeTag = escapeHtml(product.tag);
  const safeDescription = escapeHtml(product.description);
  const safeFabric = escapeHtml(product.fabric);
  const safeZari = escapeHtml(product.zari);
  const safeColor = escapeHtml(product.color);
  const safeBlousePiece = escapeHtml(product.blousePiece);
  const safeLength = escapeHtml(product.length);
  const safeCare = escapeHtml(product.care);
  const safeOrigin = escapeHtml(product.origin);
  const safeId = escapeHtml(product.id);

  return `
    <div class="page-product-detail" id="top">
      <!-- Breadcrumb Bar -->
      <nav class="breadcrumb-nav" aria-label="Breadcrumb">
        <div class="container">
          <ol class="breadcrumb-list">
            <li><a href="#/">Home</a></li>
            <li><a href="#/collections">Collections</a></li>
            <li><a href="#/collections?category=${encodeURIComponent(product.category)}">${safeCategoryLabel}</a></li>
            <li aria-current="page">${safeName}</li>
          </ol>
        </div>
      </nav>

      <!-- Main Product Stage -->
      <div class="container product-detail-container">
        <div class="product-layout-grid">
          <!-- Left: Gallery -->
          <div class="product-gallery-wrap">
            <div class="gallery-main-frame" id="gallery-main-frame">
              <img id="main-product-img" src="${safeImage}" alt="${safeName}" />
              <span class="gallery-badge">${safeTag}</span>
            </div>

            ${
              product.gallery && product.gallery.length > 1
                ? `
              <div class="gallery-thumbs-row" id="gallery-thumbs" role="group" aria-label="Product thumbnails">
                ${product.gallery
                  .map(
                    (img, idx) => `
                  <button 
                    class="gallery-thumb-btn ${idx === 0 ? "is-active" : ""}" 
                    type="button" 
                    data-img-src="${escapeHtml(img)}"
                    aria-label="View photo ${idx + 1}">
                    <img src="${escapeHtml(img)}" alt="" />
                  </button>
                `
                  )
                  .join("")}
              </div>
            `
                : ""
            }
          </div>

          <!-- Right: Details & Purchase -->
          <div class="product-info-panel">
            <div class="product-header-group">
              <span class="cat-pill-gold">${safeCategoryLabel}</span>
              <h1 class="product-main-title">${safeName}</h1>
              
              <div class="product-rating-row">
                <span class="stars-gold">★★★★★</span>
                <strong class="rating-num">${escapeHtml(product.rating || "5.0")}</strong>
                <span class="rating-reviews-count">(${escapeHtml(product.reviewsCount || 48)} verified boutique reviews)</span>
              </div>

              <div class="product-price-box">
                <strong class="product-price-display">${formatPrice(product.price)}</strong>
                <span class="price-badge-verified">Boutique Price</span>
                <p class="price-disclaimer">
                  Verified boutique collection pricing. Final draping customizations and blouse tailoring are confirmed upon store enquiry.
                </p>
              </div>
            </div>

            <!-- Description -->
            <div class="product-description-block">
              <p>${safeDescription}</p>
            </div>

            <!-- Specs Table -->
            <div class="product-specs-card">
              <h3 class="specs-heading">Artisan Specifications</h3>
              <dl class="specs-dl">
                <div class="spec-row">
                  <dt>Fabric Composition</dt>
                  <dd>${safeFabric}</dd>
                </div>
                <div class="spec-row">
                  <dt>Zari &amp; Border Weave</dt>
                  <dd>${safeZari}</dd>
                </div>
                <div class="spec-row">
                  <dt>Palette</dt>
                  <dd>${safeColor}</dd>
                </div>
                <div class="spec-row">
                  <dt>Blouse Piece</dt>
                  <dd>${safeBlousePiece}</dd>
                </div>
                <div class="spec-row">
                  <dt>Total Dimensions</dt>
                  <dd>${safeLength}</dd>
                </div>
                <div class="spec-row">
                  <dt>Care &amp; Storage</dt>
                  <dd>${safeCare}</dd>
                </div>
                <div class="spec-row">
                  <dt>Loom Origin</dt>
                  <dd>${safeOrigin}</dd>
                </div>
              </dl>
            </div>

            <!-- Stock & Actions -->
            <div class="product-action-block">
              <div class="stock-indicator-pill">
                <span class="stock-dot"></span>
                <span>In Stock at Chinthamaniyur Showroom (Ready to Drape / Dispatch)</span>
              </div>

              <div class="qty-and-cart-row">
                <div class="quantity-picker-box">
                  <label for="detail-qty" class="sr-only">Quantity</label>
                  <button type="button" class="qty-btn" id="qty-minus" aria-label="Decrease quantity">−</button>
                  <input type="number" id="detail-qty" value="1" min="1" max="10" readonly />
                  <button type="button" class="qty-btn" id="qty-plus" aria-label="Increase quantity">+</button>
                </div>

                <button class="button button--primary add-to-bag-cta" id="detail-add-bag-btn" type="button">
                  <span>Add to Shopping Bag</span>
                  <span aria-hidden="true">＋</span>
                </button>
              </div>

              <div class="secondary-actions-row">
                <button class="button button--secondary wishlist-cta-btn ${inWish ? "is-active" : ""}" id="detail-wishlist-btn" type="button">
                  <span>${inWish ? "Saved in Wishlist" : "Add to Wishlist"}</span>
                  <span class="wish-heart">${inWish ? "♥" : "♡"}</span>
                </button>

                <button class="button button--gold-outline detail-enquire-btn" id="detail-enquire-modal-btn" type="button">
                  <span>Enquire About This Saree</span>
                  <span aria-hidden="true">💬</span>
                </button>

                <a class="button button--outline-burgundy call-enquiry-cta" href="tel:${PHONE}">
                  <span>Call Showroom</span>
                  <span>↗</span>
                </a>
              </div>
            </div>

            <!-- Trust Badges -->
            <div class="product-trust-strip">
              <div class="trust-badge-item">
                <span class="trust-icon">✓</span>
                <div>
                  <strong>100% Genuine Silk</strong>
                  <small>Silk Mark Certified</small>
                </div>
              </div>
              <div class="trust-badge-item">
                <span class="trust-icon">✓</span>
                <div>
                  <strong>Boutique Video Call</strong>
                  <small>Live Draping on Request</small>
                </div>
              </div>
              <div class="trust-badge-item">
                <span class="trust-icon">✓</span>
                <div>
                  <strong>Insured Safe Delivery</strong>
                  <small>Across Tamil Nadu &amp; India</small>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Related Sarees Section -->
        ${
          relatedProducts.length > 0
            ? `
          <section class="related-sarees-section">
            <div class="section-tag">
              <span class="tag-spark">✳</span>
              <span>MORE FROM THIS CATEGORY</span>
            </div>
            <h2 class="section-title">You may also treasure</h2>

            <div class="product-grid related-grid">
              ${relatedProducts
                .map(
                  (p) => `
                <article class="product-card" data-product-id="${escapeHtml(p.id)}">
                  <div class="product-card-media">
                    <img src="${escapeHtml(p.image)}" alt="${escapeHtml(p.name)}" loading="lazy" />
                    <span class="product-tag">${escapeHtml(p.tag)}</span>
                    <a class="product-view-btn" href="#/product/${encodeURIComponent(p.id)}">
                      <span>View Details</span>
                      <span aria-hidden="true">↗</span>
                    </a>
                  </div>
                  <div class="product-card-body">
                    <span class="product-cat-label">${escapeHtml(p.categoryLabel)}</span>
                    <h3 class="product-title">
                      <a href="#/product/${encodeURIComponent(p.id)}">${escapeHtml(p.name)}</a>
                    </h3>
                    <div class="product-price-row">
                      <strong class="product-price">${formatPrice(p.price)}</strong>
                      <span class="product-stock-pill">Available</span>
                    </div>
                  </div>
                </article>
              `
                )
                .join("")}
            </div>
          </section>
        `
            : ""
        }
      </div>

      <!-- Enquiry Modal Dialog -->
      <div class="enquiry-modal-backdrop is-hidden" id="enquiry-modal-backdrop" aria-hidden="true">
        <div class="enquiry-modal-dialog" role="dialog" aria-modal="true" aria-labelledby="enq-modal-title">
          <div class="enquiry-modal-header">
            <div>
              <span class="enq-badge">PRODUCT ENQUIRY</span>
              <h2 id="enq-modal-title">Enquiry for ${safeName}</h2>
            </div>
            <button class="modal-close-btn" id="close-enquiry-modal-btn" type="button" aria-label="Close modal">×</button>
          </div>

          <div class="enquiry-product-preview">
            <img src="${safeImage}" alt="${safeName}" class="enq-prod-thumb" />
            <div class="enq-prod-meta">
              <strong>${safeName}</strong>
              <small>Code: <code>${safeId}</code> · ${formatPrice(product.price)}</small>
              <span>${safeFabric}</span>
            </div>
          </div>

          <form class="enquiry-form" id="product-enquiry-form">
            <div class="form-row-2">
              <div class="form-group">
                <label class="form-label" for="enq-customer-name">Your Name</label>
                <input class="form-input" id="enq-customer-name" type="text" value="${escapeHtml(currentUser ? (currentUser.fullName || currentUser.name) : "")}" required readonly />
              </div>
              <div class="form-group">
                <label class="form-label" for="enq-customer-phone">Mobile Number</label>
                <input class="form-input" id="enq-customer-phone" type="tel" value="${escapeHtml(currentUser ? currentUser.phone : "")}" required readonly />
              </div>
            </div>

            <div class="form-group">
              <label class="form-label" for="enq-customer-email">Email Address</label>
              <input class="form-input" id="enq-customer-email" type="email" value="${escapeHtml(currentUser ? currentUser.email : "")}" required readonly />
            </div>

            <div class="form-group">
              <label class="form-label" for="enq-type">Enquiry Type</label>
              <select class="form-input" id="enq-type" required>
                <option value="Availability Check">Availability &amp; Ready Stock</option>
                <option value="Custom Blouse Tailoring">Custom Blouse Tailoring &amp; Pico</option>
                <option value="Bulk Order / Wedding Edit">Bulk Order / Wedding Trousseau</option>
                <option value="Live Video Draping">Request Live Video Call Draping</option>
                <option value="General Query">General Saree Question</option>
              </select>
            </div>

            <div class="form-group">
              <label class="form-label" for="enq-message">Your Message / Specific Question *</label>
              <textarea class="form-textarea" id="enq-message" rows="4" required placeholder="Please let us know your queries regarding zari borders, blouse designs, dispatch timelines or video call preferences…"></textarea>
            </div>

            <div class="enquiry-modal-actions">
              <button class="button button--secondary" id="cancel-enquiry-modal-btn" type="button">Cancel</button>
              <button class="button button--primary" id="submit-enquiry-btn" type="submit">
                <span>Submit Enquiry</span>
                <span aria-hidden="true">✓</span>
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  `;
}

export function renderProductDetailPage(productId) {
  const staticProduct = normalizeDetailProduct(getProductById(productId));
  if (staticProduct) {
    return `<div id="product-detail-root">${buildProductDetailHtml(staticProduct)}</div>`;
  }
  return `
    <div id="product-detail-root">
      <div class="page-product-detail">
        <div class="container not-found-container">
          <div class="spinner" style="margin:0 auto 12px;"></div>
          <h2>Loading Saree Details…</h2>
          <p>Fetching live boutique product &amp; gallery photos from MySQL.</p>
        </div>
      </div>
    </div>
  `;
}

export async function initProductDetailEvents(productId) {
  const root = document.getElementById("product-detail-root");
  let product = normalizeDetailProduct(getProductById(productId));

  // Always hydrate live product + uploaded gallery images from backend API
  try {
    const live = await apiGet(`/api/products/${encodeURIComponent(productId)}`);
    if (live && live.id) {
      product = normalizeDetailProduct(live);
      if (root) {
        root.innerHTML = buildProductDetailHtml(product);
      }
    }
  } catch (err) {
    if (!product && root) {
      root.innerHTML = `
        <div class="page-product-detail">
          <div class="container not-found-container">
            <span class="nf-icon">✳</span>
            <h2>Saree Not Found</h2>
            <p>The saree you are looking for may have been reserved or moved to another section.</p>
            <a class="button button--primary" href="#/collections">Back to Collections</a>
          </div>
        </div>
      `;
      return;
    }
  }

  if (!product) return;

  // Thumbnail switcher
  const thumbs = document.querySelectorAll(".gallery-thumb-btn");
  const mainImg = document.getElementById("main-product-img");

  thumbs.forEach((thumb) => {
    thumb.addEventListener("click", () => {
      const src = thumb.dataset.imgSrc;
      if (mainImg && src) {
        mainImg.src = src;
        thumbs.forEach((t) => t.classList.toggle("is-active", t === thumb));
      }
    });
  });

  // Quantity controls
  const qtyInput = document.getElementById("detail-qty");
  const minusBtn = document.getElementById("qty-minus");
  const plusBtn = document.getElementById("qty-plus");

  minusBtn?.addEventListener("click", () => {
    if (qtyInput) {
      const val = Math.max(1, (Number(qtyInput.value) || 1) - 1);
      qtyInput.value = String(val);
    }
  });

  plusBtn?.addEventListener("click", () => {
    if (qtyInput) {
      const val = Math.min(10, (Number(qtyInput.value) || 1) + 1);
      qtyInput.value = String(val);
    }
  });

  // Add to Bag CTA
  const addBagBtn = document.getElementById("detail-add-bag-btn");
  addBagBtn?.addEventListener("click", async () => {
    const qty = Number(qtyInput?.value) || 1;
    const res = await addToCart(product.id, qty);
    if (res.success) {
      showToast(`${qty} × ${product.name} added to your bag!`, "success");
    } else if (res.requireAuth) {
      showToast(res.error, "info");
      window.location.hash = `#/login?returnUrl=${encodeURIComponent(window.location.hash)}`;
    } else {
      showToast(res.error || "Failed to add to bag", "error");
    }
  });

  // Wishlist CTA
  const wishBtn = document.getElementById("detail-wishlist-btn");
  wishBtn?.addEventListener("click", async () => {
    const res = await toggleWishlist(product.id);
    if (res.success) {
      wishBtn.classList.toggle("is-active", res.added);
      const spanText = wishBtn.querySelector("span:first-child");
      const heart = wishBtn.querySelector(".wish-heart");
      if (spanText) spanText.textContent = res.added ? "Saved in Wishlist" : "Add to Wishlist";
      if (heart) heart.textContent = res.added ? "♥" : "♡";
      showToast(
        res.added ? "Added to your wishlist!" : "Removed from your wishlist",
        "info"
      );
    } else if (res.requireAuth) {
      showToast(res.error, "info");
      window.location.hash = `#/login?returnUrl=${encodeURIComponent(window.location.hash)}`;
    } else {
      showToast(res.error || "Failed to update wishlist", "error");
    }
  });

  // Enquiry Modal Handling
  const modalBackdrop = document.getElementById("enquiry-modal-backdrop");
  const openModalBtn = document.getElementById("detail-enquire-modal-btn");
  const closeModalBtn = document.getElementById("close-enquiry-modal-btn");
  const cancelModalBtn = document.getElementById("cancel-enquiry-modal-btn");
  const enquiryForm = document.getElementById("product-enquiry-form");
  const submitEnquiryBtn = document.getElementById("submit-enquiry-btn");

  function openEnquiryModal() {
    if (!isAuthenticated()) {
      showToast("Please sign in as a member to enquire about this saree.", "info");
      window.location.hash = `#/login?returnUrl=${encodeURIComponent(window.location.hash)}`;
      return;
    }
    modalBackdrop?.classList.remove("is-hidden");
    modalBackdrop?.setAttribute("aria-hidden", "false");
  }

  function closeEnquiryModal() {
    modalBackdrop?.classList.add("is-hidden");
    modalBackdrop?.setAttribute("aria-hidden", "true");
  }

  openModalBtn?.addEventListener("click", openEnquiryModal);
  closeModalBtn?.addEventListener("click", closeEnquiryModal);
  cancelModalBtn?.addEventListener("click", closeEnquiryModal);

  modalBackdrop?.addEventListener("click", (e) => {
    if (e.target === modalBackdrop) closeEnquiryModal();
  });

  enquiryForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const type = document.getElementById("enq-type")?.value || "General Query";
    const msg = document.getElementById("enq-message")?.value.trim();

    if (!msg) {
      showToast("Please enter your enquiry message.", "error");
      return;
    }

    if (submitEnquiryBtn) {
      submitEnquiryBtn.disabled = true;
      submitEnquiryBtn.textContent = "Submitting…";
    }

    const fullMessage = `[Type: ${type}] ${msg}`;
    const result = await createEnquiry(product.id, fullMessage);

    if (submitEnquiryBtn) {
      submitEnquiryBtn.disabled = false;
      submitEnquiryBtn.innerHTML = `<span>Submit Enquiry</span><span aria-hidden="true">✓</span>`;
    }

    if (result.success) {
      closeEnquiryModal();
      showToast(`Enquiry submitted! Reference: ${result.enquiry.enquiryReference}. We will reply shortly.`, "success");
      setTimeout(() => {
        window.location.hash = "#/account?tab=enquiries";
      }, 1500);
    } else {
      showToast(result.error || "Failed to submit enquiry", "error");
    }
  });
}
