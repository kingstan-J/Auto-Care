package com.autocare.product.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.product.dto.CreateProductRequest;
import com.autocare.product.dto.ProductResponse;
import com.autocare.product.dto.StockMovementResponse;
import com.autocare.product.dto.UpdateStockRequest;
import com.autocare.product.service.ProductService;
import com.autocare.security.AuthenticatedUser;
import com.autocare.user.dto.AccountStatusRequest;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/products")
    public ApiResponse<List<ProductResponse>> listAllProducts() {
        return ApiResponse.ok(productService.listAllAdminProducts());
    }

    @PostMapping("/products")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateProductRequest request
    ) {
        ProductResponse created = productService.createProduct(request, currentUser.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Workshop spare part created", created));
    }

    @PutMapping("/products/{productId}")
    public ApiResponse<ProductResponse> updateProduct(
            @PathVariable String productId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateProductRequest request
    ) {
        return ApiResponse.ok(
                "Workshop spare part updated",
                productService.updateProduct(productId, request, currentUser.getUserId())
        );
    }

    @PatchMapping("/products/{productId}/stock")
    public ApiResponse<ProductResponse> adjustStock(
            @PathVariable String productId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody UpdateStockRequest request
    ) {
        return ApiResponse.ok(
                "Product stock updated",
                productService.adjustStock(productId, request, currentUser.getUserId())
        );
    }

    @PatchMapping("/products/{productId}/status")
    public ApiResponse<ProductResponse> updateStatus(
            @PathVariable String productId,
            @RequestBody AccountStatusRequest request
    ) {
        ProductResponse updated = productService.setProductStatus(productId, Boolean.TRUE.equals(request.active()));
        return ApiResponse.ok(
                updated.active() ? "Product activated" : "Product deactivated",
                updated
        );
    }

    @DeleteMapping("/products/{productId}")
    public ApiResponse<Void> deleteProduct(@PathVariable String productId) {
        productService.deleteProduct(productId);
        return ApiResponse.ok("Workshop spare part deleted", null);
    }

    @GetMapping("/products/{productId}/stock-movements")
    public ApiResponse<List<StockMovementResponse>> listProductMovements(@PathVariable String productId) {
        return ApiResponse.ok(productService.listProductStockMovements(productId));
    }

    @GetMapping("/stock-movements")
    public ApiResponse<List<StockMovementResponse>> listRecentMovements() {
        return ApiResponse.ok(productService.listRecentStockMovements());
    }
}
