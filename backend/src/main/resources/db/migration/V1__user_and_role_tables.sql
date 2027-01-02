CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE users (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name     varchar(100),
    email         varchar(254),
    password_hash varchar(100),
    status        varchar(20) NOT NULL,
    deleted_at    timestamptz,
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ux_user_email UNIQUE (email),
    CONSTRAINT ck_user_status CHECK (status IN ('ACTIVE', 'BLOCKED', 'DELETED')),
    CONSTRAINT ck_user_email_lower CHECK (email = lower(email)),
    CONSTRAINT ck_user_deleted CHECK (
        (status = 'DELETED'
            AND full_name IS NULL AND email IS NULL AND password_hash IS NULL
            AND deleted_at IS NOT NULL)
        OR (status <> 'DELETED'
            AND full_name IS NOT NULL AND email IS NOT NULL AND password_hash IS NOT NULL
            AND deleted_at IS NULL)
    )
);

CREATE TABLE refresh_tokens (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    bigint      NOT NULL,
    token_hash varchar(64) NOT NULL,
    expires_at timestamptz NOT NULL,
    revoked    boolean     NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_refresh_tokens_user_id FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ux_refresh_token_hash UNIQUE (token_hash)
);

CREATE INDEX ix_refresh_token_user ON refresh_tokens (user_id);

CREATE TABLE user_locations (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    bigint                 NOT NULL,
    title      varchar(50)            NOT NULL,
    location   geography(Point, 4326) NOT NULL,
    radius_m   integer                NOT NULL DEFAULT 5000,
    is_default boolean                NOT NULL DEFAULT false,
    created_at timestamptz            NOT NULL DEFAULT now(),
    updated_at timestamptz            NOT NULL DEFAULT now(),
    CONSTRAINT fk_user_locations_user_id FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_user_location_radius CHECK (radius_m BETWEEN 500 AND 50000)
);

CREATE UNIQUE INDEX ux_user_location_default ON user_locations (user_id) WHERE is_default;
CREATE INDEX ix_user_location_user ON user_locations (user_id);

CREATE TABLE roles (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        varchar(30) NOT NULL,
    description varchar(255),
    created_at  timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ux_role_name UNIQUE (name)
);

CREATE TABLE permissions (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        varchar(50) NOT NULL,
    description varchar(255),
    created_at  timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ux_permission_code UNIQUE (code)
);

CREATE TABLE user_roles (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    bigint      NOT NULL,
    role_id    bigint      NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_user_roles_user_id FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_role_id FOREIGN KEY (role_id) REFERENCES roles (id),
    CONSTRAINT ux_user_role UNIQUE (user_id, role_id)
);

CREATE INDEX ix_user_role_role ON user_roles (role_id);

CREATE TABLE role_permissions (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    role_id       bigint      NOT NULL,
    permission_id bigint      NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_role_permissions_role_id FOREIGN KEY (role_id) REFERENCES roles (id),
    CONSTRAINT fk_role_permissions_permission_id FOREIGN KEY (permission_id) REFERENCES permissions (id),
    CONSTRAINT ux_role_permission UNIQUE (role_id, permission_id)
);
