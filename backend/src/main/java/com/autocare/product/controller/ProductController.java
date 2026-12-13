package com.autocare.product.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.common.api.PagedResult;
import com.autocare.product.dto.ProductResponse;
import com.autocare.product.service.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/categories")
    public ApiResponse<List<String>> listCategories() {
        return ApiResponse.ok(productService.listCategories());
    }

    @GetMapping
    public ApiResponse<List<ProductResponse>> listPublicProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String fuelType,
            @RequestParam(defaultValue = "false") boolean inStockOnly,
            @RequestParam(defaultValue = "newest") String sort
    ) {
        return ApiResponse.ok(
                productService.listPublicProducts(search, category, brand, model, year, fuelType, inStockOnly, sort)
        );
    }

    @GetMapping("/{productId}")
    public ApiResponse<ProductResponse> getProduct(@PathVariable String productId) {
        return ApiResponse.ok(productService.getPublicProduct(productId));
    }

    @GetMapping("/paged")
    public ApiResponse<PagedResult<ProductResponse>> listPublicProductsPaged(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String fuelType,
            @RequestParam(defaultValue = "false") boolean inStockOnly,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        List<ProductResponse> all = productService.listPublicProducts(
                search, category, brand, model, year, fuelType, inStockOnly, sort
        );
        return ApiResponse.ok(PagedResult.slice(all, page, size));
    }
}
