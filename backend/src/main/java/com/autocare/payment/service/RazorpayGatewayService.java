package com.autocare.payment.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.config.AppProperties;
import com.autocare.order.dto.RazorpayOrderInit;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Service
public class RazorpayGatewayService {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final Environment environment;
    private final HttpClient httpClient;

    public RazorpayGatewayService(
            AppProperties appProperties,
            ObjectMapper objectMapper,
            Environment environment
    ) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.environment = environment;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public boolean isLiveMode() {
        String keyId = appProperties.getRazorpay().getKeyId();
        String keySecret = appProperties.getRazorpay().getKeySecret();
        return keyId != null && !keyId.isBlank() && keySecret != null && !keySecret.isBlank();
    }

    public RazorpayOrderInit createGatewayOrder(String receiptNumber, BigDecimal totalAmount) {
        long minorUnits = totalAmount
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        String currency = appProperties.getRazorpay().getCurrency() != null
                && !appProperties.getRazorpay().getCurrency().isBlank()
                ? appProperties.getRazorpay().getCurrency().trim().toUpperCase()
                : "INR";

        if (isLiveMode()) {
            return createRemoteRazorpayOrder(receiptNumber, minorUnits, currency);
        }

        if (isProdProfile()) {
            throw new BusinessException(
                    "Razorpay payment credentials are not configured in production environment",
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }

        String testOrderId = "order_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        return new RazorpayOrderInit(
                testOrderId,
                "rzp_test_autocare_local",
                minorUnits,
                currency,
                "TEST_GATEWAY"
        );
    }

    public boolean verifySignature(String razorpayOrderId, String razorpayPaymentId, String providedSignature) {
        if (razorpayOrderId == null || razorpayPaymentId == null || providedSignature == null) {
            return false;
        }
        String expected = computeHmacSha256Hex(razorpayOrderId + "|" + razorpayPaymentId, activeSecret());
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSignature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public boolean verifyWebhookSignature(String rawBody, String providedSignature) {
        if (rawBody == null || providedSignature == null || providedSignature.isBlank()) {
            return false;
        }
        String secret = activeWebhookSecret();
        if (secret == null || secret.isBlank()) {
            return false;
        }
        String expected = computeHmacSha256Hex(rawBody, secret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSignature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public String computeWebhookSignatureForNonProd(String rawBody) {
        if (isProdProfile()) {
            throw new BusinessException("Test webhook signature disabled in prod", HttpStatus.FORBIDDEN);
        }
        return computeHmacSha256Hex(rawBody, activeWebhookSecret());
    }

    public String fetchPaymentStatus(String razorpayPaymentId) {
        if (razorpayPaymentId == null || razorpayPaymentId.isBlank()) {
            throw new BusinessException("Razorpay payment ID is required", HttpStatus.BAD_REQUEST);
        }
        if (!isLiveMode()) {
            if (isProdProfile()) {
                throw new BusinessException("Razorpay credentials missing", HttpStatus.SERVICE_UNAVAILABLE);
            }
            return "captured";
        }
        try {
            String url = baseUrl() + "/payments/" + razorpayPaymentId.trim();
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(12))
                    .header("Authorization", basicAuthHeader())
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException("Unable to verify payment status with Razorpay", HttpStatus.BAD_GATEWAY);
            }
            JsonNode json = objectMapper.readTree(response.body());
            return json.path("status").asText("unknown");
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Razorpay payment lookup failed", HttpStatus.BAD_GATEWAY);
        }
    }

    public String initiateGatewayRefund(String razorpayPaymentId, BigDecimal amount, String notes) {
        if (razorpayPaymentId == null || razorpayPaymentId.isBlank()) {
            return null;
        }
        if (!isLiveMode() || razorpayPaymentId.startsWith("pay_test_") || razorpayPaymentId.startsWith("pay_verified_")) {
            return "rfnd_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        }
        try {
            long minorUnits = amount.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValueExact();
            String payload = objectMapper.writeValueAsString(Map.of(
                    "amount", minorUnits,
                    "notes", Map.of("reason", notes != null ? notes : "AutoCare refund")
            ));
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl() + "/payments/" + razorpayPaymentId.trim() + "/refund"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", basicAuthHeader())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            HttpResponse<String> response = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException("Razorpay refund gateway call failed", HttpStatus.BAD_GATEWAY);
            }
            JsonNode json = objectMapper.readTree(response.body());
            return json.path("id").asText("rfnd_unknown");
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Razorpay refund communication error", HttpStatus.BAD_GATEWAY);
        }
    }

    public String generateTestSignatureForNonProd(String razorpayOrderId, String razorpayPaymentId) {
        if (isLiveMode() || isProdProfile()) {
            throw new BusinessException("Test signature generation is disabled in live/production mode", HttpStatus.FORBIDDEN);
        }
        return computeHmacSha256Hex(razorpayOrderId + "|" + razorpayPaymentId, activeSecret());
    }

    private RazorpayOrderInit createRemoteRazorpayOrder(String receipt, long amountMinorUnits, String currency) {
        try {
            String keyId = appProperties.getRazorpay().getKeyId().trim();
            String payload = objectMapper.writeValueAsString(Map.of(
                    "amount", amountMinorUnits,
                    "currency", currency,
                    "receipt", receipt,
                    "payment_capture", 1
            ));

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl() + "/orders"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", basicAuthHeader())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            HttpResponse<String> response = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException("Unable to initialize Razorpay payment order", HttpStatus.BAD_GATEWAY);
            }
            JsonNode json = objectMapper.readTree(response.body());
            return new RazorpayOrderInit(
                    json.get("id").asText(),
                    keyId,
                    amountMinorUnits,
                    currency,
                    "LIVE"
            );
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Payment gateway communication failed", HttpStatus.BAD_GATEWAY);
        }
    }

    private String baseUrl() {
        return appProperties.getRazorpay().getApiBaseUrl().replaceAll("/+$", "");
    }

    private String basicAuthHeader() {
        String keyId = appProperties.getRazorpay().getKeyId().trim();
        String keySecret = appProperties.getRazorpay().getKeySecret().trim();
        return "Basic " + Base64.getEncoder()
                .encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
    }

    private String activeSecret() {
        return isLiveMode()
                ? appProperties.getRazorpay().getKeySecret().trim()
                : appProperties.getRazorpay().getLocalTestSecret();
    }

    private String activeWebhookSecret() {
        String ws = appProperties.getRazorpay().getWebhookSecret();
        if (ws != null && !ws.isBlank()) {
            return ws.trim();
        }
        return isProdProfile() ? "" : appProperties.getRazorpay().getLocalTestSecret();
    }

    private boolean isProdProfile() {
        return Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }

    private String computeHmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(raw.length * 2);
            for (byte b : raw) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 signature", ex);
        }
    }
}
