# TipidBuddy — Project Instructions & Architecture Guide

> **For Teammates & AI Assistants:** Read this file alongside `API_CONTRACT.md` before writing code. Whether you use GitHub Copilot, ChatGPT, Claude, Cursor, or code manually, follow these exact conventions so all parts of the app integrate cleanly by **December 18**.

---

## 1. Tech Stack & Environment
* **Framework:** Spring Boot `4.2.0`
* **Language:** **Java 17** (`<java.version>17</java.version>` in `pom.xml` — all backend devs must use JDK 17)
* **Build Tool:** Maven (`.\mvnw.cmd` on Windows, `./mvnw` on Mac/Linux)
* **Dependencies:** `spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `spring-boot-starter-validation`, `postgresql`
* **Imports:** Always use `jakarta.persistence.*` and `jakarta.validation.*` (never `javax.*`).
* **Database:** Shared PostgreSQL instance managed manually by the Database Dev (`spring.jpa.hibernate.ddl-auto=none`).

---

## 2. Git Workflow (Strict Rules)
1. **Never push directly to `main`.** `main` is reserved for working, demo-ready releases.
2. **Always branch off `dev`:**
   ```bash
   git checkout dev
   git pull origin dev
   git checkout -b feat/your-feature-name
   ```
3. **Open a Pull Request into `dev`** once your endpoint or screen works, and notify the team chat so others can pull the latest changes.

---

## 3. Team Roles & Ownership

| Role | Responsibilities & Owned Files/Endpoints |
| :--- | :--- |
| **Main Backend Dev** | • Project setup, `SecurityConfig` (CORS + Stateless Bearer Auth), `TokenAuthFilter`, `GlobalExceptionHandler`<br>• `POST /api/auth/register` & `POST /api/auth/login`<br>• `@Transactional` Cart Checkout (`POST /api/orders`) with atomic stock deduction |
| **Supporting Backend Dev** | • JPA Entities & Repositories (`Product`, `Order`, `OrderItem`)<br>• Public Storefront (`GET /api/products` with `?category=` and `?q=` search)<br>• Seller Inventory (`GET`, `POST`, `PUT`, `DELETE /api/seller/products`)<br>• Order Views (`GET /api/orders`, `GET /api/seller/orders`, `PATCH /api/seller/orders/{orderItemId}/complete`) |
| **Frontend Dev** | • SPA client (`http://localhost:5173` or `http://localhost:3000`)<br>• Login/Register UI (show `storeName` input only when `SELLER` is selected)<br>• Storefront, Seller Dashboard, Order History, and `localStorage` Shopping Cart |
| **Database Dev** | • PostgreSQL schema (`users`, `products`, `orders`, `order_items`), constraints, indexes, and `seed.sql` |
| **QA Testers** | • Postman/Thunder Client API verification and end-to-end role, stock, and checkout testing |

---

## 4. Database Schema (4 Core Tables)

1. **`users`**
   * `id` (BIGSERIAL PK), `email` (UNIQUE), `password_hash`, `role` (`'CUSTOMER'` | `'SELLER'`), `store_name` (required only when `role = 'SELLER'`), `auth_token` (nullable UUID string), `created_at`
2. **`products`**
   * `id` (BIGSERIAL PK), `seller_id` (FK -> `users.id`), `name`, `category` (`'SARI_SARI'` | `'WET_MARKET'` | `'FOOD'`), `price` (`NUMERIC(10,2)`), `stock_quantity` (`INT >= 0`), `is_active` (`BOOLEAN DEFAULT TRUE`)
   * **Soft Deletes Only:** `DELETE /api/seller/products/{id}` sets `is_active = false`. Never run `DELETE FROM products`.
3. **`orders`**
   * `id` (BIGSERIAL PK), `customer_id` (FK -> `users.id`), `total_amount` (`NUMERIC(10,2)`), `created_at`
4. **`order_items`**
   * `id` (BIGSERIAL PK), `order_id` (FK -> `orders.id`), `product_id` (FK -> `products.id`), `seller_id` (FK -> `users.id`), `quantity`, `unit_price`, `status` (`'PENDING'` | `'COMPLETED'`)
   * **Per-Item Fulfillment:** Status lives on `order_items` (not `orders`) so customers can buy from multiple stores in one checkout and each seller fulfills their own items independently.

---

## 5. Architecture & Coding Rules (3-Day MVP Shortcuts)
* **Pure JSON REST API:** Return clean Java `record` DTOs matching `API_CONTRACT.md`. Do **not** use Thymeleaf, Spring `Page` pagination, Flyway, or Docker.
* **Stateless Bearer Auth:**
  * CSRF is disabled; CORS allows `http://localhost:5173` and `http://localhost:3000`.
  * Passwords are hashed with `BCryptPasswordEncoder`.
  * Login/Register generates a `UUID.randomUUID().toString()` stored in `users.auth_token`.
  * Protected requests send `Authorization: Bearer <token>`, validated by `OncePerRequestFilter` (no complex JWT libraries or session cookies).
* **Frontend `localStorage` Cart + Atomic Checkout:**
  * No backend cart table exists. Frontend sends `{ "items": [{ "productId", "quantity" }] }` to `POST /api/orders`.
  * Stock deduction must run atomically in `ProductRepository` inside a `@Transactional` method:
    ```java
    @Modifying
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity - :qty " +
           "WHERE p.id = :id AND p.stockQuantity >= :qty AND p.isActive = true")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);
    ```
  * If `deductStock` returns `0`, throw an exception to roll back the entire order and return `400 Bad Request`.
* **Ownership Checks:** Sellers can only update/delete their own products and mark their own `order_items` as `COMPLETED` (return `403 Forbidden` if `seller_id` does not match the logged-in user).
* **Standard Error JSON:** `GlobalExceptionHandler` (`@RestControllerAdvice`) must return `{ "error": "Clear message" }` for `400`, `401`, `403`, `404`, and `409` responses.

---

## 6. Local Backend Setup (For Teammates)
1. Clone the repository and switch to `dev`:
   ```bash
   git clone [https://github.com/Rise2402/TipidBuddy.git](https://github.com/Rise2402/TipidBuddy.git)
   cd TipidBuddy
   git checkout dev
   ```
2. Ask the Database Dev or Main Backend Dev for the shared PostgreSQL credentials and paste them into `src/main/resources/application.properties` (do not commit passwords if using a private DB, or use environment variables).
3. Run the server:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
