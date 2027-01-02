CREATE TABLE stores (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner_id      bigint                 NOT NULL,
    name          varchar(120)           NOT NULL,
    description   text,
    phone         varchar(20),
    address       varchar(500)           NOT NULL,
    location      geography(Point, 4326) NOT NULL,
    logo_url      varchar(500),
    working_hours jsonb,
    status        varchar(20)            NOT NULL,
    created_at    timestamptz            NOT NULL DEFAULT now(),
    updated_at    timestamptz            NOT NULL DEFAULT now(),
    CONSTRAINT fk_stores_owner_id FOREIGN KEY (owner_id) REFERENCES users (id),
    CONSTRAINT ck_store_status CHECK (status IN ('PENDING', 'APPROVED', 'SUSPENDED', 'CLOSED')),
    CONSTRAINT ck_store_phone CHECK ((status = 'CLOSED') = (phone IS NULL))
);

CREATE INDEX ix_store_owner ON stores (owner_id);
CREATE INDEX ix_store_location ON stores USING gist (location);

CREATE TABLE store_applications (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    store_id         bigint      NOT NULL,
    tax_number       varchar(11) NOT NULL,
    status           varchar(20) NOT NULL,
    rejection_reason varchar(500),
    reviewed_by      bigint,
    reviewed_at      timestamptz,
    created_at       timestamptz NOT NULL DEFAULT now(),
    updated_at       timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_store_applications_store_id FOREIGN KEY (store_id) REFERENCES stores (id) ON DELETE CASCADE,
    CONSTRAINT fk_store_applications_reviewed_by FOREIGN KEY (reviewed_by) REFERENCES users (id),
    CONSTRAINT ck_store_application_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT ck_store_application_tax_number CHECK (tax_number ~ '^[0-9]{10,11}$'),
    CONSTRAINT ck_store_application_rejection CHECK ((status = 'REJECTED') = (rejection_reason IS NOT NULL)),
    CONSTRAINT ck_store_application_review CHECK (
        (status = 'PENDING' AND reviewed_by IS NULL AND reviewed_at IS NULL)
        OR (status <> 'PENDING' AND reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL)
    )
);

CREATE UNIQUE INDEX ux_store_application_pending ON store_applications (store_id) WHERE status = 'PENDING';
CREATE INDEX ix_store_application_store ON store_applications (store_id);
CREATE INDEX ix_store_application_status ON store_applications (status, id);
