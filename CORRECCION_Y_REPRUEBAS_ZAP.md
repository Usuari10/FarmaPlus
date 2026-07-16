# Corrección y repruebas de seguridad OWASP ZAP — FarmaPlus

## 1. Correcciones implementadas

### 1.1 Política CSP completa

Se reemplazó la política incompleta:

```http
Content-Security-Policy: default-src 'none'; frame-ancestors 'none'; base-uri 'none'
```

por:

```http
Content-Security-Policy: default-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'; object-src 'none'
```

Esto corrige la alerta **CSP: Failure to Define Directive with No Fallback**, porque `form-action` ya se declara explícitamente.

### 1.2 Rutas inexistentes con HTTP 404

Antes, el contexto raíz atendía cualquier ruta desconocida y devolvía `200 OK`. Ahora se valida la ruta exacta y una dirección como:

```text
http://127.0.0.1:9090/ruta-inexistente
```

responde:

```http
HTTP/1.1 404 Not Found
```

```json
{"error":"Ruta no encontrada"}
```

### 1.3 Protección del endpoint de clientes

`GET /api/clientes` ahora requiere un token temporal Bearer. El token se obtiene después de iniciar sesión correctamente en `POST /api/login` y dura 30 minutos.

Sin token:

```http
HTTP/1.1 401 Unauthorized
WWW-Authenticate: Bearer
```

Con token válido:

```http
Authorization: Bearer TOKEN_GENERADO
```

### 1.4 Validación adicional del login

Se agregó:

- Rechazo de `Content-Type` diferente de `application/json` con `415`.
- Rechazo de JSON malformado con `400`.
- Límite de 4096 bytes para el cuerpo con `413`.
- Límite de longitud para usuario y contraseña.
- Rechazo de caracteres de control.

### 1.5 Cabeceras de seguridad

Se configuraron:

```http
X-Content-Type-Options: nosniff
X-Frame-Options: DENY
Referrer-Policy: no-referrer
Cache-Control: no-store, max-age=0
Pragma: no-cache
Permissions-Policy: geolocation=(), camera=(), microphone=()
Cross-Origin-Resource-Policy: same-origin
Cross-Origin-Opener-Policy: same-origin
```

## 2. Archivos modificados

```text
src/main/java/securitytest/ZapTestServer.java
src/main/resources/security/openapi-farmaplus.yaml
```

## 3. Compilación

En PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-24"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

cd "RUTA_DEL_PROYECTO"
.\mvnw.cmd clean compile
```

Ejecutar en IntelliJ:

```text
src/main/java/securitytest/ZapTestServer.java
Clic derecho → Run 'ZapTestServer.main()'
```

## 4. Preparar la reprueba en ZAP

1. Cerrar la sesión anterior de ZAP.
2. Crear una sesión nueva.
3. Mantener `ZapTestServer` ejecutándose.
4. Importar nuevamente:

```text
http://127.0.0.1:9090/openapi.yaml
```

## 5. Reprueba ZAP-R01 — CSP

Abrir:

```text
http://127.0.0.1:9090/api/health
```

En ZAP seleccionar la solicitud y revisar **Respuesta → Cabecera: Vista Raw**.

Debe aparecer:

```http
Content-Security-Policy: default-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'; object-src 'none'
```

Después ejecutar el análisis pasivo. La alerta anterior de CSP no debe aparecer.

## 6. Reprueba ZAP-R02 — Ruta inexistente

Abrir:

```text
http://127.0.0.1:9090/ruta-inexistente
```

Resultado esperado:

```http
404 Not Found
```

```json
{"error":"Ruta no encontrada"}
```

Repetir con:

```text
http://127.0.0.1:9090/api/123456
http://127.0.0.1:9090/backup.sql
http://127.0.0.1:9090/admin
```

Todas deben devolver `404`.

## 7. Reprueba ZAP-R03 — Clientes sin autenticación

Abrir:

```text
http://127.0.0.1:9090/api/clientes?buscar=cliente
```

Resultado esperado:

```http
401 Unauthorized
```

```json
{"error":"Autenticación requerida"}
```

No deben mostrarse DNI, nombres ni teléfonos.

## 8. Reprueba ZAP-R04 — Obtener token válido

En ZAP usar **Solicitante** o el editor de solicitudes:

```http
POST http://127.0.0.1:9090/api/login HTTP/1.1
Host: 127.0.0.1:9090
Content-Type: application/json

{"usuario":"admin","contrasena":"CONTRASEÑA_REAL_DEL_SISTEMA"}
```

Resultado esperado:

```http
200 OK
```

La respuesta contiene:

```json
{
  "authenticated": true,
  "usuario": "admin",
  "rol": "ROLE_ADMIN",
  "token": "TOKEN_GENERADO",
  "tokenType": "Bearer",
  "expiresIn": 1800
}
```

Copiar únicamente el valor de `token`.

## 9. Reprueba ZAP-R05 — Clientes con token

Enviar:

```http
GET http://127.0.0.1:9090/api/clientes?buscar=cliente HTTP/1.1
Host: 127.0.0.1:9090
Authorization: Bearer TOKEN_GENERADO
```

Resultado esperado:

```http
200 OK
```

Un token falso debe devolver:

```http
401 Unauthorized
```

```json
{"error":"Token inválido o expirado"}
```

## 10. Reprueba ZAP-R06 — Métodos no permitidos

Probar:

```http
DELETE /api/productos
PUT /api/clientes
GET /api/login
PATCH /api/health
```

Resultado esperado:

```http
405 Method Not Allowed
Allow: GET
```

Para login:

```http
Allow: POST
```

## 11. Reprueba ZAP-R07 — Content-Type incorrecto

Enviar el login con:

```http
Content-Type: text/plain
```

Resultado esperado:

```http
415 Unsupported Media Type
```

## 12. Reprueba ZAP-R08 — JSON malformado

Cuerpo:

```text
{"usuario":"admin","contrasena":
```

Resultado esperado:

```http
400 Bad Request
```

No debe aparecer un stack trace.

## 13. Reprueba ZAP-R09 — Fuzzer del login

Usar el archivo de cargas ya preparado. Resultado esperado:

- Entradas inválidas: `401 Unauthorized`.
- Entradas demasiado largas o con formato inválido: `400 Bad Request`.
- Ninguna respuesta `500`.
- Ninguna respuesta con `authenticated:true` salvo las credenciales reales.

## 14. Reprueba ZAP-R10 — Fuzzer de productos

En la ventana Fuzzer seleccionar el valor directamente en la primera línea:

```http
GET /api/productos?buscar=paracetamol HTTP/1.1
```

Seleccionar solo `paracetamol`. No seleccionar el cuerpo inferior.

En los resultados, la URL debe variar para cada carga. Ejemplos:

```text
/api/productos?buscar=prueba
/api/productos?buscar=incorrecta
/api/productos?buscar=%27%20OR...
```

Resultado esperado:

- `200 OK` con lista vacía para búsquedas válidas sin coincidencias.
- `400 Bad Request` para caracteres de control o entradas mayores a 100 caracteres.
- Cero respuestas `500`.

## 15. Reprueba ZAP-R11 — Spider y escaneo activo

Ejecutar Spider y luego escaneo activo sobre:

```text
http://127.0.0.1:9090
```

Resultados esperados:

- Rutas aleatorias: `404`.
- `GET /api/login`: `405`.
- `/api/clientes` sin token: `401`.
- Cero errores `500`.
- La alerta CSP anterior ya no aparece.

## 16. Tabla antes y después

| Hallazgo | Antes | Resultado esperado después |
|---|---|---|
| CSP incompleta | Riesgo medio | Sin alerta CSP 10055-13 |
| Rutas inexistentes | 200 OK | 404 Not Found |
| Clientes sin autenticación | 200 OK | 401 Unauthorized |
| Content-Type incorrecto | Podía procesarse | 415 Unsupported Media Type |
| JSON malformado | Respuesta variable | 400 Bad Request |
| Método incorrecto | 405 en login | 405 en todos los endpoints |

## 17. Evidencias para el informe

Tomar capturas de:

1. Cabecera CSP corregida.
2. Ruta inexistente respondiendo 404.
3. Clientes sin token respondiendo 401.
4. Login correcto devolviendo token (ocultar parte del token en el informe).
5. Clientes con token respondiendo 200.
6. Token falso respondiendo 401.
7. Content-Type incorrecto respondiendo 415.
8. JSON malformado respondiendo 400.
9. Fuzzer del login sin respuestas 500.
10. Nuevo escaneo activo al 100 %.
11. Pestaña Alertas sin la alerta CSP anterior.

## 18. Texto para el informe de reprueba

> Después de aplicar las medidas correctivas, se realizó una nueva evaluación con OWASP ZAP. Se completó la cabecera Content-Security-Policy incorporando las directivas form-action y object-src. Las rutas inexistentes fueron configuradas para responder con HTTP 404, y el endpoint de clientes fue protegido mediante autenticación Bearer temporal. También se fortaleció la validación del cuerpo JSON, Content-Type y longitud de entradas. En la reprueba se verificó que las solicitudes sin autorización fueran rechazadas, que los métodos no permitidos respondieran con HTTP 405 y que no se generaran errores HTTP 500. La alerta CSP registrada en la evaluación inicial debe considerarse corregida únicamente cuando deje de aparecer en una sesión nueva de ZAP.
