import { apiGet, apiPost, apiPut, apiDelete, getAuthToken, resolveApiUrl, rewriteUploadUrls } from "./api.js";

export async function getDashboardStatistics() {
  try {
    return await apiGet("/api/admin/dashboard/statistics");
  } catch (err) {
    console.error("getDashboardStatistics error:", err);
    return null;
  }
}

export async function getRecentOrders() {
  try {
    return await apiGet("/api/admin/dashboard/recent-orders");
  } catch (err) {
    console.error("getRecentOrders error:", err);
    return [];
  }
}

export async function getRecentEnquiries() {
  try {
    return await apiGet("/api/admin/dashboard/recent-enquiries");
  } catch (err) {
    console.error("getRecentEnquiries error:", err);
    return [];
  }
}

export async function getRecentMembers() {
  try {
    return await apiGet("/api/admin/dashboard/recent-members");
  } catch (err) {
    console.error("getRecentMembers error:", err);
    return [];
  }
}

function normalizePage(res, page, size) {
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
}

export async function getAllCustomers(page = 0, size = 20) {
  try {
    const res = await apiGet(`/api/admin/customers?page=${page}&size=${size}`);
    return normalizePage(res, page, size);
  } catch (err) {
    console.error("getAllCustomers error:", err);
    return { content: [], page: 0, size, totalElements: 0, totalPages: 0 };
  }
}

export async function getAllNotifications(page = 0, size = 20) {
  try {
    const res = await apiGet(`/api/admin/notifications?page=${page}&size=${size}`);
    return normalizePage(res, page, size);
  } catch (err) {
    console.error("getAllNotifications error:", err);
    return { content: [], page: 0, size, totalElements: 0, totalPages: 0 };
  }
}

// Product Management
export async function createAdminProduct(productData) {
  try {
    const res = await apiPost("/api/admin/products", productData);
    return { success: true, product: res };
  } catch (err) {
    return { success: false, error: err.message || "Failed to create product" };
  }
}

export async function updateAdminProduct(id, productData) {
  try {
    const res = await apiPut(`/api/admin/products/${id}`, productData);
    return { success: true, product: res };
  } catch (err) {
    return { success: false, error: err.message || "Failed to update product" };
  }
}

export async function deleteAdminProduct(id) {
  try {
    await apiDelete(`/api/admin/products/${id}`);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message || "Failed to delete product" };
  }
}

// Product Image Management (Local File Upload, Max 5 Images, 5MB each)
export async function getProductImages(productId) {
  try {
    const res = await apiGet(`/api/products/${encodeURIComponent(productId)}/images`);
    return Array.isArray(res) ? res : [];
  } catch (err) {
    console.error("getProductImages error:", err);
    return [];
  }
}

export function uploadProductImages(productId, files, primaryIndex = null, onProgress = null) {
  return new Promise((resolve) => {
    const formData = new FormData();
    files.forEach((f) => formData.append("files", f));
    if (primaryIndex !== null && primaryIndex !== undefined && primaryIndex >= 0) {
      formData.append("primaryIndex", String(primaryIndex));
    }

    const xhr = new XMLHttpRequest();
    xhr.open("POST", resolveApiUrl(`/api/admin/products/${encodeURIComponent(productId)}/images`), true);
    const token = getAuthToken();
    if (token) {
      xhr.setRequestHeader("Authorization", `Bearer ${token}`);
    }

    xhr.upload.onprogress = (event) => {
      if (event.lengthComputable && typeof onProgress === "function") {
        const pct = Math.round((event.loaded / event.total) * 100);
        onProgress(pct);
      }
    };

    xhr.onload = () => {
      let data = null;
      try {
        data = xhr.responseText ? JSON.parse(xhr.responseText) : null;
      } catch {
        data = null;
      }
      if (xhr.status >= 200 && xhr.status < 300) {
        if (typeof onProgress === "function") onProgress(100);
        const normalized = rewriteUploadUrls(data);
        resolve({ success: true, images: Array.isArray(normalized) ? normalized : [] });
      } else {
        resolve({
          success: false,
          error: (data && (data.error || data.message)) || `Image upload failed (${xhr.status})`
        });
      }
    };

    xhr.onerror = () => {
      resolve({ success: false, error: "Network error while uploading product images." });
    };

    xhr.send(formData);
  });
}

export async function setPrimaryProductImage(productId, imageId) {
  try {
    const res = await apiPut(`/api/admin/products/${encodeURIComponent(productId)}/images/${imageId}/primary`, {});
    return { success: true, images: Array.isArray(res) ? res : [] };
  } catch (err) {
    return { success: false, error: err.message || "Failed to update primary image" };
  }
}

export async function deleteProductImage(productId, imageId) {
  try {
    const res = await apiDelete(`/api/admin/products/${encodeURIComponent(productId)}/images/${imageId}`);
    return { success: true, images: Array.isArray(res) ? res : [] };
  } catch (err) {
    return { success: false, error: err.message || "Failed to remove product image" };
  }
}

// Category Management
export async function createAdminCategory(categoryData) {
  try {
    const res = await apiPost("/api/admin/categories", categoryData);
    return { success: true, category: res };
  } catch (err) {
    return { success: false, error: err.message || "Failed to create category" };
  }
}

export async function updateAdminCategory(id, categoryData) {
  try {
    const res = await apiPut(`/api/admin/categories/${id}`, categoryData);
    return { success: true, category: res };
  } catch (err) {
    return { success: false, error: err.message || "Failed to update category" };
  }
}

export async function deleteAdminCategory(id) {
  try {
    await apiDelete(`/api/admin/categories/${id}`);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message || "Failed to delete category" };
  }
}

// QA Audit Dashboard (Admin Only)
export async function getQaSummary(runId = null) {
  try {
    const query = runId ? `?runId=${encodeURIComponent(runId)}` : "";
    return await apiGet(`/api/admin/qa/summary${query}`);
  } catch (err) {
    console.error("getQaSummary error:", err);
    return null;
  }
}

export async function getQaRuns() {
  try {
    return await apiGet("/api/admin/qa/runs");
  } catch (err) {
    console.error("getQaRuns error:", err);
    return [];
  }
}

export async function getQaResults(filters = {}) {
  try {
    const params = new URLSearchParams();
    if (filters.runId) params.set("runId", filters.runId);
    if (filters.status && filters.status !== "ALL") params.set("status", filters.status);
    if (filters.category && filters.category !== "ALL") params.set("category", filters.category);
    if (filters.priority && filters.priority !== "ALL") params.set("priority", filters.priority);
    if (filters.severity && filters.severity !== "ALL") params.set("severity", filters.severity);
    if (filters.search) params.set("search", filters.search);
    const qs = params.toString() ? `?${params.toString()}` : "";
    return await apiGet(`/api/admin/qa/results${qs}`);
  } catch (err) {
    console.error("getQaResults error:", err);
    return [];
  }
}

export async function recordManualQaResult(payload) {
  try {
    const res = await apiPost("/api/admin/qa/results/manual", payload);
    return { success: true, result: res };
  } catch (err) {
    return { success: false, error: err.message || "Failed to save manual QA result" };
  }
}
