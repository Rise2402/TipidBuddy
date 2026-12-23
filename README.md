# TipidBuddy

## Team
* Project Manager: Caleb Abiera
* Main Developer: Leigh Macawile 
* Support Developer: Chester Escoton
* Support Developer: Kalel Amancio
* UI/UX: Henry Calda
* Database Developer: Greenace Avendano
* QA Tester: Revenes Bernardo
 

**A Multi-Vendor Local Marketplace for Neighborhood Sari-Sari Stores, Wet Markets, and Food Stalls**

TipidBuddy connects everyday shoppers with nearby small vendors on a single web platform. Customers can browse listings, add items from multiple stores into one cart, and check out in a single request, while each seller handles their own store profile, inventory, product photos, and incoming orders independently.

**Accounts:** *customers* browse the storefront, keep a cart on their device, submit multi-store orders, and review their order history; *sellers* manage their store details, list and restock products, upload product images, soft-delete items, and fulfill their own order items.

**Tech stack:** Java 17 · Spring Boot 4.2.0 (WebMVC, Data JPA, Security, Validation) · PostgreSQL (runtime) and H2 (tests) · static HTML, CSS, and Vanilla JavaScript (no bundler or `package.json`).

---

## 1. Run it

**Requirements:** Java JDK 17 or newer (`java -version` and `javac -version`) and a running **PostgreSQL** instance.

| System | Command |
| :--- | :--- |
| Windows | `.\mvnw.cmd spring-boot:run` |
| macOS / Linux | `./mvnw spring-boot:run` |
| Any IDE | Open the project (`pom.xml`) and run `TipidBuddy.example.demo.DemoApplication`. |

The REST API runs on **http://localhost:8080**. Press **Ctrl+C** to stop it.

### Clone & branch

```bash
git clone https://github.com/Rise2402/TipidBuddy.git
cd TipidBuddy
git checkout dev
```

Work on feature branches cut from `dev` (for example `feat/...`) and open a Pull Request into `dev`—avoid pushing directly to `main`.

### Database: PostgreSQL

Auto-DDL is disabled (`spring.jpa.hibernate.ddl-auto=none`), so initialize the schema before starting the server:

1. Create the tables using `database/schema.sql` (safe to re-run; it drops and recreates existing tables):

   ```bash
   psql -U <pg_user> -d <db_name> -f database/schema.sql
   ```
2. *(Optional)* Insert sample records with `database/seed.sql`:

   ```bash
   psql -U <pg_user> -d <db_name> -f database/seed.sql
   ```
3. Add `application-local.properties` in the repository root so credentials stay untracked (imported automatically by `src/main/resources/application.properties`):

   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/<db_name>
   spring.datasource.username=<pg_user>
   spring.datasource.password=<pg_password>
   ```

**Tables** (`database/schema.sql`): `users`, `products`, `orders`, and `order_items`, indexed by `idx_users_auth_token`, `idx_products_seller`, `idx_products_category`, `idx_orders_customer`, `idx_order_items_order`, and `idx_order_items_seller`.

### Serving the frontend

The `frontend/` folder uses plain HTML, CSS, and JS with no build step. Serve it from one of the configured CORS origins (`http://localhost:5173` or `http://localhost:3000`):

```bash
cd frontend
python3 -m http.server 5173
```

Then visit **http://localhost:5173/index.html**.

### Tests

```bash
./mvnw test      # macOS / Linux
.\mvnw.cmd test  # Windows
```

Tests run with an in-memory **H2** database.

---

## 2. Project structure

```text
TipidBuddy/
├── .mvn/wrapper/                    Maven Wrapper setup
├── database/
│   ├── schema.sql                   PostgreSQL tables, constraints, and indexes
│   └── seed.sql                     optional seed data
├── frontend/
│   ├── assets/                      static assets
│   ├── css/                         stylesheets
│   ├── js/api.js                    shared API client
│   ├── index.html                   public storefront and localStorage cart
│   ├── login.html                   sign in and registration
│   ├── orders.html                  customer order history
│   └── seller.html                  seller dashboard and fulfillment
├── src/
│   ├── main/java/TipidBuddy/example/demo/
│   │   ├── DemoApplication.java     Spring Boot entry point
│   │   ├── config/                  app & CORS configuration
│   │   ├── controller/              REST controllers
│   │   ├── dto/                     Java record request/response DTOs
│   │   ├── exception/               exception handlers (`{ "error": "..." }`)
│   │   ├── model/                   JPA entities
│   │   ├── repository/              Spring Data JPA repositories
│   │   ├── security/                Bearer token filter & security config
│   │   └── service/                 business logic and transactions
│   ├── main/resources/
│   │   └── application.properties   runtime defaults & local config import
│   └── test/java/TipidBuddy/example/demo/
├── API_CONTRACT.md                  frozen MVP REST API contract
├── INSTRUCTIONS.md                  architecture, roles, and git workflow
├── mvnw / mvnw.cmd                  Maven Wrapper scripts
└── pom.xml                          Spring Boot 4.2.0 build configuration
```

---

## 3. Core modules → where they live

| Module | Backend (Java / Endpoint) | Frontend |
| :--- | :--- | :--- |
| Authentication & Accounts | `POST /api/auth/register`, `POST /api/auth/login` (`security/`, `service/`) | `frontend/login.html` |
| Public Storefront & Search | `GET /api/products?category=&q=` | `frontend/index.html` |
| Cart & Multi-Store Checkout | `POST /api/orders` (transactional stock deduction) | `frontend/index.html` (`localStorage`) |
| Customer Order History | `GET /api/orders` | `frontend/orders.html` |
| Seller Inventory & Restocking | `GET`/`POST /api/seller/products`, `PUT /api/seller/products/{id}` | `frontend/seller.html` |
| Soft Delete Listings | `DELETE /api/seller/products/{id}` | `frontend/seller.html` |
| Product Image Uploads | `POST /api/seller/products/upload-image` (`multipart/form-data`) | `frontend/seller.html` |
| Seller Store Profile | `GET`/`PUT /api/seller/store` | `frontend/seller.html` |
| Per-Item Order Fulfillment | `GET /api/seller/orders`, `PATCH /api/seller/orders/{orderItemId}/complete` | `frontend/seller.html` |
| Shared HTTP Client | — | `frontend/js/api.js` |

### Key behaviors & rules

* **Uniform error envelope:** `400`, `401`, `403`, `404`, and `409` responses all return `{ "error": "Clear human-readable error message" }`. Full schemas are documented in [`API_CONTRACT.md`](https://github.com/Rise2402/TipidBuddy/blob/main/API_CONTRACT.md).
* **Seller store requirement:** `users.role` allows only `CUSTOMER` or `SELLER`, and the `chk_seller_has_store` check constraint ensures sellers always have a `store_name`.
* **Storefront categories:** `SARI_SARI`, `WET_MARKET`, and `FOOD`. Public browsing hides out-of-stock and deleted items; `GET /api/seller/products` includes active out-of-stock items so sellers can restock them.
* **Soft-deleted products:** Deleting a product sets `is_active = false`, keeping historical `order_items` references valid.
* **Atomic checkout:** Cart state lives in `localStorage`. On `POST /api/orders`, stock deduction runs inside a `@Transactional` query in `ProductRepository`—if any item lacks stock, the entire order rolls back with `400 Bad Request`.
* **Per-item fulfillment:** Fulfillment status (`PENDING` or `COMPLETED`, default `PENDING`) sits on `order_items` rather than `orders`, so one customer order can span multiple stores while each seller closes only their own items.
* **Data constraints:** Positive checks enforce `price > 0`, `quantity > 0`, and `unit_price > 0`; non-negative checks enforce `stock_quantity >= 0` and `total_amount >= 0`.
* **Lean MVP architecture:** Pure JSON REST API using Java record DTOs with `spring.jpa.open-in-view=false`.

---

## 4. Security & data protection

* **Password hashing:** User passwords are stored as BCrypt hashes in `users.password_hash`.
* **Stateless Bearer tokens:** Logging in issues a UUID `auth_token` saved on `users`, checked on each request by `OncePerRequestFilter`.
* **Role & ownership enforcement:** Seller routes require `SELLER` and check item ownership; order placement and history require `CUSTOMER`.
* **CORS & CSRF:** CSRF is disabled for the stateless JSON API, and CORS restricts browser requests to `http://localhost:5173` and `http://localhost:3000`.
* **Upload restrictions:** Product images accept JPG, PNG, or WebP files capped at `5MB` per file (`6MB` total multipart request), storing `image_url` (`VARCHAR(500)`).
* **Credential separation:** Local database URLs, usernames, and passwords live in `application-local.properties` outside version control.

---

## 5. Configuration (`src/main/resources/application.properties`)

| Key | Default | Purpose |
| :--- | :--- | :--- |
| `spring.application.name` | `TipidBuddy` | Application identifier |
| `server.port` | `8080` | REST API port |
| `spring.config.import` | `optional:file:./application-local.properties` | Loads local DB credentials without editing tracked files |
| `spring.jpa.hibernate.ddl-auto` | `none` | Keeps schema control inside `database/schema.sql` |
| `spring.jpa.open-in-view` | `false` | Disables Open-in-View session binding |
| `spring.servlet.multipart.max-file-size` | `5MB` | Maximum size per uploaded image |
| `spring.servlet.multipart.max-request-size` | `6MB` | Maximum total multipart request size |

---

## 6. Known limitations and next steps

* **Manual SQL schema:** There is no Flyway or Liquibase setup; `database/schema.sql` is applied manually and drops existing tables when re-run.
* **No Docker or frontend bundler:** Container files, Thymeleaf, and `package.json` tooling are intentionally left out of the MVP.
* **No pagination yet:** List endpoints return plain JSON arrays instead of Spring `Page` objects.
* **Local-only CORS origins:** Only `http://localhost:5173` and `http://localhost:3000` are allowed; update CORS configuration before deploying publicly.
* **Device-local cart:** Because the cart uses `localStorage`, items don't sync across devices or browsers.
* **Single-token sessions:** Each user row stores a single nullable UUID `auth_token`.
* **License missing:** No `LICENSE` file is currently in the repository—consider adding one (such as MIT) if you plan to allow external reuse or contributions.
* **Extra documentation:** See [`API_CONTRACT.md`](https://github.com/Rise2402/TipidBuddy/blob/main/API_CONTRACT.md) and [`INSTRUCTIONS.md`](https://github.com/Rise2402/TipidBuddy/blob/main/INSTRUCTIONS.md) for endpoint contracts and team conventions.
