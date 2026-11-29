import { apiGet, apiPost, apiPut, apiDelete, getAuthToken } from "./api.js";
import { subscribeAuth, isMember } from "./auth.js";
import { getProductById } from "../data/products.js";

const cartListeners = new Set();
const wishlistListeners = new Set();

let cachedCart = { items: [], subtotal: 0, totalQuantity: 0 };
let cachedWishlist = [];

function emitCartChange() {
  cartListeners.forEach((fn) => {
    try { fn(cachedCart); } catch (e) { console.error("Cart listener err:", e); }
  });
}

function emitWishlistChange() {
  wishlistListeners.forEach((fn) => {
    try { fn(cachedWishlist); } catch (e) { console.error("Wishlist listener err:", e); }
  });
}

export function subscribeCart(fn) {
  cartListeners.add(fn);
  return () => cartListeners.delete(fn);
}

export function subscribeWishlist(fn) {
  wishlistListeners.add(fn);
  return () => wishlistListeners.delete(fn);
}

function applyCartResponse(res) {
  const items = (res?.items || []).map((i) => {
    const staticProd = getProductById(i.productId);
    return {
      id: i.id,
      productId: i.productId,
      product: staticProd || {
        id: i.productId,
        name: i.productName,
        price: i.price,
        image: i.productImage,
        categoryLabel: i.categoryName || "Pure Silk",
        fabric: i.fabric || "Pure Silk"
      },
      qty: i.quantity,
      quantity: i.quantity,
      price: i.price,
      lineTotal: i.lineTotal
    };
  });
  const computedQty = items.reduce((acc, item) => acc + (item.qty || 1), 0);
  cachedCart = {
    items,
    subtotal: res?.subtotal || 0,
    totalQuantity: typeof res?.totalQuantity === "number" ? res.totalQuantity : computedQty
  };
  emitCartChange();
  return cachedCart;
}

// Fetch Cart from MySQL via Spring Boot
export async function fetchCart() {
  if (!getAuthToken() || !isMember()) {
    cachedCart = { items: [], subtotal: 0, totalQuantity: 0 };
    emitCartChange();
    return cachedCart;
  }
  try {
    const res = await apiGet("/api/cart");
    if (res) {
      return applyCartResponse(res);
    }
  } catch (err) {
    console.error("fetchCart error:", err);
  }
  return cachedCart;
}

export function getCart() {
  return cachedCart.items || [];
}

export function getCartSubtotal() {
  return cachedCart.subtotal || 0;
}

export function getCartTotal() {
  return cachedCart.subtotal || 0;
}

export function getCartCount() {
  return cachedCart.totalQuantity || (cachedCart.items || []).reduce((acc, i) => acc + (i.qty || 1), 0);
}

export async function addToCart(productId, quantity = 1) {
  if (!getAuthToken()) {
    return { success: false, requireAuth: true, error: "Please log in to add items to your shopping bag." };
  }
  try {
    const res = await apiPost("/api/cart/items", { productId, quantity });
    if (res) {
      if (Array.isArray(res.items)) {
        applyCartResponse(res);
      } else {
        await fetchCart();
      }
      return { success: true };
    }
  } catch (err) {
    return { success: false, error: err.message || "Failed to add to bag" };
  }
  return { success: false, error: "Network error" };
}

export async function updateQuantity(targetId, quantity) {
  if (!getAuthToken()) {
    const item = cachedCart.items.find((i) => i.productId === targetId || String(i.id) === String(targetId));
    if (item) {
      if (quantity <= 0) {
        return removeFromCart(targetId);
      }
      item.qty = quantity;
      item.quantity = quantity;
      cachedCart.totalQuantity = cachedCart.items.reduce((s, i) => s + (i.qty || 1), 0);
      cachedCart.subtotal = cachedCart.items.reduce((s, i) => s + (i.price * (i.qty || 1)), 0);
      emitCartChange();
    }
    return { success: true };
  }
  if (quantity <= 0) {
    return removeFromCart(targetId);
  }
  const item = cachedCart.items.find((i) => i.productId === targetId || String(i.id) === String(targetId));
  const itemId = item ? item.id : targetId;
  try {
    const res = await apiPut(`/api/cart/items/${itemId}`, { quantity });
    if (res && Array.isArray(res.items)) {
      applyCartResponse(res);
    } else {
      await fetchCart();
    }
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

export async function updateCartItem(itemId, quantity) {
  return updateQuantity(itemId, quantity);
}

export async function removeFromCart(targetId) {
  if (!getAuthToken()) {
    cachedCart.items = cachedCart.items.filter((i) => i.productId !== targetId && String(i.id) !== String(targetId));
    cachedCart.totalQuantity = cachedCart.items.reduce((s, i) => s + (i.qty || 1), 0);
    cachedCart.subtotal = cachedCart.items.reduce((s, i) => s + (i.price * (i.qty || 1)), 0);
    emitCartChange();
    return { success: true };
  }
  const item = cachedCart.items.find((i) => i.productId === targetId || String(i.id) === String(targetId));
  const param = item ? (item.id || item.productId) : targetId;
  try {
    const res = await apiDelete(`/api/cart/items/${param}`);
    if (res && Array.isArray(res.items)) {
      applyCartResponse(res);
    } else {
      await fetchCart();
    }
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

export async function clearCart() {
  if (!getAuthToken()) {
    cachedCart = { items: [], subtotal: 0, totalQuantity: 0 };
    emitCartChange();
    return { success: true };
  }
  try {
    await apiDelete("/api/cart");
    cachedCart = { items: [], subtotal: 0, totalQuantity: 0 };
    emitCartChange();
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

// Wishlist operations
export async function fetchWishlist() {
  if (!getAuthToken() || !isMember()) {
    cachedWishlist = [];
    emitWishlistChange();
    return cachedWishlist;
  }
  try {
    const res = await apiGet("/api/wishlist");
    if (Array.isArray(res)) {
      cachedWishlist = res.map((p) => (typeof p === "object" ? p.id : p));
      emitWishlistChange();
      return cachedWishlist;
    }
  } catch (err) {
    console.error("fetchWishlist error:", err);
  }
  return cachedWishlist;
}

export function getWishlist() {
  return cachedWishlist.map((id) => getProductById(id)).filter(Boolean);
}

export function isInWishlist(productId) {
  return cachedWishlist.includes(productId);
}

export async function removeFromWishlist(productId) {
  if (!isInWishlist(productId)) return { success: true };
  return toggleWishlist(productId);
}

export async function addToWishlist(productId) {
  if (isInWishlist(productId)) return { success: true };
  return toggleWishlist(productId);
}

export async function toggleWishlist(productId) {
  if (!getAuthToken()) {
    return { success: false, requireAuth: true, error: "Please log in to save items to your wishlist." };
  }
  const inWish = isInWishlist(productId);
  try {
    if (inWish) {
      await apiDelete(`/api/wishlist/${productId}`);
      cachedWishlist = cachedWishlist.filter((id) => id !== productId);
    } else {
      await apiPost(`/api/wishlist/${productId}`, {});
      if (!cachedWishlist.includes(productId)) {
        cachedWishlist.push(productId);
      }
    }
    emitWishlistChange();
    return { success: true, added: !inWish, inWishlist: !inWish };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

// Keep cart and wishlist synchronized on login / logout / session refresh
if (typeof window !== "undefined") {
  subscribeAuth((user) => {
    if (user && user.role === "MEMBER" && getAuthToken()) {
      fetchCart();
      fetchWishlist();
    } else {
      cachedCart = { items: [], subtotal: 0, totalQuantity: 0 };
      cachedWishlist = [];
      emitCartChange();
      emitWishlistChange();
    }
  });

  if (getAuthToken() && isMember()) {
    fetchCart();
    fetchWishlist();
  }
}
