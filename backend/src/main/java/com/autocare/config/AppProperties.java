package com.autocare.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Jwt jwt = new Jwt();
    private final Cors cors = new Cors();
    private final Cloudinary cloudinary = new Cloudinary();
    private final Workshop workshop = new Workshop();
    private final Razorpay razorpay = new Razorpay();
    private final Whatsapp whatsapp = new Whatsapp();
    private final Mail mail = new Mail();
    private final GoogleMaps googleMaps = new GoogleMaps();
    private final Vault vault = new Vault();
    private final Ai ai = new Ai();

    public Jwt getJwt() {
        return jwt;
    }

    public Cors getCors() {
        return cors;
    }

    public Cloudinary getCloudinary() {
        return cloudinary;
    }

    public Workshop getWorkshop() {
        return workshop;
    }

    public Razorpay getRazorpay() {
        return razorpay;
    }

    public Whatsapp getWhatsapp() {
        return whatsapp;
    }

    public Mail getMail() {
        return mail;
    }

    public GoogleMaps getGoogleMaps() {
        return googleMaps;
    }

    public Vault getVault() {
        return vault;
    }

    public Ai getAi() {
        return ai;
    }

    public static class Jwt {
        private String secret = "";
        private long expirationMs = 86400000L;
        private String cookieName = "autocare_access_token";
        private boolean cookieSecure = false;
        private String cookieSameSite = "Lax";

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getExpirationMs() {
            return expirationMs;
        }

        public void setExpirationMs(long expirationMs) {
            this.expirationMs = expirationMs;
        }

        public String getCookieName() {
            return cookieName;
        }

        public void setCookieName(String cookieName) {
            this.cookieName = cookieName;
        }

        public boolean isCookieSecure() {
            return cookieSecure;
        }

        public void setCookieSecure(boolean cookieSecure) {
            this.cookieSecure = cookieSecure;
        }

        public String getCookieSameSite() {
            return cookieSameSite;
        }

        public void setCookieSameSite(String cookieSameSite) {
            this.cookieSameSite = cookieSameSite;
        }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Cloudinary {
        private String cloudName = "";
        private String apiKey = "";
        private String apiSecret = "";
        private String uploadBaseUrl = "https://api.cloudinary.com/v1_1";

        public String getCloudName() {
            return cloudName;
        }

        public void setCloudName(String cloudName) {
            this.cloudName = cloudName;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getApiSecret() {
            return apiSecret;
        }

        public void setApiSecret(String apiSecret) {
            this.apiSecret = apiSecret;
        }

        public String getUploadBaseUrl() {
            return uploadBaseUrl;
        }

        public void setUploadBaseUrl(String uploadBaseUrl) {
            this.uploadBaseUrl = uploadBaseUrl;
        }
    }

    public static class Workshop {
        private String name = "AutoCare Automotive Workshop";
        private String address = "420 Precision Drive, Motor District, Springfield";
        private String phone = "+1 (555) 014-8820";
        private String email = "service@autocare-workshop.example";
        private double defaultTaxPercent = 10.0;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public double getDefaultTaxPercent() {
            return defaultTaxPercent;
        }

        public void setDefaultTaxPercent(double defaultTaxPercent) {
            this.defaultTaxPercent = defaultTaxPercent;
        }
    }

    public static class Razorpay {
        private String keyId = "";
        private String keySecret = "";
        private String webhookSecret = "";
        private String apiBaseUrl = "https://api.razorpay.com/v1";
        private String currency = "INR";
        private String localTestSecret = "autocare-dev-razorpay-hmac-secret-not-for-prod";

        public String getKeyId() {
            return keyId;
        }

        public void setKeyId(String keyId) {
            this.keyId = keyId;
        }

        public String getKeySecret() {
            return keySecret;
        }

        public void setKeySecret(String keySecret) {
            this.keySecret = keySecret;
        }

        public String getWebhookSecret() {
            return webhookSecret;
        }

        public void setWebhookSecret(String webhookSecret) {
            this.webhookSecret = webhookSecret;
        }

        public String getApiBaseUrl() {
            return apiBaseUrl;
        }

        public void setApiBaseUrl(String apiBaseUrl) {
            this.apiBaseUrl = apiBaseUrl;
        }

        public String getCurrency() {
            return currency;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }

        public String getLocalTestSecret() {
            return localTestSecret;
        }

        public void setLocalTestSecret(String localTestSecret) {
            this.localTestSecret = localTestSecret;
        }
    }

    public static class Whatsapp {
        private boolean enabled = false;
        private String apiBaseUrl = "https://graph.facebook.com";
        private String apiVersion = "v21.0";
        private String phoneNumberId = "";
        private String accessToken = "";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getApiBaseUrl() {
            return apiBaseUrl;
        }

        public void setApiBaseUrl(String apiBaseUrl) {
            this.apiBaseUrl = apiBaseUrl;
        }

        public String getApiVersion() {
            return apiVersion;
        }

        public void setApiVersion(String apiVersion) {
            this.apiVersion = apiVersion;
        }

        public String getPhoneNumberId() {
            return phoneNumberId;
        }

        public void setPhoneNumberId(String phoneNumberId) {
            this.phoneNumberId = phoneNumberId;
        }

        public String getAccessToken() {
            return accessToken;
        }

        public void setAccessToken(String accessToken) {
            this.accessToken = accessToken;
        }
    }

    public static class Mail {
        private boolean enabled = false;
        private String from = "noreply@autocare-workshop.example";
        private String resetUrlBase = "http://localhost:5173/login";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getFrom() {
            return from;
        }

        public void setFrom(String from) {
            this.from = from;
        }

        public String getResetUrlBase() {
            return resetUrlBase;
        }

        public void setResetUrlBase(String resetUrlBase) {
            this.resetUrlBase = resetUrlBase;
        }
    }

    public static class GoogleMaps {
        private double latitude = 37.7749;
        private double longitude = -122.4194;
        private String placeLabel = "AutoCare Automotive Workshop";

        public double getLatitude() {
            return latitude;
        }

        public void setLatitude(double latitude) {
            this.latitude = latitude;
        }

        public double getLongitude() {
            return longitude;
        }

        public void setLongitude(double longitude) {
            this.longitude = longitude;
        }

        public String getPlaceLabel() {
            return placeLabel;
        }

        public void setPlaceLabel(String placeLabel) {
            this.placeLabel = placeLabel;
        }
    }

    public static class Vault {
        private String dir = "private-vault";

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }
    }

    public static class Ai {
        private final ProviderConfig damage = new ProviderConfig();
        private final ProviderConfig valuation = new ProviderConfig();

        public ProviderConfig getDamage() {
            return damage;
        }

        public ProviderConfig getValuation() {
            return valuation;
        }
    }

    public static class ProviderConfig {
        private boolean enabled = false;
        private String apiUrl = "";
        private String apiKey = "";
        private String model = "";
        private String providerName = "External REST Provider";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getApiUrl() {
            return apiUrl;
        }

        public void setApiUrl(String apiUrl) {
            this.apiUrl = apiUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public String getProviderName() {
            return providerName;
        }

        public void setProviderName(String providerName) {
            this.providerName = providerName;
        }
    }
}
