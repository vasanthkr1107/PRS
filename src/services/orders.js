import { apiGet, apiPost, apiPut } from "./api.js";

export async function createOrder({ deliveryType, customerName, customerPhone, customerEmail, shippingAddress, orderNotes }) {
  try {
    const res = await apiPost("/api/orders", {
      deliveryType: deliveryType === "doorstep_delivery" ? "DOORSTEP_DELIVERY" : "SHOWROOM_PICKUP",
      customerName,
      customerPhone,
      customerEmail,
      shippingAddress: typeof shippingAddress === "object" ? JSON.stringify(shippingAddress) : shippingAddress,
      orderNotes
    });
    return { success: true, order: res };
  } catch (err) {
    return { success: false, error: err.message || "Failed to place order" };
  }
}

export async function getMyOrders() {
  try {
    const res = await apiGet("/api/orders/my");
    return res || [];
  } catch (err) {
    console.error("getMyOrders error:", err);
    return [];
  }
}

export async function getOrderById(orderId) {
  try {
    const res = await apiGet(`/api/orders/${orderId}`);
    return { success: true, order: res };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

// Admin APIs
export async function getAllOrders(status) {
  try {
    const query = status ? `?status=${encodeURIComponent(status)}` : "";
    const res = await apiGet(`/api/admin/orders${query}`);
    return res || [];
  } catch (err) {
    console.error("getAllOrders error:", err);
    return [];
  }
}

export async function updateOrderStatus(orderId, status, adminNotes) {
  try {
    const res = await apiPut(`/api/admin/orders/${orderId}/status`, { status, adminNotes });
    return { success: true, order: res };
  } catch (err) {
    return { success: false, error: err.message };
  }
}
