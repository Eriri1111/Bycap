# Bycap 2.2 — Arquitectura Propuesta

---

## 1. Visión General

Bycap 2.2 extiende el sistema actual con tres nuevas entidades (`Merchant`, `BusinessLocation`, `EmployeeLocation`) y agrega la capa de seguridad real con Spring Security.

El principio guía es **evolución incremental sin romper compatibilidad**: las tablas existentes (`employees`, `transactions`) se mantienen y se extienden con nuevas columnas y relaciones.

---

## 2. Diagrama de Paquetes Final

```
com.bycap.gateway
├── config/
│   ├── DataSeeder.java              (modificar: idempotente + perfil dev)
│   └── SecurityConfig.java          (NUEVO: Spring Security)
├── controller/
│   ├── DashboardController.java     (modificar: métricas por rol)
│   ├── EmployeeController.java      (modificar: retornar DTO)
│   ├── MerchantController.java      (NUEVO)
│   ├── BusinessLocationController.java (NUEVO)
│   └── TransactionController.java   (modificar: validar establecimiento)
├── dao/
│   ├── EmployeeRepository.java      (mantener + agregar queries)
│   ├── MerchantRepository.java      (NUEVO)
│   ├── BusinessLocationRepository.java (NUEVO)
│   ├── EmployeeLocationRepository.java (NUEVO)
│   └── TransactionRepository.java   (mantener + agregar queries)
├── dto/
│   ├── [DTOs existentes]            (mantener)
│   ├── CreateMerchantDTO.java       (NUEVO)
│   ├── UpdateMerchantDTO.java       (NUEVO)
│   ├── MerchantResponseDTO.java     (NUEVO)
│   ├── CreateBusinessLocationDTO.java (NUEVO)
│   ├── UpdateBusinessLocationDTO.java (NUEVO)
│   └── BusinessLocationResponseDTO.java (NUEVO)
├── exception/
│   ├── [Excepciones existentes]     (mantener)
│   ├── MerchantNotFoundException.java (NUEVO)
│   ├── BusinessLocationNotFoundException.java (NUEVO)
│   ├── DuplicateMerchantException.java (NUEVO)
│   ├── DuplicateLocationCodeException.java (NUEVO)
│   └── InvalidEmployeeLocationAssignmentException.java (NUEVO)
├── model/
│   ├── Employee.java                (modificar: agregar relación EmployeeLocation)
│   ├── Transaction.java             (modificar: agregar businessLocationId)
│   ├── Merchant.java                (NUEVO)
│   ├── BusinessLocation.java        (NUEVO)
│   ├── EmployeeLocation.java        (NUEVO)
│   └── enums/
│       ├── MerchantStatus.java      (NUEVO)
│       ├── BusinessType.java        (NUEVO)
│       └── LocationStatus.java      (NUEVO)
└── service/
    ├── [Servicios existentes]       (mantener/modificar)
    ├── MerchantService.java         (NUEVO)
    ├── BusinessLocationService.java (NUEVO)
    └── EmployeeLocationService.java (NUEVO)
```

---

## 3. Diagrama de Relaciones entre Entidades

```
MERCHANT (tabla: merchants)
│  id (UUID, PK)
│  legal_name
│  commercial_name
│  tax_id (UNIQUE)
│  email
│  phone
│  status (ACTIVE/INACTIVE/SUSPENDED)
│  created_at / updated_at
│
├──────────────────────────────────┐
│ 1:N                              │ 1:N
▼                                  ▼
BUSINESS_LOCATION                 EMPLOYEE
(tabla: business_locations)       (tabla: employees — existente)
│  id (UUID, PK)                  │  id (UUID, PK)
│  merchant_id (FK→merchants)     │  merchant_id (FK→merchants) *nuevo FK real*
│  name                           │  full_name
│  code (UNIQUE por merchant)     │  email (UNIQUE)
│  business_type                  │  role
│  address / city / department    │  active
│  country / phone / email        │  created_at
│  status (ACTIVE/INACTIVE/CLOSED)│
│  created_at / updated_at        │
│                                  │
└──────────────┬───────────────────┘
               │ N:M (via EMPLOYEE_LOCATION)
               ▼
EMPLOYEE_LOCATION (tabla: employee_locations)
│  id (UUID, PK)
│  employee_id (FK→employees)
│  business_location_id (FK→business_locations)
│  assigned_at
│  active
│  UNIQUE(employee_id, business_location_id) donde active=true
│
▼ (1:N)
TRANSACTION (tabla: transactions — existente, extendida)
│  id (UUID, PK)
│  merchant_id (FK→merchants) *nuevo FK real*
│  business_location_id (FK→business_locations, nullable) *nueva columna*
│  reference (UNIQUE)
│  amount_in_cents (≥ 100,000)
│  currency
│  status
│  payment_method_code
│  customer_email / customer_name
│  gateway_transaction_id
│  created_at
```

---

## 4. Roles y Permisos

| Rol | Descripción | Permisos |
|---|---|---|
| `BYCAP_ADMIN` | Administrador global de la plataforma | Gestionar comercios, ver todo, configurar |
| `MERCHANT_ADMIN` | Administrador de un comercio | Gestionar SU comercio, establecimientos y empleados propios |
| `CASHIER` | Empleado operativo | Operar en establecimientos asignados, procesar pagos |

> Los roles actuales (`SUPER_ADMIN`, `MERCHANT_ADMIN`, `CASHIER`) se renombrarán internamente a los de Bycap 2.2. `SUPER_ADMIN` → `BYCAP_ADMIN`.

---

## 5. Principios de Seguridad a Implementar

1. **Autenticación real** vía Spring Security (usuario+contraseña almacenados en BD o en memoria inicialmente).
2. **merchantId derivado del usuario autenticado** en el backend — nunca del request body o parámetro del frontend.
3. **Validación de propiedad**: antes de cualquier operación sobre un establecimiento, verificar que `merchant_id` del recurso coincida con el del usuario autenticado.
4. **Validación de asignación**: para transacciones, verificar que el usuario tiene permiso en el `business_location_id` indicado.
5. **Secretos en variables de entorno** — rotar `bycap.wompi.events-secret`.
