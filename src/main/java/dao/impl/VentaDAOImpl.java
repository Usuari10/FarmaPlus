package dao.impl;

import config.ConexionBD;
import dao.interfaces.VentaDAO;
import model.DetalleVenta;
import model.Venta;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


public class VentaDAOImpl implements VentaDAO {

    /**
     * Registra pedido → detalles_pedido → boleta_factura en una TRANSACCIÓN.
     * El trigger tr_registrar_salida descuenta automáticamente el stock.
     * El trigger tr_prevenir_sobreventa lanza excepción si no hay stock.
     * @return id_pedido generado, o -1 si falló
     */
    @Override
    public int registrarVentaCompleta(Venta venta) {
        Connection cn = ConexionBD.conectar();
        try {
            cn.setAutoCommit(false); // INICIO TRANSACCIÓN

            // 1) INSERT pedido
            int idPedido = insertarPedido(cn, venta);
            if (idPedido == -1) { cn.rollback(); return -1; }
            venta.setIdPedido(idPedido);

            // 2) INSERT detalles_pedido (el trigger descuenta stock automáticamente)
            for (DetalleVenta det : venta.getDetalles()) {
                det.setIdPedido(idPedido);
                if (!insertarDetalle(cn, det)) { cn.rollback(); return -1; }
            }

            // 3) Calcular totales y INSERT boleta_factura
            venta.calcularTotales();
            if (!insertarBoletaFactura(cn, venta)) { cn.rollback(); return -1; }

            cn.commit(); // COMMIT
            return idPedido;

        } catch (SQLException e) {
            try { if (cn != null) cn.rollback(); } catch (SQLException ignored) {}
            System.err.println("Error al registrar venta: " + e.getMessage());
            return -1;
        } finally {
            try {
                if (cn != null) { cn.setAutoCommit(true); }
            } catch (SQLException ignored) {}
            ConexionBD.cerrar(cn);
        }
    }

    private int insertarPedido(Connection cn, Venta v) throws SQLException {
        String sql = "INSERT INTO pedido (id_cliente, id_usuario, estado, observaciones) VALUES (?,?,'procesado',?)";
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (v.getIdCliente() > 0) ps.setInt(1, v.getIdCliente());
            else ps.setNull(1, Types.INTEGER);
            ps.setInt(2, v.getIdUsuario());
            ps.setString(3, v.getObservaciones());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return -1;
    }

    private boolean insertarDetalle(Connection cn, DetalleVenta d) throws SQLException {
        String sql = "INSERT INTO detalles_pedido (id_pedido, id_medicamento, cantidad, precio_unitario) VALUES (?,?,?,?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, d.getIdPedido());
            ps.setInt(2, d.getIdMedicamento());
            ps.setInt(3, d.getCantidad());
            ps.setBigDecimal(4, d.getPrecioUnitario());
            return ps.executeUpdate() > 0;
        }
    }

    private boolean insertarBoletaFactura(Connection cn, Venta v) throws SQLException {
        String serie = "boleta".equals(v.getTipoDocumento()) ? "B001" : "F001";
        int correlativo = obtenerSiguienteCorrelativoConConexion(cn, serie);

        String sql = "INSERT INTO boleta_factura (id_pedido, tipo_documento, serie, correlativo, descuento, " +
                "subtotal, igv, total_final, metodo_pago, referencia, estado_pago, ruc_cliente, razon_social) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,'pagado',?,?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, v.getIdPedido());
            ps.setString(2, v.getTipoDocumento() != null ? v.getTipoDocumento() : "boleta");
            ps.setString(3, serie);
            ps.setInt(4, correlativo);
            ps.setBigDecimal(5, v.getDescuento());
            ps.setBigDecimal(6, v.getSubtotal());
            ps.setBigDecimal(7, v.getIgv());
            ps.setBigDecimal(8, v.getTotalFinal());
            ps.setString(9, v.getMetodoPago());
            ps.setString(10, v.getReferencia());
            ps.setString(11, v.getRucCliente());
            ps.setString(12, v.getRazonSocial());
            return ps.executeUpdate() > 0;
        }
    }

    private int obtenerSiguienteCorrelativoConConexion(Connection cn, String serie) throws SQLException {
        String sql = "SELECT COALESCE(MAX(correlativo),0)+1 FROM boleta_factura WHERE serie=?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, serie);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 1;
            }
        }
    }

    @Override
    public int obtenerSiguienteCorrelativo(String serie) {
        String sql = "SELECT COALESCE(MAX(correlativo),0)+1 FROM boleta_factura WHERE serie=?";
        Connection cn = ConexionBD.conectar();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, serie);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 1;
            }
        } catch (SQLException e) { e.printStackTrace(); return 1; }
        finally { ConexionBD.cerrar(cn); }
    }

    @Override
    public List<Venta> listarPorFecha(LocalDate desde, LocalDate hasta) {
        List<Venta> lista = new ArrayList<>();
        String sql = "SELECT * FROM vw_boletas_completas " +
                "WHERE DATE(fecha_emision) BETWEEN ? AND ? " +
                "ORDER BY fecha_emision DESC";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearVista(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return lista;
    }


    @Override
    public List<Venta> listarPorCliente(int idCliente) {
        List<Venta> lista = new ArrayList<>();
        String sql = "SELECT bf.*, CONCAT(c.nombre,' ',c.apellido) AS cliente FROM boleta_factura bf " +
                "JOIN pedido p ON bf.id_pedido = p.id_pedido " +
                "LEFT JOIN cliente c ON p.id_cliente = c.id_cliente " +
                "WHERE p.id_cliente=? ORDER BY bf.fecha_emision DESC";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return null;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearVista(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return lista;
    }

    @Override
    public Venta buscarPorId(int idPedido) {
        String sql = "SELECT * FROM vw_boletas_completas WHERE id_boleta IN " +
                "(SELECT id_boleta FROM boleta_factura WHERE id_pedido=?)";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return null;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idPedido);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearVista(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return null;
    }

    @Override
    public boolean anularVenta(int idPedido) {
        String sql = "UPDATE boleta_factura SET estado_pago='anulado' WHERE id_pedido=?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idPedido);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
        finally { ConexionBD.cerrar(cn); }
    }

    private Venta mapearVista(ResultSet rs) throws SQLException {
        Venta v = new Venta();
        v.setIdBoleta(rs.getInt("id_boleta"));
        v.setTipoDocumento(rs.getString("tipo_documento"));
        try { v.setSerie(rs.getString("serie")); } catch (SQLException ignored) {}
        try { v.setCorrelativo(rs.getInt("correlativo")); } catch (SQLException ignored) {}  // Nuevo campo
        v.setClienteNombre(rs.getString("cliente")); // Asegurar que use el alias correcto
        v.setSubtotal(rs.getBigDecimal("subtotal"));
        v.setIgv(rs.getBigDecimal("igv"));
        v.setDescuento(rs.getBigDecimal("descuento"));
        v.setTotalFinal(rs.getBigDecimal("total_final"));
        v.setMetodoPago(rs.getString("metodo_pago"));
        v.setEstadoPago(rs.getString("estado_pago"));
        Timestamp fe = rs.getTimestamp("fecha_emision");
        if (fe != null) v.setFechaEmision(fe.toLocalDateTime());

        return v;
    }

    @Override
    public Map<String, Double> ventasPorDia(int dias) {
        Map<String, Double> mapa = new java.util.LinkedHashMap<>();
        String sql = "SELECT DATE(fecha_emision) AS fecha, SUM(total_final) AS total " +
                "FROM boleta_factura WHERE estado_pago='pagado' " +
                "AND fecha_emision >= DATE_SUB(NOW(), INTERVAL ? DAY) " +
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
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return mapa;
    }

    @Override
    public Map<String, Integer> topProductosVendidos(int limite) {
        Map<String, Integer> mapa = new java.util.LinkedHashMap<>();
        String sql = "SELECT m.nombre, SUM(dp.cantidad) AS total_vendido " +
                "FROM detalles_pedido dp " +
                "JOIN medicamentos m ON dp.id_medicamento = m.id_medicamento " +
                "GROUP BY m.id_medicamento, m.nombre " +
                "ORDER BY total_vendido DESC LIMIT ?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return mapa;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String nombre = rs.getString("nombre");
                    if (nombre.length() > 12) nombre = nombre.substring(0, 12) + "...";
                    mapa.put(nombre, rs.getInt("total_vendido"));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return mapa;
    }

}