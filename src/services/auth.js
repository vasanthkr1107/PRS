// Authentication Service communicating with Spring Boot REST API
import { apiGet, apiPost, setAuthToken, getAuthToken } from "./api.js";

const USER_CACHE_KEY = "pugazhtex_user_cache";
const authListeners = new Set();

function emitAuthChange(user) {
  authListeners.forEach((fn) => {
    try {
      fn(user);
    } catch (err) {
      console.error("Auth listener error:", err);
    }
  });
}

export function subscribeAuth(fn) {
  authListeners.add(fn);
  return () => authListeners.delete(fn);
}

export function getCachedUser() {
  try {
    const raw = localStorage.getItem(USER_CACHE_KEY) || sessionStorage.getItem(USER_CACHE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function setCachedUser(user, rememberMe = true) {
  try {
    if (user) {
      const serialized = JSON.stringify(user);
      if (rememberMe) {
        localStorage.setItem(USER_CACHE_KEY, serialized);
        sessionStorage.removeItem(USER_CACHE_KEY);
      } else {
        sessionStorage.setItem(USER_CACHE_KEY, serialized);
        localStorage.removeItem(USER_CACHE_KEY);
      }
    } else {
      localStorage.removeItem(USER_CACHE_KEY);
      sessionStorage.removeItem(USER_CACHE_KEY);
    }
  } catch (e) {
    console.error("User cache error:", e);
  }
}

export function getCurrentUser() {
  const token = getAuthToken();
  if (!token) return null;
  return getCachedUser();
}

export function isAuthenticated() {
  return getCurrentUser() !== null && getAuthToken() !== null;
}

export function isAdmin() {
  const u = getCurrentUser();
  return u !== null && u.role === "ADMIN";
}

export function isMember() {
  const u = getCurrentUser();
  return u !== null && u.role === "MEMBER";
}

// Fetch fresh user details from backend /api/auth/me
export async function refreshCurrentUser() {
  const token = getAuthToken();
  if (!token) {
    setCachedUser(null);
    return null;
  }
  try {
    const user = await apiGet("/api/auth/me");
    if (user) {
      setCachedUser(user, true);
      emitAuthChange(user);
      return user;
    }
  } catch (e) {
    // If token invalid, clear
    if (e.status === 401) {
      logout();
    }
  }
  return null;
}

// Member Login -> /api/auth/member/login
export async function loginMember({ emailOrPhone, password, rememberMe = true }) {
  try {
    const res = await apiPost("/api/auth/member/login", {
      emailOrPhone: emailOrPhone.trim(),
      password,
      rememberMe
    });

    if (res && res.token && res.user) {
      setAuthToken(res.token, rememberMe);
      setCachedUser(res.user, rememberMe);
      emitAuthChange(res.user);
      return { success: true, user: res.user };
    }
    return { success: false, error: "Invalid response from server" };
  } catch (err) {
    return { success: false, error: err.message || "Invalid credentials" };
  }
}

// Admin Login -> /api/auth/admin/login
export async function loginAdmin({ email, password }) {
  try {
    const res = await apiPost("/api/auth/admin/login", {
      email: email.trim().toLowerCase(),
      password
    });

    if (res && res.token && res.user) {
      setAuthToken(res.token, true);
      setCachedUser(res.user, true);
      emitAuthChange(res.user);
      return { success: true, user: res.user };
    }
    return { success: false, error: "Invalid response from server" };
  } catch (err) {
    return { success: false, error: err.message || "Invalid administrator credentials" };
  }
}

// Member Registration -> /api/auth/member/signup
export async function signup({ name, email, phone, password, confirmPassword, termsAccepted }) {
  try {
    const res = await apiPost("/api/auth/member/signup", {
      fullName: name.trim(),
      email: email.trim().toLowerCase(),
      phone: phone.trim(),
      password,
      confirmPassword,
      acceptTerms: termsAccepted
    });

    if (res && res.token && res.user) {
      setAuthToken(res.token, true);
      setCachedUser(res.user, true);
      emitAuthChange(res.user);
      return { success: true, user: res.user };
    }
    return { success: false, error: "Registration failed. Please try again." };
  } catch (err) {
    return { success: false, error: err.message || "Registration failed" };
  }
}

export function updateProfile({ name, phone, address }) {
  const current = getCachedUser();
  if (!current) return { success: false, error: "Not authenticated" };
  const updated = {
    ...current,
    fullName: name || current.fullName,
    name: name || current.name,
    phone: phone || current.phone,
    address: address || current.address
  };
  setCachedUser(updated, true);
  emitAuthChange(updated);
  return { success: true, user: updated };
}

export function logout() {
  setAuthToken(null);
  setCachedUser(null);
  emitAuthChange(null);
  window.location.hash = "#/";
}

// Password recovery
export async function requestPasswordReset(email) {
  try {
    const res = await apiPost("/api/auth/forgot-password", { email });
    return { success: true, message: res.message };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

export async function resetPassword(token, newPassword, confirmPassword) {
  try {
    const res = await apiPost("/api/auth/reset-password", { token, newPassword, confirmPassword });
    return { success: true, message: res.message };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

export async function changePassword(currentPassword, newPassword, confirmPassword) {
  try {
    const res = await apiPost("/api/auth/change-password", { currentPassword, newPassword, confirmPassword });
    return { success: true, message: res.message };
  } catch (err) {
    return { success: false, error: err.message };
  }
}

// Global listener for unauthorized responses
if (typeof window !== "undefined") {
  window.addEventListener("pugazhtex:unauthorized", () => {
    setCachedUser(null);
    emitAuthChange(null);
    if (!window.location.hash.includes("/login") && !window.location.hash.includes("/signup")) {
      window.location.hash = "#/login";
    }
  });
}
