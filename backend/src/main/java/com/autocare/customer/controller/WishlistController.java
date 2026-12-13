package com.autocare.customer.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.customer.service.WishlistService;
import com.autocare.product.dto.ProductResponse;
import com.autocare.security.AuthenticatedUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/wishlist/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public ApiResponse<List<ProductResponse>> getMyWishlist(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.ok(wishlistService.listWishlist(user.getUserId()));
    }

    @PostMapping("/{productId}")
    public ApiResponse<List<ProductResponse>> addProduct(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable String productId
    ) {
        return ApiResponse.ok("Added to wishlist", wishlistService.addToWishlist(user.getUserId(), productId));
    }

    @DeleteMapping("/{productId}")
    public ApiResponse<List<ProductResponse>> removeProduct(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable String productId
    ) {
        return ApiResponse.ok("Removed from wishlist", wishlistService.removeFromWishlist(user.getUserId(), productId));
    }
}
