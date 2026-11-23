package com.pugazhtex.dto;

import com.pugazhtex.model.Review;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public class ReviewDto {

    public static class CreateReviewRequest {
        @NotBlank(message = "Author name is required")
        private String authorName;

        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be at least 1")
        @Max(value = 5, message = "Rating cannot exceed 5")
        private Integer rating;

        @NotBlank(message = "Review comment is required")
        private String comment;

        public String getAuthorName() { return authorName; }
        public void setAuthorName(String authorName) { this.authorName = authorName; }

        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }

        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }
    }

    public static class ReviewResponse {
        private Long id;
        private String authorName;
        private Integer rating;
        private String comment;
        private Boolean isVerified;
        private LocalDateTime createdAt;

        public ReviewResponse() {}

        public ReviewResponse(Review r) {
            this.id = r.getId();
            this.authorName = r.getAuthorName();
            this.rating = r.getRating();
            this.comment = r.getComment();
            this.isVerified = r.getIsVerified();
            this.createdAt = r.getCreatedAt();
        }

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getAuthorName() { return authorName; }
        public void setAuthorName(String authorName) { this.authorName = authorName; }

        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }

        public String getComment() { return comment; }
        public void setComment(String comment) { this.comment = comment; }

        public Boolean getIsVerified() { return isVerified; }
        public void setIsVerified(Boolean isVerified) { this.isVerified = isVerified; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
