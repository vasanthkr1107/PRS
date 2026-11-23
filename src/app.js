import { refreshCurrentUser } from "./services/auth.js";
import { AppRouter } from "./router.js";

async function initApp() {
  try {
    await refreshCurrentUser();
  } catch (err) {
    console.debug("Session check:", err);
  }

  const appMount = document.getElementById("app");
  if (appMount) {
    window.pugazhRouter = new AppRouter(appMount);
  } else {
    console.error("Root #app element not found");
  }
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", initApp);
} else {
  initApp();
}
