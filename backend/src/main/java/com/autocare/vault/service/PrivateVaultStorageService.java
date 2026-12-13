package com.autocare.vault.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.config.AppProperties;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@Service
public class PrivateVaultStorageService {

    private static final long MAX_BYTES = 8L * 1024 * 1024;
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    private final Path vaultRoot;

    public PrivateVaultStorageService(AppProperties appProperties) {
        this.vaultRoot = Paths.get(appProperties.getVault().getDir()).toAbsolutePath().normalize();
    }

    public StoredPrivateFile storePrivateDocument(String customerId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Document file cannot be empty", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("Document file must be 8 MB or smaller", HttpStatus.BAD_REQUEST);
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        String ext = ALLOWED_TYPES.get(contentType);
        if (ext == null) {
            throw new BusinessException("Only PDF, JPG, PNG, and WebP vehicle documents are allowed", HttpStatus.BAD_REQUEST);
        }

        String safeOwner = customerId.replaceAll("[^a-zA-Z0-9_-]", "");
        String key = safeOwner + "/" + UUID.randomUUID() + ext;
        Path target = vaultRoot.resolve(key).normalize();
        if (!target.startsWith(vaultRoot)) {
            throw new BusinessException("Invalid private storage path", HttpStatus.BAD_REQUEST);
        }
        try {
            Files.createDirectories(target.getParent());
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return new StoredPrivateFile(key, contentType, file.getSize());
        } catch (IOException ex) {
            throw new BusinessException("Failed to store private document securely", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public Resource loadPrivateDocument(String storageKey) {
        Path path = vaultRoot.resolve(storageKey).normalize();
        if (!path.startsWith(vaultRoot) || !Files.exists(path)) {
            throw new BusinessException("Stored document file is unavailable", HttpStatus.NOT_FOUND);
        }
        try {
            return new UrlResource(path.toUri());
        } catch (MalformedURLException ex) {
            throw new BusinessException("Invalid stored document URI", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public void deletePrivateDocument(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        Path path = vaultRoot.resolve(storageKey).normalize();
        if (path.startsWith(vaultRoot)) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
                // Best effort disk cleanup
            }
        }
    }

    public record StoredPrivateFile(String storageKey, String contentType, long sizeBytes) {
    }
}
