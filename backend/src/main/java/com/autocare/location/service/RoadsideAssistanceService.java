package com.autocare.location.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.location.dto.CreateRoadsideRequest;
import com.autocare.location.dto.RoadsideAssistanceResponse;
import com.autocare.location.dto.UpdateRoadsideStatusRequest;
import com.autocare.location.model.RoadsideAssistanceRequest;
import com.autocare.location.model.RoadsideAssistanceStatus;
import com.autocare.location.repository.RoadsideAssistanceRepository;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.service.VehicleService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class RoadsideAssistanceService {

    private final RoadsideAssistanceRepository roadsideRepository;
    private final UserRepository userRepository;
    private final VehicleService vehicleService;
    private final NotificationService notificationService;

    public RoadsideAssistanceService(
            RoadsideAssistanceRepository roadsideRepository,
            UserRepository userRepository,
            VehicleService vehicleService,
            NotificationService notificationService
    ) {
        this.roadsideRepository = roadsideRepository;
        this.userRepository = userRepository;
        this.vehicleService = vehicleService;
        this.notificationService = notificationService;
    }

    public RoadsideAssistanceResponse createCustomerRequest(String customerId, CreateRoadsideRequest request) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));

        RoadsideAssistanceRequest entity = new RoadsideAssistanceRequest();
        entity.setRequestNumber("RSA-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT));
        entity.setCustomerId(customer.getId());
        entity.setCustomerName(customer.getFullName());
        entity.setCustomerPhone(customer.getPhone());

        if (request.vehicleId() != null && !request.vehicleId().isBlank()) {
            Vehicle vehicle = vehicleService.getOwnedVehicle(request.vehicleId(), customerId);
            entity.setVehicleId(vehicle.getId());
            entity.setVehicleSummary(vehicle.getManufacturingYear() + " " + vehicle.getBrand() + " " + vehicle.getModel());
            entity.setRegistrationNumber(vehicle.getRegistrationNumber());
        }

        double lat = request.latitude();
        double lng = request.longitude();
        entity.setBreakdownCategory(request.breakdownCategory() != null
                ? request.breakdownCategory()
                : com.autocare.location.model.BreakdownCategory.OTHER);
        entity.setContactNumber(request.contactNumber() != null && !request.contactNumber().isBlank()
                ? request.contactNumber().trim()
                : customer.getPhone());
        entity.setIssueDescription(request.issueDescription().trim());
        entity.setLocationLabel(request.locationLabel() != null && !request.locationLabel().isBlank()
                ? request.locationLabel().trim()
                : String.format(Locale.ROOT, "%.5f, %.5f", lat, lng));
        entity.setLatitude(lat);
        entity.setLongitude(lng);
        entity.setGoogleMapsUrl(String.format(Locale.ROOT, "https://www.google.com/maps?q=%.6f,%.6f", lat, lng));
        entity.setStatus(RoadsideAssistanceStatus.REQUESTED);

        RoadsideAssistanceRequest saved = roadsideRepository.save(entity);

        notificationService.notify(
                customer.getId(),
                NotificationType.ROADSIDE_REQUESTED,
                "Roadside Assistance Shared",
                "Emergency request " + saved.getRequestNumber() + " received with shared Google Maps pin ("
                        + saved.getLocationLabel() + "). Our workshop dispatch team is reviewing it.",
                saved.getId()
        );

        return RoadsideAssistanceResponse.from(saved);
    }

    public List<RoadsideAssistanceResponse> listCustomerRequests(String customerId) {
        return roadsideRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(RoadsideAssistanceResponse::from)
                .toList();
    }

    public List<RoadsideAssistanceResponse> listAllRequests() {
        return roadsideRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(RoadsideAssistanceResponse::from)
                .toList();
    }

    public RoadsideAssistanceResponse cancelCustomerRequest(String requestId, String customerId) {
        RoadsideAssistanceRequest entity = roadsideRepository.findByIdAndCustomerId(requestId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadside assistance request not found"));
        if (entity.getStatus() == RoadsideAssistanceStatus.RESOLVED
                || entity.getStatus() == RoadsideAssistanceStatus.CANCELLED) {
            throw new BusinessException("Request is already " + entity.getStatus(), HttpStatus.BAD_REQUEST);
        }
        entity.setStatus(RoadsideAssistanceStatus.CANCELLED);
        RoadsideAssistanceRequest saved = roadsideRepository.save(entity);
        return RoadsideAssistanceResponse.from(saved);
    }

    public RoadsideAssistanceResponse updateStatus(String requestId, UpdateRoadsideStatusRequest request) {
        RoadsideAssistanceRequest entity = roadsideRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Roadside assistance request not found"));

        entity.setStatus(request.status());
        if (request.assignedNote() != null) {
            entity.setAssignedNote(request.assignedNote().isBlank() ? null : request.assignedNote().trim());
        }
        if ((request.status() == RoadsideAssistanceStatus.DISPATCHED
                || request.status() == RoadsideAssistanceStatus.EN_ROUTE)
                && entity.getDispatchedAt() == null) {
            entity.setDispatchedAt(Instant.now());
        }
        if (request.status() == RoadsideAssistanceStatus.RESOLVED && entity.getResolvedAt() == null) {
            entity.setResolvedAt(Instant.now());
        }

        RoadsideAssistanceRequest saved = roadsideRepository.save(entity);
        notificationService.notify(
                saved.getCustomerId(),
                NotificationType.ROADSIDE_UPDATED,
                "Roadside Request " + saved.getStatus().name().replace('_', ' '),
                "Roadside request " + saved.getRequestNumber() + " status is now " + saved.getStatus()
                        + (saved.getAssignedNote() != null ? " — " + saved.getAssignedNote() : "."),
                saved.getId() + ":" + saved.getStatus().name()
        );
        return RoadsideAssistanceResponse.from(saved);
    }
}
