-- Krok 50 musi być równy allocationSize w @SequenceGenerator encji User (domyślnie 50).
CREATE SEQUENCE users_id_seq INCREMENT BY 50;

CREATE TABLE users
(
    id            BIGINT       NOT NULL,
    uuid          UUID         NOT NULL,
    email         VARCHAR(255) NOT NULL,
    username      VARCHAR(30)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_uuid UNIQUE (uuid),
    CONSTRAINT ck_users_role CHECK (role IN ('USER', 'ADMIN'))
);

-- Unikalność bez rozróżniania wielkości liter (plan v0.19): gdy istnieje „Kasia”, nie można dodać „kasia”.
CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));
CREATE UNIQUE INDEX uq_users_username_lower ON users (lower(username));
