import { GOOGLE_REVIEWS, getVisitorReviews, addVisitorReview, getReviewStats } from "../services/reviews.js";
import { showToast } from "../components/toast.js";
import { escapeHtml } from "../utils/escapeHtml.js";

const PHONE = "+919443118717";
const ADDRESS = "2/3/1, Raja Veethi Road, Omalur VIA, Chinthamaniyur, Tamil Nadu 636455";
const MAPS_EMBED = `https://www.google.com/maps?q=${encodeURIComponent(ADDRESS)}&output=embed`;
const MAPS_URL = `https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(ADDRESS)}`;

export function renderAboutPage() {
  return `
    <div class="page-info" id="top">
      <div class="info-hero">
        <div class="container">
          <div class="section-tag section-tag--light">
            <span class="tag-spark">✳</span>
            <span>ABOUT PUGAZH TEX</span>
          </div>
          <h1 class="info-hero-title">Sarees to treasure, service to remember.</h1>
          <p class="info-hero-sub">A women-owned saree boutique in Chinthamaniyur rooted in traditional South Indian craft and honest hospitality.</p>
        </div>
      </div>

      <div class="container info-body-container">
        <div class="info-grid-2">
          <div class="info-copy-block">
            <h2>Our Boutique Heritage</h2>
            <p>
              Founded with a passion for preserving authentic South Indian weaves, Pugazh Tex was established to give families a warm, unhurried space to choose sarees for their most treasured occasions. Located on Raja Veethi Road in Chinthamaniyur, our showroom has grown through heartfelt word-of-mouth recommendations.
            </p>
            <p>
              We believe every saree is an heirloom. Whether it is a bride choosing her auspicious muhurtham pattu or someone selecting an everyday handloom cotton-silk, we treat every customer with the same patience and warmth.
            </p>

            <h3>The Women-Owned Difference</h3>
            <p>
              As a women-owned enterprise, we intimately understand what makes a saree comfortable to drape, flattering under celebration lights, and durable across generations. Our team assists customers patiently—trying multiple pallu styles, matching blouse fabrics, and helping discover combinations you might never have thought of.
            </p>
          </div>

          <div class="info-media-block">
            <img src="/images/hero-banner.jpg" alt="Pugazh Tex boutique showroom" />
            <div class="info-stat-card">
              <strong>4.9 ★ Rated</strong>
              <small>209+ Verified Google Reviews</small>
            </div>
          </div>
        </div>

        <div class="info-values-strip">
          <div class="val-card">
            <span class="val-icon">✳</span>
            <h4>Direct Weaver Sourcing</h4>
            <p>We work directly with Tamil Nadu handloom cooperatives and master weavers to ensure authentic quality and fair pricing.</p>
          </div>
          <div class="val-card">
            <span class="val-icon">✳</span>
            <h4>Silk Mark Purity</h4>
            <p>Every pure silk saree is tested and certified for authentic mulberry silk and tested gold zari borders.</p>
          </div>
          <div class="val-card">
            <span class="val-icon">✳</span>
            <h4>No Pressure Hospitality</h4>
            <p>Take your time, drink a glass of water, and drape as many sarees as you desire. We are here to help, never to rush.</p>
          </div>
        </div>
      </div>
    </div>
  `;
}

export function renderStoryPage() {
  return `
    <div class="page-info" id="top">
      <div class="info-hero">
        <div class="container">
          <div class="section-tag section-tag--light">
            <span class="tag-spark">✳</span>
            <span>OUR LOOM HERITAGE</span>
          </div>
          <h1 class="info-hero-title">From the Master Loom to Your Milestone</h1>
          <p class="info-hero-sub">The sacred craft of South Indian weaving, Korvai borders, and heirloom Zari artistry.</p>
        </div>
      </div>

      <div class="container info-body-container">
        <div class="story-article">
          <div class="story-chapter">
            <h2>The Art of the Korvai Border</h2>
            <p>
              In traditional South Indian silk weaving, Korvai is a revered interlocking technique where the body and the border are woven independently and joined together with intricate shuttle work. This requires two weavers seated side by side, synchronizing every beat of the pit loom. The result is a bold, seamless contrast border with unmatched durability.
            </p>
          </div>

          <!-- Authentic Master Weaves Showcase -->
          <div class="story-visual-strip" style="display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 1.5rem; margin: 2rem 0;">
            <div class="story-img-card" style="background: var(--white); border: 1px solid var(--champagne-dark); border-radius: var(--radius-md); overflow: hidden; box-shadow: var(--shadow-sm);">
              <img src="/images/pugazh-royal-blue-copper-zari.jpg" alt="Pugazh Tex Royal Blue &amp; Copper Zari Silk" style="width: 100%; height: 220px; object-fit: cover;" loading="lazy" />
              <div style="padding: 1.1rem;">
                <span style="display: inline-block; font-size: 0.72rem; font-weight: 700; color: var(--gold-dark); text-transform: uppercase; letter-spacing: 0.08em; margin-bottom: 0.35rem;">Showroom Exclusive</span>
                <strong style="display: block; font-family: var(--font-serif); color: var(--burgundy); font-size: 1.05rem; margin-bottom: 0.25rem;">Royal Blue &amp; Copper Zari Silk</strong>
                <p style="color: var(--brown-muted); font-size: 0.88rem; margin: 0; line-height: 1.45;">Pure mulberry silk with intricate tested copper zari vines and diamond brocade pallu.</p>
              </div>
            </div>

            <div class="story-img-card" style="background: var(--white); border: 1px solid var(--champagne-dark); border-radius: var(--radius-md); overflow: hidden; box-shadow: var(--shadow-sm);">
              <img src="/images/pugazh-olive-crimson-brocade.jpg" alt="Pugazh Tex Olive Gold &amp; Crimson Bridal Silk" style="width: 100%; height: 220px; object-fit: cover;" loading="lazy" />
              <div style="padding: 1.1rem;">
                <span style="display: inline-block; font-size: 0.72rem; font-weight: 700; color: var(--gold-dark); text-transform: uppercase; letter-spacing: 0.08em; margin-bottom: 0.35rem;">Bridal Signature</span>
                <strong style="display: block; font-family: var(--font-serif); color: var(--burgundy); font-size: 1.05rem; margin-bottom: 0.25rem;">Olive Gold &amp; Crimson Korvai</strong>
                <p style="color: var(--brown-muted); font-size: 0.88rem; margin: 0; line-height: 1.45;">Heirloom 3-ply bridal pattu with dual-tone contrast and auspicious temple borders.</p>
              </div>
            </div>

            <div class="story-img-card" style="background: var(--white); border: 1px solid var(--champagne-dark); border-radius: var(--radius-md); overflow: hidden; box-shadow: var(--shadow-sm);">
              <img src="/images/pugazh-emerald-mango-zari.jpg" alt="Pugazh Tex Emerald Green Mango Zari Silk" style="width: 100%; height: 220px; object-fit: cover;" loading="lazy" />
              <div style="padding: 1.1rem;">
                <span style="display: inline-block; font-size: 0.72rem; font-weight: 700; color: var(--gold-dark); text-transform: uppercase; letter-spacing: 0.08em; margin-bottom: 0.35rem;">Heritage Masterpiece</span>
                <strong style="display: block; font-family: var(--font-serif); color: var(--burgundy); font-size: 1.05rem; margin-bottom: 0.25rem;">Emerald Green Mango Zari</strong>
                <p style="color: var(--brown-muted); font-size: 0.88rem; margin: 0; line-height: 1.45;">Traditional temple manga buttas with grand Annapakshi pallu and gold scallop edging.</p>
              </div>
            </div>
          </div>

          <div class="story-chapter">
            <h2>Tested Gold Zari &amp; Sacred Motifs</h2>
            <p>
              Our pure silk collection showcases motifs inspired by ancient temple architecture: the <em>Mayil</em> (peacock symbolising beauty), <em>Annapakshi</em> (divine bird of grace), <em>Rudraksha</em> (sacred bead), and <em>Vairaoosi</em> (delicate diamond needle stripes). Woven with genuine gold tested zari, these motifs reflect rich lustre that endures for decades.
            </p>
          </div>

          <div class="story-chapter">
            <h2>Handloom Cotton &amp; Climate Comfort</h2>
            <p>
              Alongside our bridal silks, we curate handloom sarees from Chettinad, Mangalagiri, and Chanderi. Woven with combed cotton and breathable silk blends, these drapes are designed for the tropical South Indian climate—offering graceful fall, effortless breathability, and rich earthy dyes.
            </p>
          </div>
        </div>

        <div class="story-cta-box">
          <h3>Experience these weaves in person</h3>
          <p>Visit our Chinthamaniyur boutique to feel the texture, drape, and lustre in natural daylight.</p>
          <a class="button button--primary" href="#/collections">Explore Collections ↗</a>
        </div>
      </div>
    </div>
  `;
}

export function renderReviewsPage() {
  const visitorReviews = getVisitorReviews();
  const stats = getReviewStats();

  return `
    <div class="page-info" id="top">
      <div class="info-hero">
        <div class="container">
          <div class="section-tag section-tag--light">
            <span class="tag-spark">✳</span>
            <span>CUSTOMER EXPERIENCES</span>
          </div>
          <h1 class="info-hero-title">Kind words from our treasured patrons</h1>
          <p class="info-hero-sub">Read verified Google reviews and community visitor feedback from families across Tamil Nadu.</p>
        </div>
      </div>

      <div class="container info-body-container">
        <!-- Dual Review Summary Strip -->
        <div class="reviews-dual-summary">
          <div class="summary-box summary-box--google">
            <span class="sum-tag">VERIFIED GOOGLE REVIEWS</span>
            <div class="sum-score-row">
              <strong class="sum-num">4.9</strong>
              <div class="stars-gold">★★★★★</div>
            </div>
            <p>Based on 209 customer reviews left on Google Maps.</p>
          </div>

          <div class="summary-box summary-box--community">
            <span class="sum-tag">WEBSITE COMMUNITY FEEDBACK</span>
            <div class="sum-score-row">
              <strong class="sum-num" id="site-avg-display">${stats.average ? stats.average.toFixed(1) : "5.0"}</strong>
              <div class="stars-gold" id="site-stars-display">★★★★★</div>
            </div>
            <p id="site-count-display">${stats.count} community reviews submitted by website visitors.</p>
          </div>
        </div>

        <!-- Section 1: Verified Google Reviews -->
        <section class="info-reviews-section">
          <h2 class="section-subtitle-heading">Verified Google Customer Testimonials</h2>
          <div class="google-reviews-grid">
            ${GOOGLE_REVIEWS.map(
              (r) => `
              <div class="google-rev-card">
                <div class="rev-stars">★★★★★ <span class="badge-verified">✓ Google Verified</span></div>
                <blockquote class="rev-quote">“${escapeHtml(r.quote)}”</blockquote>
                <div class="rev-meta">
                  <span class="rev-avatar">${escapeHtml((r.name || "C").charAt(0))}</span>
                  <div>
                    <strong>${escapeHtml(r.name)}</strong>
                    <small>${escapeHtml(r.context)}</small>
                  </div>
                </div>
              </div>
            `
            ).join("")}
          </div>
        </section>

        <!-- Section 2: Submit Website Review -->
        <section class="visitor-review-section">
          <div class="visitor-form-card">
            <h3>Share Your Boutique Experience</h3>
            <p>Have you visited Pugazh Tex or ordered sarees from us? Leave a note for other saree lovers.</p>

            <form class="visitor-rev-form" id="site-review-form" novalidate>
              <div class="form-row-2">
                <div class="form-group">
                  <label class="form-label" for="rev-author-name">Your Full Name <span class="req">*</span></label>
                  <input class="form-input" id="rev-author-name" name="name" type="text" required placeholder="e.g. Ananya Meenakshi" />
                </div>

                <div class="form-group">
                  <label class="form-label">Your Rating <span class="req">*</span></label>
                  <div class="star-picker" id="star-picker" role="radiogroup" aria-label="Select star rating">
                    <button class="star-btn is-active" type="button" data-val="1" aria-label="1 star">★</button>
                    <button class="star-btn is-active" type="button" data-val="2" aria-label="2 stars">★</button>
                    <button class="star-btn is-active" type="button" data-val="3" aria-label="3 stars">★</button>
                    <button class="star-btn is-active" type="button" data-val="4" aria-label="4 stars">★</button>
                    <button class="star-btn is-active" type="button" data-val="5" aria-label="5 stars">★</button>
                    <input type="hidden" id="rev-rating-val" value="5" />
                  </div>
                </div>
              </div>

              <div class="form-group">
                <label class="form-label" for="rev-text">Your Review Note <span class="req">*</span></label>
                <textarea class="form-textarea" id="rev-text" name="text" rows="3" required placeholder="Tell us about the fabric quality, colours, staff assistance, or your function experience…"></textarea>
              </div>

              <button class="button button--primary" type="submit">Submit Review ↗</button>
            </form>
          </div>

          <!-- Community Reviews Feed -->
          <div class="community-feed-wrap">
            <h3>Community Visitor Feed</h3>
            <div class="community-reviews-list" id="community-reviews-list">
              ${
                visitorReviews.length === 0
                  ? `<p class="empty-feed-text">Be the first community visitor to leave a review!</p>`
                  : visitorReviews
                      .map((r) => {
                        const rating = Math.max(0, Math.min(5, Number(r.rating) || 0));
                        return `
                    <div class="community-rev-card">
                      <div class="rev-stars">
                        ${"★".repeat(rating)}${"☆".repeat(5 - rating)}
                        <span class="rev-date">${new Date(r.createdAt).toLocaleDateString("en-IN", { dateStyle: "medium" })}</span>
                      </div>
                      <p class="community-rev-quote">“${escapeHtml(r.text)}”</p>
                      <strong>${escapeHtml(r.name)}</strong>
                    </div>
                  `;
                      })
                      .join("")
              }
            </div>
          </div>
        </section>
      </div>
    </div>
  `;
}

export function initReviewsEvents(refreshFn) {
  const picker = document.getElementById("star-picker");
  const ratingInput = document.getElementById("rev-rating-val");
  const form = document.getElementById("site-review-form");

  let currentRating = 5;

  picker?.addEventListener("click", (e) => {
    const btn = e.target.closest("[data-val]");
    if (!btn) return;
    currentRating = Number(btn.dataset.val);
    if (ratingInput) ratingInput.value = String(currentRating);

    picker.querySelectorAll(".star-btn").forEach((star) => {
      const val = Number(star.dataset.val);
      star.classList.toggle("is-active", val <= currentRating);
    });
  });

  form?.addEventListener("submit", (e) => {
    e.preventDefault();
    const name = document.getElementById("rev-author-name")?.value.trim();
    const text = document.getElementById("rev-text")?.value.trim();

    if (!name || name.length < 2) {
      showToast("Please enter your name.", "error");
      return;
    }
    if (!text || text.length < 8) {
      showToast("Please write at least 8 characters in your review note.", "error");
      return;
    }

    const res = addVisitorReview({ name, rating: currentRating, text });
    if (res.success) {
      showToast("Thank you! Your review has been added.", "success");
      form.reset();
      refreshFn?.();
    }
  });
}

export function renderContactPage() {
  return `
    <div class="page-info" id="top">
      <div class="info-hero">
        <div class="container">
          <div class="section-tag section-tag--light">
            <span class="tag-spark">✳</span>
            <span>VISIT &amp; ENQUIRE</span>
          </div>
          <h1 class="info-hero-title">Contact &amp; Showroom Directions</h1>
          <p class="info-hero-sub">Visit us on Raja Veethi Road in Chinthamaniyur, or call our boutique staff directly.</p>
        </div>
      </div>

      <div class="container info-body-container">
        <div class="contact-layout-grid">
          <!-- Left: Contact Details -->
          <div class="contact-details-card">
            <h2>Pugazh Tex Saree Boutique</h2>
            <p class="contact-intro">We warmly welcome brides, families, and saree enthusiasts to visit us in person.</p>

            <div class="contact-items-list">
              <div class="contact-item">
                <span class="ci-icon">⌖</span>
                <div>
                  <strong>Showroom Address</strong>
                  <p>${ADDRESS}</p>
                </div>
              </div>

              <div class="contact-item">
                <span class="ci-icon">↗</span>
                <div>
                  <strong>Direct Store Phone</strong>
                  <p><a href="tel:${PHONE}">+91 94431 18717</a></p>
                  <small>Available 9:30 AM – 9:00 PM every day</small>
                </div>
              </div>

              <div class="contact-item">
                <span class="ci-icon">⏱</span>
                <div>
                  <strong>Showroom Timings</strong>
                  <p>Monday to Sunday: 9:30 AM – 9:00 PM</p>
                  <small>Open on all festival days &amp; Sundays</small>
                </div>
              </div>
            </div>

            <div class="contact-action-group">
              <a class="button button--primary" href="tel:${PHONE}">
                <span>Call Store Now</span>
                <span aria-hidden="true">↗</span>
              </a>
              <a class="button button--secondary" href="${MAPS_URL}" target="_blank" rel="noopener noreferrer">
                <span>Open Google Maps</span>
                <span aria-hidden="true">⌖</span>
              </a>
            </div>
          </div>

          <!-- Right: Interactive Google Maps Frame -->
          <div class="contact-map-frame">
            <iframe
              title="Google Maps Location of Pugazh Tex in Chinthamaniyur"
              src="${MAPS_EMBED}"
              loading="lazy"
              referrerpolicy="no-referrer-when-downgrade"
              allowfullscreen>
            </iframe>
            <div class="contact-map-pin-pill">
              <span class="pin-icon">⌖</span>
              <span>Pugazh Tex · Raja Veethi Road, Chinthamaniyur</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  `;
}
