import { loginMember, loginAdmin, signup, requestPasswordReset, resetPassword, isAuthenticated, isAdmin } from "../services/auth.js";
import { showToast } from "../components/toast.js";

export function renderLoginPage(returnUrl = "") {
  return `
    <div class="page-auth" id="top">
      <div class="auth-card-wrapper">
        <div class="auth-card">
          <div class="auth-header">
            <span class="auth-spark">✳</span>
            <span class="auth-badge">PORTAL SIGN IN</span>
            <h1 class="auth-title">Welcome to Pugazh Tex</h1>
            <p class="auth-subtitle">Sign in to access heirloom sarees, manage personal orders, or access the boutique management portal.</p>
          </div>

          <!-- Segmented Tab Bar: Member Login vs Admin Login -->
          <div class="auth-segmented-tabs" role="tablist" aria-label="Login Options">
            <button 
              class="auth-tab-btn is-active" 
              id="tab-member-btn" 
              type="button" 
              role="tab" 
              aria-selected="true" 
              aria-controls="panel-member-login">
              <span>👤 Member Login</span>
            </button>
            <button 
              class="auth-tab-btn" 
              id="tab-admin-btn" 
              type="button" 
              role="tab" 
              aria-selected="false" 
              aria-controls="panel-admin-login">
              <span>🛡️ Admin Login</span>
            </button>
          </div>

          <!-- TAB PANEL A: MEMBER LOGIN -->
          <div class="auth-tab-panel" id="panel-member-login" role="tabpanel" aria-labelledby="tab-member-btn">
            <form class="auth-form" id="member-login-form" novalidate>
              <div class="form-group">
                <label class="form-label" for="member-login-identifier">Email Address or Mobile Number</label>
                <input 
                  class="form-input" 
                  id="member-login-identifier" 
                  name="identifier" 
                  type="text" 
                  required 
                  autocomplete="username" 
                  placeholder="Enter your email or mobile number" 
                />
                <span class="field-error" id="err-member-identifier"></span>
              </div>

              <div class="form-group">
                <div class="label-with-link">
                  <label class="form-label" for="member-login-password">Password</label>
                  <a class="forgot-link" href="#/forgot-password">Forgot password?</a>
                </div>
                <div class="password-input-wrap">
                  <input 
                    class="form-input" 
                    id="member-login-password" 
                    name="password" 
                    type="password" 
                    required 
                    autocomplete="current-password" 
                    placeholder="Enter your password" 
                  />
                  <button class="password-toggle-btn" id="pw-toggle-member" type="button" aria-label="Toggle password visibility">
                    👁
                  </button>
                </div>
                <span class="field-error" id="err-member-password"></span>
              </div>

              <div class="form-group-checkbox">
                <label class="checkbox-label">
                  <input type="checkbox" id="member-login-remember" checked />
                  <span>Remember me on this browser (30 days)</span>
                </label>
              </div>

              <div class="form-alert-msg is-hidden" id="member-login-alert"></div>

              <button class="button button--primary button--block auth-submit-btn" id="member-login-submit" type="submit">
                <span>Sign In as Member</span>
                <span aria-hidden="true">↗</span>
              </button>
            </form>

            <div class="auth-footer-prompt">
              <p>New to Pugazh Tex? <a href="#/signup${returnUrl ? `?returnUrl=${encodeURIComponent(returnUrl)}` : ""}">Create customer account here</a></p>
              <p><a class="return-home-link" href="#/">← Return to Public Homepage</a></p>
            </div>
          </div>

          <!-- TAB PANEL B: ADMIN LOGIN -->
          <div class="auth-tab-panel is-hidden" id="panel-admin-login" role="tabpanel" aria-labelledby="tab-admin-btn">
            <form class="auth-form" id="admin-login-form" novalidate>
              <div class="form-group">
                <label class="form-label" for="admin-login-email">Administrator Email</label>
                <input 
                  class="form-input" 
                  id="admin-login-email" 
                  name="email" 
                  type="email" 
                  required 
                  autocomplete="username" 
                  placeholder="Enter administrator email" 
                />
                <span class="field-error" id="err-admin-email"></span>
              </div>

              <div class="form-group">
                <label class="form-label" for="admin-login-password">Administrator Password</label>
                <div class="password-input-wrap">
                  <input 
                    class="form-input" 
                    id="admin-login-password" 
                    name="password" 
                    type="password" 
                    required 
                    autocomplete="current-password" 
                    placeholder="Enter administrator password" 
                  />
                  <button class="password-toggle-btn" id="pw-toggle-admin" type="button" aria-label="Toggle password visibility">
                    👁
                  </button>
                </div>
                <span class="field-error" id="err-admin-password"></span>
              </div>

              <div class="form-alert-msg is-hidden" id="admin-login-alert"></div>

              <button class="button button--primary button--block auth-submit-btn auth-submit-btn--admin" id="admin-login-submit" type="submit">
                <span>Sign In to Admin Dashboard</span>
                <span aria-hidden="true">🛡️</span>
              </button>
            </form>

            <div class="auth-footer-prompt">
              <p><small style="color: var(--brown-muted);">Only the single authorized administrator can access this portal.</small></p>
              <p><a class="return-home-link" href="#/">← Return to Public Homepage</a></p>
            </div>
          </div>

        </div>
      </div>
    </div>
  `;
}

export function initLoginEvents(returnUrl = "") {
  // Tab Switching
  const memberTabBtn = document.getElementById("tab-member-btn");
  const adminTabBtn = document.getElementById("tab-admin-btn");
  const memberPanel = document.getElementById("panel-member-login");
  const adminPanel = document.getElementById("panel-admin-login");

  memberTabBtn?.addEventListener("click", () => {
    memberTabBtn.classList.add("is-active");
    memberTabBtn.setAttribute("aria-selected", "true");
    adminTabBtn?.classList.remove("is-active");
    adminTabBtn?.setAttribute("aria-selected", "false");

    memberPanel?.classList.remove("is-hidden");
    adminPanel?.classList.add("is-hidden");
  });

  adminTabBtn?.addEventListener("click", () => {
    adminTabBtn.classList.add("is-active");
    adminTabBtn.setAttribute("aria-selected", "true");
    memberTabBtn?.classList.remove("is-active");
    memberTabBtn?.setAttribute("aria-selected", "false");

    adminPanel?.classList.remove("is-hidden");
    memberPanel?.classList.add("is-hidden");
  });

  // Password Visibility Toggles
  setupPasswordToggle("member-login-password", "pw-toggle-member");
  setupPasswordToggle("admin-login-password", "pw-toggle-admin");

  // Member Form Submission
  const memberForm = document.getElementById("member-login-form");
  const memberAlert = document.getElementById("member-login-alert");
  const memberSubmitBtn = document.getElementById("member-login-submit");

  memberForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    clearErrors();

    const identifier = document.getElementById("member-login-identifier")?.value.trim();
    const password = document.getElementById("member-login-password")?.value;
    const rememberMe = document.getElementById("member-login-remember")?.checked;

    let hasErr = false;
    if (!identifier) {
      showFieldError("err-member-identifier", "Please enter your email or mobile number.");
      hasErr = true;
    }
    if (!password) {
      showFieldError("err-member-password", "Please enter your password.");
      hasErr = true;
    }
    if (hasErr) return;

    setLoading(memberSubmitBtn, true);
    if (memberAlert) memberAlert.classList.add("is-hidden");

    const result = await loginMember({ emailOrPhone: identifier, password, rememberMe });
    setLoading(memberSubmitBtn, false);

    if (result.success) {
      showToast("Welcome back to Pugazh Tex!", "success");
      const dest = returnUrl && !returnUrl.includes("/login") && !returnUrl.includes("/admin")
        ? returnUrl
        : "#/collections";
      window.location.hash = dest;
    } else {
      if (memberAlert) {
        memberAlert.textContent = result.error || "Invalid credentials. Please try again.";
        memberAlert.classList.remove("is-hidden");
      }
      showToast(result.error || "Login failed", "error");
    }
  });

  // Admin Form Submission
  const adminForm = document.getElementById("admin-login-form");
  const adminAlert = document.getElementById("admin-login-alert");
  const adminSubmitBtn = document.getElementById("admin-login-submit");

  adminForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    clearErrors();

    const email = document.getElementById("admin-login-email")?.value.trim();
    const password = document.getElementById("admin-login-password")?.value;

    let hasErr = false;
    if (!email) {
      showFieldError("err-admin-email", "Please enter administrator email.");
      hasErr = true;
    }
    if (!password) {
      showFieldError("err-admin-password", "Please enter administrator password.");
      hasErr = true;
    }
    if (hasErr) return;

    setLoading(adminSubmitBtn, true);
    if (adminAlert) adminAlert.classList.add("is-hidden");

    const result = await loginAdmin({ email, password });
    setLoading(adminSubmitBtn, false);

    if (result.success) {
      showToast("Administrator authentication verified", "success");
      window.location.hash = "#/admin";
    } else {
      if (adminAlert) {
        adminAlert.textContent = result.error || "Invalid administrator credentials.";
        adminAlert.classList.remove("is-hidden");
      }
      showToast(result.error || "Admin authentication failed", "error");
    }
  });
}

export function renderSignupPage(returnUrl = "") {
  return `
    <div class="page-auth" id="top">
      <div class="auth-card-wrapper">
        <div class="auth-card auth-card--signup">
          <div class="auth-header">
            <span class="auth-spark">✳</span>
            <span class="auth-badge">CUSTOMER REGISTRATION</span>
            <h1 class="auth-title">Create Your Account</h1>
            <p class="auth-subtitle">Join the Pugazh Tex family for heirloom silk saree previews, private bridal bookings, and direct weaver access.</p>
          </div>

          <form class="auth-form" id="signup-form" novalidate>
            <div class="form-group">
              <label class="form-label" for="signup-name">Full Name *</label>
              <input 
                class="form-input" 
                id="signup-name" 
                name="name" 
                type="text" 
                required 
                autocomplete="name" 
                placeholder="e.g. Priya Sundaram" 
              />
              <span class="field-error" id="err-signup-name"></span>
            </div>

            <div class="form-row-2">
              <div class="form-group">
                <label class="form-label" for="signup-email">Email Address *</label>
                <input 
                  class="form-input" 
                  id="signup-email" 
                  name="email" 
                  type="email" 
                  required 
                  autocomplete="email" 
                  placeholder="priya@example.com" 
                />
                <span class="field-error" id="err-signup-email"></span>
              </div>

              <div class="form-group">
                <label class="form-label" for="signup-phone">Mobile Number *</label>
                <input 
                  class="form-input" 
                  id="signup-phone" 
                  name="phone" 
                  type="tel" 
                  required 
                  autocomplete="tel" 
                  placeholder="10-digit mobile number" 
                />
                <span class="field-error" id="err-signup-phone"></span>
              </div>
            </div>

            <div class="form-row-2">
              <div class="form-group">
                <label class="form-label" for="signup-password">Password *</label>
                <div class="password-input-wrap">
                  <input 
                    class="form-input" 
                    id="signup-password" 
                    name="password" 
                    type="password" 
                    required 
                    autocomplete="new-password" 
                    placeholder="At least 6 characters" 
                  />
                  <button class="password-toggle-btn" id="pw-toggle-signup" type="button" aria-label="Toggle password visibility">
                    👁
                  </button>
                </div>
                <div class="password-strength-bar" id="pw-strength-bar" aria-hidden="true">
                  <div class="strength-fill" id="strength-fill"></div>
                </div>
                <span class="strength-hint" id="strength-hint">Password strength: Weak</span>
                <span class="field-error" id="err-signup-password"></span>
              </div>

              <div class="form-group">
                <label class="form-label" for="signup-confirm-password">Confirm Password *</label>
                <div class="password-input-wrap">
                  <input 
                    class="form-input" 
                    id="signup-confirm-password" 
                    name="confirmPassword" 
                    type="password" 
                    required 
                    autocomplete="new-password" 
                    placeholder="Re-enter password" 
                  />
                  <button class="password-toggle-btn" id="pw-toggle-confirm" type="button" aria-label="Toggle password visibility">
                    👁
                  </button>
                </div>
                <span class="field-error" id="err-signup-confirm-password"></span>
              </div>
            </div>

            <div class="form-group-checkbox">
              <label class="checkbox-label">
                <input type="checkbox" id="signup-terms" required />
                <span>I accept the <a class="inline-link" href="#/about" target="_blank">Terms &amp; Conditions</a> and understand that boutique orders are confirmed in Chinthamaniyur, Salem.</span>
              </label>
              <span class="field-error" id="err-signup-terms"></span>
            </div>

            <div class="form-alert-msg is-hidden" id="signup-form-alert"></div>

            <button class="button button--primary button--block auth-submit-btn" id="signup-submit-btn" type="submit">
              <span>Create Customer Account</span>
              <span aria-hidden="true">↗</span>
            </button>
          </form>

          <div class="auth-footer-prompt">
            <p>Already have an account? <a href="#/login${returnUrl ? `?returnUrl=${encodeURIComponent(returnUrl)}` : ""}">Sign in here</a></p>
            <p><a class="return-home-link" href="#/">← Return to Public Homepage</a></p>
          </div>
        </div>
      </div>
    </div>
  `;
}

export function initSignupEvents(returnUrl = "") {
  setupPasswordToggle("signup-password", "pw-toggle-signup");
  setupPasswordToggle("signup-confirm-password", "pw-toggle-confirm");

  const pwInput = document.getElementById("signup-password");
  const strengthFill = document.getElementById("strength-fill");
  const strengthHint = document.getElementById("strength-hint");

  pwInput?.addEventListener("input", () => {
    const val = pwInput.value;
    let score = 0;
    if (val.length >= 6) score++;
    if (val.length >= 8) score++;
    if (/[A-Z]/.test(val) && /[a-z]/.test(val)) score++;
    if (/\d/.test(val)) score++;
    if (/[^A-Za-z0-9]/.test(val)) score++;

    if (strengthFill && strengthHint) {
      if (score <= 1) {
        strengthFill.style.width = "25%";
        strengthFill.style.backgroundColor = "#c0392b";
        strengthHint.textContent = "Password strength: Weak";
      } else if (score <= 3) {
        strengthFill.style.width = "60%";
        strengthFill.style.backgroundColor = "#d4af37";
        strengthHint.textContent = "Password strength: Medium";
      } else {
        strengthFill.style.width = "100%";
        strengthFill.style.backgroundColor = "#27ae60";
        strengthHint.textContent = "Password strength: Strong";
      }
    }
  });

  const form = document.getElementById("signup-form");
  const alertBox = document.getElementById("signup-form-alert");
  const submitBtn = document.getElementById("signup-submit-btn");

  form?.addEventListener("submit", async (e) => {
    e.preventDefault();
    clearErrors();

    const name = document.getElementById("signup-name")?.value.trim();
    const email = document.getElementById("signup-email")?.value.trim();
    const phone = document.getElementById("signup-phone")?.value.trim();
    const password = document.getElementById("signup-password")?.value;
    const confirmPassword = document.getElementById("signup-confirm-password")?.value;
    const termsAccepted = document.getElementById("signup-terms")?.checked;

    let hasErr = false;
    if (!name || name.length < 2) {
      showFieldError("err-signup-name", "Please enter your full name.");
      hasErr = true;
    }
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!email || !emailRegex.test(email)) {
      showFieldError("err-signup-email", "Please enter a valid email address.");
      hasErr = true;
    }
    const cleanPhone = (phone || "").replace(/\D/g, "");
    if (cleanPhone.length < 10) {
      showFieldError("err-signup-phone", "Please enter a valid 10-digit mobile number.");
      hasErr = true;
    }
    if (!password || password.length < 6) {
      showFieldError("err-signup-password", "Password must be at least 6 characters.");
      hasErr = true;
    }
    if (password !== confirmPassword) {
      showFieldError("err-signup-confirm-password", "Passwords do not match.");
      hasErr = true;
    }
    if (!termsAccepted) {
      showFieldError("err-signup-terms", "You must accept the Terms & Conditions to register.");
      hasErr = true;
    }

    if (hasErr) return;

    setLoading(submitBtn, true);
    if (alertBox) alertBox.classList.add("is-hidden");

    const result = await signup({ name, email, phone: cleanPhone, password, confirmPassword, termsAccepted });
    setLoading(submitBtn, false);

    if (result.success) {
      showToast("Account created successfully! Welcome to Pugazh Tex.", "success");
      const dest = returnUrl && !returnUrl.includes("/signup") && !returnUrl.includes("/admin")
        ? returnUrl
        : "#/collections";
      window.location.hash = dest;
    } else {
      if (alertBox) {
        alertBox.textContent = result.error || "Registration failed. Please check your inputs.";
        alertBox.classList.remove("is-hidden");
      }
      showToast(result.error || "Registration error", "error");
    }
  });
}

export function renderForgotPasswordPage() {
  return `
    <div class="page-auth" id="top">
      <div class="auth-card-wrapper">
        <div class="auth-card">
          <div class="auth-header">
            <span class="auth-spark">✳</span>
            <span class="auth-badge">ACCOUNT RECOVERY</span>
            <h1 class="auth-title">Reset Your Password</h1>
            <p class="auth-subtitle">Enter your registered email address and we will provide instructions to recover your account.</p>
          </div>

          <form class="auth-form" id="forgot-form" novalidate>
            <div class="form-group">
              <label class="form-label" for="forgot-email">Registered Email Address</label>
              <input 
                class="form-input" 
                id="forgot-email" 
                name="email" 
                type="email" 
                required 
                autocomplete="email" 
                placeholder="e.g. priya@example.com" 
              />
              <span class="field-error" id="err-forgot-email"></span>
            </div>

            <div class="form-alert-msg is-hidden" id="forgot-form-alert"></div>

            <button class="button button--primary button--block auth-submit-btn" id="forgot-submit-btn" type="submit">
              <span>Send Reset Instructions</span>
              <span aria-hidden="true">✉</span>
            </button>
          </form>

          <div class="auth-footer-prompt">
            <p>Remembered your password? <a href="#/login">Return to Sign In</a></p>
            <p><a class="return-home-link" href="#/">← Return to Public Homepage</a></p>
          </div>
        </div>
      </div>
    </div>
  `;
}

export function initForgotPasswordEvents() {
  const form = document.getElementById("forgot-form");
  const alertBox = document.getElementById("forgot-form-alert");
  const submitBtn = document.getElementById("forgot-submit-btn");

  form?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const email = document.getElementById("forgot-email")?.value.trim();
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!email || !emailRegex.test(email)) {
      showFieldError("err-forgot-email", "Please enter a valid email address.");
      return;
    }

    setLoading(submitBtn, true);
    const result = await requestPasswordReset(email);
    setLoading(submitBtn, false);

    if (alertBox) {
      alertBox.textContent = result.message || "If your email is registered, instructions have been sent.";
      alertBox.className = "form-alert-msg form-alert-msg--success";
      alertBox.classList.remove("is-hidden");
    }
    showToast("Password reset request submitted", "info");
  });
}

export function renderResetPasswordPage(token = "") {
  const hasToken = !!(token && token.trim());
  return `
    <div class="page-auth" id="top">
      <div class="auth-card-wrapper">
        <div class="auth-card">
          <div class="auth-header">
            <span class="auth-spark">✳</span>
            <span class="auth-badge">SET NEW PASSWORD</span>
            <h1 class="auth-title">Create New Password</h1>
            <p class="auth-subtitle">Choose a strong new password for your Pugazh Tex account (minimum 8 characters with at least one letter and one number).</p>
          </div>

          ${
            !hasToken
              ? `
            <div class="form-alert-msg" style="margin-bottom:20px;">
              This password reset link is missing or invalid. Please request a fresh reset link.
            </div>
            <a class="button button--primary button--block" href="#/forgot-password">Request New Reset Link</a>
          `
              : `
            <form class="auth-form" id="reset-password-form" novalidate>
              <div class="form-group">
                <label class="form-label" for="reset-new-password">New Password *</label>
                <div class="password-input-wrap">
                  <input
                    class="form-input"
                    id="reset-new-password"
                    name="newPassword"
                    type="password"
                    required
                    autocomplete="new-password"
                    placeholder="Min 8 chars, include a letter & number"
                  />
                  <button class="password-toggle-btn" id="pw-toggle-reset-new" type="button" aria-label="Toggle password visibility">
                    👁
                  </button>
                </div>
                <span class="field-error" id="err-reset-new"></span>
              </div>

              <div class="form-group">
                <label class="form-label" for="reset-confirm-password">Confirm New Password *</label>
                <div class="password-input-wrap">
                  <input
                    class="form-input"
                    id="reset-confirm-password"
                    name="confirmPassword"
                    type="password"
                    required
                    autocomplete="new-password"
                    placeholder="Re-enter new password"
                  />
                  <button class="password-toggle-btn" id="pw-toggle-reset-confirm" type="button" aria-label="Toggle password visibility">
                    👁
                  </button>
                </div>
                <span class="field-error" id="err-reset-confirm"></span>
              </div>

              <div class="form-alert-msg is-hidden" id="reset-form-alert"></div>

              <button class="button button--primary button--block auth-submit-btn" id="reset-submit-btn" type="submit">
                <span>Update Password</span>
                <span aria-hidden="true">✓</span>
              </button>
            </form>
          `
          }

          <div class="auth-footer-prompt">
            <p><a href="#/login">Return to Sign In</a></p>
            <p><a class="return-home-link" href="#/">← Return to Public Homepage</a></p>
          </div>
        </div>
      </div>
    </div>
  `;
}

export function initResetPasswordEvents(token = "") {
  if (!token || !token.trim()) return;

  setupPasswordToggle("reset-new-password", "pw-toggle-reset-new");
  setupPasswordToggle("reset-confirm-password", "pw-toggle-reset-confirm");

  const form = document.getElementById("reset-password-form");
  const alertBox = document.getElementById("reset-form-alert");
  const submitBtn = document.getElementById("reset-submit-btn");

  form?.addEventListener("submit", async (e) => {
    e.preventDefault();
    clearErrors();

    const newPassword = document.getElementById("reset-new-password")?.value || "";
    const confirmPassword = document.getElementById("reset-confirm-password")?.value || "";

    let hasErr = false;
    if (newPassword.length < 8 || !/[A-Za-z]/.test(newPassword) || !/\d/.test(newPassword)) {
      showFieldError("err-reset-new", "Password must be at least 8 characters and contain both a letter and a number.");
      hasErr = true;
    }
    if (newPassword !== confirmPassword) {
      showFieldError("err-reset-confirm", "Passwords do not match.");
      hasErr = true;
    }
    if (hasErr) return;

    setLoading(submitBtn, true);
    if (alertBox) alertBox.classList.add("is-hidden");

    const result = await resetPassword(token.trim(), newPassword, confirmPassword);
    setLoading(submitBtn, false);

    if (result.success) {
      showToast("Password reset successfully! Please sign in with your new password.", "success");
      if (alertBox) {
        alertBox.textContent = result.message || "Password updated! Redirecting to sign in…";
        alertBox.className = "form-alert-msg form-alert-msg--success";
        alertBox.classList.remove("is-hidden");
      }
      setTimeout(() => {
        window.location.hash = "#/login";
      }, 1500);
    } else {
      if (alertBox) {
        alertBox.textContent = result.error || "Reset link is invalid or has expired. Please request a new one.";
        alertBox.className = "form-alert-msg";
        alertBox.classList.remove("is-hidden");
      }
      showToast(result.error || "Password reset failed", "error");
    }
  });
}

function setupPasswordToggle(inputId, toggleBtnId) {
  const input = document.getElementById(inputId);
  const btn = document.getElementById(toggleBtnId);
  btn?.addEventListener("click", () => {
    if (input) {
      const isPw = input.type === "password";
      input.type = isPw ? "text" : "password";
      btn.textContent = isPw ? "🙈" : "👁";
      btn.setAttribute("aria-label", isPw ? "Hide password" : "Show password");
    }
  });
}

function showFieldError(elId, msg) {
  const el = document.getElementById(elId);
  if (el) el.textContent = msg;
}

function clearErrors() {
  document.querySelectorAll(".field-error").forEach((el) => (el.textContent = ""));
}

function setLoading(btn, isLoading) {
  if (!btn) return;
  btn.disabled = isLoading;
  btn.style.opacity = isLoading ? "0.7" : "1";
}
