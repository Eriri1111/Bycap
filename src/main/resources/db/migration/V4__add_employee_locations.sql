-- ============================================================
-- V4: Tabla employee_locations (asignaciones N:M)
--     + FK retroactiva en employees.merchant_id
-- ============================================================

-- Agregar FK real de employees → merchants (merchant_id ya existe como UUID plano)
-- Primero aseguramos que todos los employees tengan un merchant válido
UPDATE employees
SET merchant_id = '11111111-1111-1111-1111-111111111111'
WHERE merchant_id NOT IN (SELECT id FROM merchants);

ALTER TABLE employees
    ADD CONSTRAINT fk_employees_merchant
    FOREIGN KEY (merchant_id) REFERENCES merchants(id);

-- Tabla de asignaciones empleado ↔ establecimiento
CREATE TABLE IF NOT EXISTS employee_locations (
    id                   UUID      PRIMARY KEY,
    employee_id          UUID      NOT NULL REFERENCES employees(id),
    business_location_id UUID      NOT NULL REFERENCES business_locations(id),
    assigned_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active               BOOLEAN   NOT NULL DEFAULT TRUE,
    UNIQUE (employee_id, business_location_id)
);

CREATE INDEX IF NOT EXISTS idx_emp_loc_employee  ON employee_locations(employee_id);
CREATE INDEX IF NOT EXISTS idx_emp_loc_location  ON employee_locations(business_location_id);
CREATE INDEX IF NOT EXISTS idx_emp_loc_active    ON employee_locations(active);

-- Asignar todos los empleados existentes del merchant default al establecimiento default
INSERT INTO employee_locations (id, employee_id, business_location_id, active)
SELECT
    gen_random_uuid(),
    e.id,
    '22222222-2222-2222-2222-222222222222',
    true
FROM employees e
WHERE e.merchant_id = '11111111-1111-1111-1111-111111111111'
ON CONFLICT (employee_id, business_location_id) DO NOTHING;
