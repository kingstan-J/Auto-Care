package com.autocare.common.upload;

import com.autocare.common.exception.BusinessException;
import com.autocare.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class CloudinaryStorageService {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public CloudinaryStorageService(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).build();
    }

    public boolean isConfigured() {
        AppProperties.Cloudinary cfg = appProperties.getCloudinary();
        return isRealValue(cfg.getCloudName())
                && isRealValue(cfg.getApiKey())
                && isRealValue(cfg.getApiSecret());
    }

    public String uploadImage(MultipartFile file, String safeFolder) {
        AppProperties.Cloudinary cfg = appProperties.getCloudinary();
        if (!isConfigured()) {
            throw new BusinessException("Cloudinary credentials are not configured", HttpStatus.SERVICE_UNAVAILABLE);
        }

        String folderParam = "autocare/" + safeFolder;
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String toSign = "folder=" + folderParam + "&timestamp=" + timestamp + cfg.getApiSecret().trim();
        String signature = sha1Hex(toSign);

        String baseUrl = cfg.getUploadBaseUrl().replaceAll("/+$", "");
        String endpoint = baseUrl + "/" + cfg.getCloudName().trim() + "/image/upload";
        String boundary = "----AutoCareBoundary" + UUID.randomUUID().toString().replace("-", "");

        try {
            byte[] multipartBody = buildMultipartPayload(
                    boundary,
                    cfg.getApiKey().trim(),
                    timestamp,
                    folderParam,
                    signature,
                    file
            );

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(25))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(multipartBody))
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new BusinessException("Cloudinary image upload failed (HTTP " + resp.statusCode() + ")", HttpStatus.BAD_GATEWAY);
            }

            JsonNode json = objectMapper.readTree(resp.body());
            JsonNode secureUrl = json.get("secure_url");
            if (secureUrl == null || secureUrl.asText().isBlank() || !secureUrl.asText().startsWith("https://")) {
                throw new BusinessException("Invalid secure_url returned by Cloudinary", HttpStatus.BAD_GATEWAY);
            }
            return secureUrl.asText();
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Cloudinary upload error: " + ex.getMessage(), HttpStatus.BAD_GATEWAY);
        }
    }

    private byte[] buildMultipartPayload(
            String boundary,
            String apiKey,
            String timestamp,
            String folder,
            String signature,
            MultipartFile file
    ) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeTextField(out, boundary, "api_key", apiKey);
        writeTextField(out, boundary, "timestamp", timestamp);
        writeTextField(out, boundary, "folder", folder);
        writeTextField(out, boundary, "signature", signature);

        String filename = file.getOriginalFilename() != null && !file.getOriginalFilename().isBlank()
                ? file.getOriginalFilename().replace("\"", "")
                : "upload.jpg";
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(("Content-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(file.getBytes());
        out.write("\r\n".getBytes(StandardCharsets.UTF_8));
        out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return out.toByteArray();
    }

    private void writeTextField(ByteArrayOutputStream out, String boundary, String name, String value) throws IOException {
        out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(value.getBytes(StandardCharsets.UTF_8));
        out.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    public static String sha1Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-1 unavailable", ex);
        }
    }

    private boolean isRealValue(String val) {
        return val != null && !val.isBlank() && !val.startsWith("your-");
    }
}
