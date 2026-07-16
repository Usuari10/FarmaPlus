# Prueba de vulnerabilidades de FarmaPlus con OWASP ZAP

## Alcance

FarmaPlus es una aplicación JavaFX. OWASP ZAP no analiza directamente ventanas JavaFX ni tráfico JDBC. Por ello, el proyecto incluye un adaptador HTTP local que expone funciones controladas para pruebas académicas.

## Archivos

- `src/main/java/securitytest/ZapTestServer.java`
- `src/main/resources/security/openapi-farmaplus.yaml`

## Recomendación previa

Realizar la prueba con una copia de la base de datos. El escaneo activo envía cargas de prueba y no debe ejecutarse contra información real o sistemas sin autorización.

## Iniciar el adaptador

1. Abrir `securitytest/ZapTestServer.java`.
2. Ejecutar `ZapTestServer.main()` desde IntelliJ.
3. Verificar en el navegador:

`http://127.0.0.1:9090/api/health`

4. OpenAPI:

`http://127.0.0.1:9090/openapi.yaml`

## Importar en ZAP

1. Abrir OWASP ZAP.
2. Importar -> Importar definición OpenAPI desde URL.
3. Escribir `http://127.0.0.1:9090/openapi.yaml`.
4. Confirmar que aparezcan:
   - GET `/api/health`
   - GET `/api/productos`
   - GET `/api/clientes`
   - POST `/api/login`

## Escaneo

1. Ejecutar primero exploración pasiva.
2. En Sitios, seleccionar `http://127.0.0.1:9090`.
3. Clic derecho -> Atacar -> Escaneo activo.
4. Esperar al 100 %.
5. Revisar Alertas y registrar riesgo, URL, parámetro, evidencia y solución.

## Cargas manuales sugeridas

- `' OR '1'='1`
- `admin' --`
- `<script>alert(1)</script>`
- `../../../../windows/win.ini`
- texto de más de 500 caracteres

## Resultados esperados

- La inyección no permite iniciar sesión.
- No se muestran consultas SQL ni contraseñas.
- No se exponen rutas internas.
- Las entradas se manejan sin cerrar el servidor.
- Las respuestas incluyen cabeceras de seguridad.

## Generar informe

En ZAP: Informe -> Generar informe -> Traditional HTML Report with Requests and Responses.

Título recomendado: `Prueba de vulnerabilidad OWASP ZAP - FarmaPlus`.
