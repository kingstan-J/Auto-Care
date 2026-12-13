package com.autocare.vault.service;

import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.notification.model.NotificationType;
import com.autocare.notification.service.NotificationService;
import com.autocare.vault.dto.VehicleDocumentResponse;
import com.autocare.vault.model.DocumentCategory;
import com.autocare.vault.model.VehicleDocument;
import com.autocare.vault.repository.VehicleDocumentRepository;
import com.autocare.vehicle.model.Vehicle;
import com.autocare.vehicle.service.VehicleService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class VehicleDocumentService {

    private final VehicleDocumentRepository documentRepository;
    private final PrivateVaultStorageService vaultStorageService;
    private final VehicleService vehicleService;
    private final NotificationService notificationService;

    public VehicleDocumentService(
            VehicleDocumentRepository documentRepository,
            PrivateVaultStorageService vaultStorageService,
            VehicleService vehicleService,
            NotificationService notificationService
    ) {
        this.documentRepository = documentRepository;
        this.vaultStorageService = vaultStorageService;
        this.vehicleService = vehicleService;
        this.notificationService = notificationService;
    }

    public List<VehicleDocumentResponse> listCustomerDocuments(String customerId) {
        return documentRepository.findAllByCustomerIdOrderByExpiryDateAscCreatedAtDesc(customerId).stream()
                .map(VehicleDocumentResponse::from)
                .toList();
    }

    public VehicleDocumentResponse uploadDocument(
            String customerId,
            MultipartFile file,
            String vehicleId,
            DocumentCategory category,
            String title,
            String documentNumber,
            String issuerName,
            LocalDate issueDate,
            LocalDate expiryDate,
            String notes
    ) {
        Vehicle vehicle = vehicleService.getOwnedVehicle(vehicleId, customerId);
        PrivateVaultStorageService.StoredPrivateFile stored =
                vaultStorageService.storePrivateDocument(customerId, file);

        VehicleDocument doc = new VehicleDocument();
        doc.setCustomerId(customerId);
        doc.setVehicleId(vehicle.getId());
        doc.setVehicleSummary(vehicle.getManufacturingYear() + " " + vehicle.getBrand() + " " + vehicle.getModel());
        doc.setRegistrationNumber(vehicle.getRegistrationNumber());
        doc.setCategory(category != null ? category : DocumentCategory.OTHER);
        doc.setTitle(title != null && !title.isBlank()
                ? title.trim()
                : doc.getCategory().name().replace('_', ' '));
        doc.setDocumentNumber(trimToNull(documentNumber));
        doc.setIssuerName(trimToNull(issuerName));
        doc.setIssueDate(issueDate);
        doc.setExpiryDate(expiryDate);
        doc.setStorageKey(stored.storageKey());
        doc.setOriginalFilename(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document");
        doc.setContentType(stored.contentType());
        doc.setFileSizeBytes(stored.sizeBytes());
        doc.setNotes(trimToNull(notes));

        VehicleDocument saved = documentRepository.save(doc);

        if (expiryDate != null) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
            if (days <= 30) {
                notificationService.notify(
                        customerId,
                        NotificationType.DOCUMENT_EXPIRY,
                        days < 0 ? "Document Expired: " + saved.getTitle() : "Document Expiring Soon: " + saved.getTitle(),
                        saved.getVehicleSummary() + " (" + saved.getRegistrationNumber() + ") "
                                + saved.getTitle() + " expiry date: " + expiryDate + ".",
                        "DOC_EXPIRY:" + saved.getId() + ":" + expiryDate
                );
            }
        }

        return VehicleDocumentResponse.from(saved);
    }

    public DocumentDownload getAuthorizedFile(String docId, String customerId) {
        VehicleDocument doc = documentRepository.findByIdAndCustomerId(docId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle document not found or access denied"));
        Resource resource = vaultStorageService.loadPrivateDocument(doc.getStorageKey());
        return new DocumentDownload(doc.getOriginalFilename(), doc.getContentType(), resource);
    }

    public void deleteDocument(String docId, String customerId) {
        VehicleDocument doc = documentRepository.findByIdAndCustomerId(docId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle document not found or access denied"));
        vaultStorageService.deletePrivateDocument(doc.getStorageKey());
        documentRepository.delete(doc);
    }

    private String trimToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    public record DocumentDownload(String filename, String contentType, Resource resource) {
    }
}
