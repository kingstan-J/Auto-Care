package com.autocare.vault.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.security.AuthenticatedUser;
import com.autocare.vault.dto.VehicleDocumentResponse;
import com.autocare.vault.model.DocumentCategory;
import com.autocare.vault.service.VehicleDocumentService;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/vehicle-documents/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerVehicleDocumentController {

    private final VehicleDocumentService documentService;

    public CustomerVehicleDocumentController(VehicleDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public ApiResponse<List<VehicleDocumentResponse>> listMyDocuments(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(documentService.listCustomerDocuments(currentUser.getUserId()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<VehicleDocumentResponse>> uploadDocument(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam("file") MultipartFile file,
            @RequestParam("vehicleId") String vehicleId,
            @RequestParam("category") DocumentCategory category,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "documentNumber", required = false) String documentNumber,
            @RequestParam(value = "issuerName", required = false) String issuerName,
            @RequestParam(value = "issueDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
            @RequestParam(value = "expiryDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
            @RequestParam(value = "notes", required = false) String notes
    ) {
        VehicleDocumentResponse created = documentService.uploadDocument(
                currentUser.getUserId(),
                file,
                vehicleId,
                category,
                title,
                documentNumber,
                issuerName,
                issueDate,
                expiryDate,
                notes
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Private vehicle document stored in vault", created));
    }

    @GetMapping("/{documentId}/file")
    public ResponseEntity<Resource> downloadDocument(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String documentId
    ) {
        VehicleDocumentService.DocumentDownload download =
                documentService.getAuthorizedFile(documentId, currentUser.getUserId());
        String safeName = download.filename().replaceAll("[^a-zA-Z0-9._-]", "_");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeName + "\"")
                .body(download.resource());
    }

    @DeleteMapping("/{documentId}")
    public ApiResponse<Void> deleteDocument(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String documentId
    ) {
        documentService.deleteDocument(documentId, currentUser.getUserId());
        return ApiResponse.ok("Vehicle document removed from vault", null);
    }
}
