-- ============================================================
-- V2: Tabla merchants (comercios)
-- ============================================================

CREATE TABLE IF NOT EXISTS merchants (
    id              UUID         PRIMARY KEY,
    legal_name      VARCHAR(200) NOT NULL,
    commercial_name VARCHAR(200) NOT NULL,
    tax_id          VARCHAR(20)  NOT NULL UNIQUE,
    email           VARCHAR(150) NOT NULL,
    phone           VARCHAR(30),
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_merchants_status ON merchants(status);
CREATE INDEX IF NOT EXISTS idx_merchants_tax_id ON merchants(tax_id);

-- Insertar el comercio predeterminado que ya usan employees y transactions históricas
INSERT INTO merchants (id, legal_name, commercial_name, tax_id, email, phone, status)
VALUES (
    '11111111-1111-1111-1111-111111111111',
    'Bycap Flagship Store S.A.S.',
    'Bycap Flagship Store Valledupar',
    '900123456-1',
    'admin@bycap.io',
    '+576050123456',
    'ACTIVE'
)
ON CONFLICT (id) DO NOTHING;
