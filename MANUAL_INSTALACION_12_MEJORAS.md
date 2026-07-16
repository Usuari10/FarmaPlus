# Manual de instalación — Farma Plus con 12 mejoras

## 1. Requisitos

- Windows 10/11.
- IntelliJ IDEA.
- JDK 17 recomendado. El proyecto también puede ejecutarse con JDK 24, pero JavaFX 17 mostrará advertencias de acceso nativo.
- XAMPP/MariaDB en `127.0.0.1:3306`.
- Usuario de base de datos: `root`, contraseña vacía por defecto.

## 2. Respaldo obligatorio

Antes de actualizar la base:

```bat
C:\xampp\mysql\bin\mysqldump.exe -h 127.0.0.1 -P 3306 -u root farmacia_final > C:\farmacia_final_antes_12_mejoras.sql
```

## 3. Actualizar la base existente

Para conservar tus datos actuales, ejecuta únicamente:

```text
actualizacion_farmaplus_12_mejoras.sql
```

Desde CMD:

```bat
C:\xampp\mysql\bin\mysql.exe -h 127.0.0.1 -P 3306 -u root farmacia_final < actualizacion_farmaplus_12_mejoras.sql
```

También puedes abrir el archivo en MySQL Workbench y ejecutarlo completo sobre `farmacia_final`.

## 4. Instalación desde cero

Para crear todo desde cero con los datos académicos incluidos, importa:

```text
farmacia_final_actualizada.sql
```

## 5. Abrir el proyecto

1. Descomprime `FarmaPlus-12-Mejoras.zip`.
2. En IntelliJ selecciona **File > Open**.
3. Abre directamente el archivo `pom.xml`.
4. Selecciona **Open as Project**.
5. Configura el SDK del proyecto.
6. Recarga Maven.

## 6. Compilar y probar

En PowerShell, dentro de la carpeta que contiene `pom.xml`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-24"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd clean test
.\mvnw.cmd javafx:run
```

Si instalas JDK 17, reemplaza la ruta de `JAVA_HOME` por la correspondiente.

## 7. Primer uso de los nuevos módulos

1. Inicia sesión.
2. Abre **Gestión Integral**.
3. Registra proveedores y compras con número de lote y vencimiento.
4. Abre la caja antes de registrar ventas.
5. Marca en Productos los medicamentos que requieren receta.
6. Registra y valida recetas desde la pestaña Recetas.
7. Usa Inventario físico para registrar diferencias auditables.
8. Crea un respaldo antes de restaurar o realizar cambios importantes.

## 8. Roles

- `ROLE_ADMIN`: acceso completo, auditoría, respaldos y anulaciones.
- `ROLE_FARMACEUTICO`: productos, compras, lotes, recetas y reportes.
- `ROLE_VENDEDOR`: ventas, clientes y caja.
- `ROLE_CAJERO`: ventas y caja.

## 9. Control de lotes

Las ventas consumen primero los lotes con vencimiento más próximo (FEFO). Los lotes vencidos o bloqueados no se utilizan. La anulación de una venta repone las unidades en los mismos lotes consumidos.

El script genera lotes `LEGACY-*` para el stock que existía antes de la migración.

## 10. Copias de seguridad

Ruta esperada de herramientas XAMPP:

```text
C:\xampp\mysql\bin\mysqldump.exe
C:\xampp\mysql\bin\mysql.exe
```

La creación y restauración de respaldos está restringida al administrador. La restauración es una operación destructiva; crea una copia reciente antes de ejecutarla.

## 11. Variables de entorno opcionales

La conexión puede configurarse sin editar el código:

```powershell
$env:FARMA_DB_URL = "jdbc:mysql://127.0.0.1:3306/farmacia_final?useSSL=false&serverTimezone=America/Lima&allowPublicKeyRetrieval=true&characterEncoding=UTF-8"
$env:FARMA_DB_USER = "root"
$env:FARMA_DB_PASSWORD = ""
```

## 12. OWASP ZAP

Ejecuta manualmente:

```text
securitytest.ZapTestServer
```

Luego importa en ZAP:

```text
http://127.0.0.1:9090/openapi.yaml
```

El adaptador conserva las correcciones de CSP, rutas `404` y autenticación del endpoint de clientes.
