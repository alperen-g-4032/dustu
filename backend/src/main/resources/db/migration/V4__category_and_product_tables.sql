CREATE TABLE categories (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       varchar(80) NOT NULL,
    icon       varchar(100),
    parent_id  bigint,
    is_active  boolean     NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_categories_parent_id FOREIGN KEY (parent_id) REFERENCES categories (id),
    CONSTRAINT ux_category_name UNIQUE NULLS NOT DISTINCT (parent_id, name),
    CONSTRAINT ck_category_parent CHECK (parent_id <> id)
);

CREATE TABLE products (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seller_id   bigint       NOT NULL,
    category_id bigint       NOT NULL,
    name        varchar(150) NOT NULL,
    description text,
    brand       varchar(80),
    unit        varchar(20)  NOT NULL,
    is_active   boolean      NOT NULL DEFAULT true,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT fk_products_seller_id FOREIGN KEY (seller_id) REFERENCES users (id),
    CONSTRAINT fk_products_category_id FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT ck_product_unit CHECK (unit IN ('PIECE', 'KG', 'BOX'))
);

CREATE INDEX ix_product_seller ON products (seller_id);
CREATE INDEX ix_product_category ON products (category_id);

CREATE TABLE product_images (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id bigint       NOT NULL,
    image_url  varchar(500) NOT NULL,
    sort_order smallint     NOT NULL,
    created_at timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT fk_product_images_product_id FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
    CONSTRAINT ck_product_image_order CHECK (sort_order BETWEEN 1 AND 5),
    CONSTRAINT ux_product_image_order UNIQUE (product_id, sort_order) DEFERRABLE INITIALLY DEFERRED
);
