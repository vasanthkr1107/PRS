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
export async function getAllOrders(status = null, page = 0, size = 20) {
  try {
    const params = new URLSearchParams();
    if (status) params.set("status", status);
    params.set("page", String(page));
    params.set("size", String(size));
    const res = await apiGet(`/api/admin/orders?${params.toString()}`);
    if (Array.isArray(res)) {
      return { content: res, page: 0, size: res.length || size, totalElements: res.length, totalPages: 1 };
    }
    return {
      content: Array.isArray(res?.content) ? res.content : [],
      page: Number(res?.page ?? page),
      size: Number(res?.size ?? size),
      totalElements: Number(res?.totalElements ?? 0),
      totalPages: Number(res?.totalPages ?? 0)
    };
  } catch (err) {
    console.error("getAllOrders error:", err);
    return { content: [], page: 0, size, totalElements: 0, totalPages: 0 };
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
