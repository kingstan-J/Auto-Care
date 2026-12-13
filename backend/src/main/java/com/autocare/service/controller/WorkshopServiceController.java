package com.autocare.service.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.service.dto.WorkshopServiceResponse;
import com.autocare.service.service.WorkshopServiceCatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/services")
public class WorkshopServiceController {

    private final WorkshopServiceCatalogService serviceCatalog;

    public WorkshopServiceController(WorkshopServiceCatalogService serviceCatalog) {
        this.serviceCatalog = serviceCatalog;
    }

    @GetMapping
    public ApiResponse<List<WorkshopServiceResponse>> listActiveServices(
            @RequestParam(required = false) String departmentId
    ) {
        return ApiResponse.ok(serviceCatalog.listActiveServices(departmentId));
    }
}
