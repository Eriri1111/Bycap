# Bycap 2.2 — Plan de Migración

---

## Fase 0: Preparación (antes de Parte 2)

### 0.1 Limpiar archivos huérfanos
- Eliminar `src/main/java/Util/DuplicateEmployeeException.java`
- Eliminar `src/main/java/com/bycap/gateway/dao/InMemoryEmployeeRepository.java`
- Eliminar `src/main/java/com/bycap/gateway/dao/InMemoryTransactionRepository.java`
- Eliminar `src/main/java/com/bycap/gateway/presentation/` (paquete vacío)

### 0.2 Adoptar Flyway
1. Agregar a `pom.xml`:
   ```xml
   <dependency>
       <groupId>org.flywaydb</groupId>
       <artifactId>flyway-core</artifactId>
   </dependency>
   ```
2. Cambiar `spring.jpa.hibernate.ddl-auto=validate` en ambos perfiles.
3. Crear `src/main/resources/db/migration/`:
   - `V1__init_schema.sql` — DDL inicial (employees + transactions existentes)
   - `V2__add_merchants.sql` — tabla merchants + FK retrocompatible
   - `V3__add_business_locations.sql` — tabla business_locations
   - `V4__add_employee_locations.sql` — tabla employee_locations
   - `V5__seed_default_merchant.sql` — datos iniciales seguros
   - `V6__add_location_to_transactions.sql` — columna business_location_id en transactions

### 0.3 Rotar credenciales
- **Eliminar** `bycap.wompi.events-secret=prod_events_bycap_secret_2026` de `application.properties`
- Mover a variable de entorno: `BYCAP_WOMPI_EVENTS_SECRET`
- Actualizar `application.properties` → `bycap.wompi.events-secret=${BYCAP_WOMPI_EVENTS_SECRET:dev_events_secret_placeholder}`

---

## Fase 1: Nuevas entidades y persistencia (Parte 2)

| Orden | Acción | Riesgo |
|---|---|---|
| 1 | Crear entidad `Merchant` + migración V2 | Bajo — tabla nueva |
| 2 | Crear entidad `BusinessLocation` + migración V3 | Bajo — tabla nueva |
| 3 | Insertar comercio predeterminado con UUID `11111111-...` | Bajo — idempotente |
| 4 | Insertar establecimiento predeterminado | Bajo — idempotente |
| 5 | Agregar FK en `employees.merchant_id` → `merchants.id` | **Medio** — requiere que el UUID default exista primero |
| 6 | Agregar FK en `transactions.merchant_id` → `merchants.id` | **Medio** — idem |
| 7 | Agregar columna `business_location_id` nullable en `transactions` | Bajo — nullable |
| 8 | Crear entidad `EmployeeLocation` + migración V4 | Bajo |
| 9 | Asignar empleados existentes al establecimiento default | Bajo — idempotente |
| 10 | Actualizar `DataSeeder` para usar perfil `dev` y ser idempotente | Bajo |

---

## Fase 2: Servicios y API (Parte 3)

- Implementar `MerchantService`, `BusinessLocationService`, `EmployeeLocationService`
- Implementar DTOs correspondientes con Bean Validation (`@Valid`)
- Crear `MerchantController`, `BusinessLocationController`
- Ajustar `EmployeeController` para retornar DTO (no entidad JPA)
- Registrar nuevas excepciones en `GlobalExceptionHandler`

---

## Fase 3: Seguridad (Parte 4)

- Agregar `spring-boot-starter-security` al `pom.xml`
- Crear `SecurityConfig.java` con:
  - Usuarios en memoria o en BD (tabla `users` + tabla `roles`)
  - `BCryptPasswordEncoder` para contraseñas
  - Reglas de autorización por endpoint
- Eliminar credenciales hardcodeadas del JavaScript
- Derivar `merchantId` del `Principal` autenticado en cada servicio
- Implementar `@PreAuthorize` o filtros de acceso cruzado

---

## Consideraciones de Compatibilidad

| Riesgo | Mitigación |
|---|---|
| Registros históricos sin `business_location_id` | Columna nullable; UPDATE retroactivo al establecimiento default |
| UUID `11111111-...` como merchantId hardcodeado | Se convierte en FK real apuntando al merchant default registrado en Flyway |
| Frontend usa `merchantId` del usuario logueado en JS | En Fase 4 se elimina; el backend deriva el merchantId del token/sesión |
| `ddl-auto=update` en producción | Cambiado a `validate` antes de cualquier deploy con Flyway activo |

---

## Checklist de No-Regresión

- [ ] `GET /api/health` sigue respondiendo correctamente
- [ ] `POST /api/transactions` sigue procesando pagos (simulados)
- [ ] `GET /api/transactions` sigue listando transacciones del merchant default
- [ ] `POST /api/employees` sigue registrando empleados
- [ ] `GET /api/employees` sigue listando empleados del merchant default
- [ ] `GET /api/dashboard/metrics` sigue retornando KPIs correctos
- [ ] `POST /api/transactions/webhook/wompi` sigue verificando firma SHA-256
- [ ] DataSeeder sigue poblando datos en arranque (en perfil dev)
- [ ] H2 Console accesible en `/h2-console`
