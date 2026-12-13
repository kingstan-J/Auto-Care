package com.autocare.service.dto;

import com.autocare.department.model.ServiceDepartment;
import com.autocare.service.model.WorkshopService;

import java.math.BigDecimal;
import java.time.Instant;

public record WorkshopServiceResponse(
        String id,
        String departmentId,
        String departmentName,
        String departmentSlug,
        String name,
        String slug,
        String description,
        BigDecimal basePrice,
        int estimatedDurationMinutes,
        String imageUrl,
        boolean active,
        Instant createdAt
) {
    public static WorkshopServiceResponse from(WorkshopService svc, ServiceDepartment dept) {
        return new WorkshopServiceResponse(
                svc.getId(),
                svc.getDepartmentId(),
                dept != null ? dept.getName() : null,
                dept != null ? dept.getSlug() : null,
                svc.getName(),
                svc.getSlug(),
                svc.getDescription(),
                svc.getBasePrice(),
                svc.getEstimatedDurationMinutes(),
                svc.getImageUrl(),
                svc.isActive(),
                svc.getCreatedAt()
        );
    }
}
