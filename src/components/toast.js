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

export function showToast(message, type = "info", duration = 3500) {
  ensureContainer();
  window.clearTimeout(toastTimeout);

  toastContainer.innerHTML = `
    <div class="toast-card toast--${type}">
      <span class="toast-spark">✳</span>
      <span class="toast-text">${message}</span>
    </div>
  `;

  // Trigger animation
  requestAnimationFrame(() => {
    toastContainer.classList.add("is-visible");
  });

  toastTimeout = window.setTimeout(() => {
    toastContainer.classList.remove("is-visible");
  }, duration);
}
