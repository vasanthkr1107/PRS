const PHONE = "+919443118717";
const ADDRESS = "2/3/1, Raja Veethi Road, Omalur VIA, Chinthamaniyur, Tamil Nadu 636455";
const MAPS_URL = `https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(ADDRESS)}`;

export function renderFooter() {
  return `
    <footer class="site-footer">
      <div class="footer-top-strip">
        <div class="footer-grid">
          <!-- Col 1: Brand Essence -->
          <div class="footer-col footer-col--brand">
            <a class="brand-lockup brand-lockup--footer" href="#/" aria-label="Pugazh Tex Home">
              <span class="brand-medallion brand-medallion--gold" aria-hidden="true">
                <span></span><span></span><span></span><i></i>
              </span>
              <div class="brand-text">
                <strong class="brand-title">PUGAZH TEX</strong>
                <small class="brand-tagline">SAREES TO TREASURE</small>
              </div>
            </a>
            <p class="footer-lede">
              A women-owned saree boutique in Chinthamaniyur, dedicated to heirloom South Indian silk, patient customer care, and authentic handloom craft.
            </p>
            <div class="footer-badge-pill">
              <span class="badge-spark">✳</span>
              <span>Women-Owned Heritage Boutique · Tamil Nadu</span>
            </div>
          </div>

          <!-- Col 2: Collections -->
          <div class="footer-col">
            <h4 class="footer-heading">Collections</h4>
            <ul class="footer-list">
              <li><a href="#/collections?category=silk">Pure Silk Sarees</a></li>
              <li><a href="#/collections?category=handloom">Handloom Weaves</a></li>
              <li><a href="#/collections?category=trending">Trending Festive</a></li>
              <li><a href="#/collections?category=wedding">Bridal Wedding Edit</a></li>
              <li><a href="#/collections">All Sarees Catalog</a></li>
            </ul>
          </div>

          <!-- Col 3: Boutique Care -->
          <div class="footer-col">
            <h4 class="footer-heading">Boutique &amp; Care</h4>
            <ul class="footer-list">
              <li><a href="#/about">About Our Boutique</a></li>
              <li><a href="#/story">Our Loom Heritage</a></li>
              <li><a href="#/reviews">Customer Reviews (4.9★)</a></li>
              <li><a href="#/account?tab=orders">Track Orders</a></li>
              <li><a href="#/contact">Store Directions &amp; Hours</a></li>
            </ul>
          </div>

          <!-- Col 4: Visit & Contact -->
          <div class="footer-col footer-col--contact">
            <h4 class="footer-heading">Visit Our Store</h4>
            <address class="footer-address">
              <p>2/3/1, Raja Veethi Road, Omalur VIA, Chinthamaniyur, Tamil Nadu 636455</p>
              <div class="footer-hours">
                <strong>Hours:</strong> Mon – Sun: 9:30 AM – 9:00 PM
              </div>
            </address>
            <div class="footer-cta-group">
              <a class="button button--gold footer-cta-btn" href="tel:${PHONE}">
                <span>Call Store</span> <span>↗</span>
              </a>
              <a class="footer-map-link" href="${MAPS_URL}" target="_blank" rel="noopener noreferrer">
                <span>⌖</span> Open Google Directions
              </a>
            </div>
          </div>
        </div>
      </div>

      <div class="footer-bottom-bar">
        <p>&copy; ${new Date().getFullYear()} Pugazh Tex Saree Boutique. Sarees to treasure, service to remember.</p>
        <div class="footer-bottom-links">
          <span>Silk Mark Assured</span>
          <span class="divider">·</span>
          <span>Chinthamaniyur, Tamil Nadu</span>
          <span class="divider">·</span>
          <a class="footer-scroll-top" href="#top" aria-label="Back to top">Back to Top ↑</a>
        </div>
      </div>
    </footer>
  `;
}
