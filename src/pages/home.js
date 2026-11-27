import { PRODUCTS, formatPrice } from "../data/products.js";
import { apiGet } from "../services/api.js";
import { GOOGLE_REVIEWS, getReviewStats, getVisitorReviews } from "../services/reviews.js";

const PHONE = "+919443118717";
const ADDRESS = "2/3/1, Raja Veethi Road, Omalur VIA, Chinthamaniyur, Tamil Nadu 636455";
const MAPS_EMBED = `https://www.google.com/maps?q=${encodeURIComponent(ADDRESS)}&output=embed`;
const MAPS_URL = `https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(ADDRESS)}`;

export function renderHomePage() {
  const featuredProducts = PRODUCTS.slice(0, 4);
  const reviewStats = getReviewStats();
  const visitorReviews = getVisitorReviews().slice(0, 4);

  return `
    <div class="page-home" id="top">
      <!-- 1. Hero Section -->
      <section class="hero-section" aria-labelledby="hero-title">
        <div class="hero-media" role="img" aria-label="Traditional South Indian silk saree draped elegantly in warm boutique light"></div>
        <div class="hero-overlay"></div>
        
        <div class="hero-content">
          <div class="hero-eyebrow">
            <span class="eyebrow-line"></span>
            <span>A SAREE FOR EVERY CELEBRATION</span>
          </div>
          
          <h1 class="hero-heading" id="hero-title">
            Find the saree<br/>
            that feels <em>like yours.</em>
          </h1>
          
          <p class="hero-lede">
            Pure Kanchipuram silk, artisan-woven handloom, and heartfelt details that stay with you through milestone memories. Discover handpicked treasures at Pugazh Tex.
          </p>

          <div class="hero-cta-group">
            <a class="button button--primary hero-shop-btn" href="#/collections">
              <span>Shop Collections</span>
              <span class="btn-arrow" aria-hidden="true">↗</span>
            </a>
            <a class="button button--secondary hero-visit-btn" href="#/contact">
              <span>Visit Boutique</span>
              <span class="btn-arrow" aria-hidden="true">↓</span>
            </a>
          </div>

          <div class="hero-features-strip">
            <div class="hero-feat-item">
              <span class="feat-icon">✳</span>
              <span>100% Silk Mark Assured</span>
            </div>
            <div class="hero-feat-item">
              <span class="feat-icon">✳</span>
              <span>Direct Handloom Weavers</span>
            </div>
            <div class="hero-feat-item">
              <span class="feat-icon">✳</span>
              <span>Boutique Hospitality</span>
            </div>
          </div>
        </div>

        <!-- Floating Google Rating Medallion -->
        <a class="hero-rating-badge" href="#/reviews" aria-label="Rated 4.9 out of 5 from 209 verified Google reviews">
          <div class="rating-stars-gold">★★★★★</div>
          <strong class="rating-number">4.9 <i>/ 5</i></strong>
          <small class="rating-count">209 Google reviews</small>
        </a>
      </section>

      <!-- 2. Boutique Introduction & Brand Story -->
      <section class="intro-section" id="story">
        <div class="intro-saree-bg" aria-hidden="true">
          <img src="/images/pugazh-emerald-mango-zari.jpg" alt="" loading="lazy" />
        </div>
        <div class="container intro-container">
          <div class="intro-stamp" aria-hidden="true">
            <span class="stamp-icon">✳</span>
            <small>WITH LOVE<br/>IN TAMIL NADU</small>
          </div>

          <div class="section-tag">
            <span class="tag-spark">✳</span>
            <span>A WARM WELCOME FROM PUGAZH TEX</span>
          </div>

          <h2 class="section-title">
            Good sarees.<br/>
            <em>Even better</em> feeling.
          </h2>

          <p class="intro-copy">
            Some shopping takes time — and that is a lovely thing. At Pugazh Tex, you are never rushed. Browse at your own pace, feel the authentic weight of pure mulberry silk, try an unexpected colour contrast, and let our patient team help you find the drape that makes you smile.
          </p>

          <div class="intro-actions">
            <a class="link-underlined" href="#/about">
              <span>Get to know our way</span>
              <span aria-hidden="true">↗</span>
            </a>
          </div>
        </div>
      </section>

      <!-- 3. Featured Saree Collections Preview -->
      <section class="collections-preview-section" id="collections-preview">
        <div class="container">
          <div class="section-header-row">
            <div>
              <div class="section-tag">
                <span class="tag-spark">✳</span>
                <span>CURATED WEAVES</span>
              </div>
              <h2 class="section-title">A collection for <em>every kind of day.</em></h2>
            </div>
            <div class="section-header-aside">
              <p>From sacred muhurtham mornings to easy festive gatherings, every fold tells a story.</p>
              <a class="button button--outline-burgundy" href="#/collections">
                <span>View All Collections</span>
                <span aria-hidden="true">↗</span>
              </a>
            </div>
          </div>

          <!-- Category Quick Cards -->
          <div class="category-cards-grid">
            <a class="category-card" href="#/collections?category=silk">
              <div class="category-card-media">
                <img src="/images/pugazh-royal-blue-copper-zari.jpg" alt="Pure Silk Sarees" loading="lazy" />
                <span class="cat-pill">01 / HEIRLOOM</span>
              </div>
              <div class="category-card-body">
                <h3>Pure Silk</h3>
                <p>Pure Kanchipuram mulberry silk with intricate gold zari brocades.</p>
                <span class="cat-link">Explore Silk ↗</span>
              </div>
            </a>

            <a class="category-card" href="#/collections?category=handloom">
              <div class="category-card-media">
                <img src="/images/collection-handloom.jpg" alt="Handloom Sarees" loading="lazy" />
                <span class="cat-pill">02 / ARTISAN</span>
              </div>
              <div class="category-card-body">
                <h3>Handloom</h3>
                <p>Breathable cotton-silks and textured weaves from village craft looms.</p>
                <span class="cat-link">Explore Handloom ↗</span>
              </div>
            </a>

            <a class="category-card" href="#/collections?category=trending">
              <div class="category-card-media">
                <img src="/images/collection-trending.webp" alt="Trending Sarees" loading="lazy" />
                <span class="cat-pill">03 / CONTEMPORARY</span>
              </div>
              <div class="category-card-body">
                <h3>Trending Now</h3>
                <p>Fresh pastel palettes, tissue sheers, and lightweight festive drapes.</p>
                <span class="cat-link">Explore Trending ↗</span>
              </div>
            </a>

            <a class="category-card" href="#/collections?category=wedding">
              <div class="category-card-media">
                <img src="/images/pugazh-olive-crimson-brocade.jpg" alt="Wedding Saree Edit" loading="lazy" />
                <span class="cat-pill">04 / BRIDAL</span>
              </div>
              <div class="category-card-body">
                <h3>Wedding Edit</h3>
                <p>Grand bridal muhurtham silks and rich korvai temple borders.</p>
                <span class="cat-link">Explore Wedding ↗</span>
              </div>
            </a>
          </div>

          <!-- Featured Products Grid Preview -->
          <div class="featured-products-wrap">
            <div class="featured-products-heading">
              <h3>Featured Picks This Week</h3>
              <p>Hand-selected by our master weavers</p>
            </div>
            
            <div class="product-grid" id="featured-products-grid">
              ${featuredProducts.map((p) => renderProductCard(p)).join("")}
            </div>
          </div>
        </div>
      </section>

      <!-- 4. Why Choose Pugazh Tex -->
      <section class="why-us-section">
        <div class="container">
          <div class="why-us-grid">
            <div class="why-us-media">
              <img src="/images/hero-banner.jpg" alt="Pugazh Tex boutique interior" loading="lazy" />
              <div class="media-zari-frame" aria-hidden="true"></div>
              <div class="media-caption-badge">
                <strong>Chinthamaniyur Heritage</strong>
                <small>Women-Owned Since Inception</small>
              </div>
            </div>

            <div class="why-us-content">
              <div class="section-tag section-tag--light">
                <span class="tag-spark">✳</span>
                <span>THE PUGAZH TEX PROMISE</span>
              </div>
              
              <h2 class="why-us-title">
                Your visit,<br/>
                <em>your own pace.</em>
              </h2>

              <p class="why-us-copy">
                Finding the right saree is a memory in itself. We believe in an unhurried, gentle boutique environment where questions are welcomed, fabrics can be felt in natural light, and prices are always approachable and honest.
              </p>

              <div class="pillars-list">
                <div class="pillar-item">
                  <span class="pillar-num">01</span>
                  <div>
                    <h4>Direct Loom Sourcing</h4>
                    <p>We work directly with master weaver families in Tamil Nadu, eliminating middlemen markups.</p>
                  </div>
                </div>

                <div class="pillar-item">
                  <span class="pillar-num">02</span>
                  <div>
                    <h4>Patient Draping Help</h4>
                    <p>Our experienced women-led team gladly assists with matching, pleating, and colour pairing.</p>
                  </div>
                </div>

                <div class="pillar-item">
                  <span class="pillar-num">03</span>
                  <div>
                    <h4>Silk Mark Certified</h4>
                    <p>Every pure silk saree undergoes rigorous purity inspection for zari and mulberry threads.</p>
                  </div>
                </div>
              </div>

              <div class="why-us-footer">
                <a class="button button--gold" href="#/collections">
                  <span>Explore Our Sarees</span>
                  <span aria-hidden="true">↗</span>
                </a>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 5. Store Services -->
      <section class="services-section">
        <div class="container">
          <div class="section-header-center">
            <div class="section-tag">
              <span class="tag-spark">✳</span>
              <span>HERE FOR WHAT YOU NEED</span>
            </div>
            <h2 class="section-title">A little easier, <em>every which way.</em></h2>
            <p class="section-subtitle">However you love to shop, our boutique is equipped to serve you seamlessly.</p>
          </div>

          <div class="services-grid">
            <div class="service-box">
              <div class="service-icon-circle">⌂</div>
              <h3>Browse In Person</h3>
              <p>Experience the sheen, tactile drape, and authentic silk texture in our welcoming showroom.</p>
            </div>

            <div class="service-box">
              <div class="service-icon-circle">◉</div>
              <h3>In-Store Pickup</h3>
              <p>Reserve online or by phone, then inspect and collect your favourites in person at your convenience.</p>
            </div>

            <div class="service-box">
              <div class="service-icon-circle">↗</div>
              <h3>Doorstep Delivery</h3>
              <p>Safe and insured courier delivery across Tamil Nadu and all Indian states with tracking.</p>
            </div>

            <div class="service-box">
              <div class="service-icon-circle">✳</div>
              <h3>Personal Styling</h3>
              <p>Bridal party draping consultations, matching blouse coordination, and festive trousseau curation.</p>
            </div>
          </div>
        </div>
      </section>

      <!-- 6. Customer Testimonials & Reviews -->
      <section class="reviews-section" id="reviews">
        <div class="container">
          <div class="reviews-top-bar">
            <div>
              <div class="section-tag">
                <span class="tag-spark">✳</span>
                <span>VERIFIED CUSTOMER EXPERIENCES</span>
              </div>
              <h2 class="section-title">Kind words, <em>from lovely people.</em></h2>
            </div>
            
            <div class="google-score-box">
              <div class="stars-gold">★★★★★</div>
              <strong class="score-num">4.9</strong>
              <span>out of 5 · Google Reviews</span>
              <small>Based on 209 customer ratings</small>
            </div>
          </div>

          <!-- Carousel Stage -->
          <div class="reviews-carousel-stage" id="google-reviews-carousel">
            <div class="review-quote-mark" aria-hidden="true">“</div>
            <div class="review-slide" id="review-slide-target">
              <!-- Populated by JS -->
            </div>
            
            <div class="carousel-nav-row">
              <div class="carousel-dots" id="carousel-dots-target"></div>
              <span class="carousel-counter" id="carousel-counter-target">01 / 04</span>
              <div class="carousel-arrow-btns">
                <button class="carousel-btn prev" id="rev-prev-btn" type="button" aria-label="Previous review">←</button>
                <button class="carousel-btn next" id="rev-next-btn" type="button" aria-label="Next review">→</button>
              </div>
            </div>
          </div>

          <!-- Quick link to view all reviews or submit -->
          <div class="reviews-footer-link">
            <a class="button button--secondary" href="#/reviews">
              <span>Read All Community Reviews &amp; Submit Yours</span>
              <span aria-hidden="true">↗</span>
            </a>
          </div>
        </div>
      </section>

      <!-- 7. Boutique Location & Contact -->
      <section class="visit-section" id="visit">
        <div class="container">
          <div class="visit-grid">
            <div class="visit-info-card">
              <div class="section-tag">
                <span class="tag-spark">✳</span>
                <span>OUR DOOR IS ALWAYS OPEN</span>
              </div>
              <h2 class="section-title">Come find us <em>in Chinthamaniyur.</em></h2>
              <p class="visit-lead">A lovely saree is even more special when you find it in person. We would cherish the opportunity to welcome you.</p>

              <div class="visit-details-list">
                <div class="visit-detail-row">
                  <span class="detail-icon-circle">⌖</span>
                  <div>
                    <strong>Boutique Address</strong>
                    <p>${ADDRESS}</p>
                  </div>
                </div>

                <div class="visit-detail-row">
                  <span class="detail-icon-circle">↗</span>
                  <div>
                    <strong>Direct Store Call</strong>
                    <p><a href="tel:${PHONE}">+91 94431 18717</a></p>
                  </div>
                </div>

                <div class="visit-detail-row">
                  <span class="detail-icon-circle">⏱</span>
                  <div>
                    <strong>Store Timings</strong>
                    <p>Monday to Sunday: 9:30 AM – 9:00 PM</p>
                  </div>
                </div>
              </div>

              <div class="visit-action-buttons">
                <a class="button button--primary" href="${MAPS_URL}" target="_blank" rel="noopener noreferrer">
                  <span>Get Directions</span> <span>↗</span>
                </a>
                <a class="button button--secondary" href="tel:${PHONE}">
                  <span>Call Store</span> <span>↗</span>
                </a>
              </div>
            </div>

            <!-- Embedded Google Map -->
            <div class="visit-map-container">
              <iframe
                title="Pugazh Tex location in Chinthamaniyur, Tamil Nadu"
                src="${MAPS_EMBED}"
                loading="lazy"
                referrerpolicy="no-referrer-when-downgrade"
                allowfullscreen>
              </iframe>
              <a class="map-floating-pin" href="${MAPS_URL}" target="_blank" rel="noopener noreferrer">
                <span class="pin-icon">⌖</span>
                <div>
                  <strong>Pugazh Tex Saree Boutique</strong>
                  <small>Tap for GPS Navigation ↗</small>
                </div>
              </a>
            </div>
          </div>
        </div>
      </section>
    </div>
  `;
}

function renderProductCard(p) {
  return `
    <article class="product-card" data-product-id="${p.id}">
      <div class="product-card-media">
        <img src="${p.image}" alt="${p.name}" loading="lazy" />
        <span class="product-tag">${p.tag}</span>
        <a class="product-view-btn" href="#/product/${p.id}" aria-label="View details of ${p.name}">
          <span>View Details</span>
          <span aria-hidden="true">↗</span>
        </a>
      </div>
      <div class="product-card-body">
        <span class="product-cat-label">${p.categoryLabel}</span>
        <h3 class="product-title">
          <a href="#/product/${p.id}">${p.name}</a>
        </h3>
        <div class="product-price-row">
          <strong class="product-price">${formatPrice(p.price)}</strong>
          <span class="product-stock-pill">In Boutique</span>
        </div>
      </div>
    </article>
  `;
}

export function initHomeEvents() {
  // Static catalogue ids can differ from the database; show live products so add-to-bag always resolves.
  apiGet("/api/products")
    .then((live) => {
      const grid = document.getElementById("featured-products-grid");
      if (grid && Array.isArray(live) && live.length) {
        grid.innerHTML = live
          .slice(0, 4)
          .map((p) => renderProductCard({ tag: "BOUTIQUE EDIT", categoryLabel: "Boutique Saree", ...p, price: Number(p.price || 0) }))
          .join("");
      }
    })
    .catch(() => {});

  // Initialize reviews carousel
  let currentIndex = 0;
  const slideTarget = document.getElementById("review-slide-target");
  const dotsTarget = document.getElementById("carousel-dots-target");
  const counterTarget = document.getElementById("carousel-counter-target");
  const prevBtn = document.getElementById("rev-prev-btn");
  const nextBtn = document.getElementById("rev-next-btn");

  if (!slideTarget || !GOOGLE_REVIEWS.length) return;

  function renderSlide(index) {
    const rev = GOOGLE_REVIEWS[index];
    slideTarget.innerHTML = `
      <div class="review-stars-row">★★★★★ <span class="verified-badge">✓ Google Verified</span></div>
      <blockquote class="review-quote-text">“${rev.quote}”</blockquote>
      <div class="review-author-row">
        <span class="review-avatar-char">${rev.name.charAt(0)}</span>
        <div>
          <strong class="author-name">${rev.name}</strong>
          <small class="author-context">${rev.context}</small>
        </div>
      </div>
    `;

    if (counterTarget) {
      counterTarget.textContent = `${String(index + 1).padStart(2, "0")} / ${String(GOOGLE_REVIEWS.length).padStart(2, "0")}`;
    }

    if (dotsTarget) {
      dotsTarget.innerHTML = GOOGLE_REVIEWS.map((_, i) => `
        <button class="dot-btn ${i === index ? "is-active" : ""}" type="button" data-index="${i}" aria-label="Review ${i + 1}"></button>
      `).join("");
    }
  }

  function nextSlide() {
    currentIndex = (currentIndex + 1) % GOOGLE_REVIEWS.length;
    renderSlide(currentIndex);
  }

  function prevSlide() {
    currentIndex = (currentIndex - 1 + GOOGLE_REVIEWS.length) % GOOGLE_REVIEWS.length;
    renderSlide(currentIndex);
  }

  prevBtn?.addEventListener("click", prevSlide);
  nextBtn?.addEventListener("click", nextSlide);

  dotsTarget?.addEventListener("click", (e) => {
    const dot = e.target.closest("[data-index]");
    if (dot) {
      currentIndex = Number(dot.dataset.index);
      renderSlide(currentIndex);
    }
  });

  renderSlide(0);
}
