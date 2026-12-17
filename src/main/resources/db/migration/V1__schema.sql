CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    first_name      VARCHAR(100) NOT NULL,
    last_name       VARCHAR(100) NOT NULL,
    phone           VARCHAR(20),
    role            VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE addresses (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    first_name      VARCHAR(100) NOT NULL,
    last_name       VARCHAR(100) NOT NULL,
    line1           VARCHAR(255) NOT NULL,
    line2           VARCHAR(255),
    email           VARCHAR(255),
    city            VARCHAR(100) NOT NULL,
    state           VARCHAR(100) NOT NULL,
    pin_code        VARCHAR(10)  NOT NULL,
    country         VARCHAR(100) NOT NULL DEFAULT 'India',
    phone           VARCHAR(20)  NOT NULL,
    is_default      BOOLEAN      NOT NULL DEFAULT FALSE
);
CREATE INDEX idx_addresses_user ON addresses(user_id);

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    sort_order  INT          NOT NULL DEFAULT 0
);

CREATE TABLE authors (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    bio         TEXT,
    photo_url   VARCHAR(500)
);

CREATE TABLE publishers (
    id      BIGSERIAL PRIMARY KEY,
    name    VARCHAR(150) NOT NULL UNIQUE
);

CREATE TABLE tags (
    id      BIGSERIAL PRIMARY KEY,
    name    VARCHAR(80) NOT NULL UNIQUE
);

CREATE TABLE books (
    id                  BIGSERIAL PRIMARY KEY,
    isbn                VARCHAR(20)   NOT NULL UNIQUE,
    title               VARCHAR(255)  NOT NULL,
    description         VARCHAR(500),
    about               TEXT,
    cover_image_url     VARCHAR(500),
    back_cover_image_url VARCHAR(500),
    language            VARCHAR(50)   NOT NULL DEFAULT 'English',
    format              VARCHAR(20)   NOT NULL,
    price               NUMERIC(12,2) NOT NULL CHECK (price >= 0),
    stock               INT           NOT NULL DEFAULT 0 CHECK (stock >= 0),
    copies_sold         INT           NOT NULL DEFAULT 0,
    published_date      DATE          NOT NULL,
    delivery_days       INT           NOT NULL DEFAULT 3,
    avg_rating          NUMERIC(3,2)  NOT NULL DEFAULT 0,
    rating_count        INT           NOT NULL DEFAULT 0,
    category_id         BIGINT        NOT NULL REFERENCES categories(id),
    author_id           BIGINT        NOT NULL REFERENCES authors(id),
    publisher_id        BIGINT        NOT NULL REFERENCES publishers(id)
);
CREATE INDEX idx_books_title ON books(title);
CREATE INDEX idx_books_category ON books(category_id);
CREATE INDEX idx_books_author ON books(author_id);
CREATE INDEX idx_books_publisher ON books(publisher_id);

CREATE TABLE book_tags (
    book_id BIGINT NOT NULL REFERENCES books(id) ON DELETE CASCADE,
    tag_id  BIGINT NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
    PRIMARY KEY (book_id, tag_id)
);

CREATE TABLE reviews (
    id          BIGSERIAL PRIMARY KEY,
    book_id     BIGINT       NOT NULL REFERENCES books(id) ON DELETE CASCADE,
    user_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating      INT          NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment     VARCHAR(100),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_review_user_book UNIQUE (user_id, book_id)
);
CREATE INDEX idx_reviews_book ON reviews(book_id);

CREATE TABLE wishlist_items (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    book_id     BIGINT      NOT NULL REFERENCES books(id) ON DELETE CASCADE,
    added_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_wishlist_user_book UNIQUE (user_id, book_id)
);

CREATE TABLE coupons (
    id                  BIGSERIAL PRIMARY KEY,
    code                VARCHAR(40)   NOT NULL UNIQUE,
    discount_type       VARCHAR(20)   NOT NULL,
    discount_value      NUMERIC(12,2) NOT NULL,
    min_order_value     NUMERIC(12,2) NOT NULL DEFAULT 0,
    max_discount        NUMERIC(12,2),
    expires_at          TIMESTAMPTZ,
    active              BOOLEAN       NOT NULL DEFAULT TRUE
);

CREATE TABLE carts (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    coupon_id   BIGINT      REFERENCES coupons(id),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE cart_items (
    id          BIGSERIAL PRIMARY KEY,
    cart_id     BIGINT NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    book_id     BIGINT NOT NULL REFERENCES books(id),
    quantity    INT    NOT NULL CHECK (quantity > 0),
    CONSTRAINT uq_cart_item UNIQUE (cart_id, book_id)
);

CREATE TABLE orders (
    id                      BIGSERIAL PRIMARY KEY,
    user_id                 BIGINT        NOT NULL REFERENCES users(id),
    status                  VARCHAR(20)   NOT NULL,
    subtotal                NUMERIC(12,2) NOT NULL,
    tax                     NUMERIC(12,2) NOT NULL,
    delivery_charge         NUMERIC(12,2) NOT NULL,
    coupon_code             VARCHAR(40),
    coupon_discount         NUMERIC(12,2) NOT NULL DEFAULT 0,
    gift_points_redeemed    INT           NOT NULL DEFAULT 0,
    total_amount            NUMERIC(12,2) NOT NULL,
    ship_first_name         VARCHAR(100)  NOT NULL,
    ship_last_name          VARCHAR(100)  NOT NULL,
    ship_line1              VARCHAR(255)  NOT NULL,
    ship_line2              VARCHAR(255),
    ship_city               VARCHAR(100)  NOT NULL,
    ship_state              VARCHAR(100)  NOT NULL,
    ship_pin_code           VARCHAR(10)   NOT NULL,
    ship_country            VARCHAR(100)  NOT NULL,
    ship_phone              VARCHAR(20)   NOT NULL,
    placed_at               TIMESTAMPTZ   NOT NULL,
    cancelled_at            TIMESTAMPTZ
);
CREATE INDEX idx_orders_user_created ON orders(user_id, placed_at DESC);
CREATE INDEX idx_orders_status_placed ON orders(status, placed_at);

CREATE TABLE order_items (
    id              BIGSERIAL PRIMARY KEY,
    order_id        BIGINT        NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    book_id         BIGINT        NOT NULL REFERENCES books(id),
    title           VARCHAR(255)  NOT NULL,
    unit_price      NUMERIC(12,2) NOT NULL,
    quantity        INT           NOT NULL CHECK (quantity > 0),
    delivery_date   DATE
);
CREATE INDEX idx_order_items_order ON order_items(order_id);
CREATE INDEX idx_order_items_book ON order_items(book_id);

CREATE TABLE payments (
    id                  BIGSERIAL PRIMARY KEY,
    order_id            BIGINT        NOT NULL REFERENCES orders(id),
    method              VARCHAR(20)   NOT NULL,
    status              VARCHAR(20)   NOT NULL,
    amount              NUMERIC(12,2) NOT NULL,
    gateway_reference   VARCHAR(100),
    masked_instrument   VARCHAR(100),
    idempotency_key     VARCHAR(100),
    failure_reason      VARCHAR(255),
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_payment_idem UNIQUE (order_id, idempotency_key)
);
CREATE INDEX idx_payments_order ON payments(order_id);

CREATE TABLE gift_points_ledger (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id),
    order_id    BIGINT       REFERENCES orders(id),
    points      INT          NOT NULL,
    type        VARCHAR(20)  NOT NULL,
    note        VARCHAR(255),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_ledger_user ON gift_points_ledger(user_id, created_at DESC);

CREATE TABLE shipments (
    id                  BIGSERIAL PRIMARY KEY,
    order_id            BIGINT       NOT NULL UNIQUE REFERENCES orders(id),
    status              VARCHAR(20)  NOT NULL,
    carrier             VARCHAR(80)  NOT NULL,
    tracking_number     VARCHAR(80),
    estimated_delivery  DATE         NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);
