# Agenda de reservas

API para que pequeños negocios gestionen reservas sin cruces de horario, con validaciones, historial de cambios y pruebas automatizadas.

El proyecto está orientado a demostrar dos capacidades:

- QA Automation preventiva: análisis de riesgos, criterios de aceptación, pruebas unitarias, integración, API y CI.
- Backend confiable: validaciones, transacciones, PostgreSQL, control de concurrencia, errores consistentes, logs y auditoría.

## Alcance inicial

- Crear y activar o desactivar servicios.
- Configurar horarios de atención.
- Crear, consultar, reprogramar y cancelar reservas.
- Marcar reservas como completadas o como ausencia.
- Evitar reservas fuera de horario o solapadas.
- Conservar un historial de cambios.
- Documentar y probar la API.

Quedan fuera del MVP los pagos, WhatsApp, calendarios externos, cuentas de clientes, múltiples negocios y una interfaz visual grande.

## Reglas principales

- Una reserva debe caber completamente dentro del horario de atención.
- Las reservas se interpretan como intervalos `[inicio, fin)`; por eso dos reservas consecutivas sí están permitidas.
- Las reservas activas no pueden solaparse.
- PostgreSQL también protege la regla de no solapamiento ante solicitudes simultáneas.
- Las reservas canceladas no se eliminan y dejan de bloquear el horario.
- Los cambios de estado y reprogramaciones quedan registrados en el historial.
- Una misma `Idempotency-Key` con el mismo request devuelve la reserva original; reutilizarla con datos distintos se rechaza.
- PostgreSQL serializa solicitudes concurrentes para la misma clave y para el mismo bloque horario.

## Evidencia de calidad

El proyecto incluirá:

- Matriz de trazabilidad entre historias, riesgos, endpoints y pruebas.
- Pruebas unitarias de las reglas de negocio.
- Pruebas de integración contra PostgreSQL real.
- Pruebas de concurrencia para reservas simultáneas.
- Colección Postman ejecutable con Newman.
- Contrato OpenAPI.
- Manejo global de errores con códigos funcionales y `traceId` en respuesta, header y logs.
- Logs sin credenciales ni información sensible innecesaria.
- Pipeline de integración continua.
- Docker Compose para reproducir el entorno.

Cada regla crítica se relacionará con un riesgo y con una prueba en la [matriz de trazabilidad](docs/matriz-trazabilidad.md). La cobertura será un indicador complementario; la evidencia principal serán las pruebas de negocio, integración y concurrencia.

## Diseño aprobado

- [Modelo de dominio](docs/modelo-dominio.md)
- [Transiciones de reserva](docs/transiciones-reserva.md)
- [Modelo de datos](docs/modelo-datos.md)
- [Contrato OpenAPI](docs/openapi.yaml)
- [Estrategia de pruebas](docs/estrategia-pruebas.md)
- [Decisiones técnicas](docs/decisiones-tecnicas.md)

### Stack

Java 25, Spring Boot 3.5.x, PostgreSQL, Flyway, JUnit, Mockito, Testcontainers, Postman/Newman y Docker Compose.

## Ejecución local

Con Docker instalado:

```bash
docker compose up --build
```

La aplicación queda disponible en `http://localhost:8080` y el health check en `http://localhost:8080/actuator/health`.

Para ejecutar la prueba inicial sin levantar la base de datos:

En Linux/macOS:

```bash
./mvnw test
```

En Windows PowerShell:

```powershell
.\mvnw.cmd test
```

Las migraciones de PostgreSQL se encuentran en `src/main/resources/db/migration`. La capa de aplicación y los controladores HTTP ya exponen los casos de uso principales de servicios, horarios y reservas.

### Ejecutar la colección Postman/Newman

Con la aplicación levantada en `http://localhost:8080`:

```powershell
npx newman run postman/agenda-reservas.postman_collection.json `
  -e postman/agenda-reservas.postman_environment.json
```

La colección cubre creación, solapamiento, intervalo consecutivo, idempotencia, cancelación, historial y errores de validación.

## Integración continua

El workflow de [GitHub Actions](.github/workflows/ci.yml) se ejecuta en cada `push`, pull request o ejecución manual. Comprueba que:

1. El proyecto compila y pasa las pruebas unitarias, de integración y de concurrencia con Maven.
2. La imagen Docker se construye y la aplicación responde correctamente en `/actuator/health`.
3. La colección Postman se ejecuta con Newman contra la aplicación levantada en Docker Compose.

Un cambio no se considera listo si alguna de estas etapas falla.

## Criterios de entrega

El proyecto se considerará presentable cuando otra persona pueda:

1. Levantar la aplicación y PostgreSQL siguiendo este README.
2. Consultar el contrato OpenAPI y entender los endpoints.
3. Ejecutar pruebas unitarias, de integración y de API.
4. Verificar que una reserva solapada se rechaza y una reserva consecutiva se permite.
5. Reprogramar, cancelar y consultar el historial de una reserva.
6. Revisar una evolución Git con ramas y commits identificables.

El repositorio no debe contener credenciales, tokens ni archivos temporales. Las decisiones relevantes deben poder explicarse desde el README o desde documentación técnica vinculada.

## Guion de demostración

La demostración principal seguirá este flujo:

1. Crear una reserva válida.
2. Intentar crear una reserva solapada y comprobar el `409`.
3. Crear una reserva consecutiva válida.
4. Intentar reprogramar una reserva hacia un horario ocupado.
5. Cancelar una reserva.
6. Consultar su historial.
7. Ejecutar las pruebas automatizadas.

## Documentación

- [Matriz de trazabilidad](docs/matriz-trazabilidad.md)

## Estado del proyecto

La planificación está cerrada y ya están implementados el modelo de dominio, la persistencia, la capa de aplicación y la API HTTP. La suite actual ejecuta 19 pruebas exitosas, incluida una prueba de integración contra PostgreSQL real con Testcontainers, pruebas MockMvc y escenarios de concurrencia para idempotencia y solapamientos.

