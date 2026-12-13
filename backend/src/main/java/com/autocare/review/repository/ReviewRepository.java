package com.autocare.review.repository;

import com.autocare.review.model.Review;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReviewRepository extends MongoRepository<Review, String> {

    List<Review> findAllByOrderByReviewDateDesc();

    boolean existsByJobCardId(String jobCardId);
}
