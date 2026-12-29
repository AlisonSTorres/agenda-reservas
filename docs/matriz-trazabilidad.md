# Matriz de trazabilidad — Agenda de reservas

## Propósito

Esta matriz relaciona cada historia de usuario con el riesgo que queremos prevenir, el endpoint o componente que lo implementará y los casos de prueba que demostrarán su funcionamiento.

La matriz se actualizará cuando cambie el alcance, se agreguen endpoints o se descubran nuevos riesgos.

## Convenciones

- **MVP:** necesario para la primera versión presentable.
- **Should:** importante, pero puede implementarse después del núcleo.
- Los casos marcados como **unitario** prueban reglas aisladas.
- Los casos marcados como **integración** prueban la aplicación contra PostgreSQL.
- Los casos marcados como **API** se ejecutarán con Postman/Newman.

## Matriz principal

| ID | Historia de usuario | Prioridad | Riesgo prevenido | Endpoint o componente | Caso de prueba | Resultado esperado | Tipo |
|---|---|---:|---|---|---|---|---|
| US-01 | Crear un servicio | MVP | Crear servicios incompletos o con duración inválida | `POST /api/services` | Crear servicio con nombre y duración válidos | Responde `201` y devuelve el servicio creado | API / integración |
| US-01 | Crear un servicio | MVP | Guardar una duración cero o negativa | `POST /api/services` | Enviar duración `0` y `-30` | Responde `400` con código `INVALID_DURATION` | Unitario / API |
| US-01 | Crear un servicio | MVP | Registrar servicios duplicados | `POST /api/services` | Crear dos servicios con el mismo nombre | La segunda solicitud responde `409` | Integración / API |
| US-02 | Activar o desactivar un servicio | MVP | Reservar un servicio que el negocio ya no ofrece | `PATCH /api/services/{id}/status` | Desactivar un servicio e intentar reservarlo | La reserva responde `409` con `SERVICE_INACTIVE` | API |
| US-02 | Activar o desactivar un servicio | MVP | Perder reservas existentes al desactivar un servicio | Persistencia de servicios y reservas | Desactivar un servicio que tiene reservas | Las reservas existentes se conservan | Integración |
| US-03 | Configurar horarios de atención | MVP | Aceptar reservas cuando el negocio está cerrado | `PUT /api/business-hours/{day}` | Configurar domingo como cerrado e intentar reservar | La reserva responde `422` | API |
| US-03 | Configurar horarios de atención | MVP | Crear un horario imposible | `PUT /api/business-hours/{day}` | Enviar apertura posterior al cierre | Responde `400` con `INVALID_BUSINESS_HOURS` | Unitario / API |
| US-03 | Configurar horarios de atención | MVP | Confundir fechas y horas por zona horaria | Configuración de zona horaria | Probar una reserva cerca del cambio de día | La validación usa la zona horaria configurada | Integración |
| US-04 | Crear una reserva válida | MVP | Crear una reserva sin datos mínimos | `POST /api/bookings` | Omitir cliente, servicio o fecha | Responde `400` indicando los campos faltantes | API |
| US-04 | Crear una reserva válida | MVP | Reservar un servicio inexistente o inactivo | `POST /api/bookings` | Enviar un `serviceId` desconocido o inactivo | Responde `404` o `409`, según la causa | API |
| US-04 | Crear una reserva válida | MVP | Calcular incorrectamente la hora de término | Servicio y reserva | Crear un servicio de 45 minutos a las 10:00 | La reserva termina a las 10:45 | Unitario / integración |
| US-04 | Crear una reserva válida | MVP | Crear reservas en el pasado | `POST /api/bookings` | Enviar una fecha anterior al momento actual | Responde `422` con `BOOKING_IN_PAST` | Unitario / API |
| US-05 | Rechazar una reserva fuera del horario | MVP | Reservar antes de la apertura | `POST /api/bookings` | Horario laboral 09:00–18:00; reservar a las 08:30 | Responde `422` con `OUTSIDE_BUSINESS_HOURS` | Unitario / API |
| US-05 | Rechazar una reserva fuera del horario | MVP | Terminar después del cierre | `POST /api/bookings` | Servicio de 60 minutos a las 17:30 | Responde `422` | Unitario / API |
| US-05 | Rechazar una reserva fuera del horario | MVP | Permitir una reserva que cruza al día siguiente | `POST /api/bookings` | Crear reserva cerca de medianoche | La reserva es rechazada | Unitario / API |
| US-06 | Evitar reservas solapadas | MVP | Crear dos reservas para el mismo horario | `POST /api/bookings` | Crear dos reservas con igual inicio | La segunda responde `409` con `BOOKING_OVERLAP` | Integración / API |
| US-06 | Evitar reservas solapadas | MVP | No detectar solapamiento parcial | Servicio de disponibilidad | Probar intervalos 10:00–11:00 y 10:30–11:30 | La segunda reserva es rechazada | Unitario |
| US-06 | Evitar reservas solapadas | MVP | Rechazar incorrectamente reservas consecutivas | Servicio de disponibilidad | Probar intervalos 10:00–10:30 y 10:30–11:00 | Ambas reservas son aceptadas | Unitario / API |
| US-06 | Evitar reservas solapadas | MVP | Crear duplicados ante solicitudes simultáneas | Restricción PostgreSQL y transacción | Ejecutar dos solicitudes concurrentes para el mismo horario | Solo una se confirma | Integración |
| US-06 | Evitar reservas solapadas | MVP | Mantener bloqueado un horario cancelado | `POST /api/bookings/{id}/cancel` | Cancelar una reserva y reservar el mismo horario | La nueva reserva es aceptada | Integración / API |
| US-07 | Consultar la agenda | MVP | Ocultar o mezclar reservas del día | `GET /api/bookings?date=...` | Consultar un día con varias reservas | Devuelve las reservas de ese día ordenadas por inicio | API |
| US-07 | Consultar la agenda | MVP | No encontrar una reserva por diferencias de mayúsculas | `GET /api/bookings?customer=...` | Buscar `ana` cuando el cliente es `Ana` | La reserva aparece en los resultados | API |
| US-07 | Consultar la agenda | MVP | Mostrar canceladas como disponibles | Filtro de reservas | Consultar una agenda con una reserva cancelada | La reserva aparece con estado `CANCELLED` | API |
| US-08 | Consultar una reserva específica | MVP | Exponer información incorrecta o interna | `GET /api/bookings/{id}` | Consultar una reserva existente | Devuelve solo el contrato público | API |
| US-08 | Consultar una reserva específica | MVP | Devolver error incorrecto para un ID inexistente | `GET /api/bookings/{id}` | Consultar un UUID no registrado | Responde `404` | API |
| US-09 | Reprogramar una reserva | MVP | Cambiar una reserva a un horario ocupado | `PATCH /api/bookings/{id}/reschedule` | Reprogramar sobre otra reserva activa | La operación responde `409` y conserva el horario original | Integración / API |
| US-09 | Reprogramar una reserva | MVP | Perder los datos anteriores | Auditoría de reservas | Reprogramar una reserva válida | El historial conserva horario anterior y nuevo | Integración |
| US-09 | Reprogramar una reserva | MVP | Reprogramar una reserva que no debe modificarse | `PATCH /api/bookings/{id}/reschedule` | Intentar reprogramar una reserva cancelada | Responde `409` con `INVALID_STATUS_TRANSITION` | API |
| US-10 | Cancelar una reserva | MVP | Eliminar evidencia de una cancelación | `POST /api/bookings/{id}/cancel` | Cancelar una reserva confirmada | Cambia a `CANCELLED`, pero no se elimina | Integración / API |
| US-10 | Cancelar una reserva | MVP | Liberar incorrectamente o no liberar el horario | Disponibilidad | Cancelar y luego reservar el mismo bloque | La nueva reserva puede crearse | Integración |
| US-10 | Cancelar una reserva | MVP | Cancelar varias veces y generar historial falso | `POST /api/bookings/{id}/cancel` | Cancelar dos veces la misma reserva | La segunda operación no crea un evento duplicado | API |
| US-11 | Marcar una reserva como completada | Should | Completar una reserva cancelada | `POST /api/bookings/{id}/complete` | Intentar completar una reserva cancelada | Responde `409` | API |
| US-11 | Marcar una reserva como completada | Should | Perder quién realizó el cambio | Auditoría | Completar una reserva confirmada | El historial contiene actor y fecha | Integración |
| US-12 | Registrar una ausencia | Should | No dejar constancia de que el cliente no asistió | `POST /api/bookings/{id}/no-show` | Marcar una reserva confirmada como `NO_SHOW` | El estado cambia y se crea auditoría | API / integración |
| US-13 | Consultar historial | MVP | No poder reconstruir lo ocurrido | `GET /api/bookings/{id}/history` | Crear, reprogramar y cancelar una reserva | Devuelve todos los eventos en orden cronológico | Integración / API |
| US-13 | Consultar historial | MVP | Alterar el historial mediante la API | Repositorio y endpoints públicos | Intentar editar un evento de auditoría | No existe una operación pública para modificarlo | API / revisión |
| US-14 | Evitar duplicación por reintentos | Should | Crear dos reservas por un reintento de red | `POST /api/bookings` con `Idempotency-Key` | Repetir la misma solicitud con la misma clave | Devuelve la reserva original y no crea otra | Integración / API |
| US-14 | Evitar duplicación por reintentos | Should | Reutilizar una clave con datos diferentes | `POST /api/bookings` con `Idempotency-Key` | Enviar la misma clave para otro horario | Responde `409` | API |
| US-15 | Recibir errores consistentes | MVP | Dificultar el diagnóstico de fallas | Manejador global de errores | Provocar errores `400`, `404`, `409` y `422` | Todos siguen el mismo formato | API |
| US-15 | Recibir errores consistentes | MVP | Exponer detalles internos | Manejador global de errores | Provocar una excepción inesperada | No devuelve stack trace ni credenciales | API / seguridad |
| US-16 | Registrar y rastrear solicitudes | Should | No poder relacionar un error con una solicitud | Filtro de logging | Ejecutar una petición que falle | La respuesta y el log comparten `traceId` | Integración |
| US-16 | Registrar y rastrear solicitudes | Should | Registrar datos sensibles | Configuración de logs | Revisar logs de creación de reserva | No aparecen credenciales ni datos innecesarios | Revisión / integración |
| US-17 | Probar reglas de negocio automáticamente | MVP | Romper reglas sin detectarlo | Suite de pruebas | Ejecutar pruebas unitarias del dominio | Todas las reglas centrales tienen casos positivos y negativos | Automatizado |
| US-18 | Probar contra PostgreSQL real | MVP | Funcionar en memoria y fallar con PostgreSQL | Testcontainers o Docker | Ejecutar la suite de integración | Migraciones, restricciones y persistencia funcionan | Automatizado |
| US-19 | Ejecutar pruebas con Postman/Newman | Should | No detectar regresiones en la API completa | Colección Postman | Ejecutar la colección desde consola | Todos los casos definidos pasan | Automatizado |
| US-20 | Ejecutar controles de calidad en CI | MVP | Fusionar código que rompe pruebas | Pipeline CI | Crear un cambio con una prueba fallida | El pipeline compila, ejecuta pruebas unitarias e integración, construye Docker y falla antes de integrar si algún control falla | Automatizado |

## Historias técnicas y de entrega del portafolio

Estas historias no agregan funcionalidades para el negocio. Aseguran que el proyecto sea comprensible, reproducible y evaluable por otra persona.

| ID | Historia | Prioridad | Riesgo prevenido | Endpoint o componente | Criterios de aceptación | Evidencia |
|---|---|---:|---|---|---|---|
| US-21 | Consultar el contrato de la API | MVP | Que los consumidores tengan que adivinar cómo usar la API | `docs/openapi.yaml` | El contrato incluye todos los endpoints públicos, parámetros, cuerpos, estados HTTP, errores y ejemplos; el archivo se puede validar; sus nombres coinciden con la implementación | OpenAPI validado |
| US-22 | Levantar el entorno de forma reproducible | MVP | Que el proyecto funcione solo en el computador de la autora | `docker-compose.yml`, `Dockerfile`, `.env.example` | Una persona puede levantar la aplicación y PostgreSQL siguiendo el README; existen health checks; no se requieren secretos reales; una instalación limpia aplica las migraciones automáticamente | Ejecución documentada |
| US-23 | Entender el proyecto sin explicación personal | MVP | Que el reclutador no pueda evaluar el trabajo sin una conversación previa | `README.md` | El README explica problema, alcance, reglas principales, arquitectura, ejecución, pruebas, decisiones, limitaciones y estado | README revisado |
| US-24 | Revisar decisiones técnicas relevantes | Should | Que las decisiones parezcan arbitrarias o difíciles de defender | `docs/decisiones-tecnicas.md` | Se documenta por qué se usa `[inicio, fin)`, por qué se conserva el historial, cómo se protege la concurrencia y por qué ciertas funciones quedan fuera del MVP | Decisiones técnicas |
| US-25 | Revisar una evolución Git ordenada | MVP | Que el historial no evidencie control del trabajo | Repositorio Git | `main` contiene versiones estables; las ramas tienen objetivos concretos; los commits describen cambios verificables; no se suben credenciales ni archivos temporales | Historial Git |
| US-26 | Ejecutar una demostración breve del valor del proyecto | MVP | Que la calidad del sistema no sea visible en una revisión rápida | README y colección Postman | El README contiene una secuencia reproducible para crear, rechazar, reprogramar, cancelar y auditar una reserva; la secuencia muestra al menos un caso exitoso y uno de error | Guion de demo |

## Criterios de terminado aplicables a cada historia

Además de los criterios específicos de cada fila, una historia no estará terminada si no cumple lo siguiente:

- Tiene pruebas apropiadas para el riesgo que aborda.
- Tiene manejo de errores cuando puede fallar por datos inválidos o por una regla de negocio.
- No rompe las historias ya terminadas.
- Está reflejada en la documentación correspondiente si cambia el comportamiento de la API.
- Puede ejecutarse de forma reproducible en el entorno definido.
- Tiene un commit o conjunto de commits identificable en la rama de trabajo.

Para las historias de negocio `US-01` a `US-16`, la evidencia mínima será un caso válido y un caso inválido. Para los riesgos críticos, como solapamiento y concurrencia, también debe existir una prueba de integración.

## Trazabilidad inversa: endpoint a historias

Esta vista permite detectar endpoints sin requisitos o historias sin implementación prevista.

| Endpoint o componente | Historias relacionadas |
|---|---|
| `POST /api/services` | US-01 |
| `PATCH /api/services/{id}/status` | US-02 |
| `GET /api/business-hours` | US-03 |
| `PUT /api/business-hours/{day}` | US-03 |
| `POST /api/bookings` | US-04, US-05, US-06, US-14 |
| `GET /api/bookings` | US-07 |
| `GET /api/bookings/{id}` | US-08 |
| `PATCH /api/bookings/{id}/reschedule` | US-09 |
| `POST /api/bookings/{id}/cancel` | US-10 |
| `POST /api/bookings/{id}/complete` | US-11 |
| `POST /api/bookings/{id}/no-show` | US-12 |
| `GET /api/bookings/{id}/history` | US-13 |
| Manejador global de errores | US-15 |
| Logging y `traceId` | US-16 |
| Suite unitaria | US-17 |
| PostgreSQL y migraciones | US-18 |
| Colección Postman/Newman | US-19 |
| Pipeline CI | US-20 |
| `docs/openapi.yaml` | US-21 |
| Docker Compose, Dockerfile y `.env.example` | US-22 |
| `README.md` | US-23, US-26 |
| Decisiones técnicas | US-24 |
| Repositorio Git y ramas | US-25 |

## Reglas de cobertura para revisar antes de cada entrega

- Cada historia `MVP` debe tener al menos un caso exitoso y uno de error.
- Cada riesgo de severidad alta debe tener una prueba automatizada.
- Cada endpoint público debe aparecer en esta matriz.
- Cada código de error documentado debe tener al menos una prueba.
- Toda prueba fallida debe indicar qué historia o riesgo está protegiendo.
- Una historia no se considera terminada si funciona manualmente pero no tiene evidencia de prueba.

