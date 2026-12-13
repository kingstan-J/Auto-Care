package com.autocare.product.repository;

import com.autocare.product.model.Product;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends MongoRepository<Product, String> {

    Optional<Product> findBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCase(String sku);

    List<Product> findAllByOrderByCreatedAtDesc();

    List<Product> findAllByActiveTrueOrderByCreatedAtDesc();
}
