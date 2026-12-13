package com.autocare.review.service;

import com.autocare.booking.model.BookedServiceItem;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.jobcard.model.JobCard;
import com.autocare.jobcard.model.JobCardStatus;
import com.autocare.jobcard.repository.JobCardRepository;
import com.autocare.review.dto.CreateReviewRequest;
import com.autocare.review.dto.ReviewResponse;
import com.autocare.review.model.Review;
import com.autocare.review.repository.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final JobCardRepository jobCardRepository;

    public ReviewService(ReviewRepository reviewRepository, JobCardRepository jobCardRepository) {
        this.reviewRepository = reviewRepository;
        this.jobCardRepository = jobCardRepository;
    }

    public List<ReviewResponse> listPublicReviews() {
        return reviewRepository.findAllByOrderByReviewDateDesc().stream()
                .map(ReviewResponse::from)
                .toList();
    }

    public List<Map<String, String>> listEligibleCompletedServices(String customerId) {
        return jobCardRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .filter(card -> card.getStatus() == JobCardStatus.COMPLETED)
                .filter(card -> !reviewRepository.existsByJobCardId(card.getId()))
                .map(card -> Map.of(
                        "jobCardId", card.getId(),
                        "jobCardNumber", card.getJobCardNumber(),
                        "vehicleSummary", card.getVehicleYear() + " " + card.getVehicleBrand() + " " + card.getVehicleModel(),
                        "servicesSummary", card.getSelectedServices().stream()
                                .map(BookedServiceItem::getServiceName)
                                .collect(Collectors.joining(", "))
                ))
                .toList();
    }

    public ReviewResponse submitReview(String customerId, String customerName, CreateReviewRequest request) {
        JobCard card = jobCardRepository.findById(request.jobCardId())
                .orElseThrow(() -> new ResourceNotFoundException("Completed service record not found"));

        if (!card.getCustomerId().equals(customerId)) {
            throw new BusinessException("You can only review your own completed services", HttpStatus.FORBIDDEN);
        }
        if (card.getStatus() != JobCardStatus.COMPLETED) {
            throw new BusinessException("Reviews can only be submitted after final service delivery is completed", HttpStatus.BAD_REQUEST);
        }
        if (reviewRepository.existsByJobCardId(card.getId())) {
            throw new BusinessException("A review has already been submitted for this service transaction", HttpStatus.CONFLICT);
        }

        Review review = new Review();
        review.setCustomerId(customerId);
        review.setCustomerName(customerName);
        review.setJobCardId(card.getId());
        review.setBookingId(card.getBookingId());
        review.setVehicleSummary(card.getVehicleYear() + " " + card.getVehicleBrand() + " " + card.getVehicleModel());
        review.setServicesSummary(card.getSelectedServices().stream()
                .map(BookedServiceItem::getServiceName)
                .collect(Collectors.joining(", ")));
        review.setRating(request.rating());
        review.setTitle(request.title() != null && !request.title().isBlank() ? request.title().trim() : null);
        review.setComment(request.comment().trim());
        review.setReviewDate(Instant.now());

        return ReviewResponse.from(reviewRepository.save(review));
    }
}
