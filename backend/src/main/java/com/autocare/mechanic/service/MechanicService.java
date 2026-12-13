package com.autocare.mechanic.service;

import com.autocare.assignment.dto.WorkAssignmentResponse;
import com.autocare.assignment.model.WorkAssignment;
import com.autocare.assignment.model.WorkAssignmentStatus;
import com.autocare.assignment.repository.WorkAssignmentRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.department.model.ServiceDepartment;
import com.autocare.department.repository.ServiceDepartmentRepository;
import com.autocare.mechanic.dto.CreateMechanicRequest;
import com.autocare.mechanic.dto.MechanicDashboardResponse;
import com.autocare.mechanic.dto.MechanicPerformanceResponse;
import com.autocare.mechanic.dto.MechanicProfileResponse;
import com.autocare.mechanic.dto.UpdateMechanicRequest;
import com.autocare.mechanic.dto.UpdateMechanicSelfRequest;
import com.autocare.mechanic.model.MechanicProfile;
import com.autocare.mechanic.repository.MechanicProfileRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class MechanicService {

    private final MechanicProfileRepository mechanicProfileRepository;
    private final UserRepository userRepository;
    private final ServiceDepartmentRepository departmentRepository;
    private final WorkAssignmentRepository assignmentRepository;
    private final PasswordEncoder passwordEncoder;

    public MechanicService(
            MechanicProfileRepository mechanicProfileRepository,
            UserRepository userRepository,
            ServiceDepartmentRepository departmentRepository,
            WorkAssignmentRepository assignmentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.mechanicProfileRepository = mechanicProfileRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.assignmentRepository = assignmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<MechanicProfileResponse> listAllMechanics() {
        return userRepository.findAllByRoleOrderByCreatedAtDesc(Role.MECHANIC).stream()
                .map(user -> MechanicProfileResponse.from(
                        user,
                        mechanicProfileRepository.findByUserId(user.getId()).orElse(null)
                ))
                .toList();
    }

    public MechanicProfileResponse createMechanic(CreateMechanicRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("An account with this email already exists", HttpStatus.CONFLICT);
        }

        String code = (request.employeeCode() == null || request.employeeCode().isBlank())
                ? generateEmployeeCode()
                : request.employeeCode().trim().toUpperCase(Locale.ROOT);

        if (mechanicProfileRepository.existsByEmployeeCodeIgnoreCase(code)) {
            throw new BusinessException("Employee code already exists: " + code, HttpStatus.CONFLICT);
        }

        List<String> specializations = resolveSpecializations(request.specializations(), request.specialization());
        if (specializations.isEmpty()) {
            throw new BusinessException("At least one specialization is required", HttpStatus.BAD_REQUEST);
        }

        ServiceDepartment resolvedDept = resolveDepartment(request.departmentId());
        String deptName = resolvedDept != null ? resolvedDept.getName() : trimToNull(request.department());

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.MECHANIC);
        user.setActive(true);
        User savedUser = userRepository.save(user);

        MechanicProfile profile = new MechanicProfile();
        profile.setUserId(savedUser.getId());
        profile.setEmployeeCode(code);
        profile.setDepartmentId(resolvedDept != null ? resolvedDept.getId() : null);
        profile.setDepartment(deptName != null ? deptName : "General Workshop");
        profile.setSpecializations(specializations);
        profile.setSpecialization(specializations.get(0));
        profile.setExperienceYears(request.experienceYears());
        profile.setExperienceSummary(trimToNull(request.experienceSummary()));
        profile.setCertifications(sanitizeList(request.certifications()));
        profile.setBio(trimToNull(request.bio()));
        profile.setAvailable(request.available());
        MechanicProfile savedProfile = mechanicProfileRepository.save(profile);

        return MechanicProfileResponse.from(savedUser, savedProfile);
    }

    public MechanicProfileResponse updateMechanicByAdmin(String userId, UpdateMechanicRequest request) {
        User user = findMechanicUser(userId);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone().trim());
        User savedUser = userRepository.save(user);

        List<String> specializations = resolveSpecializations(request.specializations(), request.specialization());
        if (specializations.isEmpty()) {
            throw new BusinessException("At least one specialization is required", HttpStatus.BAD_REQUEST);
        }

        ServiceDepartment resolvedDept = resolveDepartment(request.departmentId());
        String deptName = resolvedDept != null ? resolvedDept.getName() : trimToNull(request.department());

        MechanicProfile profile = mechanicProfileRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultProfile(userId));
        if (resolvedDept != null) {
            profile.setDepartmentId(resolvedDept.getId());
            profile.setDepartment(resolvedDept.getName());
        } else if (deptName != null) {
            profile.setDepartment(deptName);
        }
        profile.setSpecializations(specializations);
        profile.setSpecialization(specializations.get(0));
        profile.setExperienceYears(request.experienceYears());
        profile.setExperienceSummary(trimToNull(request.experienceSummary()));
        profile.setCertifications(sanitizeList(request.certifications()));
        profile.setBio(trimToNull(request.bio()));
        profile.setAvailable(request.available());
        MechanicProfile savedProfile = mechanicProfileRepository.save(profile);

        return MechanicProfileResponse.from(savedUser, savedProfile);
    }

    public MechanicProfileResponse updateMechanicStatus(String userId, boolean active) {
        User user = findMechanicUser(userId);
        user.setActive(active);
        if (!active) {
            user.incrementTokenVersion();
        }
        User savedUser = userRepository.save(user);
        MechanicProfile profile = mechanicProfileRepository.findByUserId(userId).orElse(null);
        return MechanicProfileResponse.from(savedUser, profile);
    }

    public MechanicProfileResponse getOwnProfile(String userId) {
        User user = findMechanicUser(userId);
        MechanicProfile profile = mechanicProfileRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultProfile(userId));
        return MechanicProfileResponse.from(user, profile);
    }

    public MechanicProfileResponse updateOwnProfile(String userId, UpdateMechanicSelfRequest request) {
        User user = findMechanicUser(userId);
        user.setPhone(request.phone().trim());
        User savedUser = userRepository.save(user);

        MechanicProfile profile = mechanicProfileRepository.findByUserId(userId)
                .orElseGet(() -> createDefaultProfile(userId));
        profile.setBio(trimToNull(request.bio()));
        profile.setAvailable(request.available());
        MechanicProfile savedProfile = mechanicProfileRepository.save(profile);

        return MechanicProfileResponse.from(savedUser, savedProfile);
    }

    public MechanicDashboardResponse getDashboardSummary(String userId) {
        long assignedJobs = assignmentRepository.countByMechanicId(userId);
        long pendingTasks = assignmentRepository.countByMechanicIdAndStatus(userId, WorkAssignmentStatus.ASSIGNED)
                + assignmentRepository.countByMechanicIdAndStatus(userId, WorkAssignmentStatus.ACCEPTED)
                + assignmentRepository.countByMechanicIdAndStatus(userId, WorkAssignmentStatus.PENDING);
        long inProgressTasks = assignmentRepository.countByMechanicIdAndStatus(userId, WorkAssignmentStatus.IN_PROGRESS)
                + assignmentRepository.countByMechanicIdAndStatus(userId, WorkAssignmentStatus.ON_HOLD);
        long completedTasks = assignmentRepository.countByMechanicIdAndStatus(userId, WorkAssignmentStatus.COMPLETED);

        return new MechanicDashboardResponse(
                assignedJobs,
                pendingTasks,
                inProgressTasks,
                completedTasks,
                completedTasks
        );
    }

    public MechanicPerformanceResponse getMechanicPerformance(String userId) {
        User user = findMechanicUser(userId);
        MechanicProfile profile = mechanicProfileRepository.findByUserId(userId).orElse(null);
        List<WorkAssignment> tasks = assignmentRepository.findAllByMechanicIdOrderByCreatedAtDesc(userId);

        long total = tasks.size();
        long completed = tasks.stream().filter(t -> t.getStatus() == WorkAssignmentStatus.COMPLETED).count();
        long rejected = tasks.stream().filter(t -> t.getStatus() == WorkAssignmentStatus.REJECTED).count();
        long active = tasks.stream().filter(t ->
                t.getStatus() == WorkAssignmentStatus.ASSIGNED
                        || t.getStatus() == WorkAssignmentStatus.ACCEPTED
                        || t.getStatus() == WorkAssignmentStatus.IN_PROGRESS
                        || t.getStatus() == WorkAssignmentStatus.ON_HOLD
        ).count();

        double rate = total == 0 ? 0.0 : Math.round((completed * 1000.0) / total) / 10.0;

        return new MechanicPerformanceResponse(
                user.getId(),
                user.getFullName(),
                profile != null ? profile.getEmployeeCode() : null,
                total,
                active,
                completed,
                rejected,
                rate,
                tasks.stream().map(WorkAssignmentResponse::from).toList()
        );
    }

    private ServiceDepartment resolveDepartment(String departmentId) {
        if (departmentId == null || departmentId.isBlank()) {
            return null;
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Service department not found"));
    }

    private User findMechanicUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic account not found"));
        if (user.getRole() != Role.MECHANIC) {
            throw new BusinessException("Requested user is not a mechanic account", HttpStatus.BAD_REQUEST);
        }
        return user;
    }

    private MechanicProfile createDefaultProfile(String userId) {
        MechanicProfile profile = new MechanicProfile();
        profile.setUserId(userId);
        profile.setEmployeeCode(generateEmployeeCode());
        profile.setSpecialization("General Automotive");
        profile.setSpecializations(List.of("General Automotive"));
        profile.setDepartment("General Workshop");
        return mechanicProfileRepository.save(profile);
    }

    private String generateEmployeeCode() {
        long count = mechanicProfileRepository.count() + 1;
        String candidate = String.format("MECH-%03d", count);
        while (mechanicProfileRepository.existsByEmployeeCodeIgnoreCase(candidate)) {
            count++;
            candidate = String.format("MECH-%03d", count);
        }
        return candidate;
    }

    private List<String> resolveSpecializations(List<String> list, String single) {
        List<String> result = sanitizeList(list);
        if (result.isEmpty() && single != null && !single.isBlank()) {
            result = List.of(single.trim());
        }
        return result;
    }

    private List<String> sanitizeList(List<String> input) {
        if (input == null) return new ArrayList<>();
        return input.stream()
                .filter(item -> item != null && !item.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
