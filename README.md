# THREADS — Backend API

A secure, full-featured REST API powering **THREADS**, a premium men's fashion e-commerce platform.

Built with **Java 25** and **Spring Boot 4.1.2**, this backend powers the customer storefront and administrative dashboard through RESTful APIs for authentication, product management, inventory, shopping carts, checkout, order processing, online payments, email notifications and administrative operations.

![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-6DB33F)
![Database](https://img.shields.io/badge/Database-TiDB%20Cloud-4479A1)
![Flyway](https://img.shields.io/badge/Database%20Migrations-Flyway-CC0200)
![Cashfree](https://img.shields.io/badge/Payments-Cashfree-6C3FC5)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36)
![Docker](https://img.shields.io/badge/Container-Docker-2496ED)

**Live Backend:** https://threads-backend-ra4n.onrender.com

**Frontend Repository:** [THREADS Frontend](https://github.com/Shashank17-03/threads_frontend)

**Backend Repository:** [THREADS Backend](https://github.com/Shashank17-03/threads_backend)

---

## Table of Contents

1. [Project Overview](#project-overview)
2. [Key Features](#key-features)
3. [Technology Stack](#technology-stack)
4. [Application Architecture](#application-architecture)
5. [Core Business Workflows](#core-business-workflows)
6. [Getting Started](#getting-started)
7. [Environment Configuration](#environment-configuration)
8. [API Reference](#api-reference)
9. [Security](#security)
10. [Database Design](#database-design)
11. [Docker](#docker)
12. [Testing](#testing)
13. [Production Deployment](#production-deployment)
14. [Limitations and Future Enhancements](#limitations-and-future-enhancements)
15. [License and Contact](#license-and-contact)

---

## Project Overview

THREADS is a full-stack men's fashion e-commerce application designed to provide a complete online shopping experience alongside dedicated administrative management.

This repository contains the **Spring Boot backend**, which exposes RESTful APIs consumed by the React frontend.

The application follows a layered architecture, separating HTTP controllers, business logic, data persistence, security and external integrations.

It is designed around practical e-commerce requirements, including secure authentication, variant-based inventory, transactional checkout, payment verification and controlled order-state transitions.

## Key Features

### Authentication and Security

- Stateless JWT-based authentication with separate `CUSTOMER` and `ADMIN` roles.
- BCrypt password hashing.
- Role-based endpoint authorization.
- Temporary login lockout after repeated failed authentication attempts.
- Default-deny security configuration for protected routes.

### Product and Inventory Management

- Product creation, editing, activation and deactivation.
- Product variants with individual sizes and unique SKUs.
- Inventory tracking with available, reserved and reorder quantities.
- Product image uploads with file validation.
- Pessimistic database locking during stock-sensitive checkout operations.
- Soft deletion to preserve existing order history.

### Shopping Cart and Checkout

- Customer-specific shopping carts.
- Add, update, remove and clear cart items.
- Checkout with Cash on Delivery or Cashfree.
- Transactional stock deduction and reservation.
- Stock release when eligible orders are cancelled or online payments expire.

### Order Management

- Customer order history and order details.
- Administrative order management.
- Controlled order status transitions.
- Customer delivery confirmation before final delivery completion.
- Order-item snapshots preserving product name, size, SKU and purchase price.

### Payment Integration

- Cashfree payment-session creation and resumption.
- Server-side payment verification.
- Signed webhook validation.
- Webhook timestamp validation and idempotent event processing.
- Payment-attempt tracking and reconciliation.
- Scheduled recovery of expired payments and failed webhook events.

### Email Notifications

- Welcome email after successful customer registration.
- Order confirmation email for relevant order events.
- Delivery notification email after order delivery.
- Event-driven notification handling using Spring events.
- SMTP-based email integration using Spring Mail.

### Additional Capabilities

- Find My Fit size recommendations using customer measurements and fit preferences.
- Dashboard statistics for administrative operations.
- Centralized exception handling and structured JSON error responses.
- Flyway database migrations.
- Spring Boot Actuator health endpoint.
- Optional Swagger UI documentation.

---

## Technology Stack

| Area                | Technology                     |
| ------------------- | ------------------------------ |
| Language            | Java 25                        |
| Backend Framework   | Spring Boot 4.1.2              |
| Web Layer           | Spring WebMVC                  |
| ORM                 | Hibernate                      |
| Data Access         | Spring Data JPA                |
| Local Database      | MySQL 8.4                      |
| Production Database | TiDB Cloud (MySQL-compatible)  |
| Database Migrations | Flyway                         |
| Authentication      | Spring Security, JWT           |
| Password Hashing    | BCrypt                         |
| Validation          | Jakarta Bean Validation        |
| Payment Gateway     | Cashfree                       |
| Email               | Spring Mail (SMTP)             |
| API Documentation   | Springdoc OpenAPI / Swagger UI |
| Monitoring          | Spring Boot Actuator           |
| Build Tool          | Maven                          |
| Containerization    | Docker                         |
| Backend Hosting     | Render                         |
| Frontend Hosting    | Vercel                         |

---

## Application Architecture

The backend follows a layered architecture to keep responsibilities separated and make the application easier to maintain.

```text
          React Storefront / Admin Dashboard
                         |
                    HTTPS + JWT
                         |
                         v
                 REST Controllers
                         |
                         v
                   Service Layer
                   /           \
                  v             v
          Repositories    External Services
                  |        Cashfree / SMTP
                  v
             TiDB Cloud
          (MySQL-compatible)
```

### Project Structure

```text
src/main/java/com/threads/backend
│
├── config
│   └── Security, JWT, CORS, file storage,
│       Cashfree configuration and admin bootstrap
│
├── controller
│   └── REST API endpoints
│
├── dto
│   └── Request and response models
│
├── entity
│   └── JPA entities and application enums
│
├── event
│   └── Domain events and email listeners
│
├── exception
│   └── Custom exceptions and global error handling
│
├── job
│   └── Scheduled payment expiry and webhook recovery jobs
│
├── repository
│   └── Spring Data JPA repositories
│
└── service
    └── Business logic and external integrations
```

---

## Core Business Workflows

### 1. Order Lifecycle

Orders follow controlled state transitions to maintain consistency between customer actions, administrative operations, inventory and payments.

```mermaid
stateDiagram-v2
    [*] --> PENDING: Checkout

    PENDING --> CONFIRMED: Admin confirms COD / Payment verified
    PENDING --> PAYMENT_EXPIRED: Online payment expires
    PENDING --> CANCELLED: Eligible cancellation

    CONFIRMED --> SHIPPED: Admin ships order
    CONFIRMED --> CANCELLED: Eligible cancellation

    SHIPPED --> DELIVERED: Customer confirms receipt / Admin completes delivery

    DELIVERED --> [*]
    CANCELLED --> [*]
    PAYMENT_EXPIRED --> [*]
```

**Order processing rules:**

- Cash on Delivery orders are created with `PENDING` status and inventory is deducted during checkout.
- An admin confirms eligible COD orders.
- Cashfree orders are confirmed after successful server-side payment verification.
- Customers can cancel eligible `PENDING` or `CONFIRMED` orders. Inventory is returned when cancellation is permitted.
- Cashfree orders follow payment reconciliation rules rather than direct cancellation.
- Once an order is shipped, the customer must confirm receipt before the admin can mark it as `DELIVERED`.
- COD orders are marked as paid when they reach the delivered state.
- Invalid order-state transitions return `409 Conflict`.

### 2. Online Payment — Cashfree

The online payment workflow is designed to keep payment records, order status and inventory synchronized.

1. The customer submits checkout with the `CASHFREE` payment method.
2. The backend creates a pending order, reserves inventory and requests a Cashfree payment session.
3. The frontend opens the Cashfree checkout using the returned payment session.
4. If necessary, the customer can resume an eligible unpaid payment session.
5. After payment, the backend independently verifies the transaction with Cashfree and validates the order amount and currency.
6. Cashfree sends a webhook notification to the backend, where the signature and timestamp are verified.
7. Webhook events are stored and processed idempotently to prevent duplicate processing.
8. Successful payments confirm the order and commit reserved stock. Failed or expired payments trigger the applicable stock-release process.
9. Scheduled jobs handle unpaid-order expiry and recovery of unsuccessful webhook processing.

### 3. Product Variants and Inventory

Products support multiple sizes, with each variant maintaining its own SKU and inventory record.

- Each variant belongs to a product.
- Each variant has a unique SKU and size.
- Inventory tracks available, reserved and reorder quantities.
- Checkout uses pessimistic locking to protect stock during concurrent purchases.
- Product images are uploaded through the admin API.
- Supported image formats: JPG, PNG and WebP.
- Maximum image size: 5 MB.
- Product and variant deactivation hides them from the active storefront without removing historical order information.

Sizes are stored as normalized uppercase values. Supported formats include letter sizes, waist sizes and `ONE SIZE`, with a maximum of 12 sizes per product.

### 4. Find My Fit

The Find My Fit feature uses customer body measurements and fit preferences to calculate a size recommendation.

Customers can save their fit profile and retrieve or delete it through the corresponding API endpoints.

---

## Getting Started

Follow these steps to run the backend locally.

### Prerequisites

Install the following:

- Java Development Kit (JDK) 25.
- MySQL 8.4.
- Git.
- Maven (optional, as the project includes the Maven Wrapper).

### 1. Clone the Repository

```bash
git clone https://github.com/Shashank17-03/threads_backend.git
cd threads_backend
```

### 2. Create the Database

Create the database in MySQL:

```sql
CREATE DATABASE threads_database
CHARACTER SET utf8mb4
COLLATE utf8mb4_0900_ai_ci;
```

### 3. Configure Environment Variables

Create a local `.env` file using the example configuration:

```bash
cp .env.example .env
```

On Windows:

```powershell
Copy-Item .env.example .env
```

Configure the database credentials, JWT secret and initial admin credentials before starting the application.

See [Environment Configuration](#environment-configuration) for the configuration reference.

### 4. Run the Application

On macOS/Linux:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Flyway manages the database schema when enabled. Hibernate validates the schema at startup using `ddl-auto=validate`.

### 5. Verify the Application

Once started, the backend is available at:

| Resource     | URL                                           |
| ------------ | --------------------------------------------- |
| API Base URL | `http://localhost:8086/api`                   |
| Health Check | `http://localhost:8086/actuator/health`       |
| Swagger UI   | `http://localhost:8086/swagger-ui/index.html` |

Swagger UI is available only when enabled through configuration.

### Build the Application

```bash
./mvnw clean package
```

Run the generated JAR:

```bash
java -jar target/threads-backend-0.0.1-SNAPSHOT.jar
```

---

## Environment Configuration

The application supports environment variables and an optional root-level `.env` file.

The following table reflects the configuration names documented in the current project README. Confirm each name and default against `application.properties`, `application.yml`, `.env.example` and the corresponding configuration classes before publishing.

| Variable                             | Documented default                             | Description                             |
| ------------------------------------ | ---------------------------------------------- | --------------------------------------- |
| `PORT`                               | `8086`                                         | Application port                        |
| `DB_URL`                             | `jdbc:mysql://localhost:3307/threads_database` | Database JDBC connection URL            |
| `DB_USERNAME`                        | `root`                                         | Database username                       |
| `DB_PASSWORD`                        | Empty                                          | Database password                       |
| `FLYWAY_ENABLED`                     | `false`                                        | Enables Flyway migrations               |
| `DDL_AUTO`                           | `validate`                                     | Hibernate schema validation mode        |
| `THREADS_JWT_SECRET`                 | Not set                                        | Base64-encoded JWT signing secret       |
| `THREADS_JWT_EXPIRATION_SECONDS`     | `14400`                                        | JWT token lifetime                      |
| `THREADS_ADMIN_NAME`                 | Empty                                          | Initial admin name                      |
| `THREADS_ADMIN_EMAIL`                | Empty                                          | Initial admin email                     |
| `THREADS_ADMIN_PASSWORD`             | Empty                                          | Initial admin password                  |
| `THREADS_FRONTEND_URL`               | `http://localhost:5173`                        | Frontend base URL                       |
| `THREADS_CORS_ORIGINS`               | `http://localhost:5173`                        | Allowed frontend origins                |
| `THREADS_LOGIN_MAX_FAILURES`         | `5`                                            | Failed login threshold                  |
| `THREADS_LOGIN_LOCK_MINUTES`         | `15`                                           | Temporary login lockout duration        |
| `MAIL_USERNAME`                      | Empty                                          | SMTP email account                      |
| `MAIL_PASSWORD`                      | Empty                                          | SMTP app password                       |
| `CASHFREE_APP_ID`                    | Empty                                          | Cashfree application ID                 |
| `CASHFREE_SECRET_KEY`                | Empty                                          | Cashfree secret key                     |
| `CASHFREE_API_VERSION`               | `2025-01-01`                                   | Cashfree API version                    |
| `CASHFREE_BASE_URL`                  | Sandbox URL                                    | Cashfree API base URL                   |
| `CASHFREE_WEBHOOK_URL`               | Empty                                          | Public webhook endpoint                 |
| `CASHFREE_WEBHOOK_TOLERANCE_SECONDS` | `300`                                          | Webhook timestamp tolerance             |
| `THREADS_PAYMENT_EXPIRY_CHECK_MS`    | `60000`                                        | Payment expiry job interval             |
| `THREADS_WEBHOOK_RECOVERY_CHECK_MS`  | `300000`                                       | Webhook recovery job interval           |
| `UPLOADS_DIR`                        | `uploads/products`                             | Product image storage directory         |
| `PUBLIC_BASE_URL`                    | `http://localhost:8086`                        | Public backend URL used for image links |
| `SWAGGER_ENABLED`                    | `false`                                        | Enables Swagger documentation           |

**Configuration notes:**

- Generate a strong JWT secret. The application expects a Base64 secret with at least 32 decoded bytes, as documented in the current configuration.
- Configure an initial admin account using the `THREADS_ADMIN_*` variables if those are the actual property mappings in your application.
- Cashfree credentials are required for online payment functionality.
- SMTP credentials are required for email delivery.
- Use production environment variables or a secrets manager instead of committing credentials to GitHub.
- Keep `DDL_AUTO=validate` for normal application startup.
- Never publish actual database passwords, JWT secrets, SMTP app passwords or Cashfree credentials.

---

## API Reference

All API routes are prefixed with `/api`, except for publicly served product images and the Actuator endpoint.

Protected endpoints require:

```http
Authorization: Bearer <JWT_TOKEN>
```

### Authentication

| Method | Endpoint              | Description                   |
| ------ | --------------------- | ----------------------------- |
| POST   | `/customers/register` | Register a customer           |
| POST   | `/customers/login`    | Authenticate a customer       |
| POST   | `/admin/login`        | Authenticate an administrator |

### Public Product APIs

| Method | Endpoint                   | Description                             |
| ------ | -------------------------- | --------------------------------------- |
| GET    | `/products`                | Retrieve active products                |
| GET    | `/products/categories`     | Retrieve active product categories      |
| GET    | `/products/{id}`           | Retrieve product details                |
| GET    | `/products/{id}/variants`  | Retrieve product sizes and availability |
| GET    | `/uploads/products/{file}` | Retrieve a product image                |

Product listing supports pagination and filtering parameters such as `name`, `category`, `page`, `size` and `sortOption`.

### Customer APIs

| Method | Endpoint                                  | Description                             |
| ------ | ----------------------------------------- | --------------------------------------- |
| GET    | `/customers/me`                           | Retrieve customer profile               |
| PUT    | `/customers/me`                           | Update customer profile                 |
| GET    | `/cart`                                   | Retrieve shopping cart                  |
| POST   | `/cart/items/{variantId}?quantity=n`      | Add an item to the cart                 |
| PUT    | `/cart/items/{variantId}?quantity=n`      | Update cart item quantity               |
| DELETE | `/cart/items/{variantId}`                 | Remove a cart item                      |
| DELETE | `/cart`                                   | Clear shopping cart                     |
| POST   | `/checkout`                               | Place a COD or Cashfree order           |
| GET    | `/checkout/{orderNumber}/payment-session` | Resume an unpaid payment                |
| POST   | `/checkout/{orderNumber}/verify`          | Verify Cashfree payment                 |
| GET    | `/orders`                                 | Retrieve customer orders                |
| GET    | `/orders/{orderId}`                       | Retrieve an order                       |
| PATCH  | `/orders/{orderId}/cancel`                | Cancel an eligible order                |
| PATCH  | `/orders/{orderId}/confirm-delivery`      | Confirm delivery receipt                |
| POST   | `/fit/calculate`                          | Calculate and save a fit recommendation |
| GET    | `/fit/profile`                            | Retrieve saved fit profile              |
| DELETE | `/fit/profile`                            | Delete saved fit profile                |

### Admin APIs

| Method     | Endpoint                                             | Description                                        |
| ---------- | ---------------------------------------------------- | -------------------------------------------------- |
| GET        | `/admin/dashboard/stats`                             | Retrieve dashboard statistics                      |
| GET        | `/admin/customers`                                   | Retrieve customer records                          |
| GET        | `/admin/orders`                                      | Retrieve orders                                    |
| PUT        | `/admin/orders/{orderId}/status`                     | Update order status                                |
| POST       | `/admin/products`                                    | Create a product                                   |
| GET        | `/admin/products`                                    | Retrieve all products, including inactive products |
| GET        | `/admin/products/{id}`                               | Retrieve product details and variants              |
| PUT        | `/admin/products/{id}`                               | Update a product                                   |
| PUT        | `/admin/products/{id}/image`                         | Replace product image                              |
| PATCH      | `/admin/products/{id}/status?active=true`            | Activate or deactivate a product                   |
| DELETE     | `/admin/products/{id}`                               | Soft-delete a product                              |
| POST       | `/admin/variants`                                    | Add product variants                               |
| GET        | `/admin/variants/product/{productId}`                | Retrieve product variants                          |
| GET        | `/admin/variants/{variantId}`                        | Retrieve a variant                                 |
| PATCH      | `/admin/variants/{variantId}/status?active=true`     | Activate or deactivate a variant                   |
| POST / GET | `/inventory`                                         | Create or retrieve inventory records               |
| GET / PUT  | `/inventory/variant/{variantId}`                     | Retrieve or update variant inventory               |
| GET        | `/inventory/low-stock`                               | Retrieve low-stock variants                        |
| GET        | `/admin/payments/reconciliation`                     | Retrieve payment reconciliation records            |
| PATCH      | `/admin/payments/reconciliation/{attemptId}/resolve` | Resolve a reconciliation record                    |

### Cashfree Webhook

| Method | Endpoint             | Description                                |
| ------ | -------------------- | ------------------------------------------ |
| POST   | `/webhooks/cashfree` | Receive and verify Cashfree payment events |

### API Error Responses

The backend uses centralized exception handling to return consistent JSON error responses.

Example:

```json
{
  "status": 401,
  "code": "UNAUTHORIZED",
  "message": "Authentication is required"
}
```

Common HTTP status codes:

| Status | Meaning                               |
| ------ | ------------------------------------- |
| `400`  | Invalid request or validation failure |
| `401`  | Authentication required               |
| `403`  | Insufficient permissions              |
| `404`  | Resource not found                    |
| `409`  | Business rule conflict                |
| `429`  | Too many authentication attempts      |

---

## Security

Security is enforced through Spring Security and stateless JWT authentication.

| Security Area             | Implementation                              |
| ------------------------- | ------------------------------------------- |
| Authentication            | JWT with HS256 signing                      |
| Authorization             | Role-based access control                   |
| Password Storage          | BCrypt                                      |
| Session Management        | Stateless                                   |
| Login Protection          | Temporary lockout after repeated failures   |
| CSRF                      | Disabled for the stateless bearer-token API |
| Webhook Verification      | HMAC-SHA256 signature validation            |
| Webhook Replay Protection | Timestamp freshness validation              |
| Webhook Idempotency       | Persistent event tracking                   |
| File Uploads              | File type and size validation               |

Additional security considerations:

- Customer endpoints require the `CUSTOMER` role.
- Administrative and inventory endpoints require the `ADMIN` role.
- Protected routes are denied by default unless explicitly authorized.
- Passwords are stored as BCrypt hashes.
- Webhook signatures are compared using constant-time comparison.
- Uploaded images are stored under generated filenames.
- Credentials and signing secrets must never be committed to source control.

---

## Database Design

THREADS uses Spring Data JPA and Hibernate for database access.

The local development database uses MySQL 8.4. Production uses **TiDB Cloud**, a MySQL-compatible managed database.

Flyway manages schema migrations through versioned SQL scripts.

Initial schema:

`src/main/resources/db/migration/V1__create_initial_schema.sql`

### Database Tables

| Table                   | Purpose                                    |
| ----------------------- | ------------------------------------------ |
| `admins`                | Administrator accounts                     |
| `customers`             | Customer accounts                          |
| `products`              | Product catalogue                          |
| `product_variants`      | Product sizes and SKUs                     |
| `inventory`             | Available, reserved and reorder quantities |
| `carts`                 | Customer shopping carts                    |
| `cart_items`            | Products added to carts                    |
| `customer_fit_profiles` | Customer measurements and fit preferences  |
| `orders`                | Order and payment information              |
| `order_items`           | Purchased product snapshots                |
| `payment_attempts`      | Cashfree payment attempts                  |
| `webhook_events`        | Webhook event storage and recovery         |

### Database Design Considerations

- Foreign keys maintain relationships between customers, products, variants, inventory and orders.
- Product variants use unique size and SKU constraints.
- Inventory records maintain available and reserved quantities.
- Non-negative inventory constraints protect stock integrity.
- Monetary values use `DECIMAL` rather than floating-point types.
- Order items preserve purchase-time product information.
- Flyway versioned migrations maintain schema history.

**Migration guideline:** Never modify a migration that has already been applied to a database. Introduce a new versioned migration instead.

---

## Docker

The project includes a Docker build configuration.

Build the image:

```bash
docker build -t threads-backend .
```

Run the container:

```bash
docker run --rm -p 8086:8086 --env-file .env threads-backend
```

**Deployment considerations:**

- Configure `DB_URL` to point to a database accessible from the container.
- Do not use `localhost` as the database host unless the database runs inside the same container.
- Mount persistent storage for uploaded product images.
- Supply secrets through environment variables or a secure deployment configuration.

---

## Testing

Run the backend test suite using the Maven Wrapper:

```bash
./mvnw test
```

On Windows:

```powershell
.\mvnw.cmd test
```

Testing covers application components and selected business logic. Further automated coverage is planned for:

- Checkout and order creation.
- Inventory locking and concurrent purchases.
- Authentication and role-based authorization.
- Cashfree payment verification.
- Webhook signature validation and idempotency.
- Database migration validation.

---

## Production Deployment

THREADS is deployed using the following infrastructure:

| Component                              | Platform   |
| -------------------------------------- | ---------- |
| Customer Storefront and Admin Frontend | Vercel     |
| Spring Boot Backend                    | Render     |
| Production Database                    | TiDB Cloud |
| Payment Gateway                        | Cashfree   |
| Email Notifications                    | SMTP       |

### Production Backend

**Backend URL:** https://threads-backend-ra4n.onrender.com

### Production Database

The application uses TiDB Cloud with MySQL compatibility for its production database.

### Deployment Configuration

- Production database connection configured through environment variables.
- Backend deployed as a Docker-based service on Render.
- Frontend and backend communicate through configured production API and CORS origins.
- Cashfree configuration supplied through environment variables.
- SMTP credentials supplied through environment variables.
- Product image storage configured through the application upload directory.

### Production Deployment Checklist

- [ ] Configure production database credentials.
- [ ] Configure JWT signing secrets.
- [ ] Set the production application port.
- [ ] Enable and verify database migrations.
- [ ] Keep Hibernate schema handling set to `validate`.
- [ ] Configure production frontend URL and permitted CORS origins.
- [ ] Set `PUBLIC_BASE_URL` to the public backend URL.
- [ ] Configure Cashfree credentials and webhook URL.
- [ ] Configure SMTP credentials for email notifications.
- [ ] Verify uploaded product images remain accessible after application restarts.
- [ ] Disable development sample-data configuration.
- [ ] Verify the Actuator health endpoint.
- [ ] Keep all secrets outside the Git repository.

---

## Limitations and Future Enhancements

The following improvements are planned for future development. They are not represented as currently implemented features.

### Product Catalogue Enhancements

- **Product colour variants:** Support multiple colours for each product, with colour-specific images, SKUs, sizes and inventory.
- Product image galleries with optimized image delivery.
- Product reviews and ratings.
- Wishlist functionality.
- Advanced product filtering and sorting.

### Customer Account Enhancements

- **Password recovery:** Forgot-password and reset-password workflow using expiring, single-use, securely generated reset tokens.
- Email verification during account registration.
- Customer address book with multiple delivery addresses.
- Customer notification preferences.

### Payment and Order Enhancements

- **Payment refunds:** Cashfree refund integration with refund requests, eligibility validation, refund status tracking and reconciliation.
- Partial refunds for eligible order items.
- Improved order cancellation and refund workflows.
- Shipment tracking and courier integration.
- Automated order-status notifications.

### Promotions and Shopping Experience

- Coupon codes and promotional discounts.
- Product recommendations.
- Recently viewed products.
- Improved checkout experience.

### Infrastructure and Security

- Cloud object storage for persistent product images.
- Persistent login-attempt tracking across application instances.
- Distributed rate limiting.
- Administrative audit logs.
- Structured application logging and metrics.
- Improved monitoring and alerting.

### Quality and Reliability

- Expanded unit and integration testing.
- Testcontainers-based database testing.
- Concurrent inventory and checkout testing.
- Payment and webhook failure simulation.
- Automated deployment checks.

---

## License and Contact

**Project:** THREADS — Men's Clothing E-Commerce Platform

**Backend:** Java 25 · Spring Boot · Spring Security · Spring Data JPA

**Database:** MySQL 8.4 (Local) · TiDB Cloud (Production)

**Frontend:** React

**Contact:** [official.threads.store@gmail.com](mailto:official.threads.store@gmail.com)

A license should be added to the repository before distributing the project under specific reuse terms.

---

_THREADS — A considered approach to everyday menswear._
