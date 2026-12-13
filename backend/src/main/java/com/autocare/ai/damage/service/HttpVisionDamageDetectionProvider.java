package com.autocare.ai.damage.service;

import com.autocare.ai.damage.model.DamageType;
import com.autocare.ai.damage.model.DetectedDamageArea;
import com.autocare.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class HttpVisionDamageDetectionProvider implements DamageDetectionProvider {

    private static final Logger log = LoggerFactory.getLogger(HttpVisionDamageDetectionProvider.class);

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public HttpVisionDamageDetectionProvider(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public boolean isConfigured() {
        AppProperties.ProviderConfig cfg = appProperties.getAi().getDamage();
        return cfg.isEnabled() && cfg.getApiUrl() != null && !cfg.getApiUrl().isBlank();
    }

    @Override
    public String getProviderName() {
        return appProperties.getAi().getDamage().getProviderName();
    }

    @Override
    public DamageProviderResult analyze(byte[] imageBytes, String contentType, String originalFilename) {
        AppProperties.ProviderConfig cfg = appProperties.getAi().getDamage();
        if (!isConfigured()) {
            return new DamageProviderResult(
                    "PROVIDER_NOT_CONFIGURED",
                    getProviderName(),
                    "External Computer Vision API (AI_DAMAGE_API_URL) is not configured. Photograph saved without fabricated damage detections.",
                    List.of()
            );
        }

        try {
            Map<String, Object> bodyMap = new HashMap<>();
            bodyMap.put("model", cfg.getModel() != null ? cfg.getModel() : "");
            bodyMap.put("filename", originalFilename != null ? originalFilename : "vehicle.jpg");
            bodyMap.put("contentType", contentType != null ? contentType : "image/jpeg");
            bodyMap.put("imageBase64", Base64.getEncoder().encodeToString(imageBytes));
            bodyMap.put("categories", List.of("SCRATCH", "DENT", "BODY_DAMAGE", "PANEL_DAMAGE"));

            String payload = objectMapper.writeValueAsString(bodyMap);
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(cfg.getApiUrl().trim()))
                    .timeout(Duration.ofSeconds(25))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload));

            if (cfg.getApiKey() != null && !cfg.getApiKey().isBlank()) {
                reqBuilder.header("Authorization", "Bearer " + cfg.getApiKey().trim());
            }

            HttpResponse<String> response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return new DamageProviderResult(
                        "PROVIDER_ERROR",
                        getProviderName(),
                        "External Computer Vision API returned HTTP " + response.statusCode() + ".",
                        List.of()
                );
            }

            JsonNode root = objectMapper.readTree(response.body());
            List<DetectedDamageArea> areas = new ArrayList<>();
            JsonNode findingsNode = root.path("findings");
            if (findingsNode.isArray()) {
                for (JsonNode item : findingsNode) {
                    DamageType type = parseType(item.path("damageType").asText("OTHER"));
                    double rawConf = item.path("confidence").asDouble(0.0);
                    double pct = rawConf <= 1.0 ? rawConf * 100.0 : rawConf;
                    pct = Math.max(0.0, Math.min(100.0, Math.round(pct * 10.0) / 10.0));
                    areas.add(new DetectedDamageArea(
                            type,
                            item.path("panelLocation").asText("Exterior Panel"),
                            item.path("description").asText("Visible surface damage reported by vision model"),
                            pct,
                            item.path("severity").asText("MODERATE").toUpperCase(Locale.ROOT),
                            item.path("boundingBox").isMissingNode() || item.path("boundingBox").isNull()
                                    ? null
                                    : item.path("boundingBox").asText()
                    ));
                }
            }
            String summary = root.path("summary").asText(
                    areas.isEmpty()
                            ? "No visible exterior scratches, dents, or panel damage flagged by the configured vision API."
                            : areas.size() + " visible exterior area(s) flagged for mechanic inspection."
            );
            return new DamageProviderResult("ANALYZED", getProviderName(), summary, areas);
        } catch (Exception ex) {
            log.warn("Damage detection HTTP call failed: {}", ex.getMessage());
            return new DamageProviderResult(
                    "PROVIDER_ERROR",
                    getProviderName(),
                    "Unable to reach configured Computer Vision API: " + ex.getMessage(),
                    List.of()
            );
        }
    }

    private DamageType parseType(String raw) {
        if (raw == null) return DamageType.OTHER;
        try {
            return DamageType.valueOf(raw.trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
        } catch (IllegalArgumentException ex) {
            return DamageType.OTHER;
        }
    }
}
