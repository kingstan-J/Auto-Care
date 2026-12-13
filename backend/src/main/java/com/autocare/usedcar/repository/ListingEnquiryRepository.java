package com.autocare.usedcar.repository;

import com.autocare.usedcar.model.ListingEnquiry;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ListingEnquiryRepository extends MongoRepository<ListingEnquiry, String> {

    List<ListingEnquiry> findAllBySellerIdOrderByCreatedAtDesc(String sellerId);

    List<ListingEnquiry> findAllByBuyerIdOrderByCreatedAtDesc(String buyerId);

    List<ListingEnquiry> findAllByListingIdOrderByCreatedAtDesc(String listingId);
}
