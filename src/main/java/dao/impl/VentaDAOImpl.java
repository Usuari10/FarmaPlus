package dao.impl;

import config.ConexionBD;
import config.EmpresaConfig;
import dao.interfaces.VentaDAO;
import model.DetalleVenta;
import model.Venta;
import service.GestionService;
import service.AuditoriaService;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class VentaDAOImpl implements VentaDAO {

    private static final String SELECT_COMPLETO = """
            SELECT bf.*, p.id_cliente, p.id_usuario, p.estado AS estado_pedido, p.observaciones,
                   COALESCE(NULLIF(TRIM(CONCAT(COALESCE(c.nombre,''),' ',COALESCE(c.apellido,''))),''),'Consumidor Final') AS cliente,
                   c.dni AS cliente_documento,
                   COALESCE(NULLIF(TRIM(CONCAT(COALESCE(u.nombre,''),' ',COALESCE(u.apellido,''))),''),u.nombre_usuario,'Usuario del sistema') AS vendedor
              FROM boleta_factura bf
              JOIN pedido p ON p.id_pedido = bf.id_pedido
              LEFT JOIN cliente c ON c.id_cliente = p.id_cliente
              LEFT JOIN usuario u ON u.id_usuario = p.id_usuario
            """;

    @Override
    public int registrarVentaCompleta(Venta venta) {
        Connection cn = ConexionBD.conectar();
        if (cn == null) return -1;
        try {
            cn.setAutoCommit(false);
            int idPedido = insertarPedido(cn, venta);
            if (idPedido <= 0) {
                cn.rollback();
                return -1;
            }
            venta.setIdPedido(idPedido);

            for (DetalleVenta detalle : venta.getDetalles()) {
                detalle.setIdPedido(idPedido);
                descontarLotesFefo(cn, idPedido, detalle);
                if (!insertarDetalle(cn, detalle)) {
                    cn.rollback();
                    return -1;
                }
            }

            venta.calcularTotales();
            if (venta.getFechaEmision() == null) venta.setFechaEmision(LocalDateTime.now());
            if (!insertarBoletaFactura(cn, venta)) {
                cn.rollback();
                return -1;
            }
            new GestionService().registrarMovimientoCajaVenta(cn, venta);

            cn.commit();
            return idPedido;
        } catch (SQLException e) {
            try { cn.rollback(); } catch (SQLException ignored) { }
            System.err.println("Error al registrar venta: " + e.getMessage());
            return -1;
        } finally {
            try { cn.setAutoCommit(true); } catch (SQLException ignored) { }
            ConexionBD.cerrar(cn);
        }
    }

    private int insertarPedido(Connection cn, Venta venta) throws SQLException {
        String sql = "INSERT INTO pedido (id_cliente, id_usuario, estado, observaciones) VALUES (?,?,'procesado',?)";
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (venta.getIdCliente() > 0) ps.setInt(1, venta.getIdCliente());
            else ps.setNull(1, Types.INTEGER);
            ps.setInt(2, venta.getIdUsuario());
            ps.setString(3, venta.getObservaciones());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    private boolean insertarDetalle(Connection cn, DetalleVenta detalle) throws SQLException {
        String sql = "INSERT INTO detalles_pedido (id_pedido, id_medicamento, cantidad, precio_unitario) VALUES (?,?,?,?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, detalle.getIdPedido());
            ps.setInt(2, detalle.getIdMedicamento());
            ps.setInt(3, detalle.getCantidad());
            ps.setBigDecimal(4, detalle.getPrecioUnitario());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Descuenta primero los lotes con vencimiento más cercano (FEFO).
     * Todo ocurre dentro de la misma transacción de la venta.
     */
    private void descontarLotesFefo(Connection cn, int idPedido, DetalleVenta detalle) throws SQLException {
        List<int[]> lotes = new ArrayList<>();
        String consulta = """
                SELECT id_lote, stock_actual
                  FROM lote_medicamento
                 WHERE id_medicamento=?
                   AND estado='vigente'
                   AND fecha_vencimiento>=CURDATE()
                   AND stock_actual>0
                 ORDER BY fecha_vencimiento ASC, id_lote ASC
                 FOR UPDATE
                """;
        try (PreparedStatement ps = cn.prepareStatement(consulta)) {
            ps.setInt(1, detalle.getIdMedicamento());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lotes.add(new int[]{rs.getInt("id_lote"), rs.getInt("stock_actual")});
                }
            }
        }

        int disponible = lotes.stream().mapToInt(l -> l[1]).sum();
        if (disponible < detalle.getCantidad()) {
            throw new SQLException("Stock vigente insuficiente por lote para "
                    + detalle.getMedicamentoNombre() + ". Disponible: " + disponible);
        }

        int pendiente = detalle.getCantidad();
        for (int[] lote : lotes) {
            if (pendiente <= 0) break;
            int usado = Math.min(pendiente, lote[1]);
            int nuevoStock = lote[1] - usado;

            try (PreparedStatement ps = cn.prepareStatement(
                    "UPDATE lote_medicamento SET stock_actual=?, estado=? WHERE id_lote=?")) {
                ps.setInt(1, nuevoStock);
                ps.setString(2, nuevoStock == 0 ? "agotado" : "vigente");
                ps.setInt(3, lote[0]);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO detalle_venta_lote(id_pedido,id_medicamento,id_lote,cantidad) VALUES(?,?,?,?)")) {
                ps.setInt(1, idPedido);
                ps.setInt(2, detalle.getIdMedicamento());
                ps.setInt(3, lote[0]);
                ps.setInt(4, usado);
                ps.executeUpdate();
            }
            pendiente -= usado;
        }
    }

    private boolean insertarBoletaFactura(Connection cn, Venta venta) throws SQLException {
        String serie = "factura".equalsIgnoreCase(venta.getTipoDocumento())
                ? EmpresaConfig.SERIE_FACTURA : EmpresaConfig.SERIE_BOLETA;
        int correlativo = obtenerSiguienteCorrelativoConConexion(cn, serie);
        venta.setSerie(serie);
        venta.setCorrelativo(correlativo);

        String sql = """
                INSERT INTO boleta_factura
                (id_pedido, tipo_documento, serie, correlativo, fecha_emision, descuento,
                 subtotal, igv, total_final, metodo_pago, referencia, estado_pago, ruc_cliente, razon_social)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,'pagado',?,?)
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, venta.getIdPedido());
            ps.setString(2, venta.getTipoDocumento() == null ? "boleta" : venta.getTipoDocumento().toLowerCase());
            ps.setString(3, serie);
            ps.setInt(4, correlativo);
            ps.setTimestamp(5, Timestamp.valueOf(venta.getFechaEmision()));
            ps.setBigDecimal(6, venta.getDescuento());
            ps.setBigDecimal(7, venta.getSubtotal());
            ps.setBigDecimal(8, venta.getIgv());
            ps.setBigDecimal(9, venta.getTotalFinal());
            ps.setString(10, venta.getMetodoPago());
            ps.setString(11, venta.getReferencia());
            if (venta.getRucCliente() == null || venta.getRucCliente().isBlank()) ps.setNull(12, Types.VARCHAR);
            else ps.setString(12, venta.getRucCliente());
            if (venta.getRazonSocial() == null || venta.getRazonSocial().isBlank()) ps.setNull(13, Types.VARCHAR);
            else ps.setString(13, venta.getRazonSocial());
            boolean ok = ps.executeUpdate() > 0;
            if (ok) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) venta.setIdBoleta(rs.getInt(1));
                }
                venta.setEstadoPago("pagado");
            }
            return ok;
        }
    }

    private int obtenerSiguienteCorrelativoConConexion(Connection cn, String serie) throws SQLException {
        try (PreparedStatement init = cn.prepareStatement(
                "INSERT INTO comprobante_correlativo(serie,ultimo_numero) VALUES(?,0) ON DUPLICATE KEY UPDATE serie=serie")) {
            init.setString(1, serie);
            init.executeUpdate();
        }
        int actual;
        try (PreparedStatement lock = cn.prepareStatement(
                "SELECT ultimo_numero FROM comprobante_correlativo WHERE serie=? FOR UPDATE")) {
            lock.setString(1, serie);
            try (ResultSet rs = lock.executeQuery()) {
                if (!rs.next()) throw new SQLException("No se pudo bloquear el correlativo " + serie);
                actual = rs.getInt(1);
            }
        }
        int siguiente = actual + 1;
        try (PreparedStatement update = cn.prepareStatement(
                "UPDATE comprobante_correlativo SET ultimo_numero=? WHERE serie=?")) {
            update.setInt(1, siguiente);
            update.setString(2, serie);
            update.executeUpdate();
        }
        return siguiente;
    }

    @Override
    public int obtenerSiguienteCorrelativo(String serie) {
        Connection cn = ConexionBD.conectar();
        if (cn == null) return 1;
        try {
            return obtenerSiguienteCorrelativoConConexion(cn, serie);
        } catch (SQLException e) {
            e.printStackTrace();
            return 1;
        } finally {
            ConexionBD.cerrar(cn);
        }
    }

    @Override
    public List<Venta> listarPorFecha(LocalDate desde, LocalDate hasta) {
        List<Venta> ventas = new ArrayList<>();
        String sql = SELECT_COMPLETO + " WHERE DATE(bf.fecha_emision) BETWEEN ? AND ? ORDER BY bf.fecha_emision DESC";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return ventas;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ventas.add(mapearVenta(rs));
            }
            for (Venta venta : ventas) venta.setDetalles(listarDetalles(cn, venta.getIdPedido()));
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return ventas;
    }

    @Override
    public List<Venta> listarPorCliente(int idCliente) {
        List<Venta> ventas = new ArrayList<>();
        String sql = SELECT_COMPLETO + " WHERE p.id_cliente=? ORDER BY bf.fecha_emision DESC";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return ventas;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ventas.add(mapearVenta(rs));
            }
            for (Venta venta : ventas) venta.setDetalles(listarDetalles(cn, venta.getIdPedido()));
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return ventas;
    }

    @Override
    public Venta buscarPorId(int idPedido) {
        String sql = SELECT_COMPLETO + " WHERE bf.id_pedido=?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return null;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idPedido);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Venta venta = mapearVenta(rs);
                    venta.setDetalles(listarDetalles(cn, idPedido));
                    return venta;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return null;
    }

    private List<DetalleVenta> listarDetalles(Connection cn, int idPedido) throws SQLException {
        List<DetalleVenta> detalles = new ArrayList<>();
        String sql = """
                SELECT dp.id_medicamento, m.nombre AS medicamento, dp.cantidad, dp.precio_unitario
                  FROM detalles_pedido dp
                  JOIN medicamentos m ON m.id_medicamento = dp.id_medicamento
                 WHERE dp.id_pedido=?
                 ORDER BY dp.id_medicamento
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idPedido);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    detalles.add(new DetalleVenta(
                            rs.getInt("id_medicamento"),
                            rs.getString("medicamento"),
                            rs.getInt("cantidad"),
                            rs.getBigDecimal("precio_unitario")
                    ));
                }
            }
        }
        return detalles;
    }

    @Override
    public boolean anularVenta(int idPedido) {
        return anularVenta(idPedido, util.DataStore.getInstance().getIdUsuarioActual(), "Anulación solicitada desde reportes");
    }

    @Override
    public boolean anularVenta(int idPedido, int idUsuario, String motivo) {
        if (motivo == null || motivo.isBlank()) motivo = "Sin motivo especificado";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try {
            cn.setAutoCommit(false);
            BigDecimal total = BigDecimal.ZERO;
            String estado = null;
            try (PreparedStatement ps = cn.prepareStatement("SELECT total_final,estado_pago FROM boleta_factura WHERE id_pedido=? FOR UPDATE")) {
                ps.setInt(1, idPedido);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) { cn.rollback(); return false; }
                    total = rs.getBigDecimal("total_final");
                    estado = rs.getString("estado_pago");
                }
            }
            if ("anulado".equalsIgnoreCase(estado)) { cn.rollback(); return false; }

            int idDevolucion;
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO devolucion(id_pedido,id_usuario,tipo,motivo,monto_devuelto,estado) VALUES(?,?,'anulacion',?,?,'aprobada')",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1,idPedido); ps.setInt(2,idUsuario); ps.setString(3,motivo); ps.setBigDecimal(4,total); ps.executeUpdate();
                try(ResultSet rs=ps.getGeneratedKeys()){ if(!rs.next()) throw new SQLException("Sin ID de devolución"); idDevolucion=rs.getInt(1); }
            }

            try (PreparedStatement q = cn.prepareStatement("SELECT id_medicamento,cantidad,precio_unitario FROM detalles_pedido WHERE id_pedido=?")) {
                q.setInt(1,idPedido);
                try(ResultSet rs=q.executeQuery()){
                    while(rs.next()){
                        int med=rs.getInt("id_medicamento"); int cant=rs.getInt("cantidad"); BigDecimal precio=rs.getBigDecimal("precio_unitario");
                        try(PreparedStatement ps=cn.prepareStatement("INSERT INTO detalle_devolucion(id_devolucion,id_medicamento,cantidad,monto,repone_stock) VALUES(?,?,?,?,1)")){
                            ps.setInt(1,idDevolucion);ps.setInt(2,med);ps.setInt(3,cant);ps.setBigDecimal(4,precio.multiply(BigDecimal.valueOf(cant)));ps.executeUpdate();
                        }
                        try(PreparedStatement ps=cn.prepareStatement("INSERT INTO movimientos_stock(id_medicamento,id_usuario,tipo_movimiento,cantidad,precio_unitario,observacion) VALUES(?,?,'entrada',?,?,?)")){
                            ps.setInt(1,med);ps.setInt(2,idUsuario);ps.setInt(3,cant);ps.setBigDecimal(4,precio);ps.setString(5,"Reposición por anulación del pedido "+idPedido);ps.executeUpdate();
                        }
                    }
                }
            }
            restaurarLotesDeVenta(cn, idPedido);
            try(PreparedStatement ps=cn.prepareStatement("UPDATE boleta_factura SET estado_pago='anulado' WHERE id_pedido=?")){ps.setInt(1,idPedido);ps.executeUpdate();}
            try(PreparedStatement ps=cn.prepareStatement("UPDATE pedido SET estado='cancelado',observaciones=CONCAT(COALESCE(observaciones,''),' | Anulado: ',?) WHERE id_pedido=?")){ps.setString(1,motivo);ps.setInt(2,idPedido);ps.executeUpdate();}

            int caja=0;try(PreparedStatement ps=cn.prepareStatement("SELECT id_caja FROM caja WHERE estado='abierta' ORDER BY id_caja DESC LIMIT 1");ResultSet rs=ps.executeQuery()){if(rs.next())caja=rs.getInt(1);}catch(SQLException ignored){}
            if(caja>0){try(PreparedStatement ps=cn.prepareStatement("INSERT INTO movimiento_caja(id_caja,id_usuario,tipo,concepto,metodo_pago,monto,referencia) VALUES(?,?,'egreso','Anulación de venta','efectivo',?,?)")){ps.setInt(1,caja);ps.setInt(2,idUsuario);ps.setBigDecimal(3,total);ps.setString(4,"Pedido "+idPedido);ps.executeUpdate();}}

            cn.commit();
            AuditoriaService.registrar("VENTAS","ANULAR","pedido",String.valueOf(idPedido),motivo+" | S/ "+total);
            return true;
        } catch (SQLException e) {
            try { cn.rollback(); } catch (SQLException ignored) { }
            System.err.println("Error al anular venta: " + e.getMessage());
            return false;
        } finally {
            try { cn.setAutoCommit(true); } catch (SQLException ignored) { }
            ConexionBD.cerrar(cn);
        }
    }

    private void restaurarLotesDeVenta(Connection cn, int idPedido) throws SQLException {
        String consulta = "SELECT id_lote,cantidad FROM detalle_venta_lote WHERE id_pedido=? FOR UPDATE";
        try (PreparedStatement ps = cn.prepareStatement(consulta)) {
            ps.setInt(1, idPedido);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try (PreparedStatement update = cn.prepareStatement("""
                            UPDATE lote_medicamento
                               SET stock_actual=stock_actual+?,
                                   estado=CASE WHEN fecha_vencimiento<CURDATE() THEN 'vencido' ELSE 'vigente' END
                             WHERE id_lote=?
                            """)) {
                        update.setInt(1, rs.getInt("cantidad"));
                        update.setInt(2, rs.getInt("id_lote"));
                        update.executeUpdate();
                    }
                }
            }
        }
    }

    private Venta mapearVenta(ResultSet rs) throws SQLException {
        Venta venta = new Venta();
        venta.setIdBoleta(rs.getInt("id_boleta"));
        venta.setIdPedido(rs.getInt("id_pedido"));
        venta.setIdCliente(rs.getInt("id_cliente"));
        venta.setIdUsuario(rs.getInt("id_usuario"));
        venta.setTipoDocumento(rs.getString("tipo_documento"));
        venta.setSerie(rs.getString("serie"));
        venta.setCorrelativo(rs.getInt("correlativo"));
        venta.setClienteNombre(rs.getString("cliente"));
        venta.setClienteDocumento(rs.getString("cliente_documento"));
        venta.setVendedorNombre(rs.getString("vendedor"));
        venta.setSubtotal(rs.getBigDecimal("subtotal"));
        venta.setIgv(rs.getBigDecimal("igv"));
        venta.setDescuento(rs.getBigDecimal("descuento"));
        venta.setTotalFinal(rs.getBigDecimal("total_final"));
        venta.setMetodoPago(rs.getString("metodo_pago"));
        venta.setReferencia(rs.getString("referencia"));
        venta.setEstadoPago(rs.getString("estado_pago"));
        venta.setRucCliente(rs.getString("ruc_cliente"));
        venta.setRazonSocial(rs.getString("razon_social"));
        venta.setEstadoPedido(rs.getString("estado_pedido"));
        venta.setObservaciones(rs.getString("observaciones"));
        Timestamp fecha = rs.getTimestamp("fecha_emision");
        if (fecha != null) venta.setFechaEmision(fecha.toLocalDateTime());
        return venta;
    }

    @Override
    public Map<String, Double> ventasPorDia(int dias) {
        Map<String, Double> mapa = new LinkedHashMap<>();
        String sql = "SELECT DATE(fecha_emision) fecha, SUM(total_final) total FROM boleta_factura " +
                "WHERE estado_pago='pagado' AND fecha_emision >= DATE_SUB(NOW(), INTERVAL ? DAY) " +
                "GROUP BY DATE(fecha_emision) ORDER BY fecha";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return mapa;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, dias);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String fecha = rs.getDate("fecha").toLocalDate()
                            .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"));
                    mapa.put(fecha, rs.getDouble("total"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return mapa;
    }

    @Override
    public Map<String, Integer> topProductosVendidos(int limite) {
        Map<String, Integer> mapa = new LinkedHashMap<>();
        String sql = "SELECT m.nombre, SUM(dp.cantidad) total_vendido FROM detalles_pedido dp " +
                "JOIN medicamentos m ON dp.id_medicamento=m.id_medicamento " +
                "JOIN pedido p ON p.id_pedido=dp.id_pedido " +
                "JOIN boleta_factura bf ON bf.id_pedido=p.id_pedido " +
                "WHERE bf.estado_pago='pagado' GROUP BY m.id_medicamento,m.nombre " +
                "ORDER BY total_vendido DESC LIMIT ?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return mapa;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String nombre = rs.getString("nombre");
                    if (nombre != null && nombre.length() > 12) nombre = nombre.substring(0, 12) + "...";
                    mapa.put(nombre, rs.getInt("total_vendido"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return mapa;
    }
}
