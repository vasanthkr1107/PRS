import { apiGet, apiPost } from "./api.js";

export async function createEnquiry(productId, message) {
  try {
    const res = await apiPost("/api/enquiries", { productId, message });
    return { success: true, enquiry: res };
  } catch (err) {
    return { success: false, error: err.message || "Failed to submit enquiry" };
  }
}

export async function getMyEnquiries(page = 0, size = 50) {
  try {
    const res = await apiGet(`/api/enquiries/my?page=${page}&size=${size}`);
    if (Array.isArray(res)) return res;
    return Array.isArray(res?.content) ? res.content : [];
  } catch (err) {
    console.error("getMyEnquiries error:", err);
    return [];
  }
}

export async function getEnquiryById(id) {
  try {
    const res = await apiGet(`/api/enquiries/${id}`);
    return { success: true, enquiry: res };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

export async function sendCustomerMessage(enquiryId, message) {
  try {
    const res = await apiPost(`/api/enquiries/${enquiryId}/messages`, { message });
    return { success: true, enquiry: res };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

// Admin APIs (Statuses are strictly automated by the backend — no manual status mutation helper)
export async function getAllEnquiries(status = "ALL", page = 0, size = 20) {
  try {
    const params = new URLSearchParams();
    if (status && status !== "ALL") params.set("status", status);
    params.set("page", String(page));
    params.set("size", String(size));
    const res = await apiGet(`/api/admin/enquiries?${params.toString()}`);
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
    console.error("getAllEnquiries error:", err);
    return { content: [], page: 0, size, totalElements: 0, totalPages: 0 };
  }
}

export async function getAdminEnquiryById(id) {
  try {
    const res = await apiGet(`/api/admin/enquiries/${id}`);
    return { success: true, enquiry: res };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

export async function adminReply(enquiryId, message) {
  try {
    const res = await apiPost(`/api/admin/enquiries/${enquiryId}/reply`, { message });
    return { success: true, enquiry: res };
  } catch (err) {
    return { success: false, error: err.message };
  }
}
