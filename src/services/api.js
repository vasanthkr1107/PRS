// Centralized HTTP API client for Pugazh Tex Backend REST APIs
// In local dev, VITE_API_BASE_URL is empty and Vite proxies /api & /uploads to localhost:8080.
// In Vercel production, set VITE_API_BASE_URL=https://<your-render-service>.onrender.com

export const API_BASE = (import.meta.env?.VITE_API_BASE_URL || "").trim().replace(/\/+$/, "");

export function resolveApiUrl(endpoint = "") {
  if (!endpoint) return API_BASE;
  if (/^https?:\/\//i.test(endpoint)) return endpoint;
  const normalized = endpoint.startsWith("/") ? endpoint : `/${endpoint}`;
  return `${API_BASE}${normalized}`;
}

export function resolveMediaUrl(url = "") {
  if (!url || typeof url !== "string") return url;
  if (API_BASE && url.startsWith("/uploads/")) {
    return `${API_BASE}${url}`;
  }
  return url;
}

export function rewriteUploadUrls(payload) {
  if (!API_BASE || payload === null || payload === undefined) return payload;
  if (typeof payload === "string") {
    return payload.startsWith("/uploads/") ? `${API_BASE}${payload}` : payload;
  }
  if (Array.isArray(payload)) {
    return payload.map(rewriteUploadUrls);
  }
  if (typeof payload === "object") {
    const out = {};
    for (const [key, value] of Object.entries(payload)) {
      out[key] = rewriteUploadUrls(value);
    }
    return out;
  }
  return payload;
}

export function getAuthToken() {
  try {
    const local = localStorage.getItem("pugazhtex_jwt");
    if (local) return local;
    const session = sessionStorage.getItem("pugazhtex_jwt");
    if (session) return session;
  } catch {
    // ignore
  }
  return null;
}

export function setAuthToken(token, rememberMe = true) {
  try {
    if (token) {
      if (rememberMe) {
        localStorage.setItem("pugazhtex_jwt", token);
        sessionStorage.removeItem("pugazhtex_jwt");
      } else {
        sessionStorage.setItem("pugazhtex_jwt", token);
        localStorage.removeItem("pugazhtex_jwt");
      }
    } else {
      localStorage.removeItem("pugazhtex_jwt");
      sessionStorage.removeItem("pugazhtex_jwt");
    }
  } catch (e) {
    console.error("Token storage error:", e);
  }
}

export async function apiRequest(endpoint, options = {}) {
  const url = resolveApiUrl(endpoint);
  const headers = {
    "Content-Type": "application/json",
    ...(options.headers || {})
  };

  const token = getAuthToken();
  if (token) {
    headers["Authorization"] = `Bearer ${token}`;
  }

  const config = {
    ...options,
    headers
  };

  try {
    const res = await fetch(url, config);

    // If 401 Unauthorized, token might be invalid/expired
    if (res.status === 401 && !endpoint.includes("/login") && !endpoint.includes("/signup")) {
      // Clear token and notify
      setAuthToken(null);
      window.dispatchEvent(new CustomEvent("pugazhtex:unauthorized"));
    }

    const rawData = await res.json().catch(() => null);
    const data = rewriteUploadUrls(rawData);

    if (!res.ok) {
      const errorMsg = (data && data.error) ? data.error : `Request failed with status ${res.status}`;
      const err = new Error(errorMsg);
      err.status = res.status;
      err.data = data;
      throw err;
    }

    return data;
  } catch (error) {
    throw error;
  }
}

export const apiGet = (endpoint, options) => apiRequest(endpoint, { ...options, method: "GET" });
export const apiPost = (endpoint, body, options) => apiRequest(endpoint, { ...options, method: "POST", body: JSON.stringify(body) });
export const apiPut = (endpoint, body, options) => apiRequest(endpoint, { ...options, method: "PUT", body: JSON.stringify(body) });
export const apiDelete = (endpoint, options) => apiRequest(endpoint, { ...options, method: "DELETE" });
