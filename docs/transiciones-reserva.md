# Transiciones de estado de una reserva

## Estados

```text
CONFIRMED → CANCELLED
CONFIRMED → COMPLETED
CONFIRMED → NO_SHOW
```

No se permiten transiciones desde `CANCELLED`, `COMPLETED` o `NO_SHOW` en el MVP.

| Estado actual | Acción | Estado nuevo | Permitido | Auditoría |
|---|---|---|---|---|
| — | Crear | `CONFIRMED` | Sí | `BOOKING_CREATED` |
| `CONFIRMED` | Cancelar | `CANCELLED` | Sí | `BOOKING_CANCELLED` |
| `CONFIRMED` | Completar | `COMPLETED` | Sí | `BOOKING_COMPLETED` |
| `CONFIRMED` | Registrar ausencia | `NO_SHOW` | Sí | `BOOKING_NO_SHOW` |
| `CONFIRMED` | Reprogramar | `CONFIRMED` | Sí, si el nuevo horario es válido | `BOOKING_RESCHEDULED` |
| `CANCELLED` | Cancelar | `CANCELLED` | No-op controlado | No se duplica evento |
| `CANCELLED` | Reprogramar | `CONFIRMED` | No | Error `INVALID_STATUS_TRANSITION` |
| `CANCELLED` | Completar | `COMPLETED` | No | Error `INVALID_STATUS_TRANSITION` |
| `COMPLETED` | Reprogramar | `CONFIRMED` | No | Error `INVALID_STATUS_TRANSITION` |
| `NO_SHOW` | Reprogramar | `CONFIRMED` | No | Error `INVALID_STATUS_TRANSITION` |

## Reglas de actualización

- La reprogramación debe validar horario, servicio y solapamiento antes de modificar la reserva.
- Si la validación falla, la reserva conserva todos sus valores anteriores.
- El cambio de estado se realiza dentro de una transacción.
- Cada operación guarda actor y fecha en `BookingAudit`.
- En el MVP el actor será `admin-demo` hasta implementar autenticación.

