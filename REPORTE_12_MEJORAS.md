# Reporte técnico de implementación — 12 mejoras de Farma Plus

## Resumen

Se amplió Farma Plus con módulos de trazabilidad de medicamentos, control transaccional, seguridad operativa, gestión de compras, inventario, caja y análisis gerencial. Se conservaron las funciones existentes: login, búsqueda global, ventas, reportes Excel/PDF, boleta/factura, XML académico, TDD y adaptador OWASP ZAP corregido.

## Matriz de mejoras

| N.° | Mejora | Implementación principal |
|---:|---|---|
| 1 | Lotes y vencimientos | Tabla `lote_medicamento`, alertas, lotes heredados y consumo FEFO |
| 2 | Venta transaccional | Pedido, detalle, lote, comprobante y caja dentro de una sola transacción |
| 3 | Copias de seguridad | Crear/restaurar SQL e historial de respaldos |
| 4 | Auditoría | Registro de login, productos, clientes, ventas, compras, recetas, caja y respaldos |
| 5 | Roles y permisos | Controles en interfaz y servicios para Admin, Farmacéutico, Vendedor y Cajero |
| 6 | Recetas médicas | Registro, validación, vigencia, cantidad autorizada y consumo |
| 7 | Proveedores y compras | Registro de proveedor, compra, detalle, lote y entrada de stock |
| 8 | Inventario físico | Conteo, diferencias, ajuste de stock y acta en base de datos |
| 9 | Anulación/devolución | Motivo obligatorio, devolución, reposición de stock y lotes, egreso de caja |
| 10 | Caja diaria | Apertura, movimientos, cierre, monto esperado y diferencia |
| 11 | Reportes e indicadores | Ganancia bruta, stock valorizado, compras pendientes y reportes existentes |
| 12 | Dashboard mejorado | Ganancia, lotes por vencer, recetas pendientes, estado de caja y stock valorizado |

## Archivos principales agregados

- `controller/GestionController.java`
- `service/GestionService.java`
- `service/AuditoriaService.java`
- `util/Permisos.java`
- `model/LoteMedicamento.java`
- `model/Proveedor.java`
- `model/Receta.java`
- `model/AuditoriaRegistro.java`
- `model/CajaSesion.java`
- `view/Gestion.fxml`
- `actualizacion_farmaplus_12_mejoras.sql`

## Cambios críticos

### Venta y lotes

La venta utiliza una transacción JDBC. Antes de guardar cada detalle, se bloquean los lotes vigentes del medicamento y se descuentan comenzando por la fecha de vencimiento más próxima. Si no existe stock vigente suficiente, toda la venta se revierte.

### Anulación

La anulación exige permisos de administrador y motivo. Registra la devolución, repone movimientos de stock, restaura los lotes consumidos, anula el comprobante y registra un egreso cuando existe caja abierta.

### Seguridad y auditoría

Los permisos se validan en servicios sensibles, no solo ocultando botones. Las acciones importantes quedan registradas con usuario, módulo, acción, entidad, equipo y fecha.

### Respaldo

El sistema invoca las herramientas de XAMPP para crear y restaurar archivos SQL. Los errores de `mysqldump` se capturan por separado para evitar que contaminen el archivo generado.

## Base de datos

La migración agrega las tablas:

- `comprobante_correlativo`
- `lote_medicamento`
- `detalle_venta_lote`
- `compra`
- `detalle_compra`
- `receta`
- `receta_detalle`
- `auditoria`
- `caja`
- `movimiento_caja`
- `devolucion`
- `detalle_devolucion`
- `inventario_fisico`
- `detalle_inventario`
- `backup_historial`

Además, crea las vistas `vw_lotes_alerta` y `vw_reporte_rentabilidad`.

## Validaciones realizadas en este entorno

- Los nueve FXML fueron analizados como XML válido.
- Se comprobó la correspondencia entre `fx:id`, acciones FXML y controladores.
- El núcleo no gráfico modificado compiló con `javac --release 17` contra las clases existentes.
- `Producto`, `ProductoDAOImpl` y `ProductoService` compilaron usando stubs mínimos de propiedades JavaFX.
- `ZapTestServer.java` corregido compiló con el módulo `jdk.httpserver`.
- No se detectaron errores sintácticos Java al analizar todas las fuentes.
- Se agregaron pruebas TDD para los modelos de gestión y la estructura de la migración.

## Limitación de validación

No se pudo ejecutar el ciclo Maven completo dentro de este entorno porque no había acceso al repositorio de Maven para descargar la distribución o dependencias. Por ello, la prueba final debe ejecutarse en el equipo del usuario con `./mvnw clean test` después de importar la migración SQL.

## Resultado

La versión entregada incorpora las 12 recomendaciones como una ampliación académica integrada. La instalación requiere ejecutar primero la migración SQL; sin las nuevas tablas, los módulos de Gestión Integral no podrán cargar.
