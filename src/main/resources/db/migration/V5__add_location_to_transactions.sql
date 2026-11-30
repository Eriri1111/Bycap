-- ============================================================
-- V5: Extender transactions con business_location_id
--     + FK retroactiva en transactions.merchant_id
-- ============================================================

-- Agregar columna de establecimiento (nullable para compatibilidad histórica)
ALTER TABLE transactions
    ADD COLUMN IF NOT EXISTS business_location_id UUID REFERENCES business_locations(id);

CREATE INDEX IF NOT EXISTS idx_transactions_location ON transactions(business_location_id);

-- Agregar FK real de transactions → merchants
UPDATE transactions
SET merchant_id = '11111111-1111-1111-1111-111111111111'
WHERE merchant_id NOT IN (SELECT id FROM merchants);

ALTER TABLE transactions
    ADD CONSTRAINT fk_transactions_merchant
    FOREIGN KEY (merchant_id) REFERENCES merchants(id);

-- Asociar transacciones históricas al establecimiento predeterminado
UPDATE transactions
SET business_location_id = '22222222-2222-2222-2222-222222222222'
WHERE merchant_id = '11111111-1111-1111-1111-111111111111'
  AND business_location_id IS NULL;
