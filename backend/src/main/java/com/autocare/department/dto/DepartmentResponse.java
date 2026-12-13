package com.autocare.department.dto;

import com.autocare.department.model.ServiceDepartment;

import java.time.Instant;

public record DepartmentResponse(
        String id,
        String name,
        String slug,
        String description,
        String imageUrl,
        boolean active,
        int displayOrder,
        long serviceCount,
        Instant createdAt
) {
    public static DepartmentResponse from(ServiceDepartment dept, long serviceCount) {
        return new DepartmentResponse(
                dept.getId(),
                dept.getName(),
                dept.getSlug(),
                dept.getDescription(),
                dept.getImageUrl(),
                dept.isActive(),
                dept.getDisplayOrder(),
                serviceCount,
                dept.getCreatedAt()
        );
    }
}
