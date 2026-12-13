# AutoCare System Architecture

## 1. Overview

**AutoCare** is an Automotive Service, Workshop Management, and Marketplace Platform designed for a single automobile workshop managed by one administrator with multiple specialist mechanics.

### Core Business Roles & Capabilities
- **Administrator (Workshop Manager)**
  - Manages specialist mechanics, workshop departments, and the service catalog.
  - Manages the workshop-owned spare parts inventory and customer orders.
  - Assigns individual repair tasks from job cards to specialist mechanics.
  - Oversees vehicle inspections, invoices, payments, and customer reviews.
- **Specialist Mechanic**
  - Views assigned repair tasks and updates repair/job-card progress.
  - Completes vehicle inspection reports.
- **Customer**
  - Books automobile services and manages their vehicles.
  - Tracks live repair progress on job cards.
  - Requests vehicle inspections.
  - Purchases spare parts sold exclusively by the workshop.
  - Lists personal used cars for sale on the marketplace (used cars are listed only by registered customers).

## 2. High-Level Architecture

```
+-----------------------------------+        HTTPS / REST (JSON + JWT)        +-----------------------------------+
|         AutoCare Frontend         | --------------------------------------> |         AutoCare Backend          |
| React + Vite + JS + Tailwind CSS  |                                         |     Java 21 + Spring Boot 3.4     |
|   React Router DOM + Axios        | <-------------------------------------- | Spring Security + Data MongoDB    |
+-----------------------------------+            CORS Configured              +-----------------------------------+
                                                                                                |
                                                                                                v
                                                                              +-----------------------------------+
                                                                              |           MongoDB Atlas           |
                                                                              +-----------------------------------+
```

- **Frontend**: Single-Page Application (SPA) built with React.js, Vite, JavaScript, Tailwind CSS, React Router DOM, and Axios.
- **Backend**: Modular REST API built with Java 21, Spring Boot, Spring Web, Spring Security (stateless JWT), Spring Data MongoDB, and Bean Validation.
- **Database**: MongoDB Atlas configured strictly via environment variables (`MONGODB_URI`).
- **Media Storage (Planned)**: Cloudinary integration for spare parts, used cars, and inspection media (`CLOUDINARY_*` environment variables).

## 3. Backend Modular Architecture (`com.autocare`)

Each domain module follows a layered structure (`controller`, `service`, `repository`, `model`, `dto`) where appropriate:

| Package | Responsibility |
| --- | --- |
| `config` | Application properties, CORS configuration, MongoDB auditing |
| `security` | Stateless JWT authentication filter, `JwtService`, `SecurityConfig`, `UserDetailsService` |
| `common` | Standard `ApiResponse`, `ApiError`, `GlobalExceptionHandler`, `BaseDocument`, health endpoint |
| `auth` | Authentication endpoints, login/registration flows, token issuance |
| `user` | Core user accounts, credentials, and role model (`ADMIN`, `MECHANIC`, `CUSTOMER`) |
| `customer` | Customer profile details and account preferences |
| `mechanic` | Specialist mechanic profiles, specializations, and availability |
| `vehicle` | Customer vehicle registry and service history references |
| `department` | Workshop specialist departments (e.g., Engine, Electrical, Bodywork) |
| `service` | Workshop service catalog, pricing, and duration estimates |
| `booking` | Customer service appointment scheduling and status lifecycle |
| `jobcard` | Workshop job cards created from bookings for repair tracking |
| `assignment` | Individual repair task assignments from admin to mechanics |
| `product` | Spare parts inventory sold exclusively by the workshop |
| `order` | Customer spare parts orders and fulfillment tracking |
| `usedcar` | Used car marketplace listings created by registered customers |
| `inspection` | Customer-requested vehicle inspections and mechanic reports |
| `invoice` | Itemized billing for completed services and spare part orders |
| `payment` | Payment tracking and transaction records |
| `review` | Customer ratings and feedback for completed services/products |
| `notification` | Status alerts and notifications across roles |

## 4. Frontend Architecture (`frontend/src`)

- `layouts/`: Role-specific and public shell layouts (Navbar, Sidebar, Footer).
- `routes/`: Central route configuration and role-based route guards.
- `context/`: React Context providers (e.g., `AuthContext` for JWT session state).
- `services/`: Axios instance with request/response interceptors and modular API service wrappers.
- `hooks/`: Reusable custom React hooks.
- `components/`: Shared UI primitives and reusable widgets.
- `pages/`: Public landing, auth, marketplace, and error pages.
- `admin/`: Workshop administrator dashboard and management views.
- `mechanic/`: Specialist mechanic task queue and inspection views.
- `customer/`: Customer booking, repair tracker, garage, and used-car listing views.
- `assets/`: Static images, icons, and branding assets.

## 5. Security & Configuration Principles

- **Zero hardcoded secrets**: Database URIs (`MONGODB_URI`), JWT signing keys (`JWT_SECRET`), and future Cloudinary credentials are supplied through environment variables / local `.env` files excluded from Git.
- **CORS**: Explicitly restricted via `CORS_ALLOWED_ORIGINS` (defaults to `http://localhost:5173` for local Vite development).
- **Exception Handling**: `GlobalExceptionHandler` normalizes validation, authentication, authorization, not-found, and unexpected server errors into a consistent JSON `ApiError` structure.
