package com.pugazhtex.controller;

import com.pugazhtex.dto.ReviewDto.*;
import com.pugazhtex.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public ResponseEntity<List<ReviewResponse>> getAllReviews() {
        return ResponseEntity.ok(reviewService.getAllReviews());
    }

    @PostMapping
    public ResponseEntity<ReviewResponse> addReview(
            HttpServletRequest request,
            @Valid @RequestBody CreateReviewRequest req) {
        Long userId = (Long) request.getAttribute("authenticatedUserId");
        return ResponseEntity.ok(reviewService.addReview(userId, req));
    }
}
