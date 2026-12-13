package com.autocare.customer.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.customer.dto.CustomerProfileResponse;
import com.autocare.customer.service.CustomerService;
import com.autocare.user.dto.AccountStatusRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/customers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCustomerController {

    private final CustomerService customerService;

    public AdminCustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    public ApiResponse<List<CustomerProfileResponse>> listCustomers(
            @RequestParam(required = false) String q
    ) {
        return ApiResponse.ok(customerService.listAllCustomers(q));
    }

    @GetMapping("/{userId}")
    public ApiResponse<CustomerProfileResponse> getCustomer(@PathVariable String userId) {
        return ApiResponse.ok(customerService.getCustomerByUserId(userId));
    }

    @PatchMapping("/{userId}/status")
    public ApiResponse<CustomerProfileResponse> updateCustomerStatus(
            @PathVariable String userId,
            @Valid @RequestBody AccountStatusRequest request
    ) {
        CustomerProfileResponse updated = customerService.updateCustomerStatus(
                userId,
                Boolean.TRUE.equals(request.active())
        );
        return ApiResponse.ok(
                updated.active() ? "Customer account activated" : "Customer account deactivated",
                updated
        );
    }
}
