# Bycap 2.2 — Contratos de API Propuestos

---

## Convenciones

- Base URL: `/api`
- Autenticación: HTTP Basic (Fase inicial) → JWT (Fase futura)
- Formato: `application/json`
- Timestamps: ISO-8601
- Montos: siempre en centavos (Long)

---

## 1. Merchants

### `POST /api/merchants`
Registra un nuevo comercio.

**Rol autorizado:** `BYCAP_ADMIN`

**Body:**
```json
{
  "legalName": "Supermercados El Valle S.A.S.",
  "commercialName": "Supermercados El Valle",
  "taxId": "900987654-3",
  "email": "contacto@elvalle.com.co",
  "phone": "+576012345678"
}
```

**Validaciones:**
- `legalName`: no nulo, 2-200 caracteres
- `commercialName`: no nulo, 2-200 caracteres
- `taxId`: no nulo, formato NIT colombiano, único en BD
- `email`: formato válido
- `phone`: opcional, máx 30 caracteres

**Respuesta 201:**
```json
{
  "id": "uuid",
  "legalName": "...",
  "commercialName": "...",
  "taxId": "...",
  "email": "...",
  "phone": "...",
  "status": "ACTIVE",
  "createdAt": "2026-11-29T20:00:00"
}
```

**Códigos:** 201 Created · 400 Bad Request · 401 · 403 · 409 Conflict (taxId duplicado)

---

### `GET /api/merchants`
Lista todos los comercios.

**Rol autorizado:** `BYCAP_ADMIN`

**Query params:** `?status=ACTIVE` (opcional)

**Respuesta 200:** `List<MerchantResponseDTO>`

---

### `GET /api/merchants/{merchantId}`
Obtiene un comercio por ID.

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN` (solo su propio comercio)

**Respuesta 200:** `MerchantResponseDTO` · 404 Not Found

---

### `PUT /api/merchants/{merchantId}`
Actualiza información de un comercio.

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN` (solo el suyo)

**Body:** `UpdateMerchantDTO` (mismos campos que CreateMerchantDTO, todos opcionales)

**Respuesta 200:** `MerchantResponseDTO` · 400 · 403 · 404 · 409

---

### `PATCH /api/merchants/{merchantId}/status`
Cambia el estado de un comercio.

**Rol autorizado:** `BYCAP_ADMIN`

**Body:**
```json
{ "status": "SUSPENDED" }
```

**Validación:** `status` debe ser `ACTIVE`, `INACTIVE` o `SUSPENDED`

**Respuesta 200:** `MerchantResponseDTO` · 400 · 404

---

## 2. Business Locations (Establecimientos)

### `POST /api/merchants/{merchantId}/locations`
Crea un establecimiento para un comercio.

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN` (solo en su comercio)

**Body:**
```json
{
  "name": "Sede Centro",
  "code": "CTR-001",
  "businessType": "STORE",
  "address": "Carrera 5 #15-30",
  "city": "Valledupar",
  "department": "Cesar",
  "country": "Colombia",
  "phone": "+5760112345",
  "email": "centro@elvalle.com.co"
}
```

**Validaciones:**
- `name`: no nulo, 2-200 caracteres
- `code`: no nulo, único dentro del comercio, máx 50 caracteres
- `businessType`: uno de `STORE`, `RESTAURANT`, `GAS_STATION`, `OTHER`
- `email`: formato válido si presente

**Respuesta 201:** `BusinessLocationResponseDTO` · 400 · 403 · 404 · 409

---

### `GET /api/merchants/{merchantId}/locations`
Lista los establecimientos de un comercio.

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN` (solo el suyo)

**Query params:** `?status=ACTIVE` (opcional)

**Respuesta 200:** `List<BusinessLocationResponseDTO>`

---

### `GET /api/locations/{locationId}`
Obtiene un establecimiento por ID.

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN` (solo el suyo), `CASHIER` (solo los asignados)

**Respuesta 200:** `BusinessLocationResponseDTO` · 403 · 404

---

### `PUT /api/locations/{locationId}`
Actualiza un establecimiento.

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN` (solo el suyo)

**Respuesta 200:** `BusinessLocationResponseDTO` · 400 · 403 · 404 · 409

---

### `PATCH /api/locations/{locationId}/status`
Cambia el estado de un establecimiento.

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN` (solo el suyo)

**Body:** `{ "status": "INACTIVE" }`

**Respuesta 200:** `BusinessLocationResponseDTO` · 400 · 403 · 404

---

## 3. Employee Locations (Asignaciones)

### `POST /api/locations/{locationId}/employees/{employeeId}`
Asigna un empleado a un establecimiento.

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN` (solo en su comercio)

**Validaciones:**
- Empleado y establecimiento deben pertenecer al mismo comercio
- No puede existir una asignación activa duplicada

**Respuesta 201:** `EmployeeLocationResponseDTO` · 400 · 403 · 404 · 409

---

### `GET /api/locations/{locationId}/employees`
Lista los empleados asignados a un establecimiento.

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN`

**Respuesta 200:** `List<EmployeeLocationResponseDTO>`

---

### `DELETE /api/locations/{locationId}/employees/{employeeId}`
Desactiva la asignación de un empleado (soft delete).

**Rol autorizado:** `BYCAP_ADMIN`, `MERCHANT_ADMIN`

**Respuesta 200:** `EmployeeLocationResponseDTO` con `active: false`

---

## 4. Endpoints Existentes a Modificar

| Endpoint | Cambio requerido |
|---|---|
| `GET /api/employees` | Derivar `merchantId` del usuario autenticado (no del query param) |
| `POST /api/employees` | Idem; retornar DTO en lugar de entidad JPA |
| `POST /api/transactions` | Validar `businessLocationId`; derivar `merchantId` del usuario |
| `GET /api/transactions` | Filtrar por comercio del usuario autenticado |
| `GET /api/dashboard/metrics` | Filtrar por comercio/establecimiento del usuario |
