import { getCart, updateQuantity, removeFromCart, getCartSubtotal, clearCart } from "../services/cart.js";
import { formatPrice } from "../data/products.js";
import { showToast } from "../components/toast.js";
import { escapeHtml } from "../utils/escapeHtml.js";

export function renderCartPage() {
  const cart = getCart();
  const subtotal = getCartSubtotal();
  const isEmpty = cart.length === 0;

  return `
    <div class="page-cart" id="top">
      <div class="container cart-container">
        <div class="cart-header">
          <div class="section-tag">
            <span class="tag-spark">✳</span>
            <span>YOUR SHORTLIST</span>
          </div>
          <h1 class="cart-title">Shopping Bag (${cart.reduce((sum, i) => sum + i.qty, 0)})</h1>
          <p class="cart-subtitle">Review your selected sarees before requesting in-store preparation or delivery.</p>
        </div>

        ${
          isEmpty
            ? `
          <div class="empty-cart-card">
            <div class="empty-cart-icon">✳</div>
            <h2>Your shopping bag is waiting for a favourite</h2>
            <p>Explore our pure Kanchipuram silk, village handloom, and bridal wedding edits to shortlist your treasured sarees.</p>
            <div class="empty-cart-actions">
              <a class="button button--primary" href="#/collections">Explore Collections ↗</a>
              <a class="button button--secondary" href="#/">Return Home</a>
            </div>
          </div>
        `
            : `
          <div class="cart-layout-grid">
            <!-- Left: Line items -->
            <div class="cart-items-column">
              <div class="cart-items-list" id="cart-items-list">
                ${cart
                  .map(
                    (item) => `
                  <article class="cart-item-card" data-product-id="${escapeHtml(item.productId)}">
                    <div class="cart-item-thumb">
                      <img src="${escapeHtml(item.product.image)}" alt="${escapeHtml(item.product.name)}" />
                    </div>

                    <div class="cart-item-info">
                      <div class="cart-item-top">
                        <span class="cart-item-cat">${escapeHtml(item.product.categoryLabel)}</span>
                        <h3 class="cart-item-title">
                          <a href="#/product/${encodeURIComponent(item.productId)}">${escapeHtml(item.product.name)}</a>
                        </h3>
                        <p class="cart-item-spec">${escapeHtml(item.product.fabric)}</p>
                      </div>

                      <div class="cart-item-bottom">
                        <div class="cart-item-price-unit">
                          <span>Unit Price:</span>
                          <strong>${formatPrice(item.product.price)}</strong>
                        </div>

                        <div class="cart-item-qty-control">
                          <button class="cart-qty-btn" type="button" data-action="decrease" data-id="${escapeHtml(item.productId)}" aria-label="Decrease quantity">−</button>
                          <span class="cart-qty-val">${escapeHtml(item.qty)}</span>
                          <button class="cart-qty-btn" type="button" data-action="increase" data-id="${escapeHtml(item.productId)}" aria-label="Increase quantity">+</button>
                        </div>

                        <div class="cart-item-total">
                          <span>Item Total:</span>
                          <strong>${formatPrice(item.product.price * item.qty)}</strong>
                        </div>

                        <button class="cart-item-remove-btn" type="button" data-action="remove" data-id="${escapeHtml(item.productId)}" aria-label="Remove item">
                          Remove
                        </button>
                      </div>
                    </div>
                  </article>
                `
                  )
                  .join("")}
              </div>

              <div class="cart-table-foot">
                <a class="button button--outline-burgundy" href="#/collections">← Continue Browsing</a>
                <button class="cart-clear-btn" id="cart-clear-all-btn" type="button">Clear Entire Bag</button>
              </div>
            </div>

            <!-- Right: Order Summary -->
            <div class="cart-summary-column">
              <div class="cart-summary-card">
                <h3 class="summary-title">Order Shortlist Summary</h3>

                <dl class="summary-breakdown">
                  <div class="summary-row">
                    <dt>Subtotal (${cart.reduce((s, i) => s + i.qty, 0)} items)</dt>
                    <dd><strong>${formatPrice(subtotal)}</strong></dd>
                  </div>
                  <div class="summary-row">
                    <dt>Silk Cotton Dust Pouch</dt>
                    <dd class="free-pill">Complimentary</dd>
                  </div>
                  <div class="summary-row">
                    <dt>In-Store Pickup</dt>
                    <dd class="free-pill">Free</dd>
                  </div>
                  <div class="summary-row summary-row--total">
                    <dt>Estimated Total</dt>
                    <dd><strong>${formatPrice(subtotal)}</strong></dd>
                  </div>
                </dl>

                <div class="summary-disclaimer">
                  <p>
                    <strong>Boutique Note:</strong> Saree availability, zari purity certificates, and delivery schedules will be verified by our staff.
                  </p>
                </div>

                <a class="button button--primary button--block checkout-proceed-btn" href="#/checkout">
                  <span>Proceed to Checkout</span>
                  <span aria-hidden="true">↗</span>
                </a>

                <div class="summary-assurances">
                  <div class="assurance-row">
                    <span class="assure-icon">✓</span>
                    <span>Direct Boutique Guarantee</span>
                  </div>
                  <div class="assurance-row">
                    <span class="assure-icon">✓</span>
                    <span>No Advance Payment Required for Pickup</span>
                  </div>
                  <div class="assurance-row">
                    <span class="assure-icon">✓</span>
                    <span>Ready for Future Razorpay Integration</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        `
        }
      </div>
    </div>
  `;
}

export function initCartEvents(refreshFn) {
  const container = document.getElementById("cart-items-list");
  const clearBtn = document.getElementById("cart-clear-all-btn");

  container?.addEventListener("click", async (e) => {
    const btn = e.target.closest("[data-action]");
    if (!btn) return;

    btn.disabled = true;
    const action = btn.dataset.action;
    const pid = btn.dataset.id;
    const cart = getCart();
    const item = cart.find((i) => i.productId === pid || String(i.id) === String(pid));

    try {
      if (action === "increase" && item) {
        await updateQuantity(pid, item.qty + 1);
        refreshFn?.();
      } else if (action === "decrease" && item) {
        if (item.qty > 1) {
          await updateQuantity(pid, item.qty - 1);
        } else {
          await removeFromCart(pid);
          showToast("Saree removed from bag", "info");
        }
        refreshFn?.();
      } else if (action === "remove") {
        await removeFromCart(pid);
        showToast("Saree removed from bag", "info");
        refreshFn?.();
      }
    } finally {
      btn.disabled = false;
    }
  });

  clearBtn?.addEventListener("click", async () => {
    if (confirm("Are you sure you want to clear all sarees from your bag?")) {
      await clearCart();
      showToast("Shopping bag cleared", "info");
      refreshFn?.();
    }
  });
}
