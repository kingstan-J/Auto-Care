package com.autocare.service.service;

import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.service.dto.WorkshopServiceRequest;
import com.autocare.service.dto.WorkshopServiceResponse;
import com.autocare.service.model.WorkshopService;
import com.autocare.service.repository.WorkshopServiceRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class WorkshopServiceCatalogService {

    private final WorkshopServiceRepository serviceRepository;
    private final ServiceDepartmentRepository departmentRepository;

    public WorkshopServiceCatalogService(
            WorkshopServiceRepository serviceRepository,
            ServiceDepartmentRepository departmentRepository
    ) {
        this.serviceRepository = serviceRepository;
        this.departmentRepository = departmentRepository;
    }

    public List<WorkshopServiceResponse> listActiveServices(String departmentId) {
        List<WorkshopService> list = (departmentId != null && !departmentId.isBlank())
                ? serviceRepository.findAllByDepartmentIdAndActiveTrueOrderByNameAsc(departmentId)
                : serviceRepository.findAllByActiveTrueOrderByNameAsc();

        Map<String, ServiceDepartment> deptMap = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(ServiceDepartment::getId, Function.identity()));

        return list.stream()
                .filter(svc -> {
                    ServiceDepartment dept = deptMap.get(svc.getDepartmentId());
                    return dept == null || dept.isActive();
                })
                .map(svc -> WorkshopServiceResponse.from(svc, deptMap.get(svc.getDepartmentId())))
                .toList();
    }

    public List<WorkshopServiceResponse> listAllServices(String departmentId) {
        List<WorkshopService> list = (departmentId != null && !departmentId.isBlank())
                ? serviceRepository.findAllByDepartmentIdOrderByNameAsc(departmentId)
                : serviceRepository.findAllByOrderByNameAsc();

        Map<String, ServiceDepartment> deptMap = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(ServiceDepartment::getId, Function.identity()));

        return list.stream()
                .map(svc -> WorkshopServiceResponse.from(svc, deptMap.get(svc.getDepartmentId())))
                .toList();
    }

    public WorkshopService getById(String serviceId) {
        return serviceRepository.findById(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("Workshop service not found"));
    }

    public WorkshopServiceResponse createService(WorkshopServiceRequest request) {
        ServiceDepartment dept = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Service department not found"));

        WorkshopService svc = new WorkshopService();
        svc.setDepartmentId(dept.getId());
        svc.setName(request.name().trim());
        svc.setSlug(generateUniqueSlug(request.name().trim(), null));
        svc.setDescription(request.description().trim());
        svc.setBasePrice(request.basePrice());
        svc.setEstimatedDurationMinutes(request.estimatedDurationMinutes());
        svc.setImageUrl(trimToNull(request.imageUrl()));
        svc.setActive(request.active() == null || request.active());

        WorkshopService saved = serviceRepository.save(svc);
        return WorkshopServiceResponse.from(saved, dept);
    }

    public WorkshopServiceResponse updateService(String serviceId, WorkshopServiceRequest request) {
        WorkshopService svc = getById(serviceId);
        ServiceDepartment dept = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Service department not found"));

        svc.setDepartmentId(dept.getId());
        svc.setName(request.name().trim());
        svc.setSlug(generateUniqueSlug(request.name().trim(), svc.getId()));
        svc.setDescription(request.description().trim());
        svc.setBasePrice(request.basePrice());
        svc.setEstimatedDurationMinutes(request.estimatedDurationMinutes());
        svc.setImageUrl(trimToNull(request.imageUrl()));
        if (request.active() != null) {
            svc.setActive(request.active());
        }

        WorkshopService saved = serviceRepository.save(svc);
        return WorkshopServiceResponse.from(saved, dept);
    }

    public WorkshopServiceResponse updateServiceStatus(String serviceId, boolean active) {
        WorkshopService svc = getById(serviceId);
        svc.setActive(active);
        WorkshopService saved = serviceRepository.save(svc);
        ServiceDepartment dept = departmentRepository.findById(saved.getDepartmentId()).orElse(null);
        return WorkshopServiceResponse.from(saved, dept);
    }

    private String generateUniqueSlug(String name, String currentId) {
        String base = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (base.isBlank()) base = "service";
        String candidate = base;
        int suffix = 2;
        while (true) {
            var existing = serviceRepository.findBySlugIgnoreCase(candidate);
            if (existing.isEmpty() || existing.get().getId().equals(currentId)) {
                return candidate;
            }
            candidate = base + "-" + suffix++;
        }
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
