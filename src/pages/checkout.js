import { getCart, getCartSubtotal, clearCart } from "../services/cart.js";
import { getCurrentUser } from "../services/auth.js";
import { createOrder } from "../services/orders.js";
import { formatPrice } from "../data/products.js";
import { showToast } from "../components/toast.js";
import { escapeHtml } from "../utils/escapeHtml.js";

const PHONE = "+919443118717";

export function renderCheckoutPage() {
  const cart = getCart();
  const subtotal = getCartSubtotal();
  const user = getCurrentUser();

  if (cart.length === 0) {
    return `
      <div class="page-checkout">
        <div class="container empty-checkout-wrap">
          <span class="empty-icon">✳</span>
          <h2>Your bag is empty</h2>
          <p>Please select at least one saree from our collections before proceeding to checkout.</p>
          <a class="button button--primary" href="#/collections">Explore Collections ↗</a>
        </div>
      </div>
    `;
  }

  const defaultName = escapeHtml(user ? (user.fullName || user.name || "") : "");
  const defaultEmail = escapeHtml(user ? user.email : "");
  const defaultPhone = escapeHtml(user ? user.phone : "");
  const defaultStreet = escapeHtml(user?.address?.street || "");
  const defaultCity = escapeHtml(user?.address?.city || "");
  const defaultState = escapeHtml(user?.address?.state || "Tamil Nadu");
  const defaultPincode = escapeHtml(user?.address?.pincode || "");

  return `
    <div class="page-checkout" id="top">
      <div class="container checkout-container">
        <div class="checkout-header">
          <div class="section-tag">
            <span class="tag-spark">✳</span>
            <span>BOUTIQUE ORDER CONFIRMATION</span>
          </div>
          <h1 class="checkout-title">Review &amp; Place Your Order</h1>
          <p class="checkout-subtitle">Confirm your saree selections and choose between showroom pickup in Chinthamaniyur or insured doorstep delivery.</p>
        </div>

        <div class="checkout-grid" id="checkout-main-grid">
          <!-- Left: Checkout Form -->
          <div class="checkout-form-column">
            <form class="checkout-form-card" id="checkout-order-form" novalidate>
              <!-- Step 1: Customer Info -->
              <div class="checkout-step-block">
                <div class="step-header">
                  <span class="step-num">01</span>
                  <div>
                    <h3>Customer Contact Information</h3>
                    <small>We will contact you on this number to confirm availability and draping requests.</small>
                  </div>
                </div>

                <div class="form-row-2">
                  <div class="form-group">
                    <label class="form-label" for="chk-name">Full Name <span class="req">*</span></label>
                    <input class="form-input" id="chk-name" name="name" type="text" value="${defaultName}" required placeholder="e.g. Priya Sundaram" />
                    <span class="field-error" id="err-name"></span>
                  </div>

                  <div class="form-group">
                    <label class="form-label" for="chk-phone">Mobile Number <span class="req">*</span></label>
                    <input class="form-input" id="chk-phone" name="phone" type="tel" value="${defaultPhone}" required placeholder="10-digit mobile number" />
                    <span class="field-error" id="err-phone"></span>
                  </div>
                </div>

                <div class="form-group">
                  <label class="form-label" for="chk-email">Email Address <span class="req">*</span></label>
                  <input class="form-input" id="chk-email" name="email" type="email" value="${defaultEmail}" required placeholder="name@example.com" />
                  <span class="field-error" id="err-email"></span>
                </div>
              </div>

              <!-- Step 2: Fulfillment Preference -->
              <div class="checkout-step-block">
                <div class="step-header">
                  <span class="step-num">02</span>
                  <div>
                    <h3>Fulfillment Preference</h3>
                    <small>Choose how you would love to receive your sarees.</small>
                  </div>
                </div>

                <div class="fulfillment-radio-group">
                  <label class="fulfillment-card is-selected" id="card-opt-pickup">
                    <input type="radio" name="fulfillment" value="in_store_pickup" checked />
                    <div class="card-radio-body">
                      <span class="radio-title">Showroom Pickup (Chinthamaniyur)</span>
                      <p>Inspect in person, feel the silk, and request custom draping help. Free.</p>
                      <strong class="fulfillment-free">No Delivery Charge</strong>
                    </div>
                  </label>

                  <label class="fulfillment-card" id="card-opt-delivery">
                    <input type="radio" name="fulfillment" value="doorstep_delivery" />
                    <div class="card-radio-body">
                      <span class="radio-title">Doorstep Delivery Enquiry</span>
                      <p>Insured courier delivery to your home across Tamil Nadu and all of India.</p>
                      <strong class="fulfillment-charge">₹150 Flat Courier Fee</strong>
                    </div>
                  </label>
                </div>

                <!-- Delivery Address Fields (toggled) -->
                <div class="delivery-address-fields is-hidden" id="delivery-address-container">
                  <h4 class="address-subhead">Delivery Destination Address</h4>
                  
                  <div class="form-group">
                    <label class="form-label" for="chk-street">Street Address &amp; Door No. <span class="req">*</span></label>
                    <input class="form-input" id="chk-street" name="street" type="text" value="${defaultStreet}" placeholder="e.g. 42, Gandhi Road, Opp. Temple" />
                    <span class="field-error" id="err-street"></span>
                  </div>

                  <div class="form-row-3">
                    <div class="form-group">
                      <label class="form-label" for="chk-city">City / Town <span class="req">*</span></label>
                      <input class="form-input" id="chk-city" name="city" type="text" value="${defaultCity}" placeholder="e.g. Salem" />
                      <span class="field-error" id="err-city"></span>
                    </div>

                    <div class="form-group">
                      <label class="form-label" for="chk-state">State <span class="req">*</span></label>
                      <input class="form-input" id="chk-state" name="state" type="text" value="${defaultState}" placeholder="Tamil Nadu" />
                    </div>

                    <div class="form-group">
                      <label class="form-label" for="chk-pincode">PIN Code <span class="req">*</span></label>
                      <input class="form-input" id="chk-pincode" name="pincode" type="text" maxlength="6" value="${defaultPincode}" placeholder="636007" />
                      <span class="field-error" id="err-pincode"></span>
                    </div>
                  </div>
                </div>
              </div>

              <!-- Step 3: Special Notes -->
              <div class="checkout-step-block">
                <div class="step-header">
                  <span class="step-num">03</span>
                  <div>
                    <h3>Boutique Notes &amp; Requests</h3>
                    <small>Optional requests for fall &amp; pico, blouse stitching query, or function dates.</small>
                  </div>
                </div>

                <div class="form-group">
                  <textarea class="form-textarea" id="chk-notes" name="notes" rows="3" placeholder="Tell us if you need fall &amp; pico work, contrast blouse matching, or have a specific muhurtham date…"></textarea>
                </div>
              </div>

              <!-- Step 4: Submit Block -->
              <div class="checkout-step-block checkout-step-block--cta">
                <div class="demo-payment-alert">
                  <div class="alert-icon">✳</div>
                  <div>
                    <strong>Boutique Order Confirmation</strong>
                    <p>
                      Your order will be permanently recorded in MySQL and immediately dispatched to our administrator mobile number at <strong>094431 18717</strong>. We will confirm handloom stock and draping preferences with you.
                    </p>
                  </div>
                </div>

                <button class="button button--primary button--block place-order-btn" id="place-order-submit-btn" type="submit">
                  <span>Place Boutique Order</span>
                  <span aria-hidden="true">✓</span>
                </button>
              </div>
            </form>
          </div>

          <!-- Right: Order Summary Sticky Card -->
          <div class="checkout-summary-column">
            <div class="checkout-summary-card">
              <h3 class="summary-card-title">Order Items (${cart.length})</h3>

              <div class="checkout-items-mini-list">
                ${cart
                  .map(
                    (item) => `
                  <div class="mini-item-row">
                    <img class="mini-item-img" src="${escapeHtml(item.product.image)}" alt="" />
                    <div class="mini-item-details">
                      <strong>${escapeHtml(item.product.name)}</strong>
                      <small>${escapeHtml(item.product.categoryLabel || "Pure Silk")} × ${escapeHtml(item.qty)}</small>
                    </div>
                    <span class="mini-item-price">${formatPrice(item.product.price * item.qty)}</span>
                  </div>
                `
                  )
                  .join("")}
              </div>

              <div class="checkout-totals-block">
                <div class="tot-row">
                  <span>Subtotal</span>
                  <strong>${formatPrice(subtotal)}</strong>
                </div>
                <div class="tot-row" id="delivery-fee-row">
                  <span>Delivery Fee</span>
                  <span id="delivery-fee-display">Free (Showroom Pickup)</span>
                </div>
                <div class="tot-row tot-row--grand">
                  <span>Grand Total</span>
                  <strong id="grand-total-display">${formatPrice(subtotal)}</strong>
                </div>
              </div>

              <div class="checkout-help-box">
                <strong>Need immediate assistance?</strong>
                <p>Call our boutique directly: <a href="tel:${PHONE}">+91 94431 18717</a></p>
              </div>
            </div>
          </div>
        </div>

        <!-- Receipt Area (shown upon order placement) -->
        <div class="order-receipt-container is-hidden" id="order-receipt-target" aria-live="polite">
          <!-- Populated by JS -->
        </div>
      </div>
    </div>
  `;
}

export function initCheckoutEvents() {
  const form = document.getElementById("checkout-order-form");
  const mainGrid = document.getElementById("checkout-main-grid");
  const receiptTarget = document.getElementById("order-receipt-target");

  const pickupRadio = document.querySelector("input[value='in_store_pickup']");
  const deliveryRadio = document.querySelector("input[value='doorstep_delivery']");
  const deliveryContainer = document.getElementById("delivery-address-container");
  const deliveryFeeDisplay = document.getElementById("delivery-fee-display");
  const grandTotalDisplay = document.getElementById("grand-total-display");

  const cardOptPickup = document.getElementById("card-opt-pickup");
  const cardOptDelivery = document.getElementById("card-opt-delivery");
  const submitBtn = document.getElementById("place-order-submit-btn");

  const subtotal = getCartSubtotal();

  function updateFulfillmentUI() {
    const isDelivery = deliveryRadio?.checked;
    if (deliveryContainer) {
      deliveryContainer.classList.toggle("is-hidden", !isDelivery);
    }
    cardOptPickup?.classList.toggle("is-selected", !isDelivery);
    cardOptDelivery?.classList.toggle("is-selected", !!isDelivery);

    if (deliveryFeeDisplay) {
      deliveryFeeDisplay.textContent = isDelivery ? "₹150 (Insured Courier)" : "Free (Showroom Pickup)";
    }
    if (grandTotalDisplay) {
      grandTotalDisplay.textContent = formatPrice(subtotal + (isDelivery ? 150 : 0));
    }
  }

  pickupRadio?.addEventListener("change", updateFulfillmentUI);
  deliveryRadio?.addEventListener("change", updateFulfillmentUI);

  // Form Submission
  form?.addEventListener("submit", async (e) => {
    e.preventDefault();

    const name = document.getElementById("chk-name")?.value.trim();
    const phone = document.getElementById("chk-phone")?.value.trim();
    const email = document.getElementById("chk-email")?.value.trim();
    const isDelivery = deliveryRadio?.checked;

    let hasError = false;

    // Reset errors
    document.querySelectorAll(".field-error").forEach((el) => (el.textContent = ""));

    if (!name || name.length < 2) {
      const err = document.getElementById("err-name");
      if (err) err.textContent = "Please enter your full name.";
      hasError = true;
    }

    const phoneClean = phone.replace(/\D/g, "");
    if (!phoneClean || phoneClean.length < 10) {
      const err = document.getElementById("err-phone");
      if (err) err.textContent = "Please enter a valid 10-digit mobile number.";
      hasError = true;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!email || !emailRegex.test(email)) {
      const err = document.getElementById("err-email");
      if (err) err.textContent = "Please enter a valid email address.";
      hasError = true;
    }

    let shippingAddressString = "Showroom Pickup: 2/3/1, Raja Veethi Road, Chinthamaniyur, Tamil Nadu 636455";
    if (isDelivery) {
      const street = document.getElementById("chk-street")?.value.trim();
      const city = document.getElementById("chk-city")?.value.trim();
      const state = document.getElementById("chk-state")?.value.trim() || "Tamil Nadu";
      const pincode = document.getElementById("chk-pincode")?.value.trim();

      if (!street) {
        const err = document.getElementById("err-street");
        if (err) err.textContent = "Street address is required for delivery.";
        hasError = true;
      }
      if (!city) {
        const err = document.getElementById("err-city");
        if (err) err.textContent = "City is required.";
        hasError = true;
      }
      if (!pincode || pincode.length < 6) {
        const err = document.getElementById("err-pincode");
        if (err) err.textContent = "Valid 6-digit PIN code is required.";
        hasError = true;
      }

      shippingAddressString = `${street}, ${city}, ${state} - ${pincode}`;
    }

    if (hasError) {
      showToast("Please correct the highlighted form errors.", "error");
      return;
    }

    const notes = document.getElementById("chk-notes")?.value.trim();

    if (submitBtn) {
      submitBtn.disabled = true;
      submitBtn.innerHTML = `<span>Placing Order with Loom…</span><div class="spinner-sm"></div>`;
    }

    const result = await createOrder({
      deliveryType: isDelivery ? "doorstep_delivery" : "in_store_pickup",
      customerName: name,
      customerPhone: phoneClean,
      customerEmail: email,
      shippingAddress: shippingAddressString,
      orderNotes: notes
    });

    if (result.success) {
      await clearCart();
      showToast("Boutique order placed successfully! Admin notified.", "success");

      // Hide form & show receipt
      if (mainGrid) mainGrid.classList.add("is-hidden");
      if (receiptTarget) {
        receiptTarget.classList.remove("is-hidden");
        receiptTarget.innerHTML = renderOrderReceipt(result.order);
      }
      window.scrollTo({ top: 0, behavior: "smooth" });
    } else {
      showToast(result.error || "Failed to place order", "error");
      if (submitBtn) {
        submitBtn.disabled = false;
        submitBtn.innerHTML = `<span>Place Boutique Order</span><span aria-hidden="true">✓</span>`;
      }
    }
  });
}

function renderOrderReceipt(order) {
  const isDelivery = order.deliveryType === "DOORSTEP_DELIVERY";

  return `
    <div class="order-receipt-card">
      <div class="receipt-success-icon">✓</div>
      
      <div class="section-tag">
        <span class="tag-spark">✳</span>
        <span>ORDER CONFIRMED &amp; DISPATCHED TO ADMIN</span>
      </div>

      <h2 class="receipt-title">Thank you, ${escapeHtml(order.customerName || "Customer")}!</h2>
      <p class="receipt-lead">
        Your saree order has been received by our boutique master weavers. A mobile notification has been triggered for admin <strong>Vasanthakumar</strong> (9003728704).
      </p>

      <div class="receipt-id-badge">
        <span>Order Reference:</span>
        <strong>${escapeHtml(order.orderReference || ("PT-2026-" + order.id))}</strong>
      </div>

      <div class="receipt-details-grid">
        <div class="receipt-detail-box">
          <h4>Customer &amp; Contact</h4>
          <p><strong>${escapeHtml(order.customerName)}</strong></p>
          <p>+91 ${escapeHtml(order.customerPhone)}</p>
          <p>${escapeHtml(order.customerEmail || "No email")}</p>
        </div>

        <div class="receipt-detail-box">
          <h4>Fulfillment Method</h4>
          <p><strong>${isDelivery ? "Doorstep Delivery Enquiry" : "In-Store Showroom Pickup"}</strong></p>
          <p>${escapeHtml(order.shippingAddress)}</p>
        </div>
      </div>

      <!-- Itemized Table -->
      <div class="receipt-items-table">
        <h3>Ordered Sarees (${order.items?.length || 0})</h3>
        ${(order.items || [])
          .map(
            (i) => `
          <div class="receipt-item-row">
            <img src="${escapeHtml(i.productImage || "/images/pugazh-royal-blue-copper-zari.jpg")}" alt="" />
            <div>
              <strong>${escapeHtml(i.productName)}</strong>
              <small>Qty: ${escapeHtml(i.quantity)} · Unit Price: ₹${Number(i.unitPrice || 0).toLocaleString("en-IN")}</small>
            </div>
            <strong>₹${Number(i.lineTotal || 0).toLocaleString("en-IN")}</strong>
          </div>
        `
          )
          .join("")}

        <div class="receipt-total-row">
          <span>Grand Total</span>
          <strong>₹${Number(order.totalAmount || 0).toLocaleString("en-IN")}</strong>
        </div>
      </div>

      <div class="receipt-simulation-note">
        <span class="alert-icon">✳</span>
        <p>
          <strong>Boutique Verification:</strong> All saree availability and final draping adjustments will be confirmed directly with you by phone at <strong>+91 94431 18717</strong>.
        </p>
      </div>

      <div class="receipt-actions-row">
        <a class="button button--primary" href="#/account?tab=orders">
          <span>View in My Orders</span>
          <span>↗</span>
        </a>
        <a class="button button--secondary" href="#/collections">
          <span>Continue Shopping</span>
        </a>
      </div>
    </div>
  `;
}
