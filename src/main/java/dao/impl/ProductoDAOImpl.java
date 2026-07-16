package dao.impl;

import config.ConexionBD;
import dao.interfaces.ProductoDAO;
import model.Producto;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class ProductoDAOImpl implements ProductoDAO {

    private Producto mapear(ResultSet rs) throws SQLException {
        Producto p = new Producto();
        p.setIdMedicamento(rs.getInt("id_medicamento"));

        // ← NUEVO: mapear el campo codigo
        try {
            p.setCodigo(rs.getString("codigo"));
        } catch (SQLException ignored) {
        }

        p.setNombre(rs.getString("nombre"));
        try {
            p.setLaboratorio(rs.getString("laboratorio"));
        } catch (SQLException ignored) {
        }
        try {
            p.setPresentacion(rs.getString("presentacion"));
        } catch (SQLException ignored) {
        }
        try {
            p.setFormaFarmaceutica(rs.getString("forma_farmaceutica"));
        } catch (SQLException ignored) {
        }
        try {
            p.setConcentracion(rs.getString("concentracion"));
        } catch (SQLException ignored) {
        }
        try {
            p.setIdCategoria(rs.getInt("id_categoria"));
        } catch (SQLException ignored) {
        }
        try {
            p.setPrecioCompra(rs.getBigDecimal("precio_compra"));
        } catch (SQLException ignored) {
        }
        try {
            p.setPrecioVenta(rs.getBigDecimal("precio_venta"));
        } catch (SQLException ignored) {
        }
        try {
            p.setStockMinimo(rs.getInt("stock_minimo"));
        } catch (SQLException ignored) {
        }
        try {
            Date fv = rs.getDate("fecha_vencimiento");
            if (fv != null) p.setFechaVencimiento(fv.toLocalDate());
        } catch (SQLException ignored) {
        }
        try {
            p.setEstado(rs.getString("estado"));
        } catch (SQLException ignored) {
        }
        try { p.setRequiereReceta(rs.getBoolean("requiere_receta")); } catch (SQLException ignored) { }
        try { p.setCodigoBarras(rs.getString("codigo_barras")); } catch (SQLException ignored) { }
        try { p.setUbicacion(rs.getString("ubicacion")); } catch (SQLException ignored) { }
        try {
            p.setCategoriaNombre(rs.getString("categoria"));
        } catch (SQLException ignored) {
        }

        // Stock desde la vista
        try {
            int stock = rs.getInt("stock");
            p.setStock(stock);
        } catch (SQLException ignored) {
        }

        // Alias para controladores
        try {
            p.setPrecio(rs.getBigDecimal("precio_venta").doubleValue());
        } catch (Exception ignored) {
        }

        return p;
    }

    @Override
    public List<Producto> listarTodos() {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT m.*, c.nombre AS categoria FROM medicamentos m " +
                "LEFT JOIN categorias c ON m.id_categoria = c.id_categoria ORDER BY m.nombre";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return lista;
    }

    @Override
    public List<Producto> listarActivos() {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT m.*, c.nombre AS categoria FROM medicamentos m " +
                "LEFT JOIN categorias c ON m.id_categoria = c.id_categoria " +
                "WHERE m.estado = 'activo' ORDER BY m.nombre";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return lista;
    }

    @Override
    public List<Producto> buscarPorNombre(String nombre) {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT m.*, c.nombre AS categoria FROM medicamentos m " +
                "LEFT JOIN categorias c ON m.id_categoria = c.id_categoria " +
                "WHERE m.nombre LIKE ? AND m.estado = 'activo' ORDER BY m.nombre";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, "%" + nombre + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return lista;
    }

    @Override
    public Producto buscarPorId(int id) {
        String sql = "SELECT m.*, c.nombre AS categoria FROM medicamentos m " +
                "LEFT JOIN categorias c ON m.id_categoria = c.id_categoria " +
                "WHERE m.id_medicamento = ?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return null;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return null;
    }

    @Override
    public boolean insertar(Producto p) {
        String sql = "INSERT INTO medicamentos (codigo, nombre, laboratorio, presentacion, forma_farmaceutica, " +
                "concentracion, id_categoria, precio_compra, precio_venta, stock_minimo, " +
                "fecha_vencimiento, requiere_receta, codigo_barras, ubicacion, estado) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getCodigo());  // ← NUEVO: campo codigo
            ps.setString(2, p.getNombre());
            ps.setString(3, p.getLaboratorio());
            ps.setString(4, p.getPresentacion());
            ps.setString(5, p.getFormaFarmaceutica());
            ps.setString(6, p.getConcentracion());
            if (p.getIdCategoria() > 0) {
                ps.setInt(7, p.getIdCategoria());
            } else {
                ps.setNull(7, java.sql.Types.INTEGER);
            }
            ps.setBigDecimal(8, p.getPrecioCompra());
            ps.setBigDecimal(9, p.getPrecioVenta());
            ps.setInt(10, p.getStockMinimo());
            ps.setDate(11, p.getFechaVencimiento() != null ? Date.valueOf(p.getFechaVencimiento()) : null);
            ps.setBoolean(12, p.isRequiereReceta());
            ps.setString(13, p.getCodigoBarras());
            ps.setString(14, p.getUbicacion());
            ps.setString(15, p.getEstado() != null ? p.getEstado() : "activo");

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        p.setIdMedicamento(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            ConexionBD.cerrar(cn);
        }
    }

    @Override
    public boolean actualizar(Producto p) {
        String sql = "UPDATE medicamentos SET codigo=?, nombre=?, laboratorio=?, presentacion=?, " +
                "forma_farmaceutica=?, concentracion=?, id_categoria=?, precio_compra=?, " +
                "precio_venta=?, stock_minimo=?, fecha_vencimiento=?, requiere_receta=?, codigo_barras=?, ubicacion=?, estado=? " +
                "WHERE id_medicamento=?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, p.getCodigo());  // ← NUEVO: campo codigo
            ps.setString(2, p.getNombre());
            ps.setString(3, p.getLaboratorio());
            ps.setString(4, p.getPresentacion());
            ps.setString(5, p.getFormaFarmaceutica());
            ps.setString(6, p.getConcentracion());
            ps.setInt(7, p.getIdCategoria());
            ps.setBigDecimal(8, p.getPrecioCompra());
            ps.setBigDecimal(9, p.getPrecioVenta());
            ps.setInt(10, p.getStockMinimo());
            ps.setDate(11, p.getFechaVencimiento() != null ? Date.valueOf(p.getFechaVencimiento()) : null);
            ps.setBoolean(12, p.isRequiereReceta());
            ps.setString(13, p.getCodigoBarras());
            ps.setString(14, p.getUbicacion());
            ps.setString(15, p.getEstado() != null ? p.getEstado() : "activo");
            ps.setInt(16, p.getIdMedicamento());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            ConexionBD.cerrar(cn);
        }
    }

    @Override
    public boolean eliminar(int id) {
        String sql = "UPDATE medicamentos SET estado='inactivo' WHERE id_medicamento=?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            ConexionBD.cerrar(cn);
        }
    }

    @Override
    public List<Producto> listarConStock() {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT v.id_medicamento, v.codigo, v.nombre, v.laboratorio, v.categoria, " +
                "v.precio_compra, v.precio_venta, v.stock, v.stock_minimo, v.fecha_vencimiento, m.estado, m.requiere_receta, m.codigo_barras, m.ubicacion " +
                "FROM vw_stock_actual v " +
                "JOIN medicamentos m ON v.id_medicamento = m.id_medicamento " +
                "WHERE m.estado = 'activo' " +
                "ORDER BY v.nombre";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Producto p = new Producto();
                p.setIdMedicamento(rs.getInt("id_medicamento"));
                p.setCodigo(rs.getString("codigo"));  // ← IMPORTANTE
                p.setNombre(rs.getString("nombre"));
                p.setCategoriaNombre(rs.getString("categoria"));
                p.setPrecioVenta(rs.getBigDecimal("precio_venta"));
                p.setPrecio(rs.getDouble("precio_venta"));
                p.setStock(rs.getInt("stock"));
                p.setStockMinimo(rs.getInt("stock_minimo"));
                p.setEstado(rs.getString("estado"));
                p.setRequiereReceta(rs.getBoolean("requiere_receta"));
                p.setCodigoBarras(rs.getString("codigo_barras"));
                p.setUbicacion(rs.getString("ubicacion"));
                Date fv = rs.getDate("fecha_vencimiento");
                if (fv != null) p.setFechaVencimiento(fv.toLocalDate());
                lista.add(p);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return lista;
    }
    @Override
    public List<Producto> listarConStockTodos() {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT v.id_medicamento, v.codigo, v.nombre, v.laboratorio, v.categoria, " +
                "v.precio_compra, v.precio_venta, v.stock, v.stock_minimo, v.fecha_vencimiento, m.estado, m.requiere_receta, m.codigo_barras, m.ubicacion " +
                "FROM vw_stock_actual v " +
                "JOIN medicamentos m ON v.id_medicamento = m.id_medicamento " +
                "ORDER BY m.estado, v.nombre";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Producto p = new Producto();
                p.setIdMedicamento(rs.getInt("id_medicamento"));
                p.setCodigo(rs.getString("codigo"));
                p.setNombre(rs.getString("nombre"));
                p.setCategoriaNombre(rs.getString("categoria"));
                p.setPrecioVenta(rs.getBigDecimal("precio_venta"));
                p.setPrecio(rs.getDouble("precio_venta"));
                p.setStock(rs.getInt("stock"));
                p.setStockMinimo(rs.getInt("stock_minimo"));
                p.setEstado(rs.getString("estado"));
                p.setRequiereReceta(rs.getBoolean("requiere_receta"));
                p.setCodigoBarras(rs.getString("codigo_barras"));
                p.setUbicacion(rs.getString("ubicacion"));
                Date fv = rs.getDate("fecha_vencimiento");
                if (fv != null) p.setFechaVencimiento(fv.toLocalDate());
                lista.add(p);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return lista;
    }

    @Override
    public List<Producto> listarStockCritico() {
        List<Producto> lista = new ArrayList<>();
        String sql = "SELECT * FROM vw_stock_actual WHERE estado_stock IN ('CRITICO','SIN STOCK') ORDER BY stock";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return lista;
    }

    public int obtenerIdCategoria(String nombreCategoria) {
        String sql = "SELECT id_categoria FROM categorias WHERE nombre = ?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return -1;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, nombreCategoria);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt("id_categoria");
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return -1;
    }
    public boolean ajustarStock(int idMedicamento, int cantidadDiferencia, int idUsuario) {
        if (cantidadDiferencia == 0) return true;
        String tipo = cantidadDiferencia > 0 ? "ajuste" : "salida";
        int cantidad = Math.abs(cantidadDiferencia);
        String sql = "INSERT INTO movimientos_stock (id_medicamento, id_usuario, tipo_movimiento, cantidad, observacion) " +
                "VALUES (?, ?, ?, ?, 'Ajuste manual desde gestión de productos')";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idMedicamento);
            ps.setInt(2, idUsuario);
            ps.setString(3, tipo);
            ps.setInt(4, cantidad);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            ConexionBD.cerrar(cn);
        }
    }
    public boolean existeCodigo(String codigo) {
        String sql = "SELECT COUNT(*) FROM medicamentos WHERE codigo = ?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, codigo);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return false;
    }
    public List<String> obtenerCategorias() {
        List<String> lista = new ArrayList<>();
        String sql = "SELECT nombre FROM categorias WHERE estado = 'activo' ORDER BY nombre";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(rs.getString("nombre"));
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            ConexionBD.cerrar(cn);
        }
        return lista;
    }
}