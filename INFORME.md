# Informe: seguridad JWT en la API de Gestión de Eventos

Spring Boot 4.0.5, Java 25, Gradle, JPA, H2.

## 1. Decisiones de diseño

### Autenticación y autorización
- **API sin sesión con JWT (HS256).** El token lleva `sub`, `rol`, `iat`, `exp` y `jti`, y caduca a los 60 minutos. CSRF está desactivado porque no se usan cookies.
- **Secreto fuera del código en producción** (`JWT_SECRET`, mínimo 32 caracteres). Sin él la aplicación no arranca.
- **Contraseñas con BCrypt.** El login tarda lo mismo exista o no el usuario.
- **El registro público siempre crea `PARTICIPANTE`.** El rol no se puede elegir desde la petición.
- **Logout con lista de `jti` revocados en memoria.** Se pierde al reiniciar.
- **Rutas:** `login` y `register` son públicas; las consultas piden autenticación; crear, editar y borrar pide `ORGANIZADOR`; el resto se deniega.
- **CORS:** un único origen configurable (`http://localhost:4200` por defecto), métodos `GET`, `POST`, `PUT`, `DELETE`, `OPTIONS` y cabeceras `Authorization`, `Content-Type`, `Accept`.

### DTOs y errores
- La API responde con DTOs, sin exponer entidades ni contraseñas, y valida las entradas con `@Valid`.
- Los errores 400, 401, 403, 404 y 409 comparten el formato `ApiError`.

### Persistencia
- **Flyway crea el esquema y Hibernate solo lo valida** (`ddl-auto=validate` en `dev`, `test` y `prod`).
- `V1__esquema_inicial.sql`: eventos, organizadores y participantes.
- `V2__slice_usuarios.sql`: usuarios. Se ha tomado la seguridad como slice propio.
- Los valores de `tipo` y `rol` se restringen con `CHECK ... CASE`, porque `CHECK ... IN` fallaba en H2 al cerrarse la conexión de Flyway.

### Contrato
- OpenAPI 3.1 versionado en `src/main/resources/static/api-docs/gestioneventos-v1.yaml`, con esquemas, errores y seguridad `bearerAuth`.
- Se contrasta con MockMvc usando `json-schema-validator`.

## 2. Endpoints

| Método | Ruta | Acceso | Respuestas |
|---|---|---|---|
| POST | `/auth/register` | Público | 201, 400, 409 |
| POST | `/auth/login` | Público | 200, 400, 401 |
| GET | `/auth/me` | Autenticado | 200, 401 |
| POST | `/auth/logout` | Autenticado | 204, 401 |
| GET | `/api/v1/eventos` | Autenticado | 200, 401 |
| POST | `/api/v1/eventos` | ORGANIZADOR | 201, 400, 401, 403, 404, 409 |
| GET | `/api/v1/eventos/id/{id}` | Autenticado | 200, 401, 404 |
| GET | `/api/v1/eventos/nombre/{nombre}` | Autenticado | 200, 401, 404 |
| PUT | `/api/v1/eventos/{id}` | ORGANIZADOR | 200, 400, 401, 403, 404 |
| DELETE | `/api/v1/eventos/{id}` | ORGANIZADOR | 204, 401, 403, 404 |
| PUT | `/api/v1/eventos/agregar-participante/{idEvento}/{idParticipante}` | ORGANIZADOR | 200 (sin implementar) |
| GET | `/api/v1/organizadores` | Autenticado | 200, 401 |
| POST | `/api/v1/organizadores` | ORGANIZADOR | 201, 400, 401, 403 |
| GET | `/api/v1/participantes` | Autenticado | 200, 401 |
| POST | `/api/v1/participantes` | ORGANIZADOR | 201, 400, 401, 403 |

## 3. Evidencia de pruebas

### Pruebas automáticas
Comando: `.\gradlew.bat test --rerun-tasks` (13 de diciembre de 2026). Resultado: `BUILD SUCCESSFUL`, **51 pruebas, 0 fallos, 0 errores, 0 omitidas**.

| Clase | Pruebas | Qué comprueba |
|---|---|---|
| `SeguridadIntegracionTest` | 12 | Cadena completa: 401, 403, roles, logout, CORS |
| `AuthControladorTest` | 7 | Endpoints de autenticación |
| `JwtServiceTest` | 5 | Generación y validación del token |
| `MigracionesTest` | 3 | Migración desde cero, paso de V1 a V2 sin perder datos y restricciones |
| `ContratoOpenApiTest` | 2 | Un 201 y un 401 contra el contrato |
| `EventoServicioTest` | 10 | Servicio de eventos |
| Resto de controladores, servicios, repositorios y arranque | 12 | Comportamiento previo de la API |

### Arranque real con `dev` y `prod`
Los dos perfiles se arrancaron con el `jar`, sobre H2 en memoria. En ambos:

```
Migrating schema "PUBLIC" to version "1 - esquema inicial"
Migrating schema "PUBLIC" to version "2 - slice usuarios"
Successfully applied 2 migrations to schema "PUBLIC", now at version v2
```

`GET /api/v1/eventos` sin token respondió `401` en los dos.

### Pruebas manuales
Las peticiones con `curl` sobre la seguridad están en [logs 1-5.md](<logs 1-5.md>).

## 4. Limitaciones conocidas
- No se ha probado con PostgreSQL, y `prod` no tiene una base de datos configurada.
- El contrato se contrasta solo en dos casos; el resto de operaciones no se valida automáticamente contra él.
- Devuelven 500: crear un evento sin `descripcion` o con más de 255 caracteres, repetir nombre de organizador o usuario de participante, y crear un participante para un evento inexistente.
- Agregar un participante a un evento está sin implementar.
