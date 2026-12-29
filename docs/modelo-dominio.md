# Modelo de dominio

## Contexto y supuestos

- El MVP representa un solo negocio.
- No existen cuentas de clientes ni roles de usuario todavía.
- La operación se realiza mediante una API administrativa.
- La zona horaria del negocio se configura como `APP_TIMEZONE`; inicialmente será `America/Santiago`.
- Las fechas de la API usan RFC 3339. La base de datos almacena instantes con zona horaria.
- Una reserva usa el intervalo `[inicio, fin)`: el inicio se incluye y el término se excluye.

## Entidades

### Service

Representa un servicio que el negocio puede ofrecer.

- `id`: UUID.
- `name`: nombre único del servicio.
- `durationMinutes`: duración positiva en minutos.
- `active`: indica si acepta nuevas reservas.
- `createdAt` y `updatedAt`.

### BusinessHours

Representa la atención de un día de la semana.

- `dayOfWeek`: 1 a 7, de lunes a domingo.
- `closed`: indica si el negocio está cerrado.
- `opensAt`: hora de apertura cuando está abierto.
- `closesAt`: hora de cierre cuando está abierto.

En el MVP existe un intervalo por día. Los horarios partidos quedan fuera del alcance inicial.

### Booking

Representa una reserva para un cliente y un servicio.

- `id`: UUID.
- `serviceId`.
- `customerName`.
- `customerContact`, opcional.
- `startsAt` y `endsAt`.
- `status`.
- `createdAt` y `updatedAt`.
- `version`, para detectar actualizaciones concurrentes.

### BookingAudit

Representa un evento inmutable del historial de una reserva.

- `id`: UUID.
- `bookingId`.
- `action`.
- `fromStatus` y `toStatus`, cuando corresponda.
- `previousStartsAt` y `newStartsAt`, cuando corresponda.
- `actor`.
- `reason`, opcional.
- `occurredAt`.

### IdempotencyKey

Representa una clave usada para evitar que un reintento cree una reserva duplicada.

- `key`: valor único enviado por el cliente.
- `requestHash`: huella del cuerpo original.
- `responseBody` y `responseStatus`.
- `createdAt` y `expiresAt`.

## Reglas invariantes

1. Un servicio debe tener nombre no vacío, duración positiva y ser único por nombre.
2. Un servicio inactivo no puede utilizarse para nuevas reservas.
3. Una reserva debe tener un servicio existente.
4. `endsAt` se calcula como `startsAt + durationMinutes`.
5. La reserva completa debe estar dentro del horario de atención local.
6. Una reserva no puede cruzar el día local del negocio.
7. Las reservas `CONFIRMED` son las únicas que bloquean horarios.
8. Dos reservas confirmadas del mismo servicio no pueden solaparse.
9. Las reservas consecutivas sí están permitidas.
10. Una cancelación no elimina la reserva ni su historial.
11. Cada cambio de estado o de horario genera un evento de auditoría.
12. Una misma `Idempotency-Key` no puede representar cuerpos diferentes.

