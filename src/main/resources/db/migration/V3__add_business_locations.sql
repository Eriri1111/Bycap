-- ============================================================
-- V3: Tabla business_locations (establecimientos)
-- ============================================================

CREATE TABLE IF NOT EXISTS business_locations (
    id              UUID         PRIMARY KEY,
    merchant_id     UUID         NOT NULL REFERENCES merchants(id),
    name            VARCHAR(200) NOT NULL,
    code            VARCHAR(50)  NOT NULL,
    business_type   VARCHAR(30)  NOT NULL DEFAULT 'STORE',
    address         VARCHAR(300),
    city            VARCHAR(100),
    department      VARCHAR(100),
    country         VARCHAR(50)  NOT NULL DEFAULT 'Colombia',
    phone           VARCHAR(30),
    email           VARCHAR(150),
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (merchant_id, code)
);

CREATE INDEX IF NOT EXISTS idx_locations_merchant ON business_locations(merchant_id);
CREATE INDEX IF NOT EXISTS idx_locations_status   ON business_locations(status);

-- Insertar establecimiento predeterminado para el comercio default
INSERT INTO business_locations (id, merchant_id, name, code, business_type, city, department, status)
VALUES (
    '22222222-2222-2222-2222-222222222222',
    '11111111-1111-1111-1111-111111111111',
    'Sede Principal Valledupar',
    'VDU-001',
    'STORE',
    'Valledupar',
    'Cesar',
    'ACTIVE'
)
ON CONFLICT DO NOTHING;
