package com.autocare.order.repository;

import com.autocare.order.model.Order;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends MongoRepository<Order, String> {

    List<Order> findAllByCustomerIdOrderByCreatedAtDesc(String customerId);

    List<Order> findAllByOrderByCreatedAtDesc();

    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);
}
