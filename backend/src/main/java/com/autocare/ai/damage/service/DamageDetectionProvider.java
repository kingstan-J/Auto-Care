package com.autocare.ai.damage.service;

import com.autocare.ai.damage.model.DetectedDamageArea;

import java.util.List;

public interface DamageDetectionProvider {

    boolean isConfigured();

    String getProviderName();

    DamageProviderResult analyze(byte[] imageBytes, String contentType, String originalFilename);

    record DamageProviderResult(
            String status,
            String providerName,
            String summary,
            List<DetectedDamageArea> detectedAreas
    ) {
    }
}
