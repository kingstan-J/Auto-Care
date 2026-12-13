package com.autocare.customer.service;

import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.customer.model.Customer;
import com.autocare.customer.repository.CustomerRepository;
import com.autocare.product.dto.ProductResponse;
import com.autocare.product.model.Product;
import com.autocare.product.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WishlistService {

    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final ProductRepository productRepository;

    public WishlistService(
            CustomerRepository customerRepository,
            CustomerService customerService,
            ProductRepository productRepository
    ) {
        this.customerRepository = customerRepository;
        this.customerService = customerService;
        this.productRepository = productRepository;
    }

    public List<ProductResponse> listWishlist(String userId) {
        Customer customer = customerService.createProfileForUser(userId, null, null);
        List<String> ids = customer.getWishlistProductIds();
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Map<String, Product> byId = productRepository.findAllById(ids).stream()
                .filter(Product::isActive)
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        List<ProductResponse> result = new ArrayList<>();
        for (String id : ids) {
            Product p = byId.get(id);
            if (p != null) {
                result.add(ProductResponse.from(p));
            }
        }
        return result;
    }

    public List<ProductResponse> addToWishlist(String userId, String productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Spare part not found"));
        if (!product.isActive()) {
            throw new ResourceNotFoundException("Spare part is currently unavailable");
        }
        Customer customer = customerService.createProfileForUser(userId, null, null);
        List<String> ids = new ArrayList<>(customer.getWishlistProductIds());
        if (!ids.contains(productId)) {
            ids.add(0, productId);
            customer.setWishlistProductIds(ids);
            customerRepository.save(customer);
        }
        return listWishlist(userId);
    }

    public List<ProductResponse> removeFromWishlist(String userId, String productId) {
        Customer customer = customerService.createProfileForUser(userId, null, null);
        List<String> ids = new ArrayList<>(customer.getWishlistProductIds());
        if (ids.remove(productId)) {
            customer.setWishlistProductIds(ids);
            customerRepository.save(customer);
        }
        return listWishlist(userId);
    }
}
