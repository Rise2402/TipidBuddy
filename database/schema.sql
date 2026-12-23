-- Re-runnable: wipes old tables first (children before parents)
DROP TABLE IF EXISTS order_items CASCADE;
DROP TABLE IF EXISTS orders      CASCADE;
DROP TABLE IF EXISTS products    CASCADE;
DROP TABLE IF EXISTS users       CASCADE;

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('CUSTOMER', 'SELLER')),
    store_name    VARCHAR(100),
    store_description VARCHAR(500),
    store_address VARCHAR(255),
    store_contact_number VARCHAR(30),
    auth_token    VARCHAR(36),
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_seller_has_store
        CHECK (role <> 'SELLER' OR (store_name IS NOT NULL AND btrim(store_name) <> ''))
);

CREATE TABLE products (
    id             BIGSERIAL PRIMARY KEY,
    seller_id      BIGINT        NOT NULL REFERENCES users(id),
    name           VARCHAR(150)  NOT NULL,
    category       VARCHAR(20)   NOT NULL CHECK (category IN ('SARI_SARI', 'WET_MARKET', 'FOOD')),
    price          NUMERIC(10,2) NOT NULL CHECK (price > 0),
    stock_quantity INT           NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    image_url      VARCHAR(500),
    is_active      BOOLEAN       NOT NULL DEFAULT TRUE
);

CREATE TABLE orders (
    id           BIGSERIAL PRIMARY KEY,
    customer_id  BIGINT        NOT NULL REFERENCES users(id),
    total_amount NUMERIC(10,2) NOT NULL CHECK (total_amount >= 0),
    created_at   TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE TABLE order_items (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT        NOT NULL REFERENCES orders(id),
    product_id BIGINT        NOT NULL REFERENCES products(id),
    seller_id  BIGINT        NOT NULL REFERENCES users(id),
    quantity   INT           NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(10,2) NOT NULL CHECK (unit_price > 0),
    status     VARCHAR(20)   NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'COMPLETED'))
);

-- Indexes: speed up the lookups the API does most often
CREATE INDEX idx_users_auth_token      ON users(auth_token);
CREATE INDEX idx_products_seller       ON products(seller_id);
CREATE INDEX idx_products_category     ON products(category);
CREATE INDEX idx_orders_customer       ON orders(customer_id);
CREATE INDEX idx_order_items_order     ON order_items(order_id);
CREATE INDEX idx_order_items_seller    ON order_items(seller_id);
