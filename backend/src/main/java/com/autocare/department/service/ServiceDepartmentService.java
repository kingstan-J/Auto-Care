package com.autocare.department.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.department.dto.DepartmentRequest;
import com.autocare.department.dto.DepartmentResponse;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.service.repository.WorkshopServiceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class ServiceDepartmentService {

    private final ServiceDepartmentRepository departmentRepository;
    private final WorkshopServiceRepository serviceRepository;

    public ServiceDepartmentService(
            ServiceDepartmentRepository departmentRepository,
            WorkshopServiceRepository serviceRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.serviceRepository = serviceRepository;
    }

    public List<DepartmentResponse> listActiveDepartments() {
        return departmentRepository.findAllByActiveTrueOrderByDisplayOrderAscNameAsc().stream()
                .map(dept -> DepartmentResponse.from(dept, serviceRepository.countByDepartmentId(dept.getId())))
                .toList();
    }

    public List<DepartmentResponse> listAllDepartments() {
        return departmentRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
                .map(dept -> DepartmentResponse.from(dept, serviceRepository.countByDepartmentId(dept.getId())))
                .toList();
    }

    public ServiceDepartment getById(String departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Service department not found"));
    }

    public DepartmentResponse createDepartment(DepartmentRequest request) {
        String name = request.name().trim();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException("A department with this name already exists", HttpStatus.CONFLICT);
        }

        ServiceDepartment dept = new ServiceDepartment();
        dept.setName(name);
        dept.setSlug(generateUniqueSlug(name, null));
        dept.setDescription(trimToNull(request.description()));
        dept.setImageUrl(trimToNull(request.imageUrl()));
        dept.setDisplayOrder(request.displayOrder());
        dept.setActive(request.active() == null || request.active());

        ServiceDepartment saved = departmentRepository.save(dept);
        return DepartmentResponse.from(saved, 0);
    }

    public DepartmentResponse updateDepartment(String departmentId, DepartmentRequest request) {
        ServiceDepartment dept = getById(departmentId);
        String name = request.name().trim();
        if (!dept.getName().equalsIgnoreCase(name) && departmentRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException("Another department already uses this name", HttpStatus.CONFLICT);
        }

        dept.setName(name);
        dept.setSlug(generateUniqueSlug(name, dept.getId()));
        dept.setDescription(trimToNull(request.description()));
        dept.setImageUrl(trimToNull(request.imageUrl()));
        dept.setDisplayOrder(request.displayOrder());
        if (request.active() != null) {
            dept.setActive(request.active());
        }

        ServiceDepartment saved = departmentRepository.save(dept);
        return DepartmentResponse.from(saved, serviceRepository.countByDepartmentId(saved.getId()));
    }

    public DepartmentResponse updateDepartmentStatus(String departmentId, boolean active) {
        ServiceDepartment dept = getById(departmentId);
        dept.setActive(active);
        ServiceDepartment saved = departmentRepository.save(dept);
        return DepartmentResponse.from(saved, serviceRepository.countByDepartmentId(saved.getId()));
    }

    private String generateUniqueSlug(String name, String currentId) {
        String base = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (base.isBlank()) base = "department";
        String candidate = base;
        int suffix = 2;
        while (true) {
            var existing = departmentRepository.findBySlugIgnoreCase(candidate);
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
