# Frozen API Contract — TipidBuddy MVP

* **Backend Base URL:** `http://localhost:8080`
* **Frontend Origins (CORS Allowed):** `http://localhost:5173`, `http://localhost:3000`
* **Authentication Header (for protected routes):**
  ```http
  Authorization: Bearer <token>
  ```
* **Allowed Enum Values (Exact Strings):**
  * `role`: `"CUSTOMER"` | `"SELLER"`
  * `category`: `"SARI_SARI"` | `"WET_MARKET"` | `"FOOD"`
  * `status`: `"PENDING"` | `"COMPLETED"`

---

## 1. Authentication *(Owner: Main Backend Dev)*

### 1.1 Register Account
* **Endpoint:** `POST /api/auth/register`
* **Access:** Public
* **Rules:** `storeName` is required and must be non-blank when `role` is `"SELLER"`. Omit or pass `null` when `role` is `"CUSTOMER"`.
* **Request Body:**
  ```json
  {
    "email": "ana@mail.com",
    "password": "secret",
    "role": "SELLER",
    "storeName": "Ana's Sari-Sari"
  }
  ```
* **Response (`200 OK`):**
  ```json
  {
    "userId": 1,
    "email": "ana@mail.com",
    "role": "SELLER",
    "storeName": "Ana's Sari-Sari",
    "token": "550e8400-e29b-41d4-a716-446655440000"
  }
  ```

### 1.2 Login
* **Endpoint:** `POST /api/auth/login`
* **Access:** Public
* **Request Body:**
  ```json
  {
    "email": "ana@mail.com",
    "password": "secret"
  }
  ```
* **Response (`200 OK`):**
  ```json
  {
    "userId": 1,
    "email": "ana@mail.com",
    "role": "SELLER",
    "storeName": "Ana's Sari-Sari",
    "token": "550e8400-e29b-41d4-a716-446655440000"
  }
  ```

---

## 2. Storefront & Seller Inventory *(Owner: Supporting Backend Dev)*

### 2.1 Browse & Search Storefront Products
* **Endpoint:** `GET /api/products`
* **Access:** Public
* **Query Parameters (all optional):**
  * `category` — Filter by `"SARI_SARI"`, `"WET_MARKET"`, or `"FOOD"`
  * `q` — Case-insensitive search matching either product `name` or seller `storeName`
  * *Example:* `GET /api/products?category=FOOD&q=adobo`
* **Rules:** Returns only products where `isActive == true` and `stockQuantity > 0`.
* **Response (`200 OK`):**
  ```json
  [
    {
      "id": 10,
      "name": "Chicken Adobo",
      "category": "FOOD",
      "price": 120.00,
      "stockQuantity": 15,
      "storeName": "Ana's Sari-Sari",
      "imageUrl": "/uploads/550e8400-e29b-41d4-a716-446655440000.jpg"
    }
  ]
  ```

### 2.2 List Logged-In Seller's Products
* **Endpoint:** `GET /api/seller/products`
* **Access:** `SELLER` only
* **Rules:** Returns all active products (`isActive == true`) owned by the authenticated seller (including items with `stockQuantity == 0` so the seller can restock them).
* **Response (`200 OK`):**
  ```json
  [
    {
      "id": 10,
      "name": "Chicken Adobo",
      "category": "FOOD",
      "price": 120.00,
      "stockQuantity": 15,
      "imageUrl": "/uploads/550e8400-e29b-41d4-a716-446655440000.jpg"
    }
  ]
  ```

### 2.3 Add New Product
* **Endpoint:** `POST /api/seller/products`
* **Access:** `SELLER` only
* **Validation:** `name` non-blank, `category` valid enum, `price > 0`, `stockQuantity >= 0`.
* **Request Body:**
  ```json
  {
    "name": "Chicken Adobo",
    "category": "FOOD",
    "price": 120.00,
    "stockQuantity": 15,
    "imageUrl": "/uploads/550e8400-e29b-41d4-a716-446655440000.jpg"
  }
  ```
* **Response (`200 OK`):**
  ```json
  {
    "id": 10,
    "name": "Chicken Adobo",
    "category": "FOOD",
    "price": 120.00,
    "stockQuantity": 15,
    "imageUrl": "/uploads/550e8400-e29b-41d4-a716-446655440000.jpg"
  }
  ```

### 2.4 Update Product (Price / Stock / Details)
* **Endpoint:** `PUT /api/seller/products/{id}`
* **Access:** `SELLER` only (must own product `{id}`, otherwise `403 Forbidden`)
* **Request Body:**
  ```json
  {
    "name": "Chicken Adobo",
    "category": "FOOD",
    "price": 130.00,
    "stockQuantity": 10
  }
  ```
* **Response (`200 OK`):**
  ```json
  {
    "id": 10,
    "name": "Chicken Adobo",
    "category": "FOOD",
    "price": 130.00,
    "stockQuantity": 10
  }
  ```

### 2.5 Soft-Delete Product
* **Endpoint:** `DELETE /api/seller/products/{id}`
* **Access:** `SELLER` only (must own product `{id}`, otherwise `403 Forbidden`)
* **Rules:** Sets `isActive = false` in PostgreSQL without deleting the database row.
* **Response (`200 OK`):**
  ```json
  {
    "message": "Product deleted"
  }
  ```

### 2.6 Upload a Product Image
* **Endpoint:** `POST /api/seller/products/upload-image`
* **Access:** `SELLER` only
* **Request:** `multipart/form-data` with a `file` field
* **Rules:** JPG, PNG, and WebP only; maximum 5 MB per file.
* **Response (`200 OK`):**
  ```json
  {
    "imageUrl": "/uploads/550e8400-e29b-41d4-a716-446655440000.jpg"
  }
  ```

The database must include the nullable image column:

```sql
ALTER TABLE products
ADD COLUMN image_url VARCHAR(500);
```

### 2.7 Read and Update Seller Store Details
* **Endpoints:** `GET /api/seller/store`, `PUT /api/seller/store`
* **Access:** `SELLER` only
* **Rules:** Store name is required (maximum 100 characters); description (500), address (255), and contact number (30) are optional.
* **Update Request (`PUT`):**
  ```json
  {
    "storeName": "Ana's Sari-Sari",
    "description": "Neighborhood essentials and local favorites.",
    "address": "123 Market Road",
    "contactNumber": "+63 912 345 6789"
  }
  ```
* **Response (`200 OK`, both endpoints):**
  ```json
  {
    "storeName": "Ana's Sari-Sari",
    "description": "Neighborhood essentials and local favorites.",
    "address": "123 Market Road",
    "contactNumber": "+63 912 345 6789"
  }
  ```
* Public storefront products include `storeDescription`, `storeAddress`, and `storeContactNumber` for display.

---

## 3. Cart Checkout & Orders

### 3.1 Place Order / Checkout *(Owner: Main Backend Dev)*
* **Endpoint:** `POST /api/orders`
* **Access:** `CUSTOMER` only
* **Rules:** Cart state is stored in frontend `localStorage` and sent in bulk on checkout. Backend deducts stock atomically in PostgreSQL and rolls back the entire order with `400 Bad Request` if any item has insufficient stock.
* **Request Body:**
  ```json
  {
    "items": [
      { "productId": 10, "quantity": 2 },
      { "productId": 14, "quantity": 1 }
    ]
  }
  ```
* **Response (`200 OK`):**
  ```json
  {
    "orderId": 501,
    "totalAmount": 290.00,
    "createdAt": "2026-12-16T10:30:00"
  }
  ```

### 3.2 Customer Order History *(Owner: Supporting Backend Dev)*
* **Endpoint:** `GET /api/orders`
* **Access:** `CUSTOMER` only
* **Rules:** Returns orders belonging to the authenticated customer, sorted newest first.
* **Response (`200 OK`):**
  ```json
  [
    {
      "orderId": 501,
      "totalAmount": 290.00,
      "createdAt": "2026-12-16T10:30:00",
      "items": [
        {
          "productName": "Chicken Adobo",
          "storeName": "Ana's Sari-Sari",
          "quantity": 2,
          "unitPrice": 120.00,
          "status": "PENDING"
        },
        {
          "productName": "Fresh Bangus",
          "storeName": "Kuya Ben Wet Market",
          "quantity": 1,
          "unitPrice": 50.00,
          "status": "COMPLETED"
        }
      ]
    }
  ]
  ```

### 3.3 Seller Incoming Orders *(Owner: Supporting Backend Dev)*
* **Endpoint:** `GET /api/seller/orders`
* **Access:** `SELLER` only
* **Rules:** Returns `order_items` belonging to the authenticated seller, sorted newest first.
* **Response (`200 OK`):**
  ```json
  [
    {
      "orderItemId": 901,
      "orderId": 501,
      "productName": "Chicken Adobo",
      "quantity": 2,
      "unitPrice": 120.00,
      "status": "PENDING",
      "createdAt": "2026-12-16T10:30:00"
    }
  ]
  ```

### 3.4 Mark Order Item as Completed *(Owner: Supporting Backend Dev)*
* **Endpoint:** `PATCH /api/seller/orders/{orderItemId}/complete`
* **Access:** `SELLER` only (must own `{orderItemId}`, otherwise `403 Forbidden`)
* **Rules:** Updates `order_items.status` from `"PENDING"` to `"COMPLETED"`.
* **Response (`200 OK`):**
  ```json
  {
    "orderItemId": 901,
    "status": "COMPLETED"
  }
  ```

---

## 4. Standard Error Responses

All validation, authentication, authorization, and stock errors return JSON with this exact shape:

```json
{
  "error": "Clear human-readable error message"
}
```

| HTTP Status | Meaning | Common Triggers |
| :--- | :--- | :--- |
| `400 Bad Request` | Invalid input or business rule failure | Missing `storeName` for Seller, negative price/stock, item out of stock during checkout |
| `401 Unauthorized` | Missing or invalid token / wrong credentials | Wrong login email/password, missing `Authorization: Bearer` header |
| `403 Forbidden` | Wrong role or resource ownership | Customer calling `/api/seller/**`, Seller editing another seller's product |
| `404 Not Found` | Resource does not exist | Invalid `productId` or `orderItemId` |
| `409 Conflict` | Duplicate unique field | Email already registered |
