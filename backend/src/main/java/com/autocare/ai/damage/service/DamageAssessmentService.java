package com.autocare.ai.damage.service;

import com.autocare.ai.damage.dto.DamageAssessmentResponse;
import com.autocare.ai.damage.model.VehicleDamageAssessment;
import com.autocare.ai.damage.repository.DamageAssessmentRepository;
import com.autocare.common.exception.BusinessException;
import com.autocare.common.upload.FileStorageService;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.service.VehicleService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class DamageAssessmentService {

    public static final String IMMUTABLE_DISCLAIMER =
            "Visual photo analysis assists in identifying visible exterior scratches, dents, and damaged body panels only. "
                    + "Photographs cannot reveal hidden mechanical, frame, electrical, or underbody problems, "
                    + "and this assessment never generates guaranteed repair costs. Book an in-person workshop inspection for an accurate quote.";

    private final DamageAssessmentRepository damageRepository;
    private final DamageDetectionProvider damageProvider;
    private final FileStorageService fileStorageService;
    private final VehicleService vehicleService;

    public DamageAssessmentService(
            DamageAssessmentRepository damageRepository,
            DamageDetectionProvider damageProvider,
            FileStorageService fileStorageService,
            VehicleService vehicleService
    ) {
        this.damageRepository = damageRepository;
        this.damageProvider = damageProvider;
        this.fileStorageService = fileStorageService;
        this.vehicleService = vehicleService;
    }

    public DamageAssessmentResponse assessPhoto(
            String customerId,
            MultipartFile file,
            String vehicleId,
            String customerNotes
    ) {
        byte[] imageBytes;
        try {
            imageBytes = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException("Unable to read uploaded vehicle photograph", HttpStatus.BAD_REQUEST);
        }

        String storedUrl = fileStorageService.storeImage(file, "damage-checks");

        VehicleDamageAssessment entity = new VehicleDamageAssessment();
        entity.setCustomerId(customerId);
        if (vehicleId != null && !vehicleId.isBlank()) {
            Vehicle vehicle = vehicleService.getOwnedVehicle(vehicleId, customerId);
            entity.setVehicleId(vehicle.getId());
            entity.setVehicleSummary(vehicle.getManufacturingYear() + " " + vehicle.getBrand() + " " + vehicle.getModel());
        }
        entity.setImageUrl(storedUrl);
        entity.setCustomerNotes(customerNotes != null && !customerNotes.isBlank() ? customerNotes.trim() : null);

        DamageDetectionProvider.DamageProviderResult result = damageProvider.analyze(
                imageBytes,
                file.getContentType(),
                file.getOriginalFilename()
        );
        entity.setAnalysisStatus(result.status());
        entity.setProviderName(result.providerName());
        entity.setSummary(result.summary());
        entity.setDetectedAreas(result.detectedAreas());
        entity.setDisclaimer(IMMUTABLE_DISCLAIMER);
        entity.setCostQuoteGenerated(false);

        return DamageAssessmentResponse.from(damageRepository.save(entity));
    }

    public List<DamageAssessmentResponse> listCustomerAssessments(String customerId) {
        return damageRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(DamageAssessmentResponse::from)
                .toList();
    }
}
