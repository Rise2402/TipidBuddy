CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- All seed accounts use the password: password123
INSERT INTO users (email, password_hash, role, store_name) VALUES
 ('ana@mail.com',  crypt('password123', gen_salt('bf', 10)), 'SELLER',   'Ana''s Sari-Sari'),
 ('ben@mail.com',  crypt('password123', gen_salt('bf', 10)), 'SELLER',   'Kuya Ben Wet Market'),
 ('cara@mail.com', crypt('password123', gen_salt('bf', 10)), 'CUSTOMER', NULL),
 ('dino@mail.com', crypt('password123', gen_salt('bf', 10)), 'CUSTOMER', NULL);

INSERT INTO products (seller_id, name, category, price, stock_quantity)
SELECT id, 'Chicken Adobo', 'FOOD', 120.00, 15 FROM users WHERE email = 'ana@mail.com';
INSERT INTO products (seller_id, name, category, price, stock_quantity)
SELECT id, 'Instant Noodles', 'SARI_SARI', 15.00, 50 FROM users WHERE email = 'ana@mail.com';
INSERT INTO products (seller_id, name, category, price, stock_quantity)
SELECT id, 'Fresh Bangus', 'WET_MARKET', 50.00, 20 FROM users WHERE email = 'ben@mail.com';
INSERT INTO products (seller_id, name, category, price, stock_quantity)
SELECT id, 'Out of Stock Item', 'SARI_SARI', 10.00, 0 FROM users WHERE email = 'ben@mail.com';
