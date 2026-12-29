# Decisiones técnicas

## Stack inicial

- Java 25.
- Spring Boot 3.5.x.
- Spring Web para la API REST.
- Spring Data JPA para persistencia.
- PostgreSQL como base de datos.
- Flyway para migraciones.
- JUnit y Mockito para pruebas unitarias.
- Testcontainers para pruebas con PostgreSQL real.
- Postman y Newman para pruebas de API.
- Docker Compose para el entorno local.

Las versiones concretas se fijarán en `pom.xml` y `docker-compose.yml` para que el proyecto sea reproducible.

## Decisiones de diseño

### PostgreSQL protege el solapamiento

La aplicación hará una validación previa para entregar un error de negocio comprensible. PostgreSQL tendrá además una restricción de exclusión para proteger la integridad cuando dos transacciones lleguen simultáneamente.

### Intervalos `[inicio, fin)`

El término no pertenece al intervalo. Por eso una reserva de 10:00 a 10:30 puede ser seguida por otra de 10:30 a 11:00.

### Auditoría en lugar de eliminación

Las reservas canceladas permanecen almacenadas. El sistema necesita conservar evidencia de lo que ocurrió y cuándo ocurrió.

### Zona horaria explícita

Los instantes se almacenan con zona horaria y las reglas de apertura se validan en `APP_TIMEZONE`. Esto evita que el resultado dependa de la configuración del computador donde corre la aplicación.

### Máquina de estados pequeña

El MVP usa cuatro estados y solo las transiciones definidas en `transiciones-reserva.md`. No se agregarán estados por anticipar funcionalidades futuras.

### Sin autenticación en el MVP

La primera versión se enfoca en la confiabilidad del dominio. Se registra el actor como `admin-demo`. La autenticación y autorización serán una iteración posterior, no una razón para retrasar las pruebas de reservas.

### Manejo de errores uniforme

La API devolverá errores con `type`, `title`, `status`, `detail`, `code` y `traceId`. Los detalles internos no se exponen al cliente.

