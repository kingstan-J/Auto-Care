package com.autocare.department.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.department.dto.DepartmentResponse;
import com.autocare.department.service.ServiceDepartmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final ServiceDepartmentService departmentService;

    public DepartmentController(ServiceDepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public ApiResponse<List<DepartmentResponse>> listActiveDepartments() {
        return ApiResponse.ok(departmentService.listActiveDepartments());
    }
}
