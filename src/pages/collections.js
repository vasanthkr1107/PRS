import { PRODUCTS, CATEGORIES, formatPrice } from "../data/products.js";
import { addToCart, isInWishlist, toggleWishlist } from "../services/cart.js";
import { isAuthenticated } from "../services/auth.js";
import { apiGet } from "../services/api.js";
import { showToast } from "../components/toast.js";
import { escapeHtml } from "../utils/escapeHtml.js";

export function renderCollectionsPage(searchParams = {}) {
  const initialCategory = searchParams.category || "all";

  return `
    <div class="page-collections" id="top">
      <!-- Collections Hero Banner -->
      <section class="collections-hero">
        <div class="container">
          <div class="collections-hero-content">
            <div class="section-tag section-tag--light">
              <span class="tag-spark">✳</span>
              <span>AUTHENTIC SOUTH INDIAN WEAVES</span>
            </div>
            <h1 class="collections-hero-title">Boutique Saree Collections</h1>
            <p class="collections-hero-desc">
              Discover pure Kanchipuram silk, traditional artisan handloom, contemporary party drapes, and magnificent bridal muhurtham sarees, handpicked from Tamil Nadu master weavers.
            </p>
          </div>
        </div>
      </section>

      <!-- Collections Main Stage -->
      <div class="container collections-container">
        <!-- Controls Bar -->
        <div class="collections-controls-bar">
          <!-- Category Filter Pills -->
          <div class="category-filter-pills" id="category-pills" role="tablist">
            ${CATEGORIES.map(
              (cat) => `
              <button 
                class="filter-pill ${cat.id === initialCategory ? "is-active" : ""}" 
                type="button" 
                data-category="${cat.id}"
                role="tab"
                aria-selected="${cat.id === initialCategory}">
                ${cat.label}
              </button>
            `
            ).join("")}
          </div>

          <!-- Secondary Filters & Search -->
          <div class="secondary-controls-row">
            <div class="search-input-wrap">
              <span class="search-icon" aria-hidden="true">🔍</span>
              <input 
                type="text" 
                id="collection-search-input" 
                class="collection-search-input" 
                placeholder="Search by silk, color, or style…" 
                aria-label="Search sarees"
              />
            </div>

            <div class="sort-select-wrap">
              <label for="collection-sort-select" class="sort-label">Sort by:</label>
              <select id="collection-sort-select" class="collection-sort-select">
                <option value="featured">Featured Picks</option>
                <option value="price-asc">Price: Low to High</option>
                <option value="price-desc">Price: High to Low</option>
                <option value="rating">Highest Rated</option>
              </select>
            </div>
          </div>
        </div>

        <!-- Filter Count & Status Bar -->
        <div class="filter-status-row">
          <span class="filter-result-count" id="filter-result-count" aria-live="polite">Showing sarees…</span>
          <div class="filter-active-tags" id="filter-active-tags"></div>
        </div>

        <!-- Product Grid -->
        <div class="catalog-grid" id="catalog-grid" aria-live="polite">
          <!-- Populated by JS -->
        </div>

        <!-- Pagination: Load More Products -->
        <div id="catalog-load-more-wrap" style="text-align:center; margin:28px 0 12px;"></div>
      </div>
    </div>
  `;
}

export async function initCollectionsEvents(searchParams = {}) {
  const PAGE_SIZE = 20;
  let activeCategory = searchParams.category || "all";
  let activeSort = "featured";
  let searchQuery = "";
  let catalogProducts = [...PRODUCTS];
  let currentPage = 0;
  let totalPages = 1;
  let totalElements = catalogProducts.length;
  let isLoadingMore = false;

  const grid = document.getElementById("catalog-grid");
  const loadMoreWrap = document.getElementById("catalog-load-more-wrap");
  const countEl = document.getElementById("filter-result-count");
  const pillsWrap = document.getElementById("category-pills");
  const searchInput = document.getElementById("collection-search-input");
  const sortSelect = document.getElementById("collection-sort-select");

  function normalizeProduct(p) {
    return {
      ...p,
      category: p.categoryId || p.category || "silk",
      categoryLabel: p.categoryLabel || p.categoryId || "Boutique Saree",
      tag: p.tag || "BOUTIQUE EDIT",
      fabric: p.fabric || "Pure Handcrafted Weave",
      color: p.color || "",
      description: p.description || "",
      rating: Number(p.rating || 5.0),
      price: Number(p.price || 0)
    };
  }

  async function fetchProductsPage(pageToLoad = 0, append = false) {
    const params = new URLSearchParams();
    params.set("page", String(pageToLoad));
    params.set("size", String(PAGE_SIZE));
    if (activeCategory && activeCategory !== "all") {
      params.set("category", activeCategory);
    }
    const res = await apiGet(`/api/products?${params.toString()}`);
    const items = Array.isArray(res) ? res : (Array.isArray(res?.content) ? res.content : []);
    const normalized = items.map(normalizeProduct);

    currentPage = Array.isArray(res) ? 0 : Number(res?.page ?? pageToLoad);
    totalPages = Array.isArray(res) ? 1 : Number(res?.totalPages ?? 1);
    totalElements = Array.isArray(res) ? normalized.length : Number(res?.totalElements ?? normalized.length);

    if (append) {
      const existingIds = new Set(catalogProducts.map((p) => p.id));
      catalogProducts = [...catalogProducts, ...normalized.filter((p) => !existingIds.has(p.id))];
    } else if (normalized.length > 0 || !Array.isArray(res)) {
      catalogProducts = normalized;
    }
    filterAndSortProducts();
  }

  function renderLoadMoreControl() {
    if (!loadMoreWrap) return;
    if (currentPage + 1 < totalPages) {
      loadMoreWrap.innerHTML = `
        <button class="button button--secondary" id="btn-load-more-sarees" type="button" ${isLoadingMore ? "disabled" : ""}>
          ${isLoadingMore ? "Loading more sarees…" : `Load More Sarees (${catalogProducts.length} of ${totalElements})`}
        </button>
      `;
      document.getElementById("btn-load-more-sarees")?.addEventListener("click", async () => {
        if (isLoadingMore) return;
        isLoadingMore = true;
        renderLoadMoreControl();
        try {
          await fetchProductsPage(currentPage + 1, true);
        } catch (err) {
          showToast("Failed to load more sarees", "error");
        } finally {
          isLoadingMore = false;
          renderLoadMoreControl();
        }
      });
    } else {
      loadMoreWrap.innerHTML = "";
    }
  }

  function bindCategoryPills() {
    const pills = document.querySelectorAll("[data-category]");
    pills.forEach((pill) => {
      pill.addEventListener("click", async () => {
        activeCategory = pill.dataset.category;
        pills.forEach((p) => {
          const isMatch = p === pill;
          p.classList.toggle("is-active", isMatch);
          p.setAttribute("aria-selected", String(isMatch));
        });
        try {
          await fetchProductsPage(0, false);
        } catch {
          filterAndSortProducts();
        }
      });
    });
  }

  function filterAndSortProducts() {
    let list = [...catalogProducts];

    // Filter by Category
    if (activeCategory !== "all") {
      list = list.filter((p) => p.category === activeCategory);
    }

    // Filter by Search
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase().trim();
      list = list.filter(
        (p) =>
          (p.name || "").toLowerCase().includes(q) ||
          (p.categoryLabel || "").toLowerCase().includes(q) ||
          (p.fabric || "").toLowerCase().includes(q) ||
          (p.color || "").toLowerCase().includes(q) ||
          (p.description || "").toLowerCase().includes(q)
      );
    }

    // Sorting
    if (activeSort === "price-asc") {
      list.sort((a, b) => a.price - b.price);
    } else if (activeSort === "price-desc") {
      list.sort((a, b) => b.price - a.price);
    } else if (activeSort === "rating") {
      list.sort((a, b) => b.rating - a.rating);
    }

    renderGrid(list);
    renderLoadMoreControl();
  }

  // Render immediately, then hydrate live products & categories from Spring Boot / MySQL
  bindCategoryPills();
  filterAndSortProducts();

  try {
    const [liveCategories] = await Promise.all([
      apiGet("/api/categories").catch(() => null),
      fetchProductsPage(0, false)
    ]);

    if (Array.isArray(liveCategories) && liveCategories.length > 0 && pillsWrap) {
      const allCats = [{ id: "all", label: "All Sarees" }, ...liveCategories];
      pillsWrap.innerHTML = allCats
        .map(
          (cat) => `
        <button 
          class="filter-pill ${cat.id === activeCategory ? "is-active" : ""}" 
          type="button" 
          data-category="${escapeHtml(cat.id)}"
          role="tab"
          aria-selected="${cat.id === activeCategory}">
          ${escapeHtml(cat.label)}
        </button>
      `
        )
        .join("");
      bindCategoryPills();
    }
  } catch (err) {
    console.warn("Using fallback catalog data:", err);
  }

  function renderGrid(list) {
    if (!grid) return;

    if (countEl) {
      countEl.textContent = `Showing ${list.length} ${list.length === 1 ? "saree" : "sarees"} in boutique`;
    }

    if (list.length === 0) {
      grid.innerHTML = `
        <div class="empty-catalog-card">
          <span class="empty-icon">✳</span>
          <h3>No matching sarees found</h3>
          <p>Try clearing your search term or select another category above.</p>
          <button class="button button--secondary" id="clear-filters-btn" type="button">Reset Filters</button>
        </div>
      `;
      document.getElementById("clear-filters-btn")?.addEventListener("click", () => {
        activeCategory = "all";
        searchQuery = "";
        if (searchInput) searchInput.value = "";
        document.querySelectorAll("[data-category]").forEach((p) => p.classList.toggle("is-active", p.dataset.category === "all"));
        filterAndSortProducts();
      });
      return;
    }

    grid.innerHTML = list
      .map((p) => {
        const inWish = isInWishlist(p.id);
        const safeId = escapeHtml(p.id);
        const safeName = escapeHtml(p.name);
        const safeImage = escapeHtml(p.image);
        const safeTag = escapeHtml(p.tag);
        const safeCategoryLabel = escapeHtml(p.categoryLabel);
        const safeFabric = escapeHtml(p.fabric);
        return `
        <article class="product-catalog-card" data-product-id="${safeId}">
          <div class="product-media-wrap">
            <img src="${safeImage}" alt="${safeName}" loading="lazy" />
            <span class="product-badge">${safeTag}</span>

            <button 
              class="wishlist-toggle-btn ${inWish ? "is-active" : ""}" 
              type="button" 
              data-wishlist="${safeId}" 
              aria-label="${inWish ? "Remove from wishlist" : "Add to wishlist"}"
              aria-pressed="${inWish}">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="${inWish ? "#D4AF37" : "none"}" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>
              </svg>
            </button>

            <a class="product-quick-view" href="#/product/${encodeURIComponent(p.id)}">
              <span>View Details</span>
              <span aria-hidden="true">↗</span>
            </a>
          </div>

          <div class="product-card-details">
            <span class="card-category-tag">${safeCategoryLabel}</span>
            <h3 class="card-product-title">
              <a href="#/product/${encodeURIComponent(p.id)}">${safeName}</a>
            </h3>
            
            <p class="card-fabric-spec">${safeFabric}</p>

            <div class="card-price-action-row">
              <div class="price-box">
                <strong class="price-val">${formatPrice(p.price)}</strong>
                <small class="price-note">Boutique verified</small>
              </div>

              <button class="button button--primary card-add-bag-btn" type="button" data-add-cart="${safeId}">
                <span>Add to Bag</span>
                <span class="btn-plus" aria-hidden="true">＋</span>
              </button>
            </div>
          </div>
        </article>
      `;
      })
      .join("");
  }

  // Search input handler
  searchInput?.addEventListener("input", (e) => {
    searchQuery = e.target.value;
    filterAndSortProducts();
  });

  // Sort dropdown handler
  sortSelect?.addEventListener("change", (e) => {
    activeSort = e.target.value;
    filterAndSortProducts();
  });

  // Wishlist and Add to Cart event delegation
  grid?.addEventListener("click", async (e) => {
    const addCartBtn = e.target.closest("[data-add-cart]");
    if (addCartBtn) {
      const pid = addCartBtn.dataset.addCart;
      addCartBtn.disabled = true;
      try {
        const res = await addToCart(pid, 1);
        if (res.success) {
          showToast("Saree added to your shopping bag!", "success");
        } else if (res.requireAuth) {
          showToast(res.error, "info");
          window.location.hash = `#/login?returnUrl=${encodeURIComponent(window.location.hash)}`;
        } else {
          showToast(res.error || "Failed to add to bag", "error");
        }
      } finally {
        addCartBtn.disabled = false;
      }
      return;
    }

    const wishBtn = e.target.closest("[data-wishlist]");
    if (wishBtn) {
      const pid = wishBtn.dataset.wishlist;
      wishBtn.disabled = true;
      try {
        const res = await toggleWishlist(pid);
        if (res.success) {
          wishBtn.classList.toggle("is-active", res.added);
          wishBtn.setAttribute("aria-pressed", String(res.added));
          const icon = wishBtn.querySelector("svg");
          if (icon) {
            icon.setAttribute("fill", res.added ? "#D4AF37" : "none");
          }
          showToast(
            res.added ? "Added to your wishlist!" : "Removed from your wishlist",
            "info"
          );
        } else if (res.requireAuth) {
          showToast(res.error, "info");
          window.location.hash = `#/login?returnUrl=${encodeURIComponent(window.location.hash)}`;
        }
      } finally {
        wishBtn.disabled = false;
      }
    }
  });
}
