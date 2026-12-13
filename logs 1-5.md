# Log de pruebas manuales: seguridad JWT (Parte 1)

Pruebas con `curl.exe` en Windows PowerShell 5.1 contra `bootRun` con el perfil `dev`.
Redactado: rutas locales (`<RUTA_PROYECTO>`), tokens (`<TOKEN>`), contraseña de prueba (`<PASSWORD>`).
Las cabeceras repetidas (`Vary`, `Cache-Control`, `X-*`) se han omitido salvo en CORS, y la lista de
eventos se ha abreviado.

## 1. Sin token: 401

```powershell
PS <RUTA_PROYECTO>> curl.exe -i http://localhost:8080/api/v1/eventos
```
```
HTTP/1.1 401
Content-Type: application/json

{"timestamp":"2026-12-11T22:36:49","status":401,"error":"Unauthorized","message":"Autenticación requerida: falta el token o no es válido","path":"/api/v1/eventos"}
```

## 2. Registro: 201

```powershell
PS <RUTA_PROYECTO>> curl.exe -s -X POST http://localhost:8080/auth/register -H "Content-Type: application/json" -d '{\"username\":\"ana_01\",\"password\":\"<PASSWORD>\",\"nombre\":\"Ana\"}'
```
```
{"id":1,"username":"ana_01","nombre":"Ana","rol":"PARTICIPANTE"}
```

## 3. Login: 200

```powershell
PS <RUTA_PROYECTO>> curl.exe -s -X POST http://localhost:8080/auth/login -H "Content-Type: application/json" -d '{\"username\":\"ana_01\",\"password\":\"<PASSWORD>\"}'
```
```
{"token":"<TOKEN>","tipo":"Bearer","expiraEnSegundos":3600,"usuario":{"id":1,"username":"ana_01","nombre":"Ana","rol":"PARTICIPANTE"}}
```

## 4. Consulta con token: 200

```powershell
PS <RUTA_PROYECTO>> curl.exe -i http://localhost:8080/api/v1/eventos -H "Authorization: Bearer <TOKEN>"
```
```
HTTP/1.1 200
Content-Type: application/json

{"content":[{"id":1,"nombre":"Endless Night", ... },{"id":16,"nombre":"Blood's a Rover", ... }],
 "numberOfElements":16,"totalElements":16,"totalPages":1,"size":20,"number":0}
```

## 5. Sin token otra vez: 401

```powershell
PS <RUTA_PROYECTO>> curl.exe -i http://localhost:8080/api/v1/eventos
```
```
HTTP/1.1 401
{"timestamp":"2026-12-11T22:38:26","status":401,"error":"Unauthorized","message":"Autenticación requerida: falta el token o no es válido","path":"/api/v1/eventos"}
```

## 6. Escritura como PARTICIPANTE: 403

```powershell
PS <RUTA_PROYECTO>> curl.exe -i -X POST http://localhost:8080/api/v1/organizadores -H "Authorization: Bearer <TOKEN>" -H "Content-Type: application/json" -d '{\"nombre\":\"Prueba\"}'
```
```
HTTP/1.1 403
Content-Type: application/json

{"timestamp":"2026-12-11T22:38:26","status":403,"error":"Forbidden","message":"No tienes permisos para realizar esta acción","path":"/api/v1/organizadores"}
```

## 7. Perfil: 200

```powershell
PS <RUTA_PROYECTO>> curl.exe -i http://localhost:8080/auth/me -H "Authorization: Bearer <TOKEN>"
```
```
HTTP/1.1 200
{"id":1,"username":"ana_01","nombre":"Ana","rol":"PARTICIPANTE"}
```

## 8. Logout: 204

```powershell
PS <RUTA_PROYECTO>> curl.exe -i -X POST http://localhost:8080/auth/logout -H "Authorization: Bearer <TOKEN>"
```
```
HTTP/1.1 204
```

## 9. CORS, preflight desde el origen de Angular: 200

```powershell
PS <RUTA_PROYECTO>> curl.exe -i -X OPTIONS http://localhost:8080/api/v1/eventos -H "Origin: http://localhost:4200" -H "Access-Control-Request-Method: POST" -H "Access-Control-Request-Headers: authorization,content-type"
```
```
HTTP/1.1 200
Access-Control-Allow-Origin: http://localhost:4200
Access-Control-Allow-Methods: GET,POST,PUT,DELETE,OPTIONS
Access-Control-Allow-Headers: authorization, content-type
Access-Control-Max-Age: 3600
Content-Length: 0
```

## Resumen

| Prueba | Esperado | Obtenido |
|---|---|---|
| Consulta sin token | 401 | 401 |
| Registro | 201 | 201 (rol `PARTICIPANTE`) |
| Login | 200 + token | 200 |
| Consulta con token | 200 | 200 |
| Escritura como participante | 403 | 403 |
| `GET /auth/me` | 200 | 200 |
| `POST /auth/logout` | 204 | 204 |
| Preflight CORS desde `http://localhost:4200` | 200 + cabeceras | 200 |

Pendiente de comprobar a mano (los tests automáticos de la sección 12 sí lo cubren):
- `GET /auth/me` con el token ya cerrado, que debe dar 401.
- El preflight CORS desde un origen no permitido, que debe dar 403.
- Escritura como `ORGANIZADOR`.

## 10. Primer arranque: fallo del sembrado de datos

```powershell
PS <RUTA_PROYECTO>> .\gradlew.bat bootRun --args="--spring.profiles.active=dev"
```
```
Caused by: org.h2.jdbc.JdbcSQLIntegrityConstraintViolationException: Unique index or primary key violation:
  "... ON PUBLIC.EVENTO(NOMBRE NULLS FIRST) VALUES ( /* 11 */ 'The Soldier''s Art' )"
  at daw2a.gestioneventos.config.DataInitializer.lambda$loadData$0(DataInitializer.java:62)
```

Causa: `faker.book().title()` repitió un título y `Evento.nombre` es `unique`.

Segundo intento, ya con nombres únicos:
```
Caused by: jakarta.validation.ConstraintViolationException: Validation failed for classes
  [daw2a.gestioneventos.dominio.Participante] during persist time
  ConstraintViolationImpl{interpolatedMessage='el tamaño debe estar entre 6 y 15', propertyPath=usuario ...}
  at daw2a.gestioneventos.config.DataInitializer.lambda$loadData$0(DataInitializer.java:93)
```

Causa: `faker.internet().username()` generó un usuario fuera de `@Size(6,15)`.

Arreglo: en `DataInitializer`, nombres de evento y de organizador únicos, y usuarios únicos con longitud entre 6 y 15.
Resultado: la aplicación arranca (`Started GestionEventosApplication in 2.4 seconds`, Tomcat en el puerto 8080).

## 11. Primera ejecución de los tests: 13 fallos

```powershell
PS <RUTA_PROYECTO>> .\gradlew.bat test
```
```
46 tests completed, 13 failed
AuthControladorTest, EventoControladorTest, OrganizadorControladorTest, ParticipanteControladorTest
  java.lang.IllegalStateException at DefaultCacheAwareContextLoaderDelegate
    Caused by: UnsatisfiedDependencyException
      Caused by: NoSuchBeanDefinitionException
```

Causa probable: los tests `@WebMvcTest` no tenían disponible la configuración de Spring Security.
Arreglo: `@EnableWebSecurity` en `SecurityConfig`.

Segunda ejecución:
```
46 tests completed, 7 failed
  (todos con @WithMockUser: java.lang.AssertionError)
```

Causa probable: en Spring Boot 4, `@WithMockUser` no se aplicaba a las peticiones con `spring-security-test` solo.
Arreglo: en `build.gradle`, `spring-boot-starter-security-test` en lugar de `spring-security-test`.

## 12. Tests finales: todo en verde

```powershell
PS <RUTA_PROYECTO>> .\gradlew.bat test
```
```
BUILD SUCCESSFUL in 10s
```

46 tests, 0 fallos. Incluye `JwtServiceTest`, `AuthControladorTest`, `SeguridadIntegracionTest` y los tres tests de controladores existentes adaptados con `@ConSeguridad` y `@WithMockUser`.

## Estado de la Parte 1 (tareas 1 a 5)

| Tarea | Estado |
|---|---|
| 1. Autenticación JWT (`login`, `register`, `me`, `logout`) | Hecha y probada |
| 2. Autorización por roles | Hecha y probada (403 como participante) |
| 3. CORS para Angular | Hecha y probada (preflight 200) |
| 4. Seguridad en endpoints | Hecha y probada |
| 5. DTOs, `@Valid` y errores 401/403 por el `@RestControllerAdvice` | Hecha y probada |

Siguiente: Parte 2 (tareas 6 y 7): Flyway y contrato OpenAPI.
