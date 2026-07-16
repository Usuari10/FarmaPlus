package service;

import config.ConexionBD;
import model.*;
import util.DataStore;
import util.Permisos;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GestionService {

    public List<Proveedor> listarProveedores() {
        List<Proveedor> lista = new ArrayList<>();
        String sql = "SELECT * FROM proveedores WHERE estado='activo' ORDER BY nombre_proveedor";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Proveedor p = new Proveedor();
                p.setIdProveedor(rs.getInt("id_proveedor"));
                p.setNombre(rs.getString("nombre_proveedor"));
                p.setRuc(rs.getString("ruc"));
                p.setTelefono(rs.getString("telefono"));
                p.setCorreo(rs.getString("correo"));
                p.setDireccion(rs.getString("direccion"));
                p.setContacto(rs.getString("contacto"));
                p.setEstado(rs.getString("estado"));
                lista.add(p);
            }
        } catch (SQLException e) {
            throw new RuntimeException("No se pudieron cargar los proveedores. Ejecute el script de actualización.", e);
        } finally { ConexionBD.cerrar(cn); }
        return lista;
    }

    public int registrarProveedor(Proveedor proveedor) {
        Permisos.exigir(Permisos.puedeGestionarCompras(), "No tiene permisos para gestionar proveedores.");
        validarTexto(proveedor.getNombre(), "El nombre del proveedor es obligatorio.", 150);
        if (proveedor.getRuc() != null && !proveedor.getRuc().isBlank() && !proveedor.getRuc().matches("\\d{11}")) {
            throw new IllegalArgumentException("El RUC del proveedor debe tener 11 dígitos.");
        }
        String sql = "INSERT INTO proveedores(nombre_proveedor,ruc,telefono,correo,direccion,contacto,estado) VALUES(?,?,?,?,?,?,'activo')";
        Connection cn = ConexionBD.conectar();
        if (cn == null) throw new RuntimeException("No hay conexión con la base de datos.");
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, proveedor.getNombre().trim());
            setNullable(ps, 2, proveedor.getRuc());
            setNullable(ps, 3, proveedor.getTelefono());
            setNullable(ps, 4, proveedor.getCorreo());
            setNullable(ps, 5, proveedor.getDireccion());
            setNullable(ps, 6, proveedor.getContacto());
            ps.executeUpdate();
            int id = -1;
            try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) id = rs.getInt(1); }
            AuditoriaService.registrar("PROVEEDORES", "REGISTRAR", "proveedores", String.valueOf(id), proveedor.getNombre());
            return id;
        } catch (SQLException e) { throw new RuntimeException("No se pudo registrar el proveedor: " + e.getMessage(), e); }
        finally { ConexionBD.cerrar(cn); }
    }

    /**
     * Retorna el stock de lotes vigentes. Retorna -1 cuando el producto aún no tiene lotes registrados.
     */
    public int obtenerStockVigentePorLotes(int idMedicamento) {
        String sql = """
                SELECT COUNT(*) total_lotes,
                       COALESCE(SUM(CASE WHEN estado='vigente' AND fecha_vencimiento>=CURDATE() THEN stock_actual ELSE 0 END),0) stock_vigente
                  FROM lote_medicamento
                 WHERE id_medicamento=?
                """;
        Connection cn = ConexionBD.conectar();
        if (cn == null) return -1;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idMedicamento);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getInt("total_lotes") == 0) return -1;
                return rs.getInt("stock_vigente");
            }
        } catch (SQLException e) {
            return -1;
        } finally {
            ConexionBD.cerrar(cn);
        }
    }

    public List<LoteMedicamento> listarLotes(int dias) {
        List<LoteMedicamento> lista = new ArrayList<>();
        String sql = """
                SELECT lm.*, m.nombre medicamento, COALESCE(p.nombre_proveedor,'Sin proveedor') proveedor,
                       DATEDIFF(lm.fecha_vencimiento,CURDATE()) dias
                  FROM lote_medicamento lm
                  JOIN medicamentos m ON m.id_medicamento=lm.id_medicamento
                  LEFT JOIN proveedores p ON p.id_proveedor=lm.id_proveedor
                 WHERE (? < 0 OR DATEDIFF(lm.fecha_vencimiento,CURDATE()) <= ? OR lm.estado='bloqueado')
                 ORDER BY CASE WHEN lm.estado='bloqueado' THEN 0 ELSE 1 END, lm.fecha_vencimiento, m.nombre
                """;
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try {
            sincronizarEstadosLotes(cn);
        } catch (SQLException e) {
            throw new RuntimeException("No se pudieron sincronizar los estados de los lotes.", e);
        }
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, dias); ps.setInt(2, dias);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearLote(rs));
            }
        } catch (SQLException e) { throw new RuntimeException("No se pudieron cargar los lotes. Ejecute el script de actualización.", e); }
        finally { ConexionBD.cerrar(cn); }
        return lista;
    }

    private LoteMedicamento mapearLote(ResultSet rs) throws SQLException {
        LoteMedicamento l = new LoteMedicamento();
        l.setIdLote(rs.getInt("id_lote"));
        l.setIdMedicamento(rs.getInt("id_medicamento"));
        l.setIdProveedor(rs.getInt("id_proveedor"));
        l.setMedicamento(rs.getString("medicamento"));
        l.setProveedor(rs.getString("proveedor"));
        l.setNumeroLote(rs.getString("numero_lote"));
        Date fv = rs.getDate("fecha_vencimiento");
        if (fv != null) l.setFechaVencimiento(fv.toLocalDate());
        l.setStockInicial(rs.getInt("stock_inicial"));
        l.setStockActual(rs.getInt("stock_actual"));
        l.setCostoUnitario(rs.getBigDecimal("costo_unitario"));
        Timestamp fi = rs.getTimestamp("fecha_ingreso");
        if (fi != null) l.setFechaIngreso(fi.toLocalDateTime());
        l.setEstado(rs.getString("estado"));
        l.setObservacion(rs.getString("observacion"));
        l.setDiasParaVencer(rs.getLong("dias"));
        return l;
    }


    private void sincronizarEstadosLotes(Connection cn) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("""
                UPDATE lote_medicamento
                   SET estado='vencido'
                 WHERE stock_actual>0
                   AND fecha_vencimiento<CURDATE()
                   AND estado='vigente'
                """)) {
            ps.executeUpdate();
        }
        try (PreparedStatement ps = cn.prepareStatement("""
                UPDATE lote_medicamento
                   SET estado='agotado'
                 WHERE stock_actual<=0
                   AND estado='vigente'
                """)) {
            ps.executeUpdate();
        }
    }

    public boolean corregirFechaLote(int idLote, LocalDate nuevaFecha, String motivo) {
        Permisos.exigir(Permisos.puedeGestionarProductos(), "No tiene permisos para modificar lotes.");
        if (nuevaFecha == null) throw new IllegalArgumentException("La nueva fecha de vencimiento es obligatoria.");
        validarTexto(motivo, "El motivo de la corrección es obligatorio.", 250);

        Connection cn = ConexionBD.conectar();
        if (cn == null) throw new RuntimeException("No hay conexión con la base de datos.");
        try {
            cn.setAutoCommit(false);
            LoteMedicamento lote = obtenerLoteParaActualizar(cn, idLote);
            String nuevoEstado;
            if (lote.getStockActual() <= 0) {
                nuevoEstado = "agotado";
            } else if ("bloqueado".equalsIgnoreCase(lote.getEstado())) {
                nuevoEstado = "bloqueado";
            } else {
                nuevoEstado = nuevaFecha.isBefore(LocalDate.now()) ? "vencido" : "vigente";
            }

            try (PreparedStatement ps = cn.prepareStatement("""
                    UPDATE lote_medicamento
                       SET fecha_vencimiento=?, estado=?,
                           observacion=CONCAT_WS(' | ', NULLIF(observacion,''), ?)
                     WHERE id_lote=?
                    """)) {
                ps.setDate(1, Date.valueOf(nuevaFecha));
                ps.setString(2, nuevoEstado);
                ps.setString(3, "Fecha corregida: " + motivo.trim());
                ps.setInt(4, idLote);
                if (ps.executeUpdate() == 0) throw new SQLException("El lote no pudo actualizarse.");
            }
            actualizarVencimientoMedicamento(cn, lote.getIdMedicamento());
            cn.commit();
            AuditoriaService.registrar("LOTES", "CORREGIR_FECHA", "lote_medicamento", String.valueOf(idLote),
                    lote.getMedicamento() + " - " + lote.getNumeroLote() + ": " + lote.getFechaVencimiento() + " -> " + nuevaFecha
                            + " | Motivo: " + motivo.trim());
            return true;
        } catch (RuntimeException e) {
            rollbackSilencioso(cn);
            throw e;
        } catch (SQLException e) {
            rollbackSilencioso(cn);
            throw new RuntimeException("No se pudo corregir la fecha del lote: " + e.getMessage(), e);
        } finally {
            restaurarAutoCommit(cn);
            ConexionBD.cerrar(cn);
        }
    }

    public boolean bloquearLote(int idLote, String motivo) {
        Permisos.exigir(Permisos.puedeGestionarProductos(), "No tiene permisos para bloquear lotes.");
        validarTexto(motivo, "El motivo del bloqueo es obligatorio.", 250);

        Connection cn = ConexionBD.conectar();
        if (cn == null) throw new RuntimeException("No hay conexión con la base de datos.");
        try {
            cn.setAutoCommit(false);
            LoteMedicamento lote = obtenerLoteParaActualizar(cn, idLote);
            if (lote.getStockActual() <= 0) throw new IllegalStateException("El lote no tiene stock disponible para bloquear.");
            if ("bloqueado".equalsIgnoreCase(lote.getEstado())) throw new IllegalStateException("El lote ya se encuentra bloqueado.");

            try (PreparedStatement ps = cn.prepareStatement("""
                    UPDATE lote_medicamento
                       SET estado='bloqueado',
                           observacion=CONCAT_WS(' | ', NULLIF(observacion,''), ?)
                     WHERE id_lote=?
                    """)) {
                ps.setString(1, "Bloqueado: " + motivo.trim());
                ps.setInt(2, idLote);
                if (ps.executeUpdate() == 0) throw new SQLException("El lote no pudo bloquearse.");
            }
            actualizarVencimientoMedicamento(cn, lote.getIdMedicamento());
            cn.commit();
            AuditoriaService.registrar("LOTES", "BLOQUEAR", "lote_medicamento", String.valueOf(idLote),
                    lote.getMedicamento() + " - " + lote.getNumeroLote() + " | Stock: " + lote.getStockActual()
                            + " | Motivo: " + motivo.trim());
            return true;
        } catch (RuntimeException e) {
            rollbackSilencioso(cn);
            throw e;
        } catch (SQLException e) {
            rollbackSilencioso(cn);
            throw new RuntimeException("No se pudo bloquear el lote: " + e.getMessage(), e);
        } finally {
            restaurarAutoCommit(cn);
            ConexionBD.cerrar(cn);
        }
    }

    public int darBajaLote(int idLote, String motivo) {
        Permisos.exigir(Permisos.puedeGestionarProductos(), "No tiene permisos para dar de baja lotes.");
        validarTexto(motivo, "El motivo de la baja es obligatorio.", 250);

        Connection cn = ConexionBD.conectar();
        if (cn == null) throw new RuntimeException("No hay conexión con la base de datos.");
        try {
            cn.setAutoCommit(false);
            LoteMedicamento lote = obtenerLoteParaActualizar(cn, idLote);
            int cantidadRetirada = lote.getStockActual();
            if (cantidadRetirada <= 0) throw new IllegalStateException("El lote no tiene unidades para retirar.");

            String estadoFinal = lote.getFechaVencimiento() != null && lote.getFechaVencimiento().isBefore(LocalDate.now())
                    ? "vencido" : "agotado";
            try (PreparedStatement ps = cn.prepareStatement("""
                    UPDATE lote_medicamento
                       SET stock_actual=0, estado=?,
                           observacion=CONCAT_WS(' | ', NULLIF(observacion,''), ?)
                     WHERE id_lote=?
                    """)) {
                ps.setString(1, estadoFinal);
                ps.setString(2, "Baja de " + cantidadRetirada + " unidad(es): " + motivo.trim());
                ps.setInt(3, idLote);
                if (ps.executeUpdate() == 0) throw new SQLException("El lote no pudo darse de baja.");
            }

            try (PreparedStatement ps = cn.prepareStatement("""
                    INSERT INTO movimientos_stock
                    (id_medicamento,id_proveedor,id_usuario,tipo_movimiento,cantidad,precio_unitario,observacion)
                    VALUES(?,?,?,'salida',?,?,?)
                    """)) {
                ps.setInt(1, lote.getIdMedicamento());
                if (lote.getIdProveedor() > 0) ps.setInt(2, lote.getIdProveedor()); else ps.setNull(2, Types.INTEGER);
                ps.setInt(3, DataStore.getInstance().getIdUsuarioActual());
                ps.setInt(4, cantidadRetirada);
                ps.setBigDecimal(5, lote.getCostoUnitario() == null ? BigDecimal.ZERO : lote.getCostoUnitario());
                ps.setString(6, "Baja de lote " + lote.getNumeroLote() + ": " + motivo.trim());
                ps.executeUpdate();
            }

            actualizarVencimientoMedicamento(cn, lote.getIdMedicamento());
            cn.commit();
            AuditoriaService.registrar("LOTES", "DAR_BAJA", "lote_medicamento", String.valueOf(idLote),
                    lote.getMedicamento() + " - " + lote.getNumeroLote() + " | Unidades retiradas: " + cantidadRetirada
                            + " | Motivo: " + motivo.trim());
            return cantidadRetirada;
        } catch (RuntimeException e) {
            rollbackSilencioso(cn);
            throw e;
        } catch (SQLException e) {
            rollbackSilencioso(cn);
            throw new RuntimeException("No se pudo dar de baja el lote: " + e.getMessage(), e);
        } finally {
            restaurarAutoCommit(cn);
            ConexionBD.cerrar(cn);
        }
    }

    public boolean reactivarLote(int idLote, String motivo) {
        Permisos.exigir(Permisos.puedeGestionarProductos(), "No tiene permisos para reactivar lotes.");
        validarTexto(motivo, "El motivo de la reactivación es obligatorio.", 250);

        Connection cn = ConexionBD.conectar();
        if (cn == null) throw new RuntimeException("No hay conexión con la base de datos.");
        try {
            cn.setAutoCommit(false);
            LoteMedicamento lote = obtenerLoteParaActualizar(cn, idLote);
            if (!"bloqueado".equalsIgnoreCase(lote.getEstado())) throw new IllegalStateException("Solo se pueden reactivar lotes bloqueados.");
            if (lote.getStockActual() <= 0) throw new IllegalStateException("El lote no tiene stock para reactivar.");
            if (lote.getFechaVencimiento() == null || lote.getFechaVencimiento().isBefore(LocalDate.now())) {
                throw new IllegalStateException("No se puede reactivar un lote vencido. Corrija la fecha solo si fue registrada por error.");
            }

            try (PreparedStatement ps = cn.prepareStatement("""
                    UPDATE lote_medicamento
                       SET estado='vigente',
                           observacion=CONCAT_WS(' | ', NULLIF(observacion,''), ?)
                     WHERE id_lote=?
                    """)) {
                ps.setString(1, "Reactivado: " + motivo.trim());
                ps.setInt(2, idLote);
                if (ps.executeUpdate() == 0) throw new SQLException("El lote no pudo reactivarse.");
            }
            actualizarVencimientoMedicamento(cn, lote.getIdMedicamento());
            cn.commit();
            AuditoriaService.registrar("LOTES", "REACTIVAR", "lote_medicamento", String.valueOf(idLote),
                    lote.getMedicamento() + " - " + lote.getNumeroLote() + " | Motivo: " + motivo.trim());
            return true;
        } catch (RuntimeException e) {
            rollbackSilencioso(cn);
            throw e;
        } catch (SQLException e) {
            rollbackSilencioso(cn);
            throw new RuntimeException("No se pudo reactivar el lote: " + e.getMessage(), e);
        } finally {
            restaurarAutoCommit(cn);
            ConexionBD.cerrar(cn);
        }
    }

    private LoteMedicamento obtenerLoteParaActualizar(Connection cn, int idLote) throws SQLException {
        String sql = """
                SELECT lm.*, m.nombre medicamento, COALESCE(p.nombre_proveedor,'Sin proveedor') proveedor,
                       DATEDIFF(lm.fecha_vencimiento,CURDATE()) dias
                  FROM lote_medicamento lm
                  JOIN medicamentos m ON m.id_medicamento=lm.id_medicamento
                  LEFT JOIN proveedores p ON p.id_proveedor=lm.id_proveedor
                 WHERE lm.id_lote=?
                 FOR UPDATE
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idLote);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("El lote seleccionado ya no existe.");
                return mapearLote(rs);
            }
        }
    }

    private void actualizarVencimientoMedicamento(Connection cn, int idMedicamento) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("""
                UPDATE medicamentos
                   SET fecha_vencimiento=(
                       SELECT MIN(fecha_vencimiento)
                         FROM lote_medicamento
                        WHERE id_medicamento=?
                          AND stock_actual>0
                          AND estado='vigente'
                          AND fecha_vencimiento>=CURDATE()
                   )
                 WHERE id_medicamento=?
                """)) {
            ps.setInt(1, idMedicamento);
            ps.setInt(2, idMedicamento);
            ps.executeUpdate();
        }
    }

    private static void rollbackSilencioso(Connection cn) {
        if (cn == null) return;
        try { cn.rollback(); } catch (SQLException ignored) { }
    }

    private static void restaurarAutoCommit(Connection cn) {
        if (cn == null) return;
        try { cn.setAutoCommit(true); } catch (SQLException ignored) { }
    }

    public int registrarCompra(Proveedor proveedor, Producto producto, String numeroDocumento,
                               String numeroLote, LocalDate vencimiento, int cantidad, BigDecimal costo) {
        Permisos.exigir(Permisos.puedeGestionarCompras(), "No tiene permisos para registrar compras.");
        if (proveedor == null || producto == null) throw new IllegalArgumentException("Seleccione proveedor y producto.");
        validarTexto(numeroLote, "El número de lote es obligatorio.", 60);
        if (vencimiento == null || !vencimiento.isAfter(LocalDate.now())) throw new IllegalArgumentException("La fecha de vencimiento debe ser futura.");
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        if (costo == null || costo.signum() < 0) throw new IllegalArgumentException("El costo no puede ser negativo.");

        Connection cn = ConexionBD.conectar();
        if (cn == null) throw new RuntimeException("No hay conexión con la base de datos.");
        try {
            cn.setAutoCommit(false);
            BigDecimal subtotal = costo.multiply(BigDecimal.valueOf(cantidad)).setScale(2, RoundingMode.HALF_UP);
            int idCompra;
            String compraSql = "INSERT INTO compra(id_proveedor,id_usuario,numero_documento,subtotal,igv,total,estado) VALUES(?,?,?,?,0,?,'recibida')";
            try (PreparedStatement ps = cn.prepareStatement(compraSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, proveedor.getIdProveedor());
                ps.setInt(2, DataStore.getInstance().getIdUsuarioActual());
                setNullable(ps, 3, numeroDocumento);
                ps.setBigDecimal(4, subtotal);
                ps.setBigDecimal(5, subtotal);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (!rs.next()) throw new SQLException("No se obtuvo el ID de compra"); idCompra = rs.getInt(1); }
            }

            int idLote;
            String loteSql = """
                    INSERT INTO lote_medicamento(id_medicamento,id_proveedor,numero_lote,fecha_vencimiento,
                    stock_inicial,stock_actual,costo_unitario,estado) VALUES(?,?,?,?,?,?,?,'vigente')
                    ON DUPLICATE KEY UPDATE stock_actual=stock_actual+VALUES(stock_actual),
                    stock_inicial=stock_inicial+VALUES(stock_inicial), costo_unitario=VALUES(costo_unitario),
                    fecha_vencimiento=VALUES(fecha_vencimiento), id_lote=LAST_INSERT_ID(id_lote)
                    """;
            try (PreparedStatement ps = cn.prepareStatement(loteSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, producto.getIdMedicamento()); ps.setInt(2, proveedor.getIdProveedor());
                ps.setString(3, numeroLote.trim()); ps.setDate(4, Date.valueOf(vencimiento));
                ps.setInt(5, cantidad); ps.setInt(6, cantidad); ps.setBigDecimal(7, costo);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (!rs.next()) throw new SQLException("No se obtuvo el ID de lote"); idLote = rs.getInt(1); }
            }

            try (PreparedStatement ps = cn.prepareStatement("INSERT INTO detalle_compra(id_compra,id_medicamento,id_lote,cantidad,costo_unitario,subtotal) VALUES(?,?,?,?,?,?)")) {
                ps.setInt(1, idCompra); ps.setInt(2, producto.getIdMedicamento()); ps.setInt(3, idLote);
                ps.setInt(4, cantidad); ps.setBigDecimal(5, costo); ps.setBigDecimal(6, subtotal); ps.executeUpdate();
            }
            try (PreparedStatement ps = cn.prepareStatement("INSERT INTO movimientos_stock(id_medicamento,id_proveedor,id_usuario,tipo_movimiento,cantidad,precio_unitario,observacion) VALUES(?,?,?,'entrada',?,?,?)")) {
                ps.setInt(1, producto.getIdMedicamento()); ps.setInt(2, proveedor.getIdProveedor());
                ps.setInt(3, DataStore.getInstance().getIdUsuarioActual()); ps.setInt(4, cantidad); ps.setBigDecimal(5, costo);
                ps.setString(6, "Compra " + valor(numeroDocumento, "sin documento") + " - lote " + numeroLote); ps.executeUpdate();
            }
            try (PreparedStatement ps = cn.prepareStatement("""
                    UPDATE medicamentos
                       SET precio_compra=?,
                           fecha_vencimiento=(SELECT MIN(lm.fecha_vencimiento)
                                                FROM lote_medicamento lm
                                               WHERE lm.id_medicamento=medicamentos.id_medicamento
                                                 AND lm.stock_actual>0
                                                 AND lm.fecha_vencimiento>=CURDATE()
                                                 AND lm.estado='vigente')
                     WHERE id_medicamento=?
                    """)) {
                ps.setBigDecimal(1, costo);
                ps.setInt(2, producto.getIdMedicamento());
                ps.executeUpdate();
            }
            cn.commit();
            AuditoriaService.registrar("COMPRAS", "REGISTRAR", "compra", String.valueOf(idCompra), producto.getNombre()+" x "+cantidad+", lote "+numeroLote);
            return idCompra;
        } catch (SQLException e) {
            try { cn.rollback(); } catch (SQLException ignored) { }
            throw new RuntimeException("No se pudo registrar la compra: " + e.getMessage(), e);
        } finally {
            try { cn.setAutoCommit(true); } catch (SQLException ignored) { }
            ConexionBD.cerrar(cn);
        }
    }

    public int registrarReceta(Receta receta) {
        if (receta == null) throw new IllegalArgumentException("La receta es obligatoria.");
        validarTexto(receta.getNumeroReceta(), "El número de receta es obligatorio.", 50);
        validarTexto(receta.getPaciente(), "El paciente es obligatorio.", 180);
        validarTexto(receta.getMedico(), "El médico es obligatorio.", 180);
        validarTexto(receta.getCmp(), "El CMP es obligatorio.", 30);
        if (receta.getIdMedicamento() <= 0) throw new IllegalArgumentException("Seleccione un medicamento.");
        if (receta.getCantidadAutorizada() <= 0) throw new IllegalArgumentException("La cantidad autorizada debe ser positiva.");
        Connection cn = ConexionBD.conectar();
        if (cn == null) throw new RuntimeException("No hay conexión con la base de datos.");
        try {
            cn.setAutoCommit(false);
            int id;
            try (PreparedStatement ps = cn.prepareStatement("INSERT INTO receta(numero_receta,paciente,medico,cmp,fecha_emision,fecha_vencimiento,estado,observacion) VALUES(?,?,?,?,?,?,'pendiente',?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, receta.getNumeroReceta().trim()); ps.setString(2, receta.getPaciente().trim());
                ps.setString(3, receta.getMedico().trim()); ps.setString(4, receta.getCmp().trim());
                ps.setDate(5, Date.valueOf(receta.getFechaEmision() == null ? LocalDate.now() : receta.getFechaEmision()));
                if (receta.getFechaVencimiento() == null) ps.setNull(6, Types.DATE); else ps.setDate(6, Date.valueOf(receta.getFechaVencimiento()));
                setNullable(ps, 7, receta.getObservacion()); ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (!rs.next()) throw new SQLException("No se obtuvo ID de receta"); id=rs.getInt(1); }
            }
            try (PreparedStatement ps = cn.prepareStatement("INSERT INTO receta_detalle(id_receta,id_medicamento,cantidad_autorizada) VALUES(?,?,?)")) {
                ps.setInt(1,id); ps.setInt(2,receta.getIdMedicamento()); ps.setInt(3,receta.getCantidadAutorizada()); ps.executeUpdate();
            }
            cn.commit();
            AuditoriaService.registrar("RECETAS", "REGISTRAR", "receta", String.valueOf(id), receta.getNumeroReceta());
            return id;
        } catch (SQLException e) {
            try { cn.rollback(); } catch (SQLException ignored) { }
            throw new RuntimeException("No se pudo registrar la receta: " + e.getMessage(), e);
        } finally { try { cn.setAutoCommit(true); } catch (SQLException ignored) { } ConexionBD.cerrar(cn); }
    }

    public boolean validarReceta(int idReceta) {
        Permisos.exigir(Permisos.puedeValidarRecetas(), "Solo un administrador o farmacéutico puede validar recetas.");
        String sql = "UPDATE receta SET estado='validada', id_farmaceutico=? WHERE id_receta=? AND estado='pendiente'";
        Connection cn=ConexionBD.conectar(); if(cn==null) return false;
        try(PreparedStatement ps=cn.prepareStatement(sql)){ ps.setInt(1,DataStore.getInstance().getIdUsuarioActual()); ps.setInt(2,idReceta); boolean ok=ps.executeUpdate()>0; if(ok) AuditoriaService.registrar("RECETAS","VALIDAR","receta",String.valueOf(idReceta),"Receta validada"); return ok; }
        catch(SQLException e){throw new RuntimeException("No se pudo validar la receta: "+e.getMessage(),e);} finally{ConexionBD.cerrar(cn);}
    }

    public List<Receta> listarRecetas() {
        List<Receta> lista=new ArrayList<>();
        String sql="""
                SELECT r.*, rd.id_medicamento, rd.cantidad_autorizada, m.nombre medicamento
                FROM receta r JOIN receta_detalle rd ON rd.id_receta=r.id_receta
                JOIN medicamentos m ON m.id_medicamento=rd.id_medicamento
                ORDER BY r.fecha_registro DESC LIMIT 200
                """;
        Connection cn=ConexionBD.conectar(); if(cn==null)return lista;
        try(PreparedStatement ps=cn.prepareStatement(sql);ResultSet rs=ps.executeQuery()){
            while(rs.next()){
                Receta r=new Receta(); r.setIdReceta(rs.getInt("id_receta")); r.setNumeroReceta(rs.getString("numero_receta"));
                r.setPaciente(rs.getString("paciente")); r.setMedico(rs.getString("medico")); r.setCmp(rs.getString("cmp"));
                Date fe=rs.getDate("fecha_emision"); if(fe!=null)r.setFechaEmision(fe.toLocalDate()); Date fv=rs.getDate("fecha_vencimiento"); if(fv!=null)r.setFechaVencimiento(fv.toLocalDate());
                r.setIdMedicamento(rs.getInt("id_medicamento")); r.setMedicamento(rs.getString("medicamento")); r.setCantidadAutorizada(rs.getInt("cantidad_autorizada"));
                r.setEstado(rs.getString("estado")); r.setObservacion(rs.getString("observacion")); Timestamp fr=rs.getTimestamp("fecha_registro"); if(fr!=null)r.setFechaRegistro(fr.toLocalDateTime()); lista.add(r);
            }
        }catch(SQLException e){throw new RuntimeException("No se pudieron cargar las recetas.",e);}finally{ConexionBD.cerrar(cn);}return lista;
    }

    public boolean recetaValidaPara(String numero, int idMedicamento, int cantidad) {
        if(numero==null||numero.isBlank()) return false;
        String sql="""
                SELECT COUNT(*) FROM receta r JOIN receta_detalle rd ON rd.id_receta=r.id_receta
                WHERE r.numero_receta=? AND r.estado='validada' AND rd.id_medicamento=?
                AND (r.fecha_vencimiento IS NULL OR r.fecha_vencimiento>=CURDATE())
                AND (rd.cantidad_autorizada-rd.cantidad_dispensada)>=?
                """;
        Connection cn=ConexionBD.conectar(); if(cn==null)return false;
        try(PreparedStatement ps=cn.prepareStatement(sql)){ps.setString(1,numero.trim());ps.setInt(2,idMedicamento);ps.setInt(3,cantidad);try(ResultSet rs=ps.executeQuery()){return rs.next()&&rs.getInt(1)>0;}}
        catch(SQLException e){return false;}finally{ConexionBD.cerrar(cn);}
    }

    public void consumirReceta(String numero, int idMedicamento, int cantidad) {
        if (numero == null || numero.isBlank() || cantidad <= 0) return;
        Connection cn = ConexionBD.conectar();
        if (cn == null) return;
        try {
            cn.setAutoCommit(false);
            int idReceta = 0;
            try (PreparedStatement ps = cn.prepareStatement("SELECT r.id_receta FROM receta r JOIN receta_detalle rd ON rd.id_receta=r.id_receta WHERE r.numero_receta=? AND r.estado='validada' AND rd.id_medicamento=? FOR UPDATE")) {
                ps.setString(1, numero.trim()); ps.setInt(2, idMedicamento);
                try (ResultSet rs = ps.executeQuery()) { if (rs.next()) idReceta = rs.getInt(1); }
            }
            if (idReceta > 0) {
                try (PreparedStatement ps = cn.prepareStatement("UPDATE receta_detalle SET cantidad_dispensada=cantidad_dispensada+? WHERE id_receta=? AND id_medicamento=?")) {
                    ps.setInt(1, cantidad); ps.setInt(2, idReceta); ps.setInt(3, idMedicamento); ps.executeUpdate();
                }
                try (PreparedStatement ps = cn.prepareStatement("UPDATE receta r SET estado='utilizada' WHERE r.id_receta=? AND NOT EXISTS (SELECT 1 FROM receta_detalle rd WHERE rd.id_receta=r.id_receta AND rd.cantidad_dispensada<rd.cantidad_autorizada)")) {
                    ps.setInt(1, idReceta); ps.executeUpdate();
                }
                cn.commit();
                AuditoriaService.registrar("RECETAS", "DISPENSAR", "receta", String.valueOf(idReceta), "Medicamento " + idMedicamento + " x " + cantidad);
            } else cn.rollback();
        } catch (SQLException e) {
            try { cn.rollback(); } catch (SQLException ignored) { }
        } finally {
            try { cn.setAutoCommit(true); } catch (SQLException ignored) { }
            ConexionBD.cerrar(cn);
        }
    }

    public int ajustarInventario(Producto producto, int stockFisico, String motivo) {
        Permisos.exigir(Permisos.puedeGestionarProductos(), "No tiene permisos para ajustar el inventario.");
        if(producto==null)throw new IllegalArgumentException("Seleccione un producto."); if(stockFisico<0)throw new IllegalArgumentException("El stock físico no puede ser negativo.");
        int diferencia=stockFisico-producto.getStock(); if(diferencia==0)throw new IllegalArgumentException("No existe diferencia para ajustar.");
        Connection cn=ConexionBD.conectar(); if(cn==null)throw new RuntimeException("No hay conexión.");
        try{cn.setAutoCommit(false);int id;
            try(PreparedStatement ps=cn.prepareStatement("INSERT INTO inventario_fisico(id_usuario,fecha_cierre,estado,observacion) VALUES(?,NOW(),'cerrado',?)",Statement.RETURN_GENERATED_KEYS)){ps.setInt(1,DataStore.getInstance().getIdUsuarioActual());setNullable(ps,2,motivo);ps.executeUpdate();try(ResultSet rs=ps.getGeneratedKeys()){if(!rs.next())throw new SQLException("Sin ID");id=rs.getInt(1);}}
            try(PreparedStatement ps=cn.prepareStatement("INSERT INTO detalle_inventario(id_inventario,id_medicamento,stock_sistema,stock_fisico,diferencia,motivo,ajustado) VALUES(?,?,?,?,?,?,1)")){ps.setInt(1,id);ps.setInt(2,producto.getIdMedicamento());ps.setInt(3,producto.getStock());ps.setInt(4,stockFisico);ps.setInt(5,diferencia);setNullable(ps,6,motivo);ps.executeUpdate();}
            String tipoMovimiento = diferencia > 0 ? "ajuste" : "salida";
            ajustarLotesPorInventario(cn, producto, diferencia);
            try(PreparedStatement ps=cn.prepareStatement("INSERT INTO movimientos_stock(id_medicamento,id_usuario,tipo_movimiento,cantidad,observacion) VALUES(?,?,?,?,?)")){ps.setInt(1,producto.getIdMedicamento());ps.setInt(2,DataStore.getInstance().getIdUsuarioActual());ps.setString(3,tipoMovimiento);ps.setInt(4,Math.abs(diferencia));ps.setString(5,"Inventario físico: "+valor(motivo,"sin observación"));ps.executeUpdate();}
            cn.commit();AuditoriaService.registrar("INVENTARIO","AJUSTAR","medicamentos",String.valueOf(producto.getIdMedicamento()),"Stock "+producto.getStock()+" -> "+stockFisico);return id;
        }catch(SQLException e){try{cn.rollback();}catch(SQLException ignored){}throw new RuntimeException("No se pudo ajustar el inventario: "+e.getMessage(),e);}finally{try{cn.setAutoCommit(true);}catch(SQLException ignored){}ConexionBD.cerrar(cn);}
    }

    private void ajustarLotesPorInventario(Connection cn, Producto producto, int diferencia) throws SQLException {
        if (diferencia > 0) {
            LocalDate vencimiento = producto.getFechaVencimiento();
            if (vencimiento == null || vencimiento.isBefore(LocalDate.now())) {
                vencimiento = LocalDate.now().plusYears(1);
            }
            String numeroLote = "AJUSTE-" + valor(producto.getCodigo(), String.valueOf(producto.getIdMedicamento()));
            try (PreparedStatement ps = cn.prepareStatement("""
                    INSERT INTO lote_medicamento(id_medicamento,numero_lote,fecha_vencimiento,stock_inicial,stock_actual,costo_unitario,estado,observacion)
                    VALUES(?,?,?,?,?,?,'vigente','Ajuste positivo de inventario físico')
                    ON DUPLICATE KEY UPDATE stock_inicial=stock_inicial+VALUES(stock_inicial),
                    stock_actual=stock_actual+VALUES(stock_actual),
                    fecha_vencimiento=VALUES(fecha_vencimiento), estado='vigente'
                    """)) {
                ps.setInt(1, producto.getIdMedicamento());
                ps.setString(2, numeroLote);
                ps.setDate(3, Date.valueOf(vencimiento));
                ps.setInt(4, diferencia);
                ps.setInt(5, diferencia);
                ps.setBigDecimal(6, producto.getPrecioCompra() == null ? BigDecimal.ZERO : producto.getPrecioCompra());
                ps.executeUpdate();
            }
            return;
        }

        int pendiente = Math.abs(diferencia);
        List<int[]> lotes = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement("""
                SELECT id_lote,stock_actual FROM lote_medicamento
                WHERE id_medicamento=? AND stock_actual>0
                ORDER BY CASE WHEN fecha_vencimiento>=CURDATE() THEN 0 ELSE 1 END,
                         fecha_vencimiento,id_lote FOR UPDATE
                """)) {
            ps.setInt(1, producto.getIdMedicamento());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lotes.add(new int[]{rs.getInt(1), rs.getInt(2)});
            }
        }
        int disponible = lotes.stream().mapToInt(l -> l[1]).sum();
        if (disponible < pendiente) {
            throw new SQLException("Los lotes solo registran " + disponible + " unidades; no se puede aplicar el ajuste.");
        }
        for (int[] lote : lotes) {
            if (pendiente == 0) break;
            int retirar = Math.min(pendiente, lote[1]);
            int nuevoStock = lote[1] - retirar;
            try (PreparedStatement ps = cn.prepareStatement(
                    "UPDATE lote_medicamento SET stock_actual=?,estado=? WHERE id_lote=?")) {
                ps.setInt(1, nuevoStock);
                ps.setString(2, nuevoStock == 0 ? "agotado" : "vigente");
                ps.setInt(3, lote[0]);
                ps.executeUpdate();
            }
            pendiente -= retirar;
        }
    }

    public CajaSesion obtenerCajaAbierta() {
        String sql="""
                SELECT c.*, COALESCE((SELECT SUM(monto) FROM movimiento_caja mc WHERE mc.id_caja=c.id_caja AND mc.tipo='ingreso'),0) ingresos,
                COALESCE((SELECT SUM(monto) FROM movimiento_caja mc WHERE mc.id_caja=c.id_caja AND mc.tipo='egreso'),0) total_egresos
                FROM caja c WHERE c.estado='abierta' ORDER BY c.id_caja DESC LIMIT 1
                """;
        Connection cn=ConexionBD.conectar();if(cn==null)return null;try(PreparedStatement ps=cn.prepareStatement(sql);ResultSet rs=ps.executeQuery()){if(rs.next()){CajaSesion c=new CajaSesion();c.setIdCaja(rs.getInt("id_caja"));c.setIdUsuarioApertura(rs.getInt("id_usuario_apertura"));Timestamp t=rs.getTimestamp("fecha_apertura");if(t!=null)c.setFechaApertura(t.toLocalDateTime());c.setMontoInicial(rs.getBigDecimal("monto_inicial"));c.setVentas(rs.getBigDecimal("ingresos"));c.setEgresos(rs.getBigDecimal("total_egresos"));c.setEstado(rs.getString("estado"));return c;}}catch(SQLException e){return null;}finally{ConexionBD.cerrar(cn);}return null;
    }

    public int abrirCaja(BigDecimal montoInicial) {
        Permisos.exigir(Permisos.puedeUsarCaja(), "No tiene permisos para abrir caja.");
        if(obtenerCajaAbierta()!=null)throw new IllegalStateException("Ya existe una caja abierta."); if(montoInicial==null||montoInicial.signum()<0)throw new IllegalArgumentException("Monto inicial inválido.");
        Connection cn=ConexionBD.conectar();if(cn==null)throw new RuntimeException("No hay conexión.");try(PreparedStatement ps=cn.prepareStatement("INSERT INTO caja(id_usuario_apertura,monto_inicial,estado) VALUES(?,?,'abierta')",Statement.RETURN_GENERATED_KEYS)){ps.setInt(1,DataStore.getInstance().getIdUsuarioActual());ps.setBigDecimal(2,montoInicial);ps.executeUpdate();try(ResultSet rs=ps.getGeneratedKeys()){int id=rs.next()?rs.getInt(1):-1;AuditoriaService.registrar("CAJA","ABRIR","caja",String.valueOf(id),"Monto inicial S/ "+montoInicial);return id;}}catch(SQLException e){throw new RuntimeException("No se pudo abrir caja: "+e.getMessage(),e);}finally{ConexionBD.cerrar(cn);}
    }

    public boolean cerrarCaja(BigDecimal montoContado, String observacion) {
        Permisos.exigir(Permisos.puedeUsarCaja(), "No tiene permisos para cerrar caja.");
        CajaSesion caja=obtenerCajaAbierta();if(caja==null)throw new IllegalStateException("No existe una caja abierta.");if(montoContado==null||montoContado.signum()<0)throw new IllegalArgumentException("Monto contado inválido.");
        BigDecimal esperado=caja.getMontoInicial().add(caja.getVentas()).subtract(caja.getEgresos());BigDecimal diferencia=montoContado.subtract(esperado);
        String sql="UPDATE caja SET fecha_cierre=NOW(),id_usuario_cierre=?,monto_contado=?,diferencia=?,egresos=?,estado='cerrada',observacion=? WHERE id_caja=? AND estado='abierta'";
        Connection cn=ConexionBD.conectar();if(cn==null)return false;try(PreparedStatement ps=cn.prepareStatement(sql)){ps.setInt(1,DataStore.getInstance().getIdUsuarioActual());ps.setBigDecimal(2,montoContado);ps.setBigDecimal(3,diferencia);ps.setBigDecimal(4,caja.getEgresos());setNullable(ps,5,observacion);ps.setInt(6,caja.getIdCaja());boolean ok=ps.executeUpdate()>0;if(ok)AuditoriaService.registrar("CAJA","CERRAR","caja",String.valueOf(caja.getIdCaja()),"Diferencia S/ "+diferencia);return ok;}catch(SQLException e){throw new RuntimeException("No se pudo cerrar caja: "+e.getMessage(),e);}finally{ConexionBD.cerrar(cn);}
    }

    public void registrarMovimientoCajaVenta(Connection cn, Venta venta) throws SQLException {
        String q="SELECT id_caja FROM caja WHERE estado='abierta' ORDER BY id_caja DESC LIMIT 1";int idCaja=0;try(PreparedStatement ps=cn.prepareStatement(q);ResultSet rs=ps.executeQuery()){if(rs.next())idCaja=rs.getInt(1);}if(idCaja==0)return;
        String metodo=normalizarMetodo(venta.getMetodoPago());
        try(PreparedStatement ps=cn.prepareStatement("INSERT INTO movimiento_caja(id_caja,id_usuario,tipo,concepto,metodo_pago,monto,referencia) VALUES(?,?,'ingreso','Venta FarmaPlus',?,?,?)")){ps.setInt(1,idCaja);ps.setInt(2,venta.getIdUsuario());ps.setString(3,metodo);ps.setBigDecimal(4,venta.getTotalFinal());setNullable(ps,5,venta.getReferencia());ps.executeUpdate();}
    }

    public File crearBackup(File destino) {
        Permisos.exigir(Permisos.puedeGestionarBackups(), "Solo el administrador puede crear copias de seguridad.");
        if(destino==null)throw new IllegalArgumentException("Seleccione un archivo de destino.");
        try {
            File parent=destino.getParentFile();if(parent!=null)Files.createDirectories(parent.toPath());
            List<String> comando=List.of("C:\\xampp\\mysql\\bin\\mysqldump.exe","-h","127.0.0.1","-P","3306","-u","root","--routines","--triggers","farmacia_final");
            ProcessBuilder pb=new ProcessBuilder(comando);
            pb.redirectOutput(destino);
            Process proceso=pb.start();
            String error=new String(proceso.getErrorStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            int exit=proceso.waitFor();
            boolean ok=exit==0&&destino.exists()&&destino.length()>0;
            String detalle=ok?"Respaldo generado":("mysqldump finalizó con código "+exit+(error.isBlank()?"":" - "+error));
            registrarBackup(destino,ok,detalle);
            if(!ok)throw new RuntimeException(detalle);
            AuditoriaService.registrar("BACKUP","CREAR","backup_historial",destino.getName(),destino.getAbsolutePath());return destino;
        } catch (Exception e) { registrarBackup(destino,false,e.getMessage()); throw new RuntimeException("Error al crear respaldo: "+e.getMessage(),e); }
    }

    public File restaurarBackup(File archivo) {
        Permisos.exigir(Permisos.puedeGestionarBackups(), "Solo el administrador puede restaurar copias de seguridad.");
        if (archivo == null || !archivo.isFile()) throw new IllegalArgumentException("Seleccione un archivo SQL válido.");
        try {
            List<String> comando = List.of("C:\\xampp\\mysql\\bin\\mysql.exe", "-h", "127.0.0.1", "-P", "3306", "-u", "root", "farmacia_final");
            ProcessBuilder pb = new ProcessBuilder(comando);
            pb.redirectInput(archivo);
            Process proceso = pb.start();
            String error = new String(proceso.getErrorStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            int exit = proceso.waitFor();
            if (exit != 0) throw new RuntimeException("mysql finalizó con código " + exit + (error.isBlank() ? "" : " - " + error));
            AuditoriaService.registrar("BACKUP", "RESTAURAR", "backup_historial", archivo.getName(), archivo.getAbsolutePath());
            return archivo;
        } catch (Exception e) {
            throw new RuntimeException("No se pudo restaurar la copia: " + e.getMessage(), e);
        }
    }

    private void registrarBackup(File archivo, boolean ok, String detalle){Connection cn=ConexionBD.conectar();if(cn==null)return;try(PreparedStatement ps=cn.prepareStatement("INSERT INTO backup_historial(id_usuario,archivo,tamanio_bytes,estado,detalle) VALUES(?,?,?,?,?)")){ps.setInt(1,DataStore.getInstance().getIdUsuarioActual());ps.setString(2,archivo.getAbsolutePath());ps.setLong(3,archivo.exists()?archivo.length():0);ps.setString(4,ok?"correcto":"fallido");ps.setString(5,detalle);ps.executeUpdate();}catch(SQLException ignored){}finally{ConexionBD.cerrar(cn);}}

    public BigDecimal rentabilidadFecha(LocalDate fecha) {
        if (fecha == null) fecha = LocalDate.now();
        Connection cn = ConexionBD.conectar();
        if (cn == null) return BigDecimal.ZERO;
        try (PreparedStatement ps = cn.prepareStatement("SELECT COALESCE(ganancia_bruta,0) FROM vw_reporte_rentabilidad WHERE fecha=?")) {
            ps.setDate(1, Date.valueOf(fecha));
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO; }
        } catch (SQLException e) { return BigDecimal.ZERO; }
        finally { ConexionBD.cerrar(cn); }
    }

    public Map<String,BigDecimal> resumenDashboard() {
        Map<String,BigDecimal> r=new LinkedHashMap<>();r.put("gananciaHoy",BigDecimal.ZERO);r.put("stockValorizado",BigDecimal.ZERO);r.put("comprasPendientes",BigDecimal.ZERO);r.put("lotesPorVencer",BigDecimal.ZERO);
        Connection cn=ConexionBD.conectar();if(cn==null)return r;
        try(Statement st=cn.createStatement()){
            try(ResultSet rs=st.executeQuery("SELECT COALESCE(ganancia_bruta,0) v FROM vw_reporte_rentabilidad WHERE fecha=CURDATE()")){if(rs.next())r.put("gananciaHoy",rs.getBigDecimal("v"));}
            try(ResultSet rs=st.executeQuery("SELECT COALESCE(SUM(vs.stock_actual*m.precio_compra),0) v FROM vw_stock_actual vs JOIN medicamentos m ON m.id_medicamento=vs.id_medicamento")){if(rs.next())r.put("stockValorizado",rs.getBigDecimal("v"));}
            try(ResultSet rs=st.executeQuery("SELECT COUNT(*) v FROM compra WHERE estado='registrada'")){if(rs.next())r.put("comprasPendientes",BigDecimal.valueOf(rs.getLong("v")));}
            try(ResultSet rs=st.executeQuery("SELECT COUNT(*) v FROM lote_medicamento WHERE stock_actual>0 AND fecha_vencimiento BETWEEN CURDATE() AND DATE_ADD(CURDATE(),INTERVAL 90 DAY)")){if(rs.next())r.put("lotesPorVencer",BigDecimal.valueOf(rs.getLong("v")));}
        }catch(SQLException ignored){}finally{ConexionBD.cerrar(cn);}return r;
    }

    public int contarRecetasPendientes(){return contar("SELECT COUNT(*) FROM receta WHERE estado='pendiente'");}
    public int contarLotesVencidos(){return contar("SELECT COUNT(*) FROM lote_medicamento WHERE stock_actual>0 AND fecha_vencimiento<CURDATE()");}
    public int contarCajasAbiertas(){return contar("SELECT COUNT(*) FROM caja WHERE estado='abierta'");}
    private int contar(String sql){Connection cn=ConexionBD.conectar();if(cn==null)return 0;try(PreparedStatement ps=cn.prepareStatement(sql);ResultSet rs=ps.executeQuery()){return rs.next()?rs.getInt(1):0;}catch(SQLException e){return 0;}finally{ConexionBD.cerrar(cn);}}

    private static void setNullable(PreparedStatement ps,int idx,String value)throws SQLException{if(value==null||value.isBlank())ps.setNull(idx,Types.VARCHAR);else ps.setString(idx,value.trim());}
    private static void validarTexto(String value,String mensaje,int max){if(value==null||value.isBlank())throw new IllegalArgumentException(mensaje);if(value.trim().length()>max)throw new IllegalArgumentException("El texto supera "+max+" caracteres.");}
    private static String valor(String value,String fallback){return value==null||value.isBlank()?fallback:value.trim();}
    private static String normalizarMetodo(String m){if(m==null)return "efectivo";String x=m.toLowerCase();return switch(x){case "tarjeta","transferencia","yape","plin"->x;default->"efectivo";};}
}
