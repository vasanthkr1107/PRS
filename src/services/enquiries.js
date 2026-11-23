import { apiGet, apiPost } from "./api.js";

export async function createEnquiry(productId, message) {
  try {
    const res = await apiPost("/api/enquiries", { productId, message });
    return { success: true, enquiry: res };
  } catch (err) {
    return { success: false, error: err.message || "Failed to submit enquiry" };
  }
}

export async function getMyEnquiries() {
  try {
    const res = await apiGet("/api/enquiries/my");
    return Array.isArray(res) ? res : [];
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
export async function getAllEnquiries(status) {
  try {
    const query = status && status !== "ALL" ? `?status=${encodeURIComponent(status)}` : "";
    const res = await apiGet(`/api/admin/enquiries${query}`);
    return Array.isArray(res) ? res : [];
  } catch (err) {
    console.error("getAllEnquiries error:", err);
    return [];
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
