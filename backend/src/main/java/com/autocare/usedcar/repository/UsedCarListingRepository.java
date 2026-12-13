package com.autocare.usedcar.repository;

import com.autocare.usedcar.model.UsedCarListing;
import com.autocare.usedcar.model.UsedCarListingStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface UsedCarListingRepository extends MongoRepository<UsedCarListing, String> {

    List<UsedCarListing> findAllByStatusOrderByCreatedAtDesc(UsedCarListingStatus status);

    List<UsedCarListing> findAllBySellerIdOrderByCreatedAtDesc(String sellerId);

    List<UsedCarListing> findAllByOrderByCreatedAtDesc();
}
