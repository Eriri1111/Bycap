# Bycap 2.2 — Modelo de Datos

---

## 1. Tabla: `merchants` (NUEVA)

```sql
CREATE TABLE merchants (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    legal_name      VARCHAR(200)    NOT NULL,
    commercial_name VARCHAR(200)    NOT NULL,
    tax_id          VARCHAR(20)     NOT NULL UNIQUE,          -- NIT colombiano
    email           VARCHAR(150)    NOT NULL,
    phone           VARCHAR(30),
    status          VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE', -- ACTIVE/INACTIVE/SUSPENDED
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_merchants_status ON merchants(status);
CREATE INDEX idx_merchants_tax_id ON merchants(tax_id);
```

**Estados:** `ACTIVE`, `INACTIVE`, `SUSPENDED`

---

## 2. Tabla: `business_locations` (NUEVA)

```sql
CREATE TABLE business_locations (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    merchant_id     UUID            NOT NULL REFERENCES merchants(id),
    name            VARCHAR(200)    NOT NULL,
    code            VARCHAR(50)     NOT NULL,                 -- único por comercio
    business_type   VARCHAR(30)     NOT NULL,                 -- STORE/RESTAURANT/GAS_STATION/OTHER
    address         VARCHAR(300),
    city            VARCHAR(100),
    department      VARCHAR(100),
    country         VARCHAR(50)     NOT NULL DEFAULT 'Colombia',
    phone           VARCHAR(30),
    email           VARCHAR(150),
    status          VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE', -- ACTIVE/INACTIVE/CLOSED
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (merchant_id, code)                               -- código único dentro del comercio
);

CREATE INDEX idx_locations_merchant ON business_locations(merchant_id);
CREATE INDEX idx_locations_status   ON business_locations(status);
```

**Tipos:** `STORE`, `RESTAURANT`, `GAS_STATION`, `OTHER`  
**Estados:** `ACTIVE`, `INACTIVE`, `CLOSED`

---

## 3. Tabla: `employee_locations` (NUEVA)

```sql
CREATE TABLE employee_locations (
    id                   UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id          UUID        NOT NULL REFERENCES employees(id),
    business_location_id UUID        NOT NULL REFERENCES business_locations(id),
    assigned_at          TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active               BOOLEAN     NOT NULL DEFAULT TRUE,
    UNIQUE (employee_id, business_location_id)              -- sin duplicados activos
);

CREATE INDEX idx_emp_loc_employee  ON employee_locations(employee_id);
CREATE INDEX idx_emp_loc_location  ON employee_locations(business_location_id);
CREATE INDEX idx_emp_loc_active    ON employee_locations(active);
```

> La restricción `UNIQUE(employee_id, business_location_id)` previene asignaciones duplicadas. Para "desactivar" se pone `active = false`.

---

## 4. Tabla: `employees` (MODIFICADA — sin cambios destructivos)

Columna nueva a agregar:

```sql
-- Agregar FK real a merchants (merchant_id ya existe como UUID plano)
ALTER TABLE employees
    ADD CONSTRAINT fk_employees_merchant
    FOREIGN KEY (merchant_id) REFERENCES merchants(id);

-- Índice en email (faltaba)
CREATE INDEX IF NOT EXISTS idx_employees_email ON employees(email);
```

> No se elimina ni renombra ninguna columna existente.

---

## 5. Tabla: `transactions` (MODIFICADA — sin cambios destructivos)

Columnas nuevas a agregar:

```sql
-- Nueva FK a establecimiento (nullable para compatibilidad histórica)
ALTER TABLE transactions
    ADD COLUMN business_location_id UUID REFERENCES business_locations(id);

-- FK real a merchants
ALTER TABLE transactions
    ADD CONSTRAINT fk_transactions_merchant
    FOREIGN KEY (merchant_id) REFERENCES merchants(id);

CREATE INDEX IF NOT EXISTS idx_transactions_location ON transactions(business_location_id);
```

> `business_location_id` es nullable para que las transacciones históricas existentes no fallen.

---

## 6. Estrategia de Migración de Datos Existentes

### Paso 1: Crear el comercio predeterminado

```sql
INSERT INTO merchants (id, legal_name, commercial_name, tax_id, email, status)
VALUES (
    '11111111-1111-1111-1111-111111111111',
    'Bycap Flagship Store S.A.S.',
    'Bycap Flagship Store Valledupar',
    '900123456-1',
    'admin@bycap.io',
    'ACTIVE'
)
ON CONFLICT (id) DO NOTHING;
```

### Paso 2: Crear el establecimiento predeterminado

```sql
INSERT INTO business_locations (id, merchant_id, name, code, business_type, city, status)
VALUES (
    '22222222-2222-2222-2222-222222222222',
    '11111111-1111-1111-1111-111111111111',
    'Sede Principal Valledupar',
    'VDU-001',
    'STORE',
    'Valledupar',
    'ACTIVE'
)
ON CONFLICT DO NOTHING;
```

### Paso 3: Asociar transacciones históricas al establecimiento predeterminado

```sql
UPDATE transactions
SET business_location_id = '22222222-2222-2222-2222-222222222222'
WHERE merchant_id = '11111111-1111-1111-1111-111111111111'
  AND business_location_id IS NULL;
```

### Paso 4: Asignar empleados existentes al establecimiento predeterminado

```sql
INSERT INTO employee_locations (employee_id, business_location_id, active)
SELECT e.id, '22222222-2222-2222-2222-222222222222', true
FROM employees e
WHERE e.merchant_id = '11111111-1111-1111-1111-111111111111'
ON CONFLICT DO NOTHING;
```

---

## 7. Decisión sobre Mecanismo de Migración

**Recomendación: Adoptar Flyway antes de la Parte 2.**

Riesgos de continuar con `ddl-auto=update`:
- No hay trazabilidad de qué cambios se aplicaron.
- En producción puede silenciosamente ignorar cambios o causar inconsistencias.
- No permite rollback controlado.

Plan de adopción:
1. Agregar `flyway-core` al `pom.xml`.
2. Cambiar `ddl-auto=validate` (o `none` en producción).
3. Crear scripts versionados `V1__init_schema.sql`, `V2__add_merchants.sql`, etc.
