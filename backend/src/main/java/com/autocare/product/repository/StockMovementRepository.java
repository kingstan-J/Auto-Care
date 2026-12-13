package com.autocare.product.repository;

import com.autocare.product.model.StockMovement;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface StockMovementRepository extends MongoRepository<StockMovement, String> {

    List<StockMovement> findAllByProductIdOrderByCreatedAtDesc(String productId);

    List<StockMovement> findTop100ByOrderByCreatedAtDesc();
}
