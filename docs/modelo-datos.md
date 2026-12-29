# Modelo de datos

## Relaciones

```text
services 1 ──────── N bookings 1 ──────── N booking_audit

business_hours: una fila por día de la semana
idempotency_keys: claves temporales independientes de una reserva
```

## Tablas previstas

### `services`

| Campo | Tipo | Restricción |
|---|---|---|
| `id` | UUID | PK |
| `name` | VARCHAR(100) | NOT NULL, UNIQUE |
| `duration_minutes` | INTEGER | NOT NULL, > 0 |
| `active` | BOOLEAN | NOT NULL, default `true` |
| `created_at` | TIMESTAMPTZ | NOT NULL |
| `updated_at` | TIMESTAMPTZ | NOT NULL |

### `business_hours`

| Campo | Tipo | Restricción |
|---|---|---|
| `day_of_week` | INTEGER | PK, 1–7 |
| `closed` | BOOLEAN | NOT NULL |
| `opens_at` | TIME | Nullable si está cerrado |
| `closes_at` | TIME | Nullable si está cerrado |

Regla: si `closed = false`, `opens_at` debe ser anterior a `closes_at`.

### `bookings`

| Campo | Tipo | Restricción |
|---|---|---|
| `id` | UUID | PK |
| `service_id` | UUID | FK a `services` |
| `customer_name` | VARCHAR(100) | NOT NULL |
| `customer_contact` | VARCHAR(150) | Nullable |
| `starts_at` | TIMESTAMPTZ | NOT NULL |
| `ends_at` | TIMESTAMPTZ | NOT NULL |
| `status` | VARCHAR(20) | NOT NULL |
| `version` | BIGINT | NOT NULL |
| `created_at` | TIMESTAMPTZ | NOT NULL |
| `updated_at` | TIMESTAMPTZ | NOT NULL |

Se creará un índice para consultas por fecha y estado. PostgreSQL tendrá una restricción de exclusión usando el rango `[starts_at, ends_at)` para impedir solapamientos entre reservas `CONFIRMED` del mismo servicio.

### `booking_audit`

| Campo | Tipo | Restricción |
|---|---|---|
| `id` | UUID | PK |
| `booking_id` | UUID | FK a `bookings` |
| `action` | VARCHAR(40) | NOT NULL |
| `from_status` | VARCHAR(20) | Nullable |
| `to_status` | VARCHAR(20) | Nullable |
| `previous_starts_at` | TIMESTAMPTZ | Nullable |
| `new_starts_at` | TIMESTAMPTZ | Nullable |
| `actor` | VARCHAR(80) | NOT NULL |
| `reason` | VARCHAR(255) | Nullable |
| `occurred_at` | TIMESTAMPTZ | NOT NULL |

No se expondrá una operación pública para editar o eliminar eventos de auditoría.

### `idempotency_keys`

| Campo | Tipo | Restricción |
|---|---|---|
| `key` | VARCHAR(120) | PK |
| `request_hash` | VARCHAR(64) | NOT NULL |
| `response_status` | INTEGER | NOT NULL |
| `response_body` | JSONB | NOT NULL |
| `created_at` | TIMESTAMPTZ | NOT NULL |
| `expires_at` | TIMESTAMPTZ | NOT NULL |

## Decisión de concurrencia

La aplicación validará el horario para devolver un error de negocio claro. La base de datos también tendrá la restricción definitiva, porque dos transacciones concurrentes pueden observar el mismo horario libre antes de insertar.

Si PostgreSQL rechaza una inserción por la restricción de exclusión, la API traducirá el error a `409 BOOKING_OVERLAP`.

