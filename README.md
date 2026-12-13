# AutoCare — Automotive Workshop Management, Spare Parts Store & Used Car Marketplace

AutoCare is a full-stack web platform built for a single automobile workshop overseen by one workshop administrator with specialist mechanics, customer service tracking, single-vendor spare-parts e-commerce, customer-to-customer used-car listings & workshop inspections, external API integrations, and modular AI/vehicle-ownership tools.

---

## 1. Business Architecture & User Roles

- **Workshop Administrator (`ADMIN`)**: Manages service departments, workshop services, specialist mechanics, customer accounts, appointment confirmation/job-card dispatch, manual mechanic assignments, delivery confirmation, PDF invoice generation, workshop spare-parts inventory & orders, used-car inspections, roadside dispatch, Knowledge Hub moderation, and live database analytics.
- **Specialist Mechanic (`MECHANIC`)**: Views and executes only their assigned repair tasks, logs parts used, uploads repair photos, completes vehicle inspection reports, and answers customer "Ask a Mechanic" questions.
- **Customer (`CUSTOMER`)**: Registers/manages vehicles, books multi-service appointments with cost estimation & repair tracking, pays invoices (counter or Razorpay online), shops AutoCare workshop spare parts, lists personal used cars for sale & requests inspections, uses Google Maps roadside assistance, AI exterior photo check, fuel mileage calculator, smart maintenance reminders, private vehicle document vault, and loyalty rewards.

---

## 2. Technology Stack

- **Frontend**: React 19, Vite 8 (`React.lazy` code-split routes), Tailwind CSS v4, React Router DOM, Axios, Lucide Icons, Oxlint
- **Backend**: Java 21, Spring Boot 3.4.4, Spring Web, Spring Security, Spring Data MongoDB, Spring Mail, JJWT 0.12.6, OpenPDF 2.0.3, Maven
- **Database**: MongoDB / MongoDB Atlas
- **External Integrations**: Google Maps, Official WhatsApp Business Platform API, Razorpay (orders, verification, refunds & webhooks), Cloudinary signed uploads, SMTP Email, replaceable external CV & ML HTTP interfaces

---

## 3. Repository Structure

```text
AutoCare/
├── backend/                     # Java 21 Spring Boot REST API + Dockerfile
├── frontend/                    # React + Vite SPA + vercel.json
├── documentation/
│   ├── architecture.md          # Core system architecture
│   ├── EXTERNAL_INTEGRATIONS.md # Maps, WhatsApp, Razorpay, Cloudinary & Email setup
│   ├── ADVANCED_FEATURES_AI.md  # Replaceable AI architecture, limitations & cost estimates
│   └── AutoCare-Phase3-Auth.postman_collection.json
├── render.yaml                  # Render backend deployment blueprint
└── README.md
```

---

## 4. Installation & Local Setup

### Prerequisites
- **Java 21** (JDK 21+)
- **Node.js 20+** and **npm**
- **MongoDB 7+** locally (`mongodb://localhost:27017/autocare`) or **MongoDB Atlas** cluster

### MongoDB Setup
1. Local development: Ensure `mongod` is running on `localhost:27017`. Auto-index creation is enabled (`MONGODB_AUTO_INDEX_CREATION=true`).
2. Production (MongoDB Atlas):
   - Create an Atlas cluster, configure a database user with read/write privileges on `autocare`, restrict network IP access appropriately (or Render egress CIDR), and copy the SRV URI into `MONGODB_URI`.
   - Enable Atlas Automated Backups / Point-in-Time Recovery in Atlas Cluster Backup settings before launch.

### Environment Variables

Create `.env` files from the provided templates (never commit `.env` files):

```powershell
Copy-Item backend\.env.example backend\.env
Copy-Item frontend\.env.example frontend\.env
```

Key Backend Variables (`backend/.env`):
- `SPRING_PROFILES_ACTIVE`: `dev` locally (`DevDataSeeder` seeds demo accounts/catalog); **always `prod` in production**.
- `MONGODB_URI`: MongoDB connection string.
- `JWT_SECRET`: Strong Base64-encoded 256-bit+ key:
  ```powershell
  [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
  ```
- `JWT_COOKIE_SECURE` / `JWT_COOKIE_SAME_SITE`: `false` / `Lax` for localhost HTTP; `true` / `None` for cross-origin HTTPS (`Vercel` -> `Render`).
- `CORS_ALLOWED_ORIGINS`: Comma-separated frontend origins (e.g. `https://autocare.vercel.app`).
- **Integrations**: See [documentation/EXTERNAL_INTEGRATIONS.md](documentation/EXTERNAL_INTEGRATIONS.md) and [documentation/ADVANCED_FEATURES_AI.md](documentation/ADVANCED_FEATURES_AI.md) for Cloudinary, Razorpay, WhatsApp Cloud API, SMTP Mail, Google Maps, Vault storage, and AI endpoint environment variables.

Key Frontend Variables (`frontend/.env`):
- `VITE_API_BASE_URL`: Backend REST base URL (`http://localhost:8080/api/v1` locally, `https://<your-backend>.onrender.com/api/v1` in Vercel).
- `VITE_GOOGLE_MAPS_API_KEY`: Optional HTTP-referrer restricted browser Maps Embed key.

---

## 5. Running Locally

### Start Backend
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
Verify health: `GET http://localhost:8080/api/v1/health`

### Start Frontend
```powershell
cd frontend
npm install
npm run dev
```
Open: `http://localhost:5173`

*(Note: `dev` profile sample accounts in local dev only: Admin `admin@autocare.local` / `AutoCareAdmin#2026`, Mechanic `mechanic@autocare.local` / `AutoCareMech#2026`, Customer `customer@autocare.local` / `AutoCareCust#2026`.)*

---

## 6. Core API Documentation Overview

All endpoints are prefixed by `/api/v1` and return JSON envelopes `{ success, message, data, timestamp }`:

- **Auth & Users**: `POST /auth/register`, `/auth/login`, `/auth/admin/login`, `/auth/mechanic/login`, `/auth/logout`, `/auth/forgot-password`, `/auth/reset-password`, `GET /auth/me`, `GET /auth/csrf`, `PUT /users/me`, `PUT /users/me/password`
- **Public Catalog & Location**: `GET /health`, `/departments`, `/services`, `/products`, `/products/paged`, `/products/{id}`, `/used-cars`, `/used-cars/paged`, `/used-cars/{id}`, `/public/location-config`, `POST /used-cars/estimate-price`, `GET /knowledge`, `POST /knowledge/{id}/helpful`, `GET /reviews`
- **Customer Portal (`ROLE_CUSTOMER`)**: `/vehicles/me/**`, `/bookings/me/**`, `/jobcards/me/**`, `/invoices/me/**` (`/{id}/pdf`, `/{id}/razorpay/order`), `/orders/**`, `/wishlist/me/**`, `/payments/razorpay/**`, `/used-cars/me/**`, `/inspections/me/**`, `/roadside/me/**`, `/damage-assessments/me/**`, `/fuel-logs/me/**`, `/maintenance-reminders/me/**`, `/vehicle-documents/me/**`, `/loyalty/me/**`, `/ask-mechanic/me/**`
- **Mechanic Portal (`ROLE_MECHANIC`)**: `/mechanics/me/**`, `/inspections/mechanic/**`, `/mechanic-qa/**`
- **Admin Console (`ROLE_ADMIN`)**: `/admin/dashboard`, `/admin/analytics`, `/admin/departments/**`, `/admin/services/**`, `/admin/mechanics/**`, `/admin/customers/**`, `/admin/bookings/**` (`/paged`), `/admin/jobcards/**`, `/admin/assignments/**`, `/admin/invoices/**`, `/admin/products/**`, `/admin/orders/**`, `/admin/inspections/**`, `/admin/roadside/**`, `/admin/knowledge/**`, `/mechanic-qa/**`
- **Webhooks**: `POST /webhooks/razorpay` (HMAC-SHA256 `X-Razorpay-Signature` verified)

---

## 7. Testing Instructions

### Backend Tests (JUnit 5 + Spring Boot Test)
Requires local MongoDB on `localhost:27017` (or set `MONGODB_URI`):
```powershell
cd backend
.\mvnw.cmd test package
```
Runs 9 integration test suites covering Authentication/Security, Customer Billing & Tracking, Workshop Multi-Mechanic Assignment, Spare Parts E-Commerce + Concurrency, Used Car Marketplace & Inspections, External Integrations (Maps, WhatsApp Cloud API, Razorpay Webhooks, Cloudinary, Email Reset), Phase 9 Advanced Modules, and Phase 10 Production Readiness.

### Frontend Lint & Production Build
```powershell
cd frontend
npm run lint
npm run build
```

---

## 8. Production Deployment Instructions

### A. Database (MongoDB Atlas) & Media (Cloudinary)
1. Provision MongoDB Atlas M10+ (or M0 starter for staging) with automated snapshots/backups enabled.
2. Create a Cloudinary account and collect `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET`.

### B. Backend on Render (Docker)
1. Connect your repository to Render using [render.yaml](render.yaml) (uses [backend/Dockerfile](backend/Dockerfile) with Java 21 multi-stage build and non-root runtime user).
2. Configure all `sync: false` secrets in Render Dashboard:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `MONGODB_URI=<Atlas SRV URI>`
   - `JWT_SECRET=<256-bit Base64 secret>`
   - `JWT_COOKIE_SECURE=true`
   - `JWT_COOKIE_SAME_SITE=None`
   - `CORS_ALLOWED_ORIGINS=https://<your-app>.vercel.app`
   - Cloudinary, Razorpay (`RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`), WhatsApp, and SMTP credentials.
3. Render automatically terminates HTTPS and monitors `/api/v1/health`. Attach a persistent disk mounted at `/app/private-vault` (with `APP_VAULT_DIR=/app/private-vault`) or integrate encrypted private object storage if retaining Private Document Vault uploads across container restarts.
4. Configure Razorpay Dashboard webhook URL to `https://<your-backend>.onrender.com/api/v1/webhooks/razorpay`.

### C. Frontend on Vercel
1. Import the repository into Vercel with Root Directory set to `frontend` (configured by [frontend/vercel.json](frontend/vercel.json) with SPA rewrites, immutable asset caching, and security headers).
2. Set Vercel Environment Variables:
   - `VITE_API_BASE_URL=https://<your-backend>.onrender.com/api/v1`
   - `VITE_WORKSHOP_LAT`, `VITE_WORKSHOP_LNG`, and optional referrer-restricted `VITE_GOOGLE_MAPS_API_KEY`.
3. Deploy and verify `https://<your-app>.vercel.app` over HTTPS.
