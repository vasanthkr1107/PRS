// Centralized HTTP API client for Pugazh Tex Backend REST APIs (same-origin relative "/api")

export const API_BASE = "/api";

export function resolveApiUrl(endpoint = "") {
  if (!endpoint) return API_BASE;
  const normalized = endpoint.startsWith("/") ? endpoint : `/${endpoint}`;
  if (normalized === API_BASE || normalized.startsWith(`${API_BASE}/`)) {
    return normalized;
  }
  return `${API_BASE}${normalized}`;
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

    const data = await res.json().catch(() => null);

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
