# AutoCare Phase 9 — Advanced Features, AI Architecture & Cost Documentation

This guide documents the modular Phase 9 advanced features, replaceable AI/ML provider interfaces, strict honesty/safety boundaries, data requirements, and estimated integration costs.

---

## 1. Replaceable AI Services Architecture

Both AI-facing modules isolate external model providers behind clean Java interfaces so AutoCare can swap CV or ML backends via configuration or alternative Spring `@Component` beans without touching core domain logic:

| Module | Interface | Default Implementation | Environment Configuration |
| :--- | :--- | :--- | :--- |
| **AI Vehicle Damage Detection** | `DamageDetectionProvider` | `HttpVisionDamageDetectionProvider` | `AI_DAMAGE_ENABLED`, `AI_DAMAGE_API_URL`, `AI_DAMAGE_API_KEY`, `AI_DAMAGE_MODEL`, `AI_DAMAGE_PROVIDER_NAME` |
| **Used Car Price Estimator** | `PriceEstimationProvider` | `HttpMlPriceEstimationProvider` | `AI_VALUATION_ENABLED`, `AI_VALUATION_API_URL`, `AI_VALUATION_API_KEY`, `AI_VALUATION_MODEL`, `AI_VALUATION_PROVIDER_NAME` |

### Honesty & Safety Guardrails
1. **AI Vehicle Damage Detection (`com.autocare.ai.damage`)**:
   - Detects visible surface categories (`SCRATCH`, `DENT`, `BODY_DAMAGE`, `PANEL_DAMAGE`, `OTHER`) when a real CV provider endpoint is connected.
   - **No Synthetic Detections**: When `AI_DAMAGE_ENABLED=false` or `AI_DAMAGE_API_URL` is blank, AutoCare stores the uploaded image cleanly (`analysisStatus = PROVIDER_NOT_CONFIGURED`) and returns an empty `detectedAreas` list instead of fabricating damage areas.
   - **Immutable Disclaimer & Cost Rule**: Every stored record enforces `costQuoteGenerated = false` and carries a mandatory notice stating photographs cannot reveal hidden mechanical, structural, or internal issues and do not constitute repair quotes.

2. **Used Car Price Estimator (`com.autocare.ai.valuation`)**:
   - Input contract: `brand`, `model`, `year`, `kilometresDriven`, `fuelType`, `transmission`, `ownershipCount`, `condition`, `location`.
   - **ML Endpoint First**: Sends structured JSON to `AI_VALUATION_API_URL` (`Authorization: Bearer {apiKey}`) when enabled.
   - **Real Database Comparables Fallback**: When no external ML model URL is connected, queries **verified non-zero asking prices** from MongoDB `usedCarListings` (`ACTIVE` or `SOLD` matching `brand` and `model`). Requires `>= 3` real comparables.
   - **No Invented Valuations**: If `< 3` real comparables exist and no ML endpoint is configured, returns `status = MODEL_NOT_CONFIGURED` with `null` price bounds and explains exact training/data requirements rather than inventing synthetic market estimates.
   - All outputs are explicitly labeled `approximateOnly = true`.

---

## 2. Data Requirements & Integration Costs

| Capability | Data Requirements | Integration / Hosting Options & Indicative Cost Model |
| :--- | :--- | :--- |
| **Vehicle Exterior Damage CV** | Annotated vehicle exterior photos (scratches, dents, bumper/door/fender/panel bounding boxes, severity labels, multiple lighting angles). | **Self-hosted YOLO/Mask-RCNN microservice** (~GPU cloud instance \$50–\$200/mo + engineering maintenance) OR **Managed Vision APIs** (e.g., Roboflow / Cloud Vision / multimodal Vision LLM: typically metered per-image/token \$0.002–\$0.03 per assessment). |
| **Used Car Resale ML Model** | Historical regional transaction prices (not just asking prices), mileage-at-sale, model year, trim/variant, transmission, fuel type, ownership count, condition grade, and city/state demand index (minimum thousands of regional rows per vehicle segment for accurate regression/XGBoost). | **Python FastAPI + XGBoost/LightGBM container** (~ \$15–\$50/mo on CPU app tier, zero per-request fee) OR **Commercial Market Valuation APIs** (per-VIN/lookup pricing tiers or monthly SaaS subscriptions). |
| **Vehicle Document Vault** | Owner-uploaded RC, insurance, PUC, warranty PDF/JPG/PNG/WebP (`<= 8 MB`). | Private local disk (`APP_VAULT_DIR`) at \$0 or private object storage (e.g., encrypted private S3/GCS bucket with signed short-lived access, ~\$0.02/GB/month). |

---

## 3. Standalone Feature Modules Implemented

1. **AI Vehicle Damage Detection** (`com.autocare.ai.damage`): `POST /api/v1/damage-assessments/me`, `GET /api/v1/damage-assessments/me`
2. **Used Car Price Estimator** (`com.autocare.ai.valuation`): `GET/POST /api/v1/used-cars/estimate-price`
3. **Fuel Mileage Calculator** (`com.autocare.fuel`): `GET/POST/DELETE /api/v1/fuel-logs/me` (validates odometer delta, computes distance, km/L, and cost/km, updates vehicle odometer)
4. **Smart Maintenance Reminders** (`com.autocare.maintenance`): `GET/POST/PUT/PATCH/DELETE /api/v1/maintenance-reminders/me` (oil change, brakes, tyre rotation, battery, AC, periodic maintenance, custom intervals + defaults initializer)
5. **Vehicle Document Vault** (`com.autocare.vault`): `GET/POST/DELETE /api/v1/vehicle-documents/me`, `GET /api/v1/vehicle-documents/me/{id}/file` (strict owner authorization, private storage outside `/uploads`, expiry alerts)
6. **Loyalty & Rewards** (`com.autocare.loyalty`): `GET /api/v1/loyalty/me`, `POST /api/v1/loyalty/me/redeem` (idempotent unique `eventKey` rewards on paid invoices, paid parts orders, and referral registrations; atomic conditional point deduction)
7. **Roadside Assistance Upgrade** (`com.autocare.location`): `POST /api/v1/roadside/me`, `GET /api/v1/admin/roadside`, `PATCH /api/v1/admin/roadside/{id}/status` (supports `BATTERY_JUMP_START`, `FLAT_TYRE`, `TOWING`, `EMERGENCY_MECHANIC`, `OTHER`, custom `contactNumber`, and Google Maps coordinates)
8. **Automotive Community & Knowledge Hub** (`com.autocare.knowledge`): `GET /api/v1/knowledge`, `POST /api/v1/knowledge/submit`, `GET/POST/PUT/PATCH/DELETE /api/v1/admin/knowledge` (admin moderation queue `PENDING_MODERATION` -> `APPROVED`/`REJECTED`)
9. **Ask a Mechanic** (`com.autocare.askmechanic`): `GET/POST /api/v1/ask-mechanic/me`, `GET /api/v1/mechanic-qa/questions`, `POST /api/v1/mechanic-qa/questions/{id}/reply` (text + image attachments + `inspectionRequired` flag & mandatory advisory)
10. **Garage Analytics** (`com.autocare.analytics`): `GET /api/v1/admin/analytics` (real MongoDB aggregations for monthly revenue, daily bookings, completed/pending jobs, popular services, mechanic workload, spare-parts sales, stock alerts, customer growth, and used-car inspection stats)
