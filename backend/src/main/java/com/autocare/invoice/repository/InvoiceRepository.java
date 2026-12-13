package com.autocare.invoice.repository;

import com.autocare.invoice.model.Invoice;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends MongoRepository<Invoice, String> {

    Optional<Invoice> findByJobCardId(String jobCardId);

    Optional<Invoice> findByRazorpayOrderId(String razorpayOrderId);

    List<Invoice> findAllByCustomerIdOrderByIssuedAtDesc(String customerId);

    List<Invoice> findAllByOrderByIssuedAtDesc();

    long countByCustomerId(String customerId);
}
