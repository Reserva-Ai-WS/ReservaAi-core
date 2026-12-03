-- Esquema inicial do Reserva Aí (PostgreSQL).
-- Em bancos que já tinham as tabelas, o Flyway marca esta versão como baseline e não a executa.

CREATE TABLE IF NOT EXISTS users (
    id                   UUID         NOT NULL,
    registration         VARCHAR(255) NOT NULL,
    name                 VARCHAR(255) NOT NULL,
    email                VARCHAR(255) NOT NULL,
    password_hash        VARCHAR(255) NOT NULL,
    password_changed_at  TIMESTAMP(6) WITH TIME ZONE,
    role                 VARCHAR(255) NOT NULL,
    created_at           TIMESTAMP(6) NOT NULL,
    must_change_password BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_registration UNIQUE (registration),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS room (
    id           UUID         NOT NULL,
    capacity     INTEGER      NOT NULL,
    location     VARCHAR(255) NOT NULL,
    availability VARCHAR(255) NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT pk_room PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS device (
    id            UUID         NOT NULL,
    category      VARCHAR(255) NOT NULL,
    serial_number VARCHAR(255) NOT NULL,
    availability  VARCHAR(255) NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT pk_device PRIMARY KEY (id),
    CONSTRAINT uk_device_serial_number UNIQUE (serial_number)
);

CREATE TABLE IF NOT EXISTS reservation (
    id              UUID                        NOT NULL,
    requester_id    UUID                        NOT NULL,
    status          VARCHAR(255)                NOT NULL,
    room_id         UUID,
    room_name       VARCHAR(255),
    device_category VARCHAR(255),
    quantity        INTEGER                     NOT NULL,
    start_at        TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    end_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    purpose         VARCHAR(500)                NOT NULL,
    created_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP(6) WITH TIME ZONE,
    CONSTRAINT pk_reservation PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_reservation_room_period ON reservation (room_id, start_at, end_at);
CREATE INDEX IF NOT EXISTS idx_reservation_category_period ON reservation (device_category, start_at, end_at);
CREATE INDEX IF NOT EXISTS idx_reservation_requester ON reservation (requester_id);
CREATE INDEX IF NOT EXISTS idx_reservation_status_start ON reservation (status, start_at);

CREATE TABLE IF NOT EXISTS reservation_decision (
    id                   UUID                        NOT NULL,
    reservation_id       UUID                        NOT NULL,
    approval_stage       VARCHAR(255)                NOT NULL,
    reservation_decision VARCHAR(255)                NOT NULL,
    decided_by           UUID                        NOT NULL,
    decided_at           TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    rejection_reason     TEXT,
    CONSTRAINT pk_reservation_decision PRIMARY KEY (id),
    CONSTRAINT fk_reservation_decision_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id)
);

CREATE INDEX IF NOT EXISTS idx_reservation_decision_reservation ON reservation_decision (reservation_id);

-- Eventos do Spring Modulith (registro de publicação dos eventos entre módulos)
CREATE TABLE IF NOT EXISTS event_publication (
    id               UUID                        NOT NULL,
    listener_id      TEXT                        NOT NULL,
    event_type       TEXT                        NOT NULL,
    serialized_event TEXT                        NOT NULL,
    publication_date TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    completion_date  TIMESTAMP(6) WITH TIME ZONE,
    CONSTRAINT pk_event_publication PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_event_publication_completion ON event_publication (completion_date);
