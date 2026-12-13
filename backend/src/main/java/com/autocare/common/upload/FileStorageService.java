package com.autocare.common.upload;

import com.autocare.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );
    private static final Set<String> ALLOWED_FOLDERS = Set.of(
            "workshop",
            "services",
            "products",
            "used-cars",
            "inspections",
            "repairs",
            "damage-checks",
            "ask-mechanic",
            "knowledge",
            "general"
    );

    private final Path uploadRoot;
    private final CloudinaryStorageService cloudinaryStorageService;

    public FileStorageService(
            @Value("${app.upload.dir:uploads}") String uploadDir,
            CloudinaryStorageService cloudinaryStorageService
    ) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.cloudinaryStorageService = cloudinaryStorageService;
    }

    public String storeImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Image file cannot be empty", HttpStatus.BAD_REQUEST);
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("Image file must be 5 MB or smaller", HttpStatus.BAD_REQUEST);
        }

        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        String extension = ALLOWED_CONTENT_TYPES.get(contentType);
        if (extension == null) {
            throw new BusinessException("Only JPG, PNG, and WebP images are allowed", HttpStatus.BAD_REQUEST);
        }

        String safeFolder = folder == null ? "general" : folder.replaceAll("[^a-zA-Z0-9_-]", "");
        if (safeFolder.isBlank()) {
            safeFolder = "general";
        }
        if (!ALLOWED_FOLDERS.contains(safeFolder)) {
            throw new BusinessException("Unsupported image folder category: " + safeFolder, HttpStatus.BAD_REQUEST);
        }

        if (cloudinaryStorageService.isConfigured()) {
            return cloudinaryStorageService.uploadImage(file, safeFolder);
        }

        String filename = UUID.randomUUID() + extension;
        Path targetDir = uploadRoot.resolve(safeFolder).normalize();
        if (!targetDir.startsWith(uploadRoot)) {
            throw new BusinessException("Invalid upload folder", HttpStatus.BAD_REQUEST);
        }

        try {
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(filename).normalize();
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/" + safeFolder + "/" + filename;
        } catch (IOException ex) {
            throw new BusinessException("Failed to store uploaded image", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public Path getUploadRoot() {
        return uploadRoot;
    }
}
