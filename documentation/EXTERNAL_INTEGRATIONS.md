# AutoCare Phase 8 — External API Integrations Guide

This document describes how AutoCare integrates **Google Maps**, **WhatsApp Business Platform (Meta Cloud API)**, **Razorpay**, **Cloudinary**, and **SMTP Email** without hardcoding private secrets or altering core Phases 1–7 behavior.

> [!IMPORTANT]
> Never commit real API keys, webhook secrets, SMTP passwords, or Meta access tokens to Git. Configure all credentials exclusively via environment variables (`backend/.env` and `frontend/.env`). Private credentials live only on the Spring Boot backend and are never exposed in public API responses or React bundles.

---

## 1. Google Maps & Location Services

### Capabilities
- **Workshop Locator & Directions**: Public endpoint `GET /api/v1/public/location-config` serves configurable workshop address, latitude/longitude, place label, Google Maps turn-by-turn directions URL (`https://www.google.com/maps/dir/?api=1&destination={lat},{lng}`), and workshop hub details.
- **Customer Pickup Pin during Booking**: `Booking` supports optional `pickupAddress`, `pickupLatitude` (`-90..90`), and `pickupLongitude` (`-180..180`) captured via `CustomerLocationPicker` inside the 9-step service booking wizard (`BookServicePage.jsx`).
- **Roadside Assistance Location Sharing**:
  - Customers submit GPS or manual coordinates via `POST /api/v1/roadside/me` (`RoadsideAssistanceRequest` in `roadsideRequests`), generating a direct Google Maps pin URL (`https://www.google.com/maps?q={lat},{lng}`).
  - Customers list/cancel requests (`GET /api/v1/roadside/me`, `PATCH /api/v1/roadside/me/{requestId}/cancel`).
  - Admins view all requests and update dispatch status (`REQUESTED`, `DISPATCHED`, `EN_ROUTE`, `RESOLVED`) via `GET /api/v1/admin/roadside` and `PATCH /api/v1/admin/roadside/{requestId}/status`.

### Configuration
Backend (`backend/.env`):
- `WORKSHOP_NAME`
- `WORKSHOP_ADDRESS`
- `WORKSHOP_LATITUDE`
- `WORKSHOP_LONGITUDE`
- `WORKSHOP_PLACE_LABEL`

Frontend (`frontend/.env`):
- `VITE_WORKSHOP_LAT`, `VITE_WORKSHOP_LNG` (fallback coordinates)
- `VITE_GOOGLE_MAPS_API_KEY` (HTTP-referrer restricted browser Maps Embed API key; when unset, `WorkshopMapPanel.jsx` displays configurable coordinates, workshop hub hours, and direct Google Maps turn-by-turn direction links cleanly without error)

---

## 2. Official WhatsApp Business Platform API

### Capabilities
`WhatsappNotificationService` dispatches official Meta Graph API text messages (`POST {apiBaseUrl}/{apiVersion}/{phoneNumberId}/messages`) with `Authorization: Bearer {accessToken}` and `"messaging_product": "whatsapp"` for:
- Booking confirmations (`BOOKING_CONFIRMATION`)
- Appointment reminders (`APPOINTMENT_REMINDER`)
- Vehicle received & repair progress / recommendation alerts (`VEHICLE_RECEIVED`, `REPAIR_PROGRESS`, `RECOMMENDATION_ADDED`)
- Vehicle ready notifications (`VEHICLE_READY`)
- Spare parts order confirmation / delivery / refund updates (`ORDER_CONFIRMED`, `ORDER_STATUS_UPDATED`, `ORDER_REFUNDED`)
- Used-car marketplace enquiries (`LISTING_ENQUIRY`)
- Roadside assistance requests & dispatch status updates (`ROADSIDE_REQUESTED`, `ROADSIDE_UPDATED`)

### Reliability & Security
- **Deduplication**: Stored in MongoDB `notificationDeliveries` with a unique compound index on `(channel, eventKey)` so duplicate events do not double-send.
- **Graceful Degradation**: If `WHATSAPP_ENABLED=false`, credentials are missing, or Meta Graph API returns a non-2xx status, the delivery row is recorded as `SKIPPED` or `FAILED` without breaking the primary booking/order/workshop API request.
- Uses strictly the official Meta Cloud API; no unofficial browser or device automation is used.

### Configuration
Backend (`backend/.env`):
- `WHATSAPP_ENABLED=true`
- `WHATSAPP_API_VERSION=v21.0`
- `WHATSAPP_PHONE_NUMBER_ID=<your-meta-phone-number-id>`
- `WHATSAPP_ACCESS_TOKEN=<your-meta-system-user-access-token>`

---

## 3. Razorpay Payments, Refunds & Webhooks

### Capabilities
- **Spare Parts Orders**: `POST /api/v1/orders` -> `POST /api/v1/payments/razorpay/verify` -> HMAC-SHA256 signature verification (`orderId|paymentId`).
- **Service Invoices Online Payment**:
  - `POST /api/v1/invoices/me/{invoiceId}/razorpay/order` creates a Razorpay order and attaches `razorpayOrderId` to the `Invoice`.
  - `POST /api/v1/payments/razorpay/verify-invoice` verifies HMAC-SHA256 signature, records a `Payment`, and marks the invoice `PAID`.
- **Gateway Payment Status Verification**: `GET /api/v1/payments/razorpay/status/{razorpayPaymentId}` queries `GET /payments/{id}` via `RazorpayGatewayService` using Basic Auth (`keyId:keySecret`).
- **Gateway Refund Processing**: `OrderService.processAdminRefund(...)` invokes `RazorpayGatewayService.initiateGatewayRefund(...)` (`POST /payments/{id}/refund`) when the original payment was processed via Razorpay.
- **Webhook Verification & Idempotent Reconciliation**:
  - `POST /api/v1/webhooks/razorpay` validates `X-Razorpay-Signature` using HMAC-SHA256 over the exact raw request body (`RAZORPAY_WEBHOOK_SECRET`).
  - Records processed event keys in `processedWebhooks` (`@Indexed(unique = true)` on `eventKey`) to prevent duplicate reconciliation on retries.
  - Reconciles `payment.captured` (Orders & Invoices), `payment.failed`, and `refund.processed` (`PaymentRepository.findByRazorpayPaymentId`).

### Non-Production Local Test Mode
When `RAZORPAY_KEY_ID` / `RAZORPAY_KEY_SECRET` are unset outside the `prod` Spring profile, Razorpay uses deterministic local test order creation and HMAC signature helpers (`/api/v1/payments/razorpay/test-checkout-sign` and `/test-invoice-sign`). Those test-sign endpoints return `403 FORBIDDEN` when live keys or `prod` profile are active.

### Configuration
Backend (`backend/.env`):
- `RAZORPAY_KEY_ID`
- `RAZORPAY_KEY_SECRET`
- `RAZORPAY_WEBHOOK_SECRET`
- `RAZORPAY_CURRENCY=INR`

---

## 4. Cloudinary Image Storage

### Capabilities
`UploadController` (`POST /api/v1/uploads/images`) and `FileStorageService` support image uploads across:
- Workshop photos (`workshop`)
- Service images (`services`)
- Spare parts images (`products`)
- Used-car photos (`used-cars`)
- Vehicle inspection photos (`inspections`)
- Mechanic repair photos (`repairs`)

### Security & Validation
- Enforces file size limit (`<= 5 MB`), allowed MIME types (`image/jpeg`, `image/png`, `image/webp`), allowed extensions (`.jpg`, `.jpeg`, `.png`, `.webp`), and folder allowlist (`workshop`, `services`, `products`, `used-cars`, `inspections`, `repairs`, `general`).
- `CloudinaryStorageService` computes an official SHA-1 signature (`folder=autocare/{folder}&timestamp={epoch}{apiSecret}`) server-side so `CLOUDINARY_API_SECRET` is never exposed to clients, and verifies that the returned `secure_url` starts with `https://`.
- When Cloudinary environment variables are blank locally, uploads fall back safely to `/uploads/{folder}/...` on local disk.

### Configuration
Backend (`backend/.env`):
- `CLOUDINARY_CLOUD_NAME`
- `CLOUDINARY_API_KEY`
- `CLOUDINARY_API_SECRET`

---

## 5. Email Notifications & Password Reset

### Capabilities
`EmailNotificationService` (backed by Spring Boot `JavaMailSender` when enabled) sends:
- **Registration confirmation** (`AuthService.registerCustomer`)
- **Booking confirmation** (`NotificationService` -> `BOOKING_CONFIRMATION`)
- **Invoice issued** (`NotificationService` -> `INVOICE_ISSUED`)
- **Order confirmation** (`NotificationService` -> `ORDER_CONFIRMED`)
- **Password reset** (`POST /api/v1/auth/forgot-password` & `POST /api/v1/auth/reset-password`)

### Password Reset Security
- Forgot-password requests generate a high-entropy 32-byte random URL-safe token (`SecureRandom`), store **only its SHA-256 hex digest** in `passwordResetTokens` with a 15-minute expiry (`used = false`), and return a generic `200 OK` message regardless of whether the email exists (preventing email enumeration).
- Resetting the password hashes the new password with BCrypt, marks the token `used`, and increments `user.tokenVersion` so all existing JWT sessions are immediately invalidated.
- Email dispatches are deduplicated in `notificationDeliveries` via unique `(channel, eventKey)`.

### Configuration
Backend (`backend/.env`):
- `MAIL_ENABLED=true`
- `MAIL_HOST` (e.g. `localhost` for local Mailpit/MailHog SMTP testing on port `1025`, or your SMTP relay)
- `MAIL_PORT`
- `MAIL_USERNAME` / `MAIL_PASSWORD`
- `MAIL_SMTP_AUTH` / `MAIL_SMTP_STARTTLS`
- `MAIL_FROM`
- `MAIL_RESET_URL_BASE=http://localhost:5173/login`
