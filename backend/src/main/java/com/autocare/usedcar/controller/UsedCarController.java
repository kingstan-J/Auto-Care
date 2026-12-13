package com.autocare.usedcar.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.common.api.PagedResult;
import com.autocare.security.AuthenticatedUser;
import com.autocare.usedcar.dto.CreateListingEnquiryRequest;
import com.autocare.usedcar.dto.CreateUsedCarListingRequest;
import com.autocare.usedcar.dto.ListingEnquiryResponse;
import com.autocare.usedcar.dto.ReplyEnquiryRequest;
import com.autocare.usedcar.dto.UsedCarListingResponse;
import com.autocare.usedcar.model.UsedCarListingStatus;
import com.autocare.usedcar.service.UsedCarService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/used-cars")
public class UsedCarController {

    private final UsedCarService usedCarService;

    public UsedCarController(UsedCarService usedCarService) {
        this.usedCarService = usedCarService;
    }

    @GetMapping
    public ApiResponse<List<UsedCarListingResponse>> searchListings(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer minYear,
            @RequestParam(required = false) Integer maxYear,
            @RequestParam(required = false) String fuelType,
            @RequestParam(required = false) String transmission,
            @RequestParam(required = false) Long maxKm,
            @RequestParam(required = false) String location,
            @RequestParam(defaultValue = "newest") String sort
    ) {
        return ApiResponse.ok(usedCarService.searchPublicListings(
                search, brand, model, minPrice, maxPrice, minYear, maxYear,
                fuelType, transmission, maxKm, location, sort
        ));
    }

    @GetMapping("/paged")
    public ApiResponse<PagedResult<UsedCarListingResponse>> searchListingsPaged(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer minYear,
            @RequestParam(required = false) Integer maxYear,
            @RequestParam(required = false) String fuelType,
            @RequestParam(required = false) String transmission,
            @RequestParam(required = false) Long maxKm,
            @RequestParam(required = false) String location,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        List<UsedCarListingResponse> all = usedCarService.searchPublicListings(
                search, brand, model, minPrice, maxPrice, minYear, maxYear,
                fuelType, transmission, maxKm, location, sort
        );
        return ApiResponse.ok(PagedResult.slice(all, page, size));
    }

    @GetMapping("/{listingId}")
    public ApiResponse<UsedCarListingResponse> getPublicListing(@PathVariable String listingId) {
        return ApiResponse.ok(usedCarService.getPublicListing(listingId));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<UsedCarListingResponse>> listOwnListings(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(usedCarService.listCustomerOwnListings(currentUser.getUserId()));
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<UsedCarListingResponse>> createListing(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateUsedCarListingRequest request
    ) {
        UsedCarListingResponse created = usedCarService.createListing(request, currentUser.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Used car listing published by customer seller", created));
    }

    @PutMapping("/me/{listingId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<UsedCarListingResponse> updateListing(
            @PathVariable String listingId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateUsedCarListingRequest request
    ) {
        return ApiResponse.ok(
                "Used car listing updated",
                usedCarService.updateListing(listingId, request, currentUser.getUserId())
        );
    }

    @PatchMapping("/me/{listingId}/status")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<UsedCarListingResponse> updateStatus(
            @PathVariable String listingId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody Map<String, String> payload
    ) {
        UsedCarListingStatus status = UsedCarListingStatus.valueOf(payload.get("status").trim().toUpperCase());
        return ApiResponse.ok(
                "Listing status updated to " + status,
                usedCarService.updateListingStatus(listingId, status, currentUser.getUserId())
        );
    }

    @GetMapping("/favourites/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<UsedCarListingResponse>> listFavourites(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(usedCarService.listFavourites(currentUser.getUserId()));
    }

    @PostMapping("/favourites/me/{listingId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<UsedCarListingResponse>> addFavourite(
            @PathVariable String listingId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(
                "Saved to favourite listings",
                usedCarService.addFavourite(currentUser.getUserId(), listingId)
        );
    }

    @DeleteMapping("/favourites/me/{listingId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<UsedCarListingResponse>> removeFavourite(
            @PathVariable String listingId,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(
                "Removed from favourite listings",
                usedCarService.removeFavourite(currentUser.getUserId(), listingId)
        );
    }

    @PostMapping("/{listingId}/enquiries")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<ListingEnquiryResponse>> sendEnquiry(
            @PathVariable String listingId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateListingEnquiryRequest request
    ) {
        ListingEnquiryResponse created = usedCarService.sendEnquiry(listingId, currentUser.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Enquiry sent to customer seller", created));
    }

    @GetMapping("/me/enquiries/sent")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<ListingEnquiryResponse>> listSentEnquiries(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(usedCarService.listSentEnquiries(currentUser.getUserId()));
    }

    @GetMapping("/me/enquiries/received")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<ListingEnquiryResponse>> listReceivedEnquiries(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(usedCarService.listReceivedEnquiries(currentUser.getUserId()));
    }

    @PatchMapping("/me/enquiries/{enquiryId}/reply")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<ListingEnquiryResponse> replyToEnquiry(
            @PathVariable String enquiryId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody ReplyEnquiryRequest request
    ) {
        return ApiResponse.ok(
                "Reply sent to buyer",
                usedCarService.replyToEnquiry(enquiryId, currentUser.getUserId(), request)
        );
    }
}
