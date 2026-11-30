# Bycap 2.2 — Auditoría del Proyecto Actual

> Generado: 2026-11-29 · Versión inspeccionada: 2.0.0

---

## 1. Tecnologías y Configuración

| Elemento | Valor |
|---|---|
| Java | 17 |
| Spring Boot | 3.2.5 |
| Persistencia | Spring Data JPA + Hibernate |
| Base de datos (default) | H2 in-memory (`jdbc:h2:mem:bycapdb`) |
| Base de datos (producción) | PostgreSQL 14+ (perfil `postgres`) |
| Puerto | 8081 |
| Empaquetado | JAR ejecutable (spring-boot-maven-plugin) |
| Frontend | HTML + JavaScript en `src/main/resources/static/` |

**Dependencias declaradas en pom.xml:**
- `spring-boot-starter-web` — REST API + Tomcat embebido
- `spring-boot-starter-data-jpa` — ORM / persistencia
- `postgresql` (runtime) — driver de producción
- `h2` (runtime) — base de datos embebida de desarrollo
- `spring-boot-starter-test` — JUnit 5

**Ausentes notables:** Spring Security, Flyway/Liquibase, Bean Validation (`@Valid`), Lombok.

---

## 2. Estructura de Paquetes Real

```
com.bycap.gateway
├── BycapGatewayApplication.java          ← Punto de entrada
├── config/
│   └── DataSeeder.java                   ← Seed de datos iniciales
├── controller/
│   ├── DashboardController.java
│   ├── EmployeeController.java
│   └── TransactionController.java
├── dao/
│   ├── EmployeeRepository.java           ← JpaRepository<Employee, UUID>
│   └── TransactionRepository.java        ← JpaRepository<Transaction, UUID>
├── dto/
│   ├── CreateTransactionDTO.java
│   ├── DashboardMetricsDTO.java
│   ├── RegisterEmployeeDTO.java
│   ├── TransactionResponseDTO.java
│   └── WompiWebhookEventDTO.java
├── exception/
│   ├── DuplicateEmployeeException.java
│   └── GlobalExceptionHandler.java
├── model/
│   ├── Employee.java                     ← @Entity, tabla `employees`
│   └── Transaction.java                  ← @Entity, tabla `transactions`
└── service/
    ├── GetDashboardMetricsService.java
    ├── PaymentStrategy.java              ← Interfaz Strategy
    ├── ProcessPaymentService.java
    ├── RegisterEmployeeService.java
    ├── SignatureVerificationService.java
    ├── WompiCreditCardStrategy.java
    ├── WompiNequiStrategy.java
    ├── WompiNfcContactlessStrategy.java
    └── WompiPseBankStrategy.java

src/main/resources/static/
├── index.html                            ← SPA con Tabler CSS
└── js/
    └── bycap-tabler.js                   ← Lógica de UI (~11 KB)

src/main/resources/
├── application.properties               ← H2 (default)
├── application-postgres.properties      ← PostgreSQL (perfil)
└── schema-postgres.sql                  ← DDL manual (no Flyway)
```

**Archivos huérfanos detectados:**
- `src/main/java/Util/DuplicateEmployeeException.java` — copia vieja fuera del paquete raíz, **no compilada por Spring Boot**
- `src/main/java/com/bycap/gateway/dao/InMemoryEmployeeRepository.java` — versión anterior sin JPA (no usada)
- `src/main/java/com/bycap/gateway/dao/InMemoryTransactionRepository.java` — versión anterior sin JPA (no usada)
- `src/main/java/com/bycap/gateway/presentation/console/ConsoleMenuRunner.java` — artefacto de Clean Architecture anterior

---

## 3. Entidades JPA Actuales

### Employee (`tabla: employees`)

| Columna | Tipo | Restricción |
|---|---|---|
| id | UUID | PK, not null, immutable |
| full_name | VARCHAR(150) | not null |
| email | VARCHAR(150) | not null, unique |
| merchant_id | UUID | not null — **solo UUID, sin FK** |
| role | VARCHAR(30) | not null, enum: SUPER_ADMIN / MERCHANT_ADMIN / CASHIER |
| active | BOOLEAN | not null, default true |
| created_at | TIMESTAMP | not null, immutable |

> **Hallazgo:** `merchant_id` es un UUID plano. No existe una entidad `Merchant` ni una clave foránea real.

### Transaction (`tabla: transactions`)

| Columna | Tipo | Restricción |
|---|---|---|
| id | UUID | PK, not null, immutable |
| merchant_id | UUID | not null — **solo UUID, sin FK** |
| reference | VARCHAR(100) | not null, unique |
| amount_in_cents | BIGINT | not null, CHECK ≥ 100,000 |
| currency | VARCHAR(10) | not null, default 'COP' |
| status | VARCHAR(20) | not null, enum: PENDING/APPROVED/DECLINED/ERROR |
| payment_method_code | VARCHAR(30) | not null |
| customer_email | VARCHAR(150) | nullable |
| customer_name | VARCHAR(150) | nullable |
| gateway_transaction_id | VARCHAR(120) | nullable |
| created_at | TIMESTAMP | not null, immutable |

> **Hallazgo:** No existe columna `business_location_id`. No hay relación con establecimientos.

---

## 4. Flujos Funcionales Identificados

### 4.1 Creación de Empleado
```
POST /api/employees
  → EmployeeController.registerEmployee(RegisterEmployeeDTO)
  → RegisterEmployeeService.execute(dto)
     ↳ Valida unicidad de email
     ↳ Convierte String role → Employee.Role enum
     ↳ Usa merchantId del DTO (o default hardcoded)
     ↳ EmployeeRepository.save(Employee)
  ← Employee (entidad JPA directa — no DTO)   ⚠ PROBLEMA
```

### 4.2 Procesamiento de Pago
```
POST /api/transactions
  → TransactionController.createTransaction(CreateTransactionDTO)
  → ProcessPaymentService.execute(dto)
     ↳ Resuelve PaymentStrategy por paymentMethodCode
     ↳ Usa merchantId del DTO (o default) — ⚠ MANIPULABLE
     ↳ Genera referencia única BYCAP-ORD-{timestamp}-{uuid4}
     ↳ Crea Transaction en PENDING
     ↳ strategy.processPayment() → retorna TransactionResponseDTO con status
     ↳ Aplica markAsApproved() o markAsDeclined()
     ↳ TransactionRepository.save(transaction)
  ← TransactionResponseDTO
```

### 4.3 Dashboard
```
GET /api/dashboard/metrics?merchantId={uuid}
  → DashboardController.getMetrics(merchantId)
  → GetDashboardMetricsService.execute(merchantId)
     ↳ Si merchantId es null → usa defaultMerchantId (hardcoded en properties)
     ↳ Calcula KPIs sobre lista en memoria
  ← DashboardMetricsDTO (con merchantId, aprobadas, declinadas, etc.)
```

### 4.4 Webhook Wompi
```
POST /api/transactions/webhook/wompi
  → TransactionController.receiveWompiWebhook(WompiWebhookEventDTO)
  → ProcessPaymentService.processWebhookEvent(event)
     ↳ SignatureVerificationService.isValidSignature()
     ↳ Busca Transaction por reference
     ↳ Aplica applyWebhookStatus() (sin validar transición de estado)
  ← TransactionResponseDTO
```

### 4.5 Autenticación
```
Frontend: credenciales hardcodeadas en JavaScript
  const REGISTERED_CREDENTIALS = { username: 'AlfonsoAraujo15', password: 'Araujo15' }
  
  → Validación solo en cliente (sessionStorage)
  → Backend NO tiene Spring Security
  → Cualquier llamada HTTP directa omite la autenticación
```

---

## 5. Hallazgos y Riesgos

### 🔴 CRÍTICOS

| # | Hallazgo | Archivo |
|---|---|---|
| C1 | **Credenciales hardcodeadas en JavaScript** (username/password en texto claro en el bundle JS público) | `bycap-tabler.js:3-6` |
| C2 | **Sin autenticación en el backend** — Spring Security no está configurado; cualquier llamada HTTP a `/api/**` es pública | `pom.xml`, todos los controllers |
| C3 | **merchantId controlado por el frontend** — ProcessPaymentService usa el merchantId enviado en el body del request; cualquier cliente puede registrar transacciones en nombre de otro comercio | `ProcessPaymentService.java:44` |
| C4 | **Secret de Wompi hardcodeado en properties** (`bycap.wompi.events-secret=prod_events_bycap_secret_2026`) — se debe mover a variable de entorno y rotar | `application.properties:21` |
| C5 | **Secreto de Wompi expuesto** — aparece en application.properties que podría estar en control de versiones | `application.properties` |

### 🟠 ALTOS

| # | Hallazgo | Archivo |
|---|---|---|
| A1 | **Entidades JPA devueltas directamente desde endpoints** — `EmployeeController.listEmployees()` retorna `List<Employee>` (entidad JPA) en lugar de DTO | `EmployeeController.java:24` |
| A2 | **Sin validación `@Valid`** — los DTOs no tienen anotaciones `@NotNull`, `@Size`, etc.; la validación es manual e inconsistente | Todos los controllers/DTOs |
| A3 | **merchantId sin restricción de integridad** — es UUID plano sin FK, puede apuntar a un comercio inexistente | `Employee.java`, `Transaction.java` |
| A4 | **applyWebhookStatus() permite regresión de estado** — una transacción APPROVED puede volver a PENDING o DECLINED por webhook duplicado | `Transaction.java:applyWebhookStatus` |
| A5 | **DataSeeder sin perfil activo** — se ejecuta en TODOS los perfiles, incluido producción | `DataSeeder.java` |

### 🟡 MEDIOS

| # | Hallazgo | Archivo |
|---|---|---|
| M1 | **Sin Flyway/Liquibase** — el esquema usa `ddl-auto=update` (riesgoso en producción) y un DDL manual no versionado | `application.properties`, `schema-postgres.sql` |
| M2 | **Strategies de pago son simulaciones** — ninguna hace llamadas HTTP reales a Wompi API; retornan APPROVED/DECLINED según token | `Wompi*Strategy.java` |
| M3 | **CORS abierto** — `@CrossOrigin(origins = "*")` en todos los controllers | Todos los controllers |
| M4 | **Sin paginación** — `findByMerchantIdOrderByCreatedAtDesc` retorna toda la lista; puede ser costoso con volumen real | `TransactionRepository.java` |
| M5 | **Archivos huérfanos** — clases duplicadas/obsoletas en rutas incorrectas | `Util/`, `dao/InMemory*`, `presentation/` |

### 🟢 BAJOS

| # | Hallazgo | Archivo |
|---|---|---|
| B1 | **Sin pruebas unitarias para servicios** — solo existe `SignatureVerificationServiceTest.java` | `src/test/` |
| B2 | **defaultMerchantId hardcodeado en múltiples servicios** vía `@Value` — genera acoplamiento | `ProcessPaymentService`, `GetDashboardMetricsService`, `DashboardController` |
| B3 | **Sin índice en employees.email** a pesar de ser búsqueda frecuente | `schema-postgres.sql` |
