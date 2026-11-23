package com.pugazhtex.service;

import com.pugazhtex.dto.ReviewDto.*;
import com.pugazhtex.model.Review;
import com.pugazhtex.model.User;
import com.pugazhtex.repository.ReviewRepository;
import com.pugazhtex.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    public ReviewService(ReviewRepository reviewRepository, UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
    }

    public List<ReviewResponse> getAllReviews() {
        return reviewRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(ReviewResponse::new)
                .collect(Collectors.toList());
    }

    @Transactional
    public ReviewResponse addReview(Long userId, CreateReviewRequest req) {
        User user = null;
        if (userId != null) {
            user = userRepository.findById(userId).orElse(null);
        }

        Review review = new Review(
                user,
                req.getAuthorName().trim(),
                req.getRating(),
                req.getComment().trim()
        );

        Review saved = reviewRepository.save(review);
        return new ReviewResponse(saved);
    }
}
