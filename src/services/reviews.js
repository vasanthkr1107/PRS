import { apiGet, apiPost } from "./api.js";

export const GOOGLE_REVIEWS = [
  {
    quote: "I visited Pugazh Tex for my wedding shopping. They provided exceptional, patient customer care and had an expansive, gorgeous silk collection at affordable boutique prices.",
    name: "Ranga Vishweshwar",
    context: "Wedding shopping in Chinthamaniyur",
    rating: 5,
    verified: true
  },
  {
    quote: "The silk quality is top-notch. The staff went above and beyond to help me drape and choose the perfect color combinations. Highly recommend for anyone looking for authentic South Indian sarees.",
    name: "Pra Kas",
    context: "Pure Silk enthusiast",
    rating: 5,
    verified: true
  },
  {
    quote: "Really good handloom collection and hospitable staff. We checked out multiple other shops on the main highway, but we happily came back to Pugazh Tex for our family function drapes.",
    name: "Swathi Muralidharan",
    context: "Festive family shopping",
    rating: 5,
    verified: true
  },
  {
    quote: "Their pure silk saree color combinations are unmatched, and the team treats you like family. Friendly, polite, and no pressure to rush.",
    name: "Reshma Namakkal",
    context: "Bridal trousseau visit",
    rating: 5,
    verified: true
  }
];

let cachedVisitorReviews = [
  {
    authorName: "Ranga Vishweshwar",
    rating: 5,
    comment: "Best collection in Chinthamaniyur. Saree design and pure silk material are extraordinary. Hospitality is patient and warm.",
    createdAt: "2026-11-10T10:00:00Z"
  },
  {
    authorName: "Pra Kas",
    rating: 5,
    comment: "Super service and good approach. They took the time to show multiple contrast pallus without rushing us.",
    createdAt: "2026-11-12T14:30:00Z"
  },
  {
    authorName: "Swathi Muralidharan",
    rating: 5,
    comment: "Found the perfect muhurtham silk saree for my wedding. The Korvai border and pure tested zari are top notch.",
    createdAt: "2026-11-14T09:15:00Z"
  },
  {
    authorName: "Reshma Namakkal",
    rating: 5,
    comment: "Women-owned boutique with honest weavers pricing. Best shopping experience in Salem district.",
    createdAt: "2026-11-15T16:45:00Z"
  }
];

export async function fetchVisitorReviews() {
  try {
    const res = await apiGet("/api/reviews");
    if (Array.isArray(res) && res.length > 0) {
      cachedVisitorReviews = res;
      return cachedVisitorReviews;
    }
  } catch (err) {
    console.error("fetchVisitorReviews error:", err);
  }
  return cachedVisitorReviews;
}

export function getVisitorReviews() {
  return cachedVisitorReviews;
}

export async function addVisitorReview({ name, rating, text }) {
  const trimmedName = String(name || "").trim();
  const trimmedText = String(text || "").trim();
  const numRating = Number(rating) || 5;

  if (trimmedName.length < 2) {
    return { success: false, error: "Please enter your name." };
  }
  if (!trimmedText) {
    return { success: false, error: "Please write your review feedback." };
  }

  try {
    const res = await apiPost("/api/reviews", {
      authorName: trimmedName,
      rating: numRating,
      comment: trimmedText
    });
    await fetchVisitorReviews();
    return { success: true, review: res };
  } catch (err) {
    return { success: false, error: err.message || "Failed to submit review" };
  }
}

export function getReviewStats() {
  const reviews = getVisitorReviews();
  const total = reviews.length;
  if (total === 0) {
    return { count: 0, average: 5.0, distribution: { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 } };
  }
  const sum = reviews.reduce((acc, r) => acc + (r.rating || 5), 0);
  const avg = Number((sum / total).toFixed(1));
  const distribution = { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
  reviews.forEach((r) => {
    const score = Math.min(5, Math.max(1, Math.round(r.rating || 5)));
    distribution[score] = (distribution[score] || 0) + 1;
  });
  return { count: total, average: avg, distribution };
}

// Initial fetch if browser
if (typeof window !== "undefined") {
  fetchVisitorReviews();
}
