-- ================================================================
-- FARMA PLUS - ACTUALIZACIÓN ACADÉMICA: 12 MEJORAS (CORREGIDA)
-- Compatible con MariaDB 10.4 / MySQL 8
-- Corrección: la vista vw_stock_actual expone la columna stock, no stock_actual.
-- Ejecutar sobre la base farmacia_final después de realizar un respaldo.
-- ================================================================
USE farmacia_final;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. Datos adicionales del medicamento
ALTER TABLE medicamentos
    ADD COLUMN IF NOT EXISTS requiere_receta TINYINT(1) NOT NULL DEFAULT 0 AFTER fecha_vencimiento,
    ADD COLUMN IF NOT EXISTS codigo_barras VARCHAR(50) NULL AFTER codigo,
    ADD COLUMN IF NOT EXISTS ubicacion VARCHAR(80) NULL AFTER concentracion;

-- 2. Correlativos protegidos para comprobantes
CREATE TABLE IF NOT EXISTS comprobante_correlativo (
    serie VARCHAR(4) PRIMARY KEY,
    ultimo_numero INT NOT NULL DEFAULT 0,
    actualizado_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO comprobante_correlativo (serie, ultimo_numero)
SELECT 'B001', COALESCE(MAX(correlativo), 0) FROM boleta_factura WHERE serie='B001'
ON DUPLICATE KEY UPDATE ultimo_numero=VALUES(ultimo_numero);
INSERT INTO comprobante_correlativo (serie, ultimo_numero)
SELECT 'F001', COALESCE(MAX(correlativo), 0) FROM boleta_factura WHERE serie='F001'
ON DUPLICATE KEY UPDATE ultimo_numero=VALUES(ultimo_numero);

-- 3. Control de lotes y vencimientos
CREATE TABLE IF NOT EXISTS lote_medicamento (
    id_lote INT AUTO_INCREMENT PRIMARY KEY,
    id_medicamento INT NOT NULL,
    id_proveedor INT NULL,
    numero_lote VARCHAR(60) NOT NULL,
    fecha_vencimiento DATE NOT NULL,
    stock_inicial INT NOT NULL,
    stock_actual INT NOT NULL,
    costo_unitario DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    fecha_ingreso DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado ENUM('vigente','agotado','vencido','bloqueado') NOT NULL DEFAULT 'vigente',
    observacion VARCHAR(250) NULL,
    UNIQUE KEY uk_lote_medicamento (id_medicamento, numero_lote),
    KEY idx_lote_vencimiento (fecha_vencimiento),
    KEY idx_lote_estado (estado),
    CONSTRAINT fk_lote_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamentos(id_medicamento),
    CONSTRAINT fk_lote_proveedor FOREIGN KEY (id_proveedor) REFERENCES proveedores(id_proveedor)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Relación entre cada venta y los lotes consumidos (FIFO/FEFO)
CREATE TABLE IF NOT EXISTS detalle_venta_lote (
    id_asignacion BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    id_medicamento INT NOT NULL,
    id_lote INT NOT NULL,
    cantidad INT NOT NULL,
    fecha_asignacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_detalle_venta_lote_cantidad CHECK (cantidad > 0),
    KEY idx_venta_lote_pedido (id_pedido),
    KEY idx_venta_lote_lote (id_lote),
    CONSTRAINT fk_venta_lote_pedido FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido) ON DELETE CASCADE,
    CONSTRAINT fk_venta_lote_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamentos(id_medicamento),
    CONSTRAINT fk_venta_lote_lote FOREIGN KEY (id_lote) REFERENCES lote_medicamento(id_lote)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Crea un lote inicial para el stock heredado, evitando perder trazabilidad.
INSERT INTO lote_medicamento (id_medicamento, numero_lote, fecha_vencimiento, stock_inicial, stock_actual, costo_unitario, estado, observacion)
SELECT m.id_medicamento,
       CONCAT('LEGACY-', COALESCE(m.codigo, m.id_medicamento)),
       COALESCE(m.fecha_vencimiento, DATE_ADD(CURDATE(), INTERVAL 365 DAY)),
       GREATEST(COALESCE(vs.stock, 0), 0),
       GREATEST(COALESCE(vs.stock, 0), 0),
       COALESCE(m.precio_compra, 0),
       CASE
           WHEN COALESCE(m.fecha_vencimiento, DATE_ADD(CURDATE(), INTERVAL 365 DAY)) < CURDATE() THEN 'vencido'
           WHEN COALESCE(vs.stock, 0) <= 0 THEN 'agotado'
           ELSE 'vigente'
       END,
       'Lote inicial generado durante la migración académica'
FROM medicamentos m
LEFT JOIN vw_stock_actual vs ON vs.id_medicamento = m.id_medicamento
WHERE NOT EXISTS (
    SELECT 1 FROM lote_medicamento lm WHERE lm.id_medicamento = m.id_medicamento
)
ON DUPLICATE KEY UPDATE numero_lote=numero_lote;

-- 4. Compras y proveedores
CREATE TABLE IF NOT EXISTS compra (
    id_compra INT AUTO_INCREMENT PRIMARY KEY,
    id_proveedor INT NOT NULL,
    id_usuario INT NOT NULL,
    numero_documento VARCHAR(40) NULL,
    fecha_compra DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    subtotal DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    igv DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    estado ENUM('registrada','recibida','anulada') NOT NULL DEFAULT 'recibida',
    observacion VARCHAR(250) NULL,
    KEY idx_compra_fecha (fecha_compra),
    CONSTRAINT fk_compra_proveedor FOREIGN KEY (id_proveedor) REFERENCES proveedores(id_proveedor),
    CONSTRAINT fk_compra_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS detalle_compra (
    id_detalle_compra INT AUTO_INCREMENT PRIMARY KEY,
    id_compra INT NOT NULL,
    id_medicamento INT NOT NULL,
    id_lote INT NULL,
    cantidad INT NOT NULL,
    costo_unitario DECIMAL(10,2) NOT NULL,
    subtotal DECIMAL(12,2) NOT NULL,
    CONSTRAINT chk_detalle_compra_cantidad CHECK (cantidad > 0),
    CONSTRAINT fk_detalle_compra_compra FOREIGN KEY (id_compra) REFERENCES compra(id_compra) ON DELETE CASCADE,
    CONSTRAINT fk_detalle_compra_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamentos(id_medicamento),
    CONSTRAINT fk_detalle_compra_lote FOREIGN KEY (id_lote) REFERENCES lote_medicamento(id_lote)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Recetas médicas
CREATE TABLE IF NOT EXISTS receta (
    id_receta INT AUTO_INCREMENT PRIMARY KEY,
    numero_receta VARCHAR(50) NOT NULL UNIQUE,
    id_cliente INT NULL,
    paciente VARCHAR(180) NOT NULL,
    medico VARCHAR(180) NOT NULL,
    cmp VARCHAR(30) NOT NULL,
    fecha_emision DATE NOT NULL,
    fecha_vencimiento DATE NULL,
    archivo_ruta VARCHAR(400) NULL,
    id_farmaceutico INT NULL,
    estado ENUM('pendiente','validada','rechazada','utilizada','vencida') NOT NULL DEFAULT 'pendiente',
    observacion VARCHAR(250) NULL,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_receta_cliente FOREIGN KEY (id_cliente) REFERENCES cliente(id_cliente),
    CONSTRAINT fk_receta_farmaceutico FOREIGN KEY (id_farmaceutico) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS receta_detalle (
    id_receta_detalle INT AUTO_INCREMENT PRIMARY KEY,
    id_receta INT NOT NULL,
    id_medicamento INT NOT NULL,
    cantidad_autorizada INT NOT NULL DEFAULT 1,
    cantidad_dispensada INT NOT NULL DEFAULT 0,
    indicacion VARCHAR(250) NULL,
    CONSTRAINT fk_receta_detalle_receta FOREIGN KEY (id_receta) REFERENCES receta(id_receta) ON DELETE CASCADE,
    CONSTRAINT fk_receta_detalle_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamentos(id_medicamento)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Auditoría
CREATE TABLE IF NOT EXISTS auditoria (
    id_auditoria BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NULL,
    usuario_nombre VARCHAR(80) NULL,
    modulo VARCHAR(80) NOT NULL,
    accion VARCHAR(80) NOT NULL,
    entidad VARCHAR(80) NULL,
    id_entidad VARCHAR(50) NULL,
    valor_anterior TEXT NULL,
    valor_nuevo TEXT NULL,
    detalle VARCHAR(500) NULL,
    equipo VARCHAR(120) NULL,
    fecha_evento DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_auditoria_fecha (fecha_evento),
    KEY idx_auditoria_modulo (modulo),
    CONSTRAINT fk_auditoria_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Apertura/cierre de caja
CREATE TABLE IF NOT EXISTS caja (
    id_caja INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario_apertura INT NOT NULL,
    id_usuario_cierre INT NULL,
    fecha_apertura DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre DATETIME NULL,
    monto_inicial DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    monto_efectivo DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    monto_tarjeta DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    monto_transferencia DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    monto_yape DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    monto_plin DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    egresos DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    monto_contado DECIMAL(12,2) NULL,
    diferencia DECIMAL(12,2) NULL,
    estado ENUM('abierta','cerrada') NOT NULL DEFAULT 'abierta',
    observacion VARCHAR(300) NULL,
    KEY idx_caja_estado (estado),
    CONSTRAINT fk_caja_usuario_apertura FOREIGN KEY (id_usuario_apertura) REFERENCES usuario(id_usuario),
    CONSTRAINT fk_caja_usuario_cierre FOREIGN KEY (id_usuario_cierre) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS movimiento_caja (
    id_movimiento_caja BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_caja INT NOT NULL,
    id_usuario INT NOT NULL,
    tipo ENUM('ingreso','egreso') NOT NULL,
    concepto VARCHAR(150) NOT NULL,
    metodo_pago ENUM('efectivo','tarjeta','transferencia','yape','plin') NOT NULL DEFAULT 'efectivo',
    monto DECIMAL(12,2) NOT NULL,
    referencia VARCHAR(100) NULL,
    fecha_movimiento DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_movimiento_caja FOREIGN KEY (id_caja) REFERENCES caja(id_caja) ON DELETE CASCADE,
    CONSTRAINT fk_movimiento_caja_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Devoluciones y anulaciones controladas
CREATE TABLE IF NOT EXISTS devolucion (
    id_devolucion INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    id_usuario INT NOT NULL,
    tipo ENUM('parcial','total','anulacion') NOT NULL DEFAULT 'anulacion',
    motivo VARCHAR(300) NOT NULL,
    monto_devuelto DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    fecha_devolucion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado ENUM('registrada','aprobada','rechazada') NOT NULL DEFAULT 'aprobada',
    CONSTRAINT fk_devolucion_pedido FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido),
    CONSTRAINT fk_devolucion_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS detalle_devolucion (
    id_detalle_devolucion INT AUTO_INCREMENT PRIMARY KEY,
    id_devolucion INT NOT NULL,
    id_medicamento INT NOT NULL,
    cantidad INT NOT NULL,
    monto DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    repone_stock TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT fk_detalle_devolucion FOREIGN KEY (id_devolucion) REFERENCES devolucion(id_devolucion) ON DELETE CASCADE,
    CONSTRAINT fk_detalle_devolucion_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamentos(id_medicamento)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Inventario físico
CREATE TABLE IF NOT EXISTS inventario_fisico (
    id_inventario INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    fecha_inicio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre DATETIME NULL,
    estado ENUM('abierto','cerrado','cancelado') NOT NULL DEFAULT 'abierto',
    observacion VARCHAR(300) NULL,
    CONSTRAINT fk_inventario_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS detalle_inventario (
    id_detalle_inventario BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_inventario INT NOT NULL,
    id_medicamento INT NOT NULL,
    stock_sistema INT NOT NULL,
    stock_fisico INT NOT NULL,
    diferencia INT NOT NULL,
    motivo VARCHAR(250) NULL,
    ajustado TINYINT(1) NOT NULL DEFAULT 0,
    CONSTRAINT fk_detalle_inventario FOREIGN KEY (id_inventario) REFERENCES inventario_fisico(id_inventario) ON DELETE CASCADE,
    CONSTRAINT fk_detalle_inventario_medicamento FOREIGN KEY (id_medicamento) REFERENCES medicamentos(id_medicamento)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Historial de copias de seguridad
CREATE TABLE IF NOT EXISTS backup_historial (
    id_backup INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NULL,
    archivo VARCHAR(500) NOT NULL,
    tamanio_bytes BIGINT NOT NULL DEFAULT 0,
    estado ENUM('correcto','fallido') NOT NULL,
    detalle VARCHAR(500) NULL,
    fecha_backup DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_backup_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Vistas para alertas, dashboard y rentabilidad
DROP VIEW IF EXISTS vw_lotes_alerta;
CREATE VIEW vw_lotes_alerta AS
SELECT lm.id_lote, lm.id_medicamento, m.codigo, m.nombre, lm.numero_lote,
       lm.fecha_vencimiento, lm.stock_actual, lm.estado,
       DATEDIFF(lm.fecha_vencimiento, CURDATE()) AS dias_para_vencer
FROM lote_medicamento lm
JOIN medicamentos m ON m.id_medicamento = lm.id_medicamento
WHERE lm.stock_actual > 0
  AND lm.estado IN ('vigente','vencido','bloqueado');

DROP VIEW IF EXISTS vw_reporte_rentabilidad;
CREATE VIEW vw_reporte_rentabilidad AS
SELECT DATE(bf.fecha_emision) AS fecha,
       SUM(bf.total_final) AS ventas,
       SUM(dp.cantidad * COALESCE(m.precio_compra,0)) AS costo,
       SUM(bf.total_final) - SUM(dp.cantidad * COALESCE(m.precio_compra,0)) AS ganancia_bruta
FROM boleta_factura bf
JOIN detalles_pedido dp ON dp.id_pedido = bf.id_pedido
JOIN medicamentos m ON m.id_medicamento = dp.id_medicamento
WHERE bf.estado_pago='pagado'
GROUP BY DATE(bf.fecha_emision);

-- 12. Normalización de roles existentes
UPDATE usuario SET rol='ROLE_VENDEDOR' WHERE rol IS NULL OR TRIM(rol)='';

SET FOREIGN_KEY_CHECKS = 1;

-- Fin de actualización
