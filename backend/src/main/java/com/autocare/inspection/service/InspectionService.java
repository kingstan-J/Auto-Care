package com.autocare.inspection.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.inspection.dto.CreateInspectionRequest;
import com.autocare.inspection.dto.PublishInspectionRequest;
import com.autocare.inspection.dto.UpdateInspectionFindingsRequest;
import com.autocare.inspection.dto.VehicleInspectionResponse;
import com.autocare.inspection.model.ConditionRating;
import com.autocare.inspection.model.InspectionCategory;
import com.autocare.inspection.model.InspectionCategoryObservation;
import com.autocare.inspection.model.InspectionStatus;
import com.autocare.inspection.model.VehicleInspection;
import com.autocare.inspection.repository.VehicleInspectionRepository;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.usedcar.dto.UsedCarListingResponse;
import com.autocare.usedcar.model.UsedCarListing;
import com.autocare.usedcar.repository.UsedCarListingRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class InspectionService {

    private final VehicleInspectionRepository inspectionRepository;
    private final UsedCarListingRepository listingRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public InspectionService(
            VehicleInspectionRepository inspectionRepository,
            UsedCarListingRepository listingRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.inspectionRepository = inspectionRepository;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    public VehicleInspectionResponse requestInspection(CreateInspectionRequest request, String customerId) {
        User requester = userRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));

        VehicleInspection inspection = new VehicleInspection();
        inspection.setInspectionNumber(generateInspectionNumber());
        inspection.setRequesterId(requester.getId());
        inspection.setRequesterName(requester.getFullName());
        inspection.setRequestNotes(trimToNull(request.requestNotes()));
        inspection.setPreferredDate(request.preferredDate() != null ? request.preferredDate() : LocalDate.now().plusDays(1));
        inspection.setStatus(InspectionStatus.REQUESTED);
        inspection.setDisclaimer(VehicleInspection.DEFAULT_DISCLAIMER);

        if (request.listingId() != null && !request.listingId().isBlank()) {
            UsedCarListing car = listingRepository.findById(request.listingId().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Referenced used car listing not found"));
            inspection.setListingId(car.getId());
            inspection.setListingCode(car.getListingCode());
            inspection.setBrand(car.getBrand());
            inspection.setModel(car.getModel());
            inspection.setVariant(car.getVariant());
            inspection.setManufacturingYear(car.getManufacturingYear());
            inspection.setKilometresDriven(car.getKilometresDriven());
            inspection.setRegistrationMasked(UsedCarListingResponse.maskRegistration(car.getRegistrationDetails()));
        } else {
            if (isBlank(request.brand()) || isBlank(request.model()) || request.manufacturingYear() == null) {
                throw new BusinessException(
                        "Specify either a used-car listing ID or vehicle brand, model, and year",
                        HttpStatus.BAD_REQUEST
                );
            }
            inspection.setBrand(request.brand().trim());
            inspection.setModel(request.model().trim());
            inspection.setVariant(trimToNull(request.variant()));
            inspection.setManufacturingYear(request.manufacturingYear());
            inspection.setKilometresDriven(request.kilometresDriven() != null ? request.kilometresDriven() : 0L);
            inspection.setRegistrationMasked(UsedCarListingResponse.maskRegistration(request.registrationNumber()));
        }

        List<InspectionCategoryObservation> defaults = new ArrayList<>();
        for (InspectionCategory cat : InspectionCategory.values()) {
            defaults.add(new InspectionCategoryObservation(cat, ConditionRating.NOT_INSPECTED, ""));
        }
        inspection.setCategoryFindings(defaults);

        VehicleInspection saved = inspectionRepository.save(inspection);
        notificationService.notify(
                requester.getId(),
                NotificationType.INSPECTION_REQUESTED,
                "Vehicle Inspection Requested",
                "Inspection request " + saved.getInspectionNumber() + " for "
                        + saved.getManufacturingYear() + " " + saved.getBrand() + " " + saved.getModel()
                        + " has been received by the workshop.",
                saved.getId()
        );
        return VehicleInspectionResponse.from(saved, true);
    }

    public List<VehicleInspectionResponse> listCustomerInspections(String customerId) {
        return inspectionRepository.findAllByRequesterIdOrderByCreatedAtDesc(customerId).stream()
                .map(insp -> VehicleInspectionResponse.from(insp, false))
                .toList();
    }

    public List<VehicleInspectionResponse> listAllAdminInspections() {
        return inspectionRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(insp -> VehicleInspectionResponse.from(insp, true))
                .toList();
    }

    public List<VehicleInspectionResponse> listMechanicInspections(String mechanicId) {
        return inspectionRepository.findAllByAssignedMechanicIdOrderByCreatedAtDesc(mechanicId).stream()
                .map(insp -> VehicleInspectionResponse.from(insp, true))
                .toList();
    }

    public VehicleInspectionResponse assignMechanic(String inspectionId, String mechanicId) {
        VehicleInspection insp = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle inspection not found"));
        if (insp.getStatus() == InspectionStatus.PUBLISHED || insp.getStatus() == InspectionStatus.CANCELLED) {
            throw new BusinessException("Cannot assign mechanic to a published or cancelled inspection", HttpStatus.BAD_REQUEST);
        }

        User mechanic = userRepository.findById(mechanicId)
                .orElseThrow(() -> new ResourceNotFoundException("Mechanic user not found"));
        if (mechanic.getRole() != Role.MECHANIC || !mechanic.isActive()) {
            throw new BusinessException("Target user must be an active workshop mechanic", HttpStatus.BAD_REQUEST);
        }

        insp.setAssignedMechanicId(mechanic.getId());
        insp.setAssignedMechanicName(mechanic.getFullName());
        if (insp.getStatus() == InspectionStatus.REQUESTED) {
            insp.setStatus(InspectionStatus.ASSIGNED);
        }
        VehicleInspection saved = inspectionRepository.save(insp);

        notificationService.notify(
                mechanic.getId(),
                NotificationType.INSPECTION_ASSIGNED,
                "New Vehicle Inspection Assigned",
                "Assigned pre-purchase/vehicle inspection " + saved.getInspectionNumber()
                        + " (" + saved.getManufacturingYear() + " " + saved.getBrand() + " " + saved.getModel() + ").",
                saved.getId()
        );
        return VehicleInspectionResponse.from(saved, true);
    }

    public VehicleInspectionResponse updateMechanicFindings(
            String inspectionId,
            String mechanicId,
            UpdateInspectionFindingsRequest request,
            boolean markCompleted
    ) {
        VehicleInspection insp = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle inspection not found"));
        if (insp.getAssignedMechanicId() == null || !insp.getAssignedMechanicId().equals(mechanicId)) {
            throw new BusinessException("You are not assigned to this inspection", HttpStatus.FORBIDDEN);
        }
        if (insp.getStatus() == InspectionStatus.PUBLISHED || insp.getStatus() == InspectionStatus.CANCELLED) {
            throw new BusinessException("This inspection report is already finalized", HttpStatus.BAD_REQUEST);
        }

        if (request.categoryFindings() != null && !request.categoryFindings().isEmpty()) {
            Map<InspectionCategory, InspectionCategoryObservation> byCat = new LinkedHashMap<>();
            for (InspectionCategory cat : InspectionCategory.values()) {
                InspectionCategoryObservation existing = insp.getCategoryFindings().stream()
                        .filter(o -> o.getCategory() == cat)
                        .findFirst()
                        .orElse(new InspectionCategoryObservation(cat, ConditionRating.NOT_INSPECTED, ""));
                byCat.put(cat, existing);
            }
            for (UpdateInspectionFindingsRequest.CategoryFindingInput input : request.categoryFindings()) {
                InspectionCategory cat;
                try {
                    cat = InspectionCategory.fromValue(input.category());
                } catch (IllegalArgumentException ex) {
                    throw new BusinessException(ex.getMessage(), HttpStatus.BAD_REQUEST);
                }
                byCat.put(cat, new InspectionCategoryObservation(
                        cat,
                        input.conditionRating(),
                        trimToNull(input.observations())
                ));
            }
            insp.setCategoryFindings(new ArrayList<>(byCat.values()));
        }

        if (request.inspectionPhotos() != null) {
            insp.setInspectionPhotos(request.inspectionPhotos().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .toList());
        }
        if (request.mechanicRemarks() != null) {
            insp.setMechanicRemarks(trimToNull(request.mechanicRemarks()));
        }

        if (markCompleted) {
            boolean anyInspected = insp.getCategoryFindings().stream()
                    .anyMatch(f -> f.getConditionRating() != null && f.getConditionRating() != ConditionRating.NOT_INSPECTED);
            if (!anyInspected) {
                throw new BusinessException(
                        "Record observations in at least one inspection category before marking completed",
                        HttpStatus.BAD_REQUEST
                );
            }
            insp.setStatus(InspectionStatus.COMPLETED_BY_MECHANIC);
            insp.setCompletedByMechanicAt(Instant.now());
        } else {
            insp.setStatus(InspectionStatus.IN_PROGRESS);
        }

        VehicleInspection saved = inspectionRepository.save(insp);
        return VehicleInspectionResponse.from(saved, true);
    }

    public VehicleInspectionResponse publishInspection(
            String inspectionId,
            PublishInspectionRequest request
    ) {
        VehicleInspection insp = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle inspection not found"));
        if (insp.getStatus() != InspectionStatus.COMPLETED_BY_MECHANIC) {
            throw new BusinessException(
                    "Mechanic must mark the inspection completed before admin can publish it",
                    HttpStatus.BAD_REQUEST
            );
        }

        insp.setAdminReviewNotes(request != null ? trimToNull(request.adminReviewNotes()) : null);
        insp.setDisclaimer(VehicleInspection.DEFAULT_DISCLAIMER);
        insp.setStatus(InspectionStatus.PUBLISHED);
        insp.setPublishedAt(Instant.now());
        VehicleInspection saved = inspectionRepository.save(insp);

        if (saved.getListingId() != null) {
            listingRepository.findById(saved.getListingId()).ifPresent(car -> {
                car.setPublishedInspectionId(saved.getId());
                listingRepository.save(car);
                if (!car.getSellerId().equals(saved.getRequesterId())) {
                    notificationService.notify(
                            car.getSellerId(),
                            NotificationType.INSPECTION_PUBLISHED,
                            "Inspection Report Published on Your Listing",
                            "AutoCare published inspection report " + saved.getInspectionNumber()
                                    + " for " + car.getTitle() + ".",
                            saved.getId()
                    );
                }
            });
        }

        notificationService.notify(
                saved.getRequesterId(),
                NotificationType.INSPECTION_PUBLISHED,
                "Workshop Inspection Report Published",
                "Verified inspection report " + saved.getInspectionNumber() + " is now ready.",
                saved.getId()
        );
        return VehicleInspectionResponse.from(saved, true);
    }

    private String generateInspectionNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String rand = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "INSP-" + datePart + "-" + rand;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
