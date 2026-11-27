let toastContainer = null;
let toastTimeout = null;

function ensureContainer() {
  if (!toastContainer || !document.body.contains(toastContainer)) {
    toastContainer = document.createElement("div");
    toastContainer.className = "toast-container";
    toastContainer.setAttribute("role", "status");
    toastContainer.setAttribute("aria-live", "polite");
    document.body.appendChild(toastContainer);
  }
}

const ALLOWED_TOAST_TYPES = new Set(["info", "success", "error", "warning"]);

export function showToast(message, type = "info", duration = 3500) {
  ensureContainer();
  window.clearTimeout(toastTimeout);

  const safeType = ALLOWED_TOAST_TYPES.has(type) ? type : "info";

  const card = document.createElement("div");
  card.className = `toast-card toast--${safeType}`;

  const spark = document.createElement("span");
  spark.className = "toast-spark";
  spark.textContent = "✳";

  const text = document.createElement("span");
  text.className = "toast-text";
  text.textContent = message == null ? "" : String(message);

  card.appendChild(spark);
  card.appendChild(text);

  toastContainer.replaceChildren(card);

  // Trigger animation
  requestAnimationFrame(() => {
    toastContainer.classList.add("is-visible");
  });

  toastTimeout = window.setTimeout(() => {
    toastContainer.classList.remove("is-visible");
  }, duration);
}
