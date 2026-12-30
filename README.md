<div align="center">

<img src="logo.png" alt="BuildBid Logo" width="140" />

# BuildBid

**One Platform for Smarter Construction Planning, Cost Estimation and Contractor Bidding.**

*स्मार्ट निर्माण योजना, लागत अनुमान और ठेकेदारों की बोली प्रक्रिया के लिए एक संपूर्ण मंच।*

<br />

[![Live Frontend](https://img.shields.io/badge/Live_Frontend-buildbid--1.onrender.com-0A66C2?style=for-the-badge&logo=render&logoColor=white)](https://buildbid-1.onrender.com/)
[![Backend API](https://img.shields.io/badge/Backend_API-buildbid--ap3j.onrender.com-1F2937?style=for-the-badge&logo=spring&logoColor=white)](https://buildbid-ap3j.onrender.com/)
[![GitHub Repo](https://img.shields.io/badge/GitHub-Repository-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/Om-kumar-pandey/BuildBid)

<br />

![Java 17](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot 3.4.5](https://img.shields.io/badge/Spring_Boot-3.4.5-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-JWT_%2B_BCrypt-6DB33F?style=flat-square&logo=springsecurity&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-JPA_%2F_Hibernate-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Build-C71A36?style=flat-square&logo=apachemaven&logoColor=white)
![HTML5](https://img.shields.io/badge/HTML5-Frontend-E34F26?style=flat-square&logo=html5&logoColor=white)
![CSS3](https://img.shields.io/badge/CSS3-Styling-1572B6?style=flat-square&logo=css3&logoColor=white)
![JavaScript](https://img.shields.io/badge/JavaScript-Vanilla-F7DF1E?style=flat-square&logo=javascript&logoColor=black)
![Docker](https://img.shields.io/badge/Docker-Multi--Stage-2496ED?style=flat-square&logo=docker&logoColor=white)
![JUnit 5](https://img.shields.io/badge/JUnit_5-Testing-25A162?style=flat-square&logo=junit5&logoColor=white)

<br />

<img src="hero-building.jpg" alt="BuildBid Architectural Hero Banner" width="100%" />

</div>

---

## Table of Contents

- [About BuildBid](#about-buildbid)
- [Problem Statement, Solution & Objectives](#problem-statement-solution--objectives)
- [Key Features](#key-features)
- [User Roles & Role-Based Capabilities](#user-roles--role-based-capabilities)
- [Platform Workflows](#platform-workflows)
- [Technology Stack](#technology-stack)
- [System Architecture](#system-architecture)
- [Repository Structure](#repository-structure)
- [Backend & Frontend Architecture](#backend--frontend-architecture)
- [Database Architecture](#database-architecture)
- [API Documentation](#api-documentation)
- [Authentication & Security](#authentication--security)
- [Core Domain Modules](#core-domain-modules)
  - [Cost Estimation Engine](#cost-estimation-engine)
  - [Contractor Bidding System](#contractor-bidding-system)
  - [Professional Hiring System](#professional-hiring-system)
  - [Material Marketplace & Quotation Comparison](#material-marketplace--quotation-comparison)
  - [Material Orders & Delivery Management](#material-orders--delivery-management)
  - [Notification System](#notification-system)
- [Screenshots & Application Preview](#screenshots--application-preview)
- [Future Roadmap: AI Integration & Interactive 3D Model](#future-roadmap-ai-integration--interactive-3d-model)
- [Prerequisites & Local Setup](#prerequisites--local-setup)
- [Environment Configuration](#environment-configuration)
- [Docker & Deployment](#docker--deployment)
- [Testing & Verification](#testing--verification)
- [Security Disclosures & Known Limitations](#security-disclosures--known-limitations)
- [Contributing](#contributing)
- [License](#license)
- [Team & Credits](#team--credits)
- [Contact & References](#contact--references)

---

## About BuildBid

**BuildBid** is a full-stack, multi-role construction planning, cost estimation, contractor bidding, professional hiring, and building material procurement platform designed for the Indian construction ecosystem.

Built with **Java 17**, **Spring Boot 3.4.5**, **Spring Security + JWT**, **MySQL / Hibernate**, and a multi-page **HTML5 / CSS3 / Vanilla JavaScript** frontend with bilingual **English & Hindi** UI elements (`Inter` and `Noto Sans Devanagari`), BuildBid connects four primary stakeholder groups inside a unified digital workspace:

| Metric | Verified Repository Count |
| :--- | :---: |
| Main Java Source Files (`com.marketplace.backend`) | **137** |
| REST Controllers | **27** |
| Service & Dispatcher Components | **26** |
| JPA Entities / Repositories | **30 / 30** |
| Static HTML Pages (`src/main/resources/static/`) | **32** |
| Java Test Files (`src/test/java/`) | **51** |

> **Important Note on Payments:** BuildBid does **not** currently collect online payments or integrate a payment gateway. Payment terms and status metadata (for example, `paymentTerms` and `paymentStatus = PENDING`) are tracked for direct buyer–seller coordination only.

---

## Problem Statement, Solution & Objectives

| Dimension | Description |
| :--- | :--- |
| **Problem Statement** | Construction planning in India is heavily fragmented across spreadsheets, unverified quotes, manual calls, and disconnected vendor channels. Homeowners and contractors struggle to obtain location-aware baseline cost estimates, compare itemized bids transparently, discover verified specialists, and track material orders and site deliveries in one place. |
| **Proposed Solution** | BuildBid unifies four role-specific portals over a shared Spring Boot REST API and relational MySQL database—combining a rate-referenced Cost Estimator, structured Contractor Bidding with assignment audit history, dual-mode Professional Hiring (Direct Hire & Post Requirement), a Material Marketplace with SKU-level Quotation Comparison, a dedicated Delivery state machine, and persistent bilingual Notifications. |
| **Core Objectives** | 1. Provide transparent, source-attributed construction cost planning for active building categories.<br/>2. Standardize contractor bidding with itemized cost breakdowns and single-winner assignment locking.<br/>3. Enable direct hiring and requirement-based applications for construction professionals.<br/>4. Digitize material sourcing, quotation comparison, stock reservation, and code-verified delivery tracking.<br/>5. Isolate user data across roles through stateless JWT authentication and backend ownership checks. |

---

## Key Features

| Area | Implemented Capabilities |
| :--- | :--- |
| **Planning & Cost Estimation** | Server-side estimation engine with 4-tier geographic rate lookup, floor-by-floor progressive escalation, basement area support, room program planning benchmarks, and rate-source provenance (for 3 active project types). |
| **Project Creation** | Detailed construction requirement builder capturing project type, site location, plot/built-up area, floors, room specs, quality tier, budget range, timeline, and structured requirement flags. |
| **Contractor Bidding** | Project discovery for `OPEN` projects, itemized bid submission (material, labour, equipment, transport, other charges), bid editing/withdrawal, customer acceptance/rejection/revocation/reassignment, pessimistic project locking, and append-only audit history. |
| **Professional Hiring** | Dual workflows: **Direct Hire** (geo-matched search via Haversine distance over a bilingual master catalog) and **Post Requirement** (professionals apply to published projects; requesters shortlist, accept, or reject). |
| **Material Marketplace** | Seller catalog CRUD with delivery radius, transportation charge policy, and stock tracking (`current_stock`, `reserved_stock`, `available_stock`). Supports both **Direct Buy** and **Material Requirement** posting. |
| **Quotation Comparison** | Material sellers and professionals submit itemized, SKU-level quotations against buyer requests; buyers compare, accept, or reject proposals with atomic conversion to orders. |
| **Orders & Delivery** | Dedicated `MaterialOrder` and `Delivery` entities with a 9-state server-enforced delivery lifecycle, carrier/vehicle/driver details, immutable `DeliveryStatusHistory`, and verification-code confirmation on `DELIVERED`. |
| **Account & Verification** | Role-matched authentication, profile management (including `LONGBLOB` photo storage for professionals), saved locations, construction/regional preferences, customer JSON data export, account deactivation, OTP-confirmed deletion, and AES-256-GCM encrypted transactional email OTP outbox (Brevo API v3). |
| **Notifications** | Persistent, ownership-isolated bilingual (`title`/`titleHi`, `message`/`messageHi`) notification feed with unread counts, mark-as-read, and mark-all-read support. |

---

## User Roles & Role-Based Capabilities

BuildBid enforces a **global one-email = one-account** policy across **four primary roles**, defined in `MarketplaceBackendApplication.Role`:

| Role | Enum Aliases | Core Implemented Capabilities |
| :--- | :--- | :--- |
| **`CUSTOMER`** | — *(frontend input `homeowner` maps to `CUSTOMER`)* | Create construction projects & requirements; run cost estimates; compare, accept, reject, revoke, or reassign contractor bids; hire professionals (Direct Hire & Post Requirement); request/buy materials & compare quotations; track orders & deliveries; manage profile, preferences, saved locations, JSON data export, and account deactivation/deletion. |
| **`CONTRACTOR`** | — | Discover `OPEN` construction projects; build, submit, edit, and withdraw itemized bids; view assigned contracts & decline assignments; post internal requirements to hire professionals; buy materials & compare quotations; track orders & deliveries. |
| **`PROFESSIONAL`** | **`SERVICE_PROVIDER`** *(alias, not an independent role)* | Manage professional profile & binary photo; configure email-change OTP & security settings; list services from the master catalog; receive/respond to Direct Hire requests; browse & apply to Post Requirement projects; track active works; submit quotations; procure materials. |
| **`MATERIAL_SELLER`** | **`SELLER`** *(alias, not an independent role)* | Manage material catalog listings, stock, delivery radius, and transportation policies; review buyer requests; accept/decline Direct Buy requests; submit SKU-level quotations; manage material orders & update delivery status/tracking details (requires buyer verification code to mark `DELIVERED`); can also hire professionals via Direct Hire. |

> **Note:** `SERVICE_PROVIDER` and `SELLER` are role aliases treated equivalently in authentication and authorization checks—they are **not** separate account types. No `ADMIN` enum value currently exists in `MarketplaceBackendApplication.Role` (see [Security Disclosures & Known Limitations](#security-disclosures--known-limitations)).

---

## Platform Workflows

### 1. Authentication & Session Flow

```mermaid
sequenceDiagram
    participant U as Browser UI
    participant AC as AuthController
    participant AS as AuthService
    participant DB as MySQL (users / email_outbox)
    participant JWT as JwtService (JJWT 0.12.6)
    participant OB as EmailOutboxDispatcher
    participant BR as Brevo API v3

    U->>AC: POST /api/auth/register or /login
    AC->>AS: Validate DTO + Role Mapping
    alt Registration
        AS->>DB: Check global email uniqueness & save BCrypt hash
        AS->>DB: Queue encrypted OTP (AES-256-GCM) in email_outbox
        OB-->>DB: Poll & claim lease (atomic update)
        OB->>BR: Dispatch verification email (SMTP fallback if configured)
        OB->>DB: Mark SENT & clear encrypted_otp payload
    else Login
        AS->>DB: Load user, check deleted/enabled & BCrypt match
        AS->>AS: Validate selected role (with alias matching)
    end
    AS->>JWT: Issue HMAC-SHA JWT (24h expiry)
    JWT-->>U: AuthResponse (Bearer token + user profile)
    Note over U,JWT: Subsequent requests include Authorization: Bearer token;<br/>JwtService rejects tokens issued before passwordUpdatedAt.
```

### 2. Construction Requirement & Contractor Bidding Workflow

```mermaid
flowchart LR
    C["Customer<br/>Creates Project (OPEN)"] --> P["projects Table<br/>+ project_requirements"]
    P --> CD["Contractor Discovers<br/>GET /api/contractor/projects"]
    CD --> B["Contractor Submits/Edits<br/>Itemized MyBid (PENDING)"]
    B --> R["Customer Reviews Bids<br/>GET /api/customer/my-bids/..."]
    R -->|Accept| L["MyBidProjectLock<br/>(Pessimistic Lock)"]
    L --> A["MyBidAssignment (ACTIVE)<br/>+ Other bids NOT_SELECTED"]
    R -->|Reject| RJ["MyBid (REJECTED)"]
    A -->|Revoke / Reassign / Decline| H["MyBidAuditHistory<br/>(Append-Only Audit Log)"]
    A --> H
    RJ --> H
```

### 3. Professional Hiring Workflow (Dual Mode)

```mermaid
flowchart TD
    REQ["Requester<br/>(Customer / Contractor / Material Seller*)"]
    REQ -->|Mode 1: Direct Hire| S["Public Search<br/>GET /api/public/direct-hire/search<br/>(GeoLocationService Haversine)"]
    S --> CSR["ClientServiceRequest<br/>POST /api/professional/requests"]
    CSR --> PRO1["Professional Accepts / Declines<br/>PATCH /api/professional/requests/{id}/status"]

    REQ -->|Mode 2: Post Requirement| PRJ["Publish Project Requirement<br/>(Customer / Contractor)"]
    PRJ --> APP["Professional Applies<br/>POST /api/professional/requirements/{projectId}/apply<br/>(Status: APPLIED)"]
    APP --> REV["Requester Reviews Applications<br/>PATCH /api/requester/applications/{applicationId}/status<br/>(SHORTLISTED / ACCEPTED / REJECTED)"]

    PRO1 -->|Accepted| HP["Unified Hired Professionals View<br/>GET /api/hired-professionals<br/>(Isolated to Requester)"]
    REV -->|Accepted| HP
```

<sub>*Material Sellers are authorized for Direct Hire requests via `ClientServiceRequestController`.</sub>

### 4. Material Marketplace & Quotation Workflow

```mermaid
flowchart LR
    S["Material Seller<br/>Lists Materials + Transport Policy"] --> CAT["materials Table<br/>(current / reserved / available stock)"]
    CAT -->|Path A: Direct Buy| DBY["POST /api/direct-buy/create-request"]
    CAT -->|Path B: Post Requirement| MREQ["POST /api/material-requests"]
    DBY --> ACT["Seller Accept / Decline<br/>(SellerMaterialRequestAction)"]
    MREQ --> QT["Seller Submits SKU Quotation<br/>POST /api/quotations"]
    QT --> CMP["Buyer Compares & Accepts/Rejects<br/>PUT/POST /api/quotations/{id}/accept"]
    ACT -->|Accepted| ORD["Atomic MaterialOrder Creation<br/>+ Stock Reservation"]
    CMP -->|Accepted| ORD
```

### 5. Material Order & Dedicated Delivery Lifecycle

State transitions enforced server-side by `DeliveryStatus.isValidTransition(current, target)` (idempotent self-transitions are also permitted):

```mermaid
stateDiagram-v2
    [*] --> PROCESSING
    PROCESSING --> READY_TO_DISPATCH
    PROCESSING --> DISPATCHED
    READY_TO_DISPATCH --> DISPATCHED
    DISPATCHED --> IN_TRANSIT
    DISPATCHED --> OUT_FOR_DELIVERY
    DISPATCHED --> DELAYED
    IN_TRANSIT --> OUT_FOR_DELIVERY
    IN_TRANSIT --> DELAYED
    IN_TRANSIT --> DELIVERED : verificationCode required
    OUT_FOR_DELIVERY --> DELIVERED : verificationCode required
    OUT_FOR_DELIVERY --> DELAYED
    OUT_FOR_DELIVERY --> DELIVERY_FAILED
    DELAYED --> IN_TRANSIT
    DELAYED --> OUT_FOR_DELIVERY
    DELAYED --> DISPATCHED
    DELAYED --> DELIVERY_FAILED
    DELIVERY_FAILED --> OUT_FOR_DELIVERY
    DELIVERY_FAILED --> IN_TRANSIT
    DELIVERY_FAILED --> RETURNED
    DELIVERED --> [*]
    RETURNED --> [*]
```

### 6. Notification Workflow

```mermaid
flowchart LR
    subgraph Producers["Verified Event Producers (7 Modules)"]
        P1["ClientServiceRequestService"]
        P2["ProjectApplicationService"]
        P3["MaterialRequestController"]
        P4["DirectBuyController"]
        P5["QuotationService"]
        P6["MaterialOrderService"]
        P7["DeliveryService"]
    end

    Producers --> NS["NotificationService<br/>createNotification()"]
    NS --> DB[("notifications Table<br/>(title/titleHi, message/messageHi,<br/>type, referenceId, isRead)")]
    DB --> API["NotificationController<br/>GET /api/notifications<br/>PUT /{id}/read<br/>PUT /mark-all-read"]
```

---

## Technology Stack

Only dependencies and technologies verified in committed repository files are listed below.

| Layer | Technology | Verified Version | Usage in BuildBid |
| :--- | :--- | :---: | :--- |
| **Backend Language** | <img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/java/java-original.svg" width="16" height="16" alt="Java" /> **Java** | `17` | Runtime & compiler target (`pom.xml`, `Dockerfile`) |
| **Framework** | <img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/spring/spring-original.svg" width="16" height="16" alt="Spring Boot" /> **Spring Boot** | `3.4.5` | Web, DI, Scheduling, auto-configuration |
| **REST Layer** | **Spring Web** | Managed (`3.4.5`) | 27 REST controllers, `RestClient`, static resource handling |
| **Security** | **Spring Security** | Managed (`3.4.5`) | Stateless filter chain, RBAC, `DaoAuthenticationProvider` |
| **JWT** | **JJWT** (`api`, `impl`, `jackson`) | `0.12.6` | HMAC-SHA JWT creation & validation (`JwtService`) |
| **Hashing** | **BCrypt** (`BCryptPasswordEncoder`) | Spring Security | Password & OTP hashing |
| **ORM / Data** | <img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/hibernate/hibernate-original.svg" width="16" height="16" alt="Hibernate" /> **Spring Data JPA / Hibernate** | Managed (`3.4.5`) | 30 entities, 30 repositories, optimistic/pessimistic locks |
| **Database** | <img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/mysql/mysql-original.svg" width="16" height="16" alt="MySQL" /> **MySQL** (`mysql-connector-j`) | Runtime (managed) | Primary relational database |
| **Validation** | **Jakarta Bean Validation** | Managed (`3.4.5`) | `@Valid`, `@NotBlank`, `@Email`, `@DecimalMin`, etc. |
| **Email Delivery** | **Spring Mail + Brevo API v3** | Managed / REST v3 | Primary OTP email via Brevo `RestClient`, SMTP fallback |
| **Build Tool** | <img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/maven/maven-original.svg" width="16" height="16" alt="Maven" /> **Apache Maven** | `3.9.9` (Docker) | Dependency resolution & JAR packaging |
| **Frontend Core** | <img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/html5/html5-original.svg" width="16" height="16" alt="HTML5" /> **HTML5** · <img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/css3/css3-original.svg" width="16" height="16" alt="CSS3" /> **CSS3** · <img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/javascript/javascript-original.svg" width="16" height="16" alt="JS" /> **Vanilla JS** | Standard | 32 role-based pages, `fetch` API integration |
| **Frontend CDNs** | **Tailwind CSS** (Play CDN, 8 pages), **Font Awesome** (`6.4.0`–`6.5.2`), **Google Fonts** (`Inter`, `Noto Sans Devanagari`, `Plus Jakarta Sans`) | External CDN | UI utility classes, icons, English/Hindi typography |
| **Containerization** | <img src="https://cdn.jsdelivr.net/gh/devicons/devicon/icons/docker/docker-original.svg" width="16" height="16" alt="Docker" /> **Docker** | Multi-stage (`dockerfile:1`) | `maven:3.9.9-eclipse-temurin-17` → `eclipse-temurin:17-jre` |
| **Testing** | **JUnit 5** (`spring-boot-starter-test`) + **H2** | Managed (`3.4.5`) | 51 unit, controller, security & integration test classes |

---

## System Architecture

BuildBid uses a **monolithic Spring Boot architecture** that exposes REST APIs and serves static frontend pages from `classpath:/static/` via `WebConfig.addResourceHandlers("/**")`.

```mermaid
flowchart LR
    subgraph Client["Client Layer (Browser)"]
        UI["32 Role-Based HTML Pages<br/>CSS3 + Vanilla JS<br/>Tailwind CDN / Font Awesome / Google Fonts"]
        TOK["Browser Storage<br/>localStorage / sessionStorage<br/>(Bearer JWT)"]
    end

    subgraph Security["Spring Security Filter Chain"]
        CORS["CORS Configuration<br/>(*.onrender.com, *.github.io, localhost)"]
        FILT["JwtAuthenticationFilter<br/>(OncePerRequestFilter)"]
        UDS["CustomUserDetailsService<br/>+ passwordUpdatedAt check"]
    end

    subgraph App["Spring Boot 3.4.5 Monolith (com.marketplace.backend)"]
        CTRL["27 REST Controllers"]
        SVC["26 Services & Domain Engines<br/>(CostEstimator, MyBid, Order, Delivery,<br/>Outbox, GeoLocation, Verification)"]
        REPO["30 Spring Data JPA Repositories"]
    end

    subgraph DataExt["Persistence & External Services"]
        DB[("MySQL (Production)<br/>H2 MySQL-mode (Tests)<br/>30 JPA Entities")]
        BREVO["Brevo Email API v3<br/>(SMTP Fallback)"]
        SMS["SmsService<br/>(Stubbed Provider Hooks Only)"]
    end

    UI --> TOK
    UI -->|"HTTPS REST + Bearer JWT"| CORS --> FILT --> UDS --> CTRL
    CTRL --> SVC --> REPO --> DB
    SVC -->|"Async Outbox (AES-256-GCM)"| BREVO
    SVC -.->|"Log-only stub"| SMS
```

---

## Repository Structure

```text
BuildBid/
├── Dockerfile                          # Multi-stage Maven 3.9.9 + Temurin 17 JRE build
├── .dockerignore                       # Excludes .git, target/, root /*.mp4, *.log
├── pom.xml                             # Maven configuration (Spring Boot 3.4.5, Java 17)
├── README.md                           # Project documentation
├── logo.png                            # Official BuildBid brand mark (1254x1254)
├── hero-building.jpg                   # Architectural hero banner (1024x559)
└── src/
    ├── main/
    │   ├── java/com/marketplace/backend/   # 137 Java files (single flat package)
    │   │   ├── MarketplaceBackendApplication.java  # Entry point + nested User/Auth/JWT/Security/WebConfig
    │   │   ├── *Controller.java            # 26 standalone REST controllers (+ nested controllers)
    │   │   ├── *Service.java / *Dispatcher.java    # Business logic, migration & async outbox
    │   │   ├── *Repository.java            # 29 standalone Spring Data JPA repositories
    │   │   ├── *.java (@Entity)            # 29 standalone domain entities
    │   │   └── *Dto.java / enums / seeder  # DTOs, validators, CostEstimatorDataSeeder, config
    │   └── resources/
    │       ├── application.properties      # Server, DB, JWT, Brevo, multipart & outbox settings
    │       ├── schema-update.sql           # Legacy compatibility SQL (see setup warning below)
    │       └── static/                     # 113 served frontend files (32 HTML + CSS/JS/assets)
    └── test/
        ├── java/com/marketplace/backend/   # 51 JUnit 5 / Spring Boot test classes
        └── resources/application.properties # H2 in-memory MySQL-mode test configuration
```

> **Static Asset Mirroring Note:** `109` frontend/media files at the repository root are byte-for-byte identical copies of files inside `src/main/resources/static/` (4 files—`dashborad.html`, `script.js`, `style.css`, `styles.css`—exist only in `static/`). Docker builds package only `src/` and serve `classpath:/static/` directly.

---

## Backend & Frontend Architecture

### Backend Organization
All 137 main Java files reside in a flat package (`com.marketplace.backend`). `MarketplaceBackendApplication.java` contains the core nested classes: `Role`, `MarketplaceUser`, `UserRepository`, `RegisterRequest`, `LoginRequest`, `AuthResponse`, `JwtService`, `CustomUserDetails`, `CustomUserDetailsService`, `JwtAuthenticationFilter`, `SecurityConfig`, `AuthService`, `AuthController`, `HealthController`, `ProfileController`, and `WebConfig`. Domain modules (`CostEstimator`, `MyBid`, `ProjectApplication`, `Material`, `DirectBuy`, `Quotation`, `MaterialOrder`, `Delivery`, `Notification`, `Verification`, `EmailOutbox`, Customer/Professional account settings) are implemented as standalone top-level classes.

### Frontend Page Map (`src/main/resources/static/`)

| Portal / Flow | HTML Pages |
| :--- | :--- |
| **Public / Auth** | `index.html`, `dashborad.html` *(static-only legacy file)* |
| **Customer** | `customer dashboard.html`, `customer projects.html`, `create project.html`, `my-construction.html`, `customer-profile-edit.html`, `customer-account-settings.html`, `customer-requests.html` *(redirect)* |
| **Contractor** | `contractor-dashboard.html`, `contractor-projects.html`, `contractor-project-details.html`, `contractor-bid-builder.html`, `contractor-bids.html`, `contractor-my-bids.html`, `contactor.html`, `contractor-post-requirement.html`, `contractor-verification.html` |
| **Professional** | `professional dashboard.html`, `professional-account-setting.html`, `add-new-service.html` |
| **Material Seller** | `seller-dashboard.html`, `add-material.html` |
| **Shared Cross-Role** | `buy-material-select.html`, `buy material.html`, `direct-buy-material.html`, `direct-hire.html`, `post-requirements.html`, `requirement-applications.html`, `hired-professionals.html`, `my-requests.html`, `my-orders.html` |

---

## Database Architecture

BuildBid defines **30 JPA entities** managed with Hibernate (`spring.jpa.hibernate.ddl-auto=update`).

| Domain Group | Tables (`@Table`) |
| :--- | :--- |
| **Identity & Profile** | `users` (PK: `user_id`), `user_roles`, `customer_profiles`, `customer_construction_preferences`, `customer_regional_preferences`, `customer_saved_locations`, `professional_profile_photos` (`LONGBLOB`) |
| **Verification & Outbox** | `user_verifications`, `email_outbox` |
| **Projects & Bidding** | `projects`, `project_requirements`, `my_bids`, `my_bid_assignments`, `my_bid_audit_history`, `my_bid_project_locks` |
| **Professional Hiring** | `service_categories`, `master_services`, `professional_services`, `client_service_requests`, `project_professional_applications` |
| **Materials & Quotations** | `materials`, `material_requests`, `material_request_items`, `seller_material_request_actions`, `quotations`, `quotation_items` |
| **Orders & Delivery** | `material_orders`, `material_order_items`, `deliveries`, `delivery_status_histories` |
| **Cost Estimator & Alerts** | `cost_estimator_rates`, `notifications` |

### Core Conceptual ER Diagram

Only JPA-annotated relationships (`@OneToOne`, `@OneToMany`, `@ManyToOne`, `@ElementCollection`) are shown below (`user_verifications`, `email_outbox`, `my_bid_project_locks`, and `cost_estimator_rates` store scalar keys or standalone reference data).

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    USERS ||--o| CUSTOMER_PROFILES : owns
    USERS ||--o| PROFESSIONAL_PROFILE_PHOTOS : owns
    USERS ||--o{ PROJECTS : creates
    PROJECTS ||--o{ MY_BIDS : receives
    PROJECTS ||--o{ MY_BID_ASSIGNMENTS : assigns
    MY_BIDS ||--o{ MY_BID_ASSIGNMENTS : accepted_as
    PROJECTS ||--o{ PROJECT_PROFESSIONAL_APPLICATIONS : receives
    USERS ||--o{ PROFESSIONAL_SERVICES : offers
    SERVICE_CATEGORIES ||--o{ MASTER_SERVICES : contains
    MASTER_SERVICES ||--o{ PROFESSIONAL_SERVICES : defines
    USERS ||--o{ CLIENT_SERVICE_REQUESTS : receives
    USERS ||--o{ MATERIALS : lists
    USERS ||--o{ MATERIAL_REQUESTS : submits
    MATERIAL_REQUESTS ||--o{ MATERIAL_REQUEST_ITEMS : contains
    MATERIAL_REQUESTS ||--o{ QUOTATIONS : attracts
    QUOTATIONS ||--o{ QUOTATION_ITEMS : details
    MATERIAL_REQUESTS ||--o{ MATERIAL_ORDERS : fulfills
    QUOTATIONS |o--o| MATERIAL_ORDERS : generates
    MATERIAL_ORDERS ||--o{ MATERIAL_ORDER_ITEMS : contains
    MATERIAL_ORDERS ||--|| DELIVERIES : tracked_by
    DELIVERIES ||--o{ DELIVERY_STATUS_HISTORIES : audits
    USERS ||--o{ NOTIFICATIONS : receives
```

---

## API Documentation

All **27** REST controllers are grouped below. Expand any section to inspect exact HTTP methods, routes, purposes, and access requirements.

<details>
<summary><strong>1. Authentication, Health, Profile & Verification</strong> (4 Controllers)</summary>

| Method | Endpoint | Purpose | Auth / Role |
| :---: | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Register a new user account | Public |
| `POST` | `/api/auth/login` | Authenticate with role-matched login | Public |
| `GET` | `/api/health` | Service health check (`UP`) | Public |
| `GET` | `/api/me`, `/api/user/profile` | Get authenticated user profile | Authenticated |
| `GET` | `/api/verification/status` | Email/phone verification status | Authenticated |
| `POST` | `/api/verification/email/send-otp` | Send email verification OTP | Authenticated |
| `POST` | `/api/verification/email/verify-otp` | Verify email OTP | Authenticated |
| `GET` | `/api/verification/email/attempt-status`, `/api/verification/email/change-status` | Email-change attempt status | Authenticated |
| `POST` | `/api/verification/email/request-change` | Request email address change OTP | Authenticated |
| `POST` | `/api/verification/email/verify-change` | Confirm email address change via OTP | Authenticated |
| `POST` | `/api/verification/phone/send-otp` | Trigger phone OTP *(SMS stubbed)* | Authenticated |
| `POST` | `/api/verification/phone/verify-otp` | Verify phone OTP | Authenticated |
| `POST` | `/api/verification/public/verify-email` | Pre-login email verification | Public |
| `POST` | `/api/verification/public/resend-email` | Pre-login email OTP resend | Public |

</details>

<details>
<summary><strong>2. Customer Account, Preferences, Locations & Data Export</strong> (7 Controllers)</summary>

| Method | Endpoint | Purpose | Auth / Role |
| :---: | :--- | :--- | :--- |
| `GET` / `PUT` | `/api/customer/profile` | Get or update customer profile | `ROLE_CUSTOMER` |
| `POST` / `DELETE` | `/api/customer/profile/photo` | Update or remove profile photo | `ROLE_CUSTOMER` |
| `GET` | `/api/customer/security/status`, `/api/security/status` | Security & session status | `ROLE_CUSTOMER` |
| `PUT` | `/api/customer/security/password`, `/api/security/password` | Change password (invalidates older JWTs) | `ROLE_CUSTOMER` |
| `POST` | `/api/customer/security/logout-all`, `/api/security/logout-all` | Revoke all active JWT sessions | `ROLE_CUSTOMER` |
| `GET` / `PUT` / `DELETE` | `/api/customer/preferences/construction` *(+ `POST /reset`)* | Manage construction preferences | `ROLE_CUSTOMER` |
| `GET` / `PUT` / `DELETE` | `/api/customer/preferences/regional` *(+ `POST /reset`)* | Manage regional preferences | `ROLE_CUSTOMER` |
| `GET` / `POST` | `/api/customer/saved-locations` | List or add saved site locations | `ROLE_CUSTOMER` |
| `PUT` / `DELETE` | `/api/customer/saved-locations/{id}` | Update or delete saved location | `ROLE_CUSTOMER` |
| `PUT` | `/api/customer/saved-locations/{id}/default` | Set default saved location | `ROLE_CUSTOMER` |
| `GET` | `/api/customer/account/download-data`, `/api/customer/download-data` | Export customer account data | `ROLE_CUSTOMER` |
| `GET` | `/api/customer/account/status` | Account status | `ROLE_CUSTOMER` |
| `POST` | `/api/customer/account/deactivate` | Deactivate customer account | `ROLE_CUSTOMER` |
| `POST` | `/api/customer/account/delete/start` | Start OTP-verified deletion | `ROLE_CUSTOMER` |
| `POST` | `/api/customer/account/delete/resend-otp` | Resend deletion OTP | `ROLE_CUSTOMER` |
| `POST` | `/api/customer/account/delete/verify-otp` | Verify deletion OTP | `ROLE_CUSTOMER` |
| `POST` | `/api/customer/account/delete/confirm` | Confirm permanent deletion | `ROLE_CUSTOMER` |

</details>

<details>
<summary><strong>3. Projects & Contractor Bidding</strong> (2 Controllers)</summary>

| Method | Endpoint | Purpose | Auth / Role |
| :---: | :--- | :--- | :--- |
| `POST` | `/api/customer/projects/create`, `/api/projects/create`, `/api/customer/hiring/create`, `/api/hiring/create` | Create construction project / hiring requirement | Authenticated *(controller check)* |
| `GET` | `/api/customer/projects`, `/api/projects` | List authenticated owner's projects | Authenticated *(controller check)* |
| `GET` | `/api/customer/projects/{id}`, `/api/projects/{id}` | Retrieve project by ID | Authenticated + Owner |
| `GET` | `/api/contractor/projects`, `/api/contractor/projects/{id}` | Discover `OPEN` projects & details | `ROLE_CONTRACTOR` |
| `GET` | `/api/customer/my-bids/summary`, `/projects` | Customer bidding summary & projects | Authenticated (Customer) |
| `GET` | `/api/customer/my-bids/projects/{projectId}/bids`, `/bids/{bidId}` | View bids on owned project | Authenticated (Owner) |
| `POST` | `/api/customer/my-bids/bids/{bidId}/accept` | Accept bid (acquires project lock) | Authenticated (Owner) |
| `POST` | `/api/customer/my-bids/bids/{bidId}/reject` | Reject a contractor bid | Authenticated (Owner) |
| `GET` | `/api/customer/my-bids/projects/{projectId}/assignment` | Get current project assignment | Authenticated (Owner) |
| `POST` | `/api/customer/my-bids/assignments/{assignmentId}/revoke` | Revoke active assignment | Authenticated (Owner) |
| `POST` | `/api/customer/my-bids/bids/{bidId}/reassign` | Reassign project to another bid | Authenticated (Owner) |
| `GET` | `/api/customer/my-bids/projects/{projectId}/history` | View project bid audit history | Authenticated (Owner) |
| `GET` | `/api/contractor/my-bids`, `/api/contractor/bids` | List contractor's bids | `ROLE_CONTRACTOR` |
| `GET` / `PUT` / `DELETE` | `/api/contractor/my-bids/{bidId}`, `/api/contractor/bids/{bidId}` | View, edit, or withdraw bid | `ROLE_CONTRACTOR` |
| `POST` | `/api/bids`, `/api/contractor/my-bids`, `/api/contractor/projects/{projectId}/bid` | Submit a new bid | `ROLE_CONTRACTOR` |
| `GET` | `/api/contractor/my-bids/history`, `/contracts`, `/assignments/{assignmentId}`, `/projects/{projectId}/history` | Bid history, contracts, assignment & audit trail | `ROLE_CONTRACTOR` |
| `POST` | `/api/contractor/my-bids/assignments/{assignmentId}/decline` | Decline an accepted assignment | `ROLE_CONTRACTOR` |

</details>

<details>
<summary><strong>4. Professional Profile, Services & Hiring</strong> (7 Controllers)</summary>

| Method | Endpoint | Purpose | Auth / Role |
| :---: | :--- | :--- | :--- |
| `GET` / `PUT` | `/api/professional/profile` | View or update professional profile | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `POST` / `GET` / `DELETE` | `/api/professional/profile/photo` | Upload (multipart/JSON), fetch, or delete `LONGBLOB` photo | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `GET` | `/api/professional/security/status`, `/api/professional/status` | Security status | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `PUT` | `/api/professional/security/password`, `/api/professional/password` | Change password | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `POST` | `/api/professional/security/logout-all`, `/api/professional/logout-all` | Revoke all active sessions | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `GET` | `/api/professional/activity`, `/api/professional/security/activity` | View account activity | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `GET` / `POST` | `/api/professional/account/status`, `/deactivate`, `/delete/start`, `/resend-otp`, `/verify-otp`, `/confirm` | Account deactivation & OTP deletion | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `GET` / `POST` | `/api/professional/services` | List or publish service offerings | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `PATCH` / `DELETE` | `/api/professional/services/{id}/toggle`, `/api/professional/services/{id}` | Toggle active state or delete service | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `GET` | `/api/public/professionals/{id}/services` | Public professional service catalog | Public |
| `GET` | `/api/public/master-catalog`, `/categories`, `/services` | Bilingual master service catalog | Public |
| `GET` | `/api/public/direct-hire/search` | Search geo-matched professionals | Public |
| `PATCH` | `/api/admin/services/{id}/verify` | Admin credential verification *(foundation; no `ADMIN` role exists)* | `ADMIN` *(unreachable)* |
| `GET` / `GET` | `/api/professional/requests`, `/api/professional/requests/count` | List direct-hire requests & counts | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `POST` | `/api/professional/requests` | Submit direct-hire request | `CUSTOMER` / `CONTRACTOR` / `MATERIAL_SELLER` |
| `PATCH` | `/api/professional/requests/{id}/status` | Accept or decline request | `PROFESSIONAL` (Owner) |
| `POST` | `/api/professional/requests/demo-seed` | Seed demo requests *(dev/test helper)* | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `GET` | `/api/professional/requirements`, `/api/professional/requirements/{projectId}` | Browse eligible project requirements | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `POST` | `/api/professional/requirements/{projectId}/apply` | Apply to project requirement | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `GET` | `/api/requester/requirements/{projectId}/applications` | Review applications on owned project | Requester (Owner) |
| `PATCH` | `/api/requester/applications/{applicationId}/status` | Shortlist / accept / reject application | Requester (Owner) |
| `POST` | `/api/professional/applications/{applicationId}/withdraw` | Withdraw application | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `GET` | `/api/professional/active-works` | View active accepted works | `PROFESSIONAL` / `SERVICE_PROVIDER` |
| `GET` | `/api/hired-professionals` | View isolated list of hired professionals | `CUSTOMER` / `CONTRACTOR` / `MATERIAL_SELLER` |

</details>

<details>
<summary><strong>5. Material Seller, Direct Buy, Requests & Quotations</strong> (5 Controllers)</summary>

| Method | Endpoint | Purpose | Auth / Role |
| :---: | :--- | :--- | :--- |
| `POST` / `GET` | `/api/seller/materials` *(with or without trailing `/`)* | Create or list seller's material listings | Authenticated (Seller) |
| `GET` / `PUT` / `DELETE` | `/api/seller/materials/{id}` | Retrieve, update, or delete material | Authenticated (Owner) |
| `PATCH` / `PUT` / `POST` | `/api/seller/materials/{id}/out-of-stock` | Toggle out-of-stock status | Authenticated (Owner) |
| `POST` | `/api/seller/materials/calculate-transportation` | Calculate delivery transportation fee | Authenticated |
| `GET` | `/api/direct-buy/materials` | Browse available direct-buy materials | Public |
| `POST` | `/api/direct-buy/matching-sellers` | Find matching sellers for request | Public |
| `POST` | `/api/direct-buy/create-request` | Submit direct-buy material request | Authenticated |
| `PUT` | `/api/direct-buy/requests/{id}/accept`, `/decline`, `/status`, `/process`, `/dispatch`, `/out-for-delivery`, `/delivered`, `/expected-delivery` | Manage direct-buy fulfillment transitions | Authenticated (Seller) |
| `POST` | `/api/material-requests` *(with or without trailing `/`)* | Post multi-item material requirement | Authenticated |
| `GET` | `/api/material-requests/my`, `/{id}`, `/seller`, `/seller-eligible` | View buyer or seller-eligible requests | Authenticated |
| `PUT` / `PATCH` | `/api/material-requests/{id}/accept`, `/decline`, `/status` | Respond to material request | Authenticated (Seller) |
| `GET` | `/api/customer/my-requests`, `/api/customer/requests`, `/api/contractor/my-requests`, `/api/contractor/requests`, `/api/professional/my-requests` | Unified request list (excludes `projects`) | `CUSTOMER` / `CONTRACTOR` / `PROFESSIONAL` |
| `POST` | `/api/quotations` | Submit SKU-level quotation | Authenticated (Provider) |
| `GET` | `/api/customer/requests/{requestType}/{requestId}/quotations`, `/api/customer/requests/{requestId}/quotations`, `/api/quotations/{id}`, `/api/provider/quotations`, `/api/quotations/my` | Compare or inspect quotations | Authenticated |
| `PUT` / `POST` | `/api/quotations/{id}/accept`, `/reject`, `/withdraw` | Accept, reject, or withdraw quotation | Authenticated |
| `PUT` / `DELETE` | `/api/quotations/{id}` | Edit or delete quotation | Authenticated (Owner) |

</details>

<details>
<summary><strong>6. Cost Estimator</strong> (1 Controller)</summary>

| Method | Endpoint | Purpose | Auth / Role |
| :---: | :--- | :--- | :--- |
| `POST` | `/api/cost-estimator/calculate`, `/api/public/cost-estimator/calculate` | Calculate construction cost estimate | Public (`@CrossOrigin("*")`) |
| `GET` | `/api/cost-estimator/room-standards`, `/api/public/cost-estimator/room-standards` | Retrieve room planning benchmarks & default allowance ratio | Public |

</details>

<details>
<summary><strong>7. Material Orders</strong> (1 Controller)</summary>

| Method | Endpoint | Purpose | Auth / Role |
| :---: | :--- | :--- | :--- |
| `GET` | `/api/material-orders/customer`, `/customer-orders`, `/contractor`, `/contractor-orders`, `/professional`, `/professional-orders`, `/buyer` | List accepted buyer orders | Authenticated (Buyer) |
| `GET` | `/api/material-orders/seller` | List seller orders | Authenticated (Seller) |
| `GET` | `/api/material-orders/{id}` | Retrieve order details | Authenticated (Scoped) |
| `POST` | `/api/material-orders/allocate` | Allocate purchase / reserve stock | Authenticated |
| `PUT` | `/api/material-orders/{id}/status`, `/accept`, `/expected-delivery`, `/process`, `/dispatch`, `/out-for-delivery`, `/delivered`, `/complete`, `/cancel` | Update order lifecycle & ETA | Authenticated (Scoped) |

</details>

<details>
<summary><strong>8. Delivery Management</strong> (1 Controller)</summary>

| Method | Endpoint | Purpose | Auth / Role |
| :---: | :--- | :--- | :--- |
| `GET` | `/api/deliveries/seller` | List seller-scoped deliveries | Authenticated (`MATERIAL_SELLER` / `SELLER`) |
| `GET` | `/api/deliveries/buyer` | List buyer-scoped deliveries | Authenticated (`CUSTOMER` / `CONTRACTOR` / `PROFESSIONAL`) |
| `GET` | `/api/deliveries/{id}` | Delivery details | Authenticated (Buyer / Seller) |
| `GET` | `/api/deliveries/order/{orderId}` | Delivery linked to a `MaterialOrder` | Authenticated (Buyer / Seller) |
| `PUT` | `/api/deliveries/{id}/status` | Transition status (`verificationCode` required for `DELIVERED`) | Authenticated (Buyer / Seller, service-enforced) |
| `PUT` | `/api/deliveries/{id}/details` | Update carrier, vehicle, driver & ETA | Authenticated (`MATERIAL_SELLER` / `SELLER`) |
| `GET` | `/api/deliveries/{id}/history` | Append-only delivery status history | Authenticated (Buyer / Seller) |

</details>

<details>
<summary><strong>9. Notifications</strong> (1 Controller)</summary>

| Method | Endpoint | Purpose | Auth / Role |
| :---: | :--- | :--- | :--- |
| `GET` | `/api/notifications`, `/api/notifications/` | Fetch user notifications + unread count | Authenticated |
| `PUT` | `/api/notifications/{id}/read` | Mark single notification as read | Authenticated (Owner) |
| `PUT` | `/api/notifications/mark-all-read` | Mark all user notifications as read | Authenticated |

</details>

---

## Authentication & Security

Verified security controls implemented in the repository:

- **Stateless JWT Authentication:** Implemented with **JJWT 0.12.6** (`JwtService` + `JwtAuthenticationFilter`) under `SessionCreationPolicy.STATELESS`. Tokens expire after `24 hours` (`86400000` ms).
- **BCrypt Hashing:** `BCryptPasswordEncoder` hashes both user passwords and 6-digit verification OTPs (`user_verifications`).
- **Role-Matched Login & RBAC:** `AuthService.login()` enforces that the selected login role matches the account's registered role (honoring `SELLER` ↔ `MATERIAL_SELLER` and `SERVICE_PROVIDER` ↔ `PROFESSIONAL`).
- **Token Revocation on Password Change / Logout-All:** `JwtService.isValid()` rejects JWTs whose `issuedAt` timestamp precedes `passwordUpdatedAt`.
- **Encrypted Transactional Email Outbox:** `OutboxEncryptionService` encrypts OTP payloads in `email_outbox` with **AES-256-GCM** (random 12-byte IV, 128-bit authentication tag, AAD binding to `event_id` and `user_id`, fail-closed startup in `prod`/`production` profiles). `EmailOutboxDispatcher` polls on a 5-second schedule with atomic lease claiming and clears `encrypted_otp` once delivery reaches a terminal state.
- **Email Delivery:** `EmailService` dispatches OTPs through **Brevo Transactional Email API v3** (`RestClient`), with `JavaMailSender` SMTP fallback.
- **Delivery Confirmation Code:** Transitioning a `Delivery` to `DELIVERED` validates the required `verificationCode`.

---

## Core Domain Modules

### Cost Estimation Engine

Implemented in `CostEstimatorController`, `CostEstimatorService`, `CostEstimatorDataSeeder`, and `StandardRoomPlanningConfig`.

| Category | Project Types | Status |
| :--- | :--- | :--- |
| **Active (`ACTIVE_PROJECT_TYPES`)** | `NEW_CONSTRUCTION`, `COMMERCIAL_CONSTRUCTION`, `INDUSTRIAL_WAREHOUSE` | **Active** |
| **Frozen (`FROZEN_PROJECT_TYPES`)** | `RENOVATION`, `HOME_EXTENSION`, `INTERIOR`, `OTHER`, `LANDSCAPING`, `MAINTENANCE` | **Rejected (`PROJECT_TYPE_UNSUPPORTED`)** |

> There is currently no `FINISHING` project type in either set, and only the **`STANDARD`** quality tier is verified (other tiers return `INVALID_QUALITY_TIER`).

- **Supported Inputs:** `projectType`, `state`, `city`, `district`, `pincode`, `totalBuildUpAreaSqFt` (or legacy `builtUpAreaSqFt`), `numberOfFloors` (`1–100`), `hasBasement` + `basementAreaSqFt`, floor-wise `floors[]` (with `SAME_AS_FIRST_FLOOR` / `SAME_AS_PREVIOUS_FLOOR` copy modes & room programs), and `planningAllowanceRatio` (default `0.20`).
- **4-Tier Geographic Rate Hierarchy:** `CITY` → `DISTRICT` → `STATE_DEFAULT` → `NATIONAL_DEFAULT` backed by `cost_estimator_rates`.
- **Reference Rate Sources (`CostEstimatorDataSeeder.java`):** CPWD Delhi Schedule of Rates (DSR) 2023 & Delhi Analysis of Rates (DAR) 2023, CPWD Plinth Area Rates (PAR) 2021/2023, Govt. of NCT Delhi Labour Department Minimum Wages (2024), UP PWD Schedule of Rates 2023–24, UP Labour Department Minimum Wages (2024), Chief Labour Commissioner (Central), CIDC Construction Cost Indices, and Ministry of Steel / Joint Plant Committee (JPC) Benchmark (2023).
- **Disclaimer:** Outputs are **indicative planning estimates** for preliminary budgeting—not official contractor quotations or guaranteed final construction costs.

### Contractor Bidding System

Implemented via `MyBidController`, `MyBidService`, `MyBid`, `MyBidAssignment`, `MyBidAuditHistory`, and `MyBidProjectLock`.
- Bid lifecycle enum (`MyBid.Status`): `PENDING`, `ACCEPTED`, `REJECTED`, `NOT_SELECTED`, `ASSIGNMENT_DECLINED`, `WITHDRAWN`.
- Itemized cost fields: `bidAmount`, `materialCost`, `labourCost`, `equipmentCost`, `transportCost`, `otherCharges`, plus bilingual descriptions (`descriptionEn`, `descriptionHi`), timeline, warranty, and payment terms.
- `MyBidProjectLock` prevents concurrent conflicting acceptances on the same project.

### Professional Hiring System

- **Direct Hire:** Searches `professional_services` and `master_services` via `GeoLocationService` (built-in registry of Indian cities/districts/pincodes with Haversine distance calculation—no external Maps API) and creates `ClientServiceRequest` records.
- **Post Requirement:** Professionals browse eligible `projects`, submit `ProjectProfessionalApplication` records (`APPLIED` → `SHORTLISTED` / `ACCEPTED` / `REJECTED` / `WITHDRAWN`), and track `active-works`.
- **Requester Isolation:** `GET /api/hired-professionals` returns only accepted engagements belonging to the authenticated requester.

### Material Marketplace & Quotation Comparison

- **Catalog Management:** Sellers list `materials` with stock quantities, pricing, delivery radius, and transportation charge policies.
- **Two Purchasing Paths:** Direct Buy (`/api/direct-buy/*`) and multi-item Material Requirements (`/api/material-requests/*`), supporting custom/unmatched materials (`material_id` nullable in `material_order_items`).
- **Quotations:** `Quotation` + `QuotationItem` allow SKU-level quoting against both material requirements and service requests, with buyer comparison, accept, reject, and withdraw actions.

### Material Orders & Delivery Management

- **Material Orders (`MaterialOrder`):** Linked to `MaterialRequest` and optionally `Quotation` (`quotation_id` nullable for Direct Buy). Tracks amounts (`materialAmount`, `transportationAmount`, `taxGst`, `totalAmount`, `INR`), status timestamps, and `paymentStatus` / `paymentTerms` metadata (no online payment processing).
- **Dedicated Delivery Domain (`Delivery`, `DeliveryStatus`, `DeliveryStatusHistory`, `DeliveryController`, `DeliveryService`):** Linked 1:1 with `MaterialOrder`. Stores unique `trackingNumber`, carrier/vehicle/driver metadata, `estimatedDeliveryDate`, `actualDeliveryDate`, bilingual `DeliveryStatus` labels (`PROCESSING`, `READY_TO_DISPATCH`, `DISPATCHED`, `IN_TRANSIT`, `OUT_FOR_DELIVERY`, `DELIVERED`, `DELAYED`, `DELIVERY_FAILED`, `RETURNED`), and append-only audit history.
- **Dashboard Reflection:** Seller fulfillment views (`/api/deliveries/seller`, `/api/material-orders/seller`) and buyer tracking views (`/api/deliveries/buyer`, `/api/material-orders/buyer`) share the same canonical order and delivery records.

### Notification System

Implemented in `Notification`, `NotificationRepository`, `NotificationService`, and `NotificationController`. Every notification stores bilingual titles/messages (`title`/`titleHi`, `message`/`messageHi`), `notificationType`, `referenceId`, and `isRead`. Generated by 7 verified backend modules: `ClientServiceRequestService`, `ProjectApplicationService`, `MaterialRequestController`, `DirectBuyController`, `QuotationService`, `MaterialOrderService`, and `DeliveryService`.

---

## Screenshots & Application Preview

Currently included brand and hero visuals:
- `logo.png` — Official BuildBid brand mark (displayed in the header).
- `hero-building.jpg` — BuildBid architectural hero banner (displayed above).

> **Role Dashboard Gallery (Pending Clean Captures):** Clean, unblocked screenshots of the core dashboards are not yet included in this repository (existing untracked screenshot captures in the local workspace are obscured by confirmation modals and intentionally excluded). Planned future captures:
> 1. Landing Page & Role Portal Entry
> 2. Customer Dashboard & Cost Estimator Breakdown
> 3. Contractor Project Discovery & Bid Builder
> 4. Professional Dashboard (Direct Hire & Post Requirement)
> 5. Material Seller Dashboard & Quotation Builder
> 6. Order & Delivery Tracking Timeline

---

## Future Roadmap: AI Integration & Interactive 3D Model

> **Status: Planned / Future Enhancements — NOT currently implemented.** No AI/ML SDKs, LLM APIs, Three.js, WebGL, Blender models, or BIM integrations exist in the current repository.

### Planned AI Capabilities
- **Customer Assistance:** Guided construction scope drafting and budget planning assistance.
- **Contractor Assistance:** BOQ drafting hints and bid-preparation risk checks.
- **Professional Assistance:** Requirement-to-specialist matching and proposal drafting support.
- **Material Seller Assistance:** Demand insights and catalog pricing recommendations.
- **Smart Estimation & Insights:** Material substitution suggestions, schedule estimation, anomaly detection, and multilingual (English/Hindi) project Q&A.

### Planned Interactive 3D Construction Model
- **Interactive Exterior & Interior Viewer:** Browser-based orbit, floor-slicing, and room walkthroughs.
- **Selectable Building Components:** Foundation, columns, beams, slabs, walls, doors, windows, flooring, roofing, electrical, and plumbing layers.
- **Material & Quantity Linking:** Contextual IS-code specifications, material recommendations from seller listings, and component-level quantity/cost links to the existing `CostEstimatorService`.
- **Potential Future Technologies:** Three.js / WebGL (rendering), Blender (authoring), glTF/GLB (web delivery), IFC/BIM workflows (interoperability), and external AI APIs.

### Other Planned Engineering Enhancements
- Payment gateway integration (online escrow/checkout).
- Real SMS provider integration (replacing current `SmsService` stubs).
- Unauthenticated Forgot-Password / reset flow.
- Controlled `ADMIN` role & credential verification portal.
- Production hardening (JWT secret enforcement, password strength policy, CORS tightening, `.gitignore`, removing tracked `target/` artifacts).
- Dedicated Contractor KYC/license document verification backend.

---

## Prerequisites & Local Setup

### Prerequisites
- **Java JDK 17**
- **Apache Maven 3.9+** (or **Docker**)
- **MySQL 8+**
- **Git**

### Running Locally (Maven)

1. **Clone the repository:**
   ```bash
   git clone https://github.com/Om-kumar-pandey/BuildBid.git
   cd BuildBid
   ```

2. **Create a local MySQL database:**
   ```sql
   CREATE DATABASE buildbid CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

3. **Set required environment variables** (see [Environment Configuration](#environment-configuration)) and start Spring Boot:
   ```bash
   mvn spring-boot:run
   ```

4. **Open the application:**
   - Backend API & served static frontend: `http://localhost:8080/`
   - Health check: `http://localhost:8080/api/health`

> **Important Database Setup Warning:** Do **not** blindly execute `src/main/resources/schema-update.sql` on a fresh database. Its `CREATE TABLE` statements reference `users(id)`, whereas the current `MarketplaceUser` entity maps its primary key column to `user_id`. On a fresh local database, let Hibernate (`spring.jpa.hibernate.ddl-auto=update`) generate tables from the JPA entities until that SQL file is reconciled.

> **Frontend Local-Testing Note:** The static JavaScript files currently target the deployed backend URL (`https://buildbid-ap3j.onrender.com`). To call a local backend from local pages, point API base URLs to `http://localhost:8080` in your local testing environment.

---

## Environment Configuration

Verified variable names from `src/main/resources/application.properties` and configuration classes (**do not commit real secrets**):

| Variable | Default / Required | Purpose |
| :--- | :---: | :--- |
| `PORT` | `8080` | HTTP server port |
| `DB_URL` | **Required** | JDBC MySQL connection URL |
| `DB_USERNAME` | **Required** | MySQL username |
| `DB_PASSWORD` | **Required** | MySQL password |
| `APP_JWT_SECRET` | Override recommended | HMAC-SHA JWT signing key (≥ 32 chars) — binds to `app.jwt.secret` via Spring relaxed binding |
| `BREVO_API_KEY` | Optional (simulated if blank) | Brevo Transactional Email API v3 key |
| `BREVO_TEMPLATE_ID` | `1` | Brevo OTP email template ID |
| `BREVO_SENDER_EMAIL` | Fallback configured | Verified sender email address |
| `BREVO_SENDER_NAME` | `BuildBid` | Sender display name |
| `BREVO_API_URL` | `https://api.brevo.com/v3/smtp/email` | Brevo endpoint URL |
| `APP_OUTBOX_ENCRYPTION_KEY` | **Required in `prod`/`production`** | 32-byte (256-bit) AES-GCM encryption key for `email_outbox` |
| `AUTO_MIGRATE_SCHEMA` | `false` | Enables `DatabaseSchemaMigrationService` startup DDL |

---

## Docker & Deployment

### Verified Live Links
- **Live Frontend:** [https://buildbid-1.onrender.com/](https://buildbid-1.onrender.com/)
- **Live Backend:** [https://buildbid-ap3j.onrender.com/](https://buildbid-ap3j.onrender.com/)

### Container Build & Run (Verified `Dockerfile`)
The repository includes a multi-stage `Dockerfile` (`maven:3.9.9-eclipse-temurin-17` build → `eclipse-temurin:17-jre` runtime, exposes port `8080`, builds with `mvn -B clean package -DskipTests`):

```bash
docker build -t buildbid .
docker run -p 8080:8080 \
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/buildbid" \
  -e DB_USERNAME="your_user" \
  -e DB_PASSWORD="your_password" \
  -e APP_JWT_SECRET="replace-with-a-long-random-32-plus-char-secret" \
  -e APP_OUTBOX_ENCRYPTION_KEY="replace-with-a-32-byte-key" \
  buildbid
```

> **Deployment Note:** No `render.yaml` configuration file exists in the repository. Exact Render service build/start settings and external database hosting details are maintained outside this codebase.

---

## Testing & Verification

BuildBid includes **51 JUnit 5 / Spring Boot test files** under `src/test/java/com/marketplace/backend/`, configured to run against an in-memory **H2** database in MySQL mode (`src/test/resources/application.properties`):

```bash
mvn test
```

**Recorded Test Suite Snapshot (Historical — Not a Fresh Pass):**

| Metric | Value | Notes |
| :--- | :---: | :--- |
| Current Test Classes (`src/test/java/`) | **51** | Covers Cost Estimator, MyBid, Direct Buy, Direct Hire, Post Requirement, Material Orders, Inventory Reservation, Quotations, Delivery Phase 2, Notifications, Security & Session, Profile Photo, Account Deletion, Data Download, Verification & Outbox |
| Stored Surefire XML Reports (`target/surefire-reports/`) | **55** | Includes 4 older XML reports alongside current test files (dated `2026-10-14` to `2026-12-29`) |
| Aggregate Historical Tests | **944** | **1 failure** (`CostEstimatorUpgradeTest.testAggregateFloorAreaExceedsTotalBuildUp`, dated `2026-10-18`), 0 errors, 0 skipped |
| Code Coverage | **Not Configured** | No coverage plugin (e.g., JaCoCo) is present in `pom.xml` |

> These figures come from existing historical Surefire reports—no fresh full test run was executed during documentation preparation, so they should **not** be read as a current clean test pass.

---

## Security Disclosures & Known Limitations

This summary reflects a read-only repository review, **not** a formal penetration test or security certification.

| Severity | Observation | Status / Recommendation |
| :---: | :--- | :--- |
| **HIGH** | `application.properties` contains a hardcoded placeholder for `app.jwt.secret` rather than requiring an env var with no fallback. | Always supply a strong random `APP_JWT_SECRET` in deployed environments and remove the default in production profiles. |
| **MEDIUM** | `RegisterRequest` currently uses `@Size(min = 1)` for passwords. | Enforce a stronger minimum password policy (e.g., ≥ 8 characters). |
| **MEDIUM** | `CostEstimatorController` specifies `@CrossOrigin(origins = "*")`, overriding the central CORS allow-list. | Align estimator CORS policy with `SecurityConfig.corsConfigurationSource()`. |
| **MEDIUM** | `SecurityConfig` permits `/api/customer/hiring/**` and `GET /api/projects/**` to reach controllers, relying on in-controller authentication checks. | Enforce `.authenticated()` directly in the Spring Security filter chain. |
| **LOW** | `spring.jpa.show-sql=true` is enabled in `application.properties`. | Disable SQL logging in production profiles. |
| **LOW** | `SmsService` provider hooks (`twilio`, `fast2sms`, `msg91`) are log-only stubs that return `true`. | Integrate live SMS provider clients before relying on mobile OTP delivery. |
| **LOW** | `POST /api/professional/requests/demo-seed` allows authenticated professionals to seed demo rows. | Restrict behind a `dev` profile or remove for production. |
| **INFO** | Unauthenticated **Forgot-Password** flow is not implemented. | Add token/OTP-based password reset in a future release. |
| **INFO** | JWTs are stored in browser `localStorage`/`sessionStorage`. | Standard XSS considerations apply; enforce strict escaping and consider CSP / `HttpOnly` cookies. |
| **INFO** | `brevo.sender.email` defaults to a personal sender address in configuration. | Set `BREVO_SENDER_EMAIL` to a dedicated domain address in production. |
| **INFO** | `PATCH /api/admin/services/{id}/verify` checks for an `ADMIN` role not yet defined in `Role`. | Add controlled admin role provisioning before activating credential verification. |
| **INFO** | No online payment gateway is integrated; only `STANDARD` cost-estimator tier is active; no `.gitignore` exists at repo root (causing `target/` build outputs to be tracked). | Documented for transparency and planned cleanup. |

---

## Contributing

Contributions, bug reports, and documentation improvements are welcome:

1. Fork the repository and create a feature branch from `main`.
2. Keep changes focused and preserve existing role-based authorization checks.
3. Add or update JUnit 5 tests in `src/test/java/com/marketplace/backend/` for backend changes.
4. Run `mvn test` and confirm clean compilation before opening a pull request.
5. Open a Pull Request describing the problem, solution, and verification performed.

---

## License

No `LICENSE` file is currently present in this repository. All rights remain reserved by the repository owner until an explicit open-source or commercial license (for example, MIT or Apache-2.0) is added.

---

## Team & Credits

- **Repository Owner & Maintainer:** [Om-kumar-pandey](https://github.com/Om-kumar-pandey)
- **Project Repository:** [Om-kumar-pandey/BuildBid](https://github.com/Om-kumar-pandey/BuildBid)

---

## Contact & References

### Contact
- **Issues, Bug Reports & Feature Requests:** [GitHub Issues](https://github.com/Om-kumar-pandey/BuildBid/issues)

### Technical & Domain References
- [Spring Boot 3.4 Documentation](https://spring.io/projects/spring-boot)
- [Spring Security Reference](https://docs.spring.io/spring-security/reference/)
- [JJWT (`io.jsonwebtoken`)](https://github.com/jwtk/jjwt)
- [Brevo Transactional Email API v3](https://developers.brevo.com/docs)
- [CPWD Official Portal](https://cpwd.gov.in) *(DSR/DAR/PAR rate references)*
- [UP PWD Official Portal](https://uppwd.gov.in) *(UP PWD Schedule of Rates reference)*
- [Construction Industry Development Council (CIDC)](http://www.cidc.in) *(cost index reference)*
- [Joint Plant Committee — Ministry of Steel](https://jpcindiansteel.gov.in) *(steel benchmark reference)*
- [Devicon](https://devicon.dev/) & [Shields.io](https://shields.io/) *(stack icons and badges)*
