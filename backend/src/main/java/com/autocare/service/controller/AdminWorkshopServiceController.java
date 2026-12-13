package com.autocare.service.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.service.dto.WorkshopServiceRequest;
import com.autocare.service.dto.WorkshopServiceResponse;
import com.autocare.service.service.WorkshopServiceCatalogService;
import com.autocare.user.dto.AccountStatusRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/services")
@PreAuthorize("hasRole('ADMIN')")
public class AdminWorkshopServiceController {

    private final WorkshopServiceCatalogService serviceCatalog;

    public AdminWorkshopServiceController(WorkshopServiceCatalogService serviceCatalog) {
        this.serviceCatalog = serviceCatalog;
    }

    @GetMapping
    public ApiResponse<List<WorkshopServiceResponse>> listAllServices(
            @RequestParam(required = false) String departmentId
    ) {
        return ApiResponse.ok(serviceCatalog.listAllServices(departmentId));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<WorkshopServiceResponse>> createService(
            @Valid @RequestBody WorkshopServiceRequest request
    ) {
        WorkshopServiceResponse created = serviceCatalog.createService(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Workshop service created", created));
    }

    @PutMapping("/{serviceId}")
    public ApiResponse<WorkshopServiceResponse> updateService(
            @PathVariable String serviceId,
            @Valid @RequestBody WorkshopServiceRequest request
    ) {
        return ApiResponse.ok(
                "Workshop service updated",
                serviceCatalog.updateService(serviceId, request)
        );
    }

    @PatchMapping("/{serviceId}/status")
    public ApiResponse<WorkshopServiceResponse> updateStatus(
            @PathVariable String serviceId,
            @Valid @RequestBody AccountStatusRequest request
    ) {
        WorkshopServiceResponse updated = serviceCatalog.updateServiceStatus(
                serviceId,
                Boolean.TRUE.equals(request.active())
        );
        return ApiResponse.ok(
                updated.active() ? "Service activated" : "Service deactivated",
                updated
        );
    }
}
