# Estrategia de pruebas

## Objetivo

Detectar los fallos importantes antes de integrar cambios, priorizando las reglas que pueden provocar reservas inválidas, pérdida de historial o comportamiento inconsistente bajo concurrencia.

## Niveles de prueba

### Pruebas unitarias

Se ejecutan sin base de datos y cubren reglas puras:

- Cálculo de `endsAt` según la duración del servicio.
- Intervalos solapados y consecutivos.
- Validación del horario de atención.
- Validación de fechas pasadas.
- Transiciones de estado.
- Construcción de errores de negocio.
- Cálculo de la huella de idempotencia.

### Pruebas de integración

Se ejecutan contra PostgreSQL real mediante Testcontainers o Docker:

- Aplicación de migraciones.
- Persistencia de servicios y horarios.
- Creación y consulta de reservas.
- Persistencia del historial.
- Restricción de exclusión contra solapamientos.
- Traducción de una violación de la restricción a `409 BOOKING_OVERLAP`.
- Comportamiento de dos solicitudes concurrentes.
- Idempotencia persistida.

### Pruebas de API

Se ejecutan con Postman y Newman:

- Códigos HTTP.
- Estructura de respuestas.
- Campos obligatorios.
- Errores funcionales.
- Flujo completo de creación, modificación, cancelación e historial.

## Casos críticos mínimos

| ID | Caso | Resultado esperado | Nivel |
|---|---|---|---|
| TC-01 | Crear una reserva dentro del horario | `201`, estado `CONFIRMED` | API |
| TC-02 | Crear una reserva con servicio inexistente | `404` | API |
| TC-03 | Crear una reserva con servicio inactivo | `409 SERVICE_INACTIVE` | API |
| TC-04 | Reservar antes de la apertura | `422 OUTSIDE_BUSINESS_HOURS` | Unitario / API |
| TC-05 | Terminar después del cierre | `422 OUTSIDE_BUSINESS_HOURS` | Unitario / API |
| TC-06 | Reservar en un día cerrado | `422 OUTSIDE_BUSINESS_HOURS` | API |
| TC-07 | Crear una reserva solapada por el inicio | `409 BOOKING_OVERLAP` | Unitario / integración |
| TC-08 | Crear una reserva solapada por el término | `409 BOOKING_OVERLAP` | Unitario / integración |
| TC-09 | Crear una reserva que contiene otra | `409 BOOKING_OVERLAP` | Unitario / integración |
| TC-10 | Crear reservas consecutivas | Ambas responden `201` | Unitario / integración |
| TC-11 | Intentar dos reservas simultáneas iguales | Solo una se confirma | Integración |
| TC-12 | Cancelar y reservar el mismo horario | La nueva reserva se confirma | Integración / API |
| TC-13 | Reprogramar a un horario libre | `200`, historial actualizado | API / integración |
| TC-14 | Reprogramar a un horario ocupado | `409`, horario original intacto | API / integración |
| TC-15 | Completar una reserva cancelada | `409 INVALID_STATUS_TRANSITION` | API |
| TC-16 | Repetir una solicitud con la misma `Idempotency-Key` | Mismo resultado, una sola reserva | Integración / API |
| TC-17 | Reutilizar una clave con otro cuerpo | `409` | API |
| TC-18 | Crear, reprogramar y cancelar una reserva | Historial completo y ordenado | Integración / API |
| TC-19 | Enviar datos inválidos | Error uniforme con `traceId` | API |
| TC-20 | Provocar una excepción inesperada | No se expone stack trace | API |

## Control del tiempo

La lógica no dependerá directamente de `now()` dentro de las clases de negocio. Se inyectará un reloj (`Clock`) para que las pruebas puedan fijar el instante actual y comprobar reservas pasadas de forma determinista.

Las fechas se convertirán a la zona horaria configurada del negocio antes de validar el día y el horario. Se probarán especialmente los límites de apertura, cierre y cambio de día.

## Datos de prueba

Los datos iniciales de pruebas serán pequeños y explícitos:

- Servicio `Corte clásico`, 30 minutos, activo.
- Servicio `Diagnóstico`, 60 minutos, activo.
- Servicio `Servicio desactivado`, 30 minutos, inactivo.
- Lunes a viernes, 09:00–18:00.
- Sábado y domingo, cerrados.

Cada prueba debe preparar sus propios datos o utilizar una estrategia de limpieza aislada. No dependerá del orden en que se ejecuten otras pruebas.

## Criterios de calidad

- Todas las reglas de negocio críticas tienen casos válidos e inválidos.
- Los casos TC-07 a TC-11 se consideran críticos.
- Una prueba de concurrencia debe ejecutarse contra PostgreSQL real, no contra un mock.
- Las pruebas de API deben comprobar código HTTP y contenido relevante.
- Una cobertura alta no compensa la ausencia de pruebas de riesgo.
- Cualquier defecto encontrado se registrará con pasos de reproducción, resultado actual y resultado esperado.

