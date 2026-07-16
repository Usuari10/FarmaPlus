package dao.impl;

import config.ConexionBD;
import dao.interfaces.ClienteDAO;
import model.Cliente;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClienteDAOImpl implements ClienteDAO {

    private Cliente mapear(ResultSet rs) throws SQLException {
        Cliente c = new Cliente();
        c.setIdCliente(rs.getInt("id_cliente"));
        c.setTipoDocumento(rs.getString("tipo_documento"));
        c.setNombre(rs.getString("nombre"));
        c.setApellido(rs.getString("apellido"));
        c.setDni(rs.getString("dni"));
        c.setTelefono(rs.getString("telefono"));
        c.setEmail(rs.getString("email"));
        c.setDireccion(rs.getString("direccion"));
        c.setEstado(rs.getString("estado"));
        Timestamp ts = rs.getTimestamp("fecha_registro");
        if (ts != null) c.setFechaRegistro(ts.toLocalDateTime());
        return c;
    }

    @Override
    public List<Cliente> listarTodos() {
        List<Cliente> lista = new ArrayList<>();
        String sql = "SELECT * FROM cliente WHERE estado='activo' ORDER BY apellido, nombre";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return lista;
    }
    @Override
    public List<Cliente> listarTodosConInactivos() {
        List<Cliente> lista = new ArrayList<>();
        String sql = "SELECT * FROM cliente ORDER BY estado, apellido, nombre";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return lista;
    }

    @Override
    public Cliente buscarPorId(int id) {
        String sql = "SELECT * FROM cliente WHERE id_cliente=?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return null;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return null;
    }

    @Override
    public Cliente buscarPorDni(String dni) {
        String sql = "SELECT * FROM cliente WHERE dni=? AND estado='activo'";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return null;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, dni);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return null;
    }

    @Override
    public boolean insertar(Cliente c) {
        String sql = "INSERT INTO cliente (tipo_documento, nombre, apellido, dni, telefono, email, direccion, estado) " +
                "VALUES (?,?,?,?,?,?,?,?)";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, c.getTipoDocumento() != null ? c.getTipoDocumento() : "DNI");
            ps.setString(2, c.getNombre());
            ps.setString(3, c.getApellido());
            ps.setString(4, c.getDni());
            ps.setString(5, c.getTelefono());
            ps.setString(6, c.getEmail());
            ps.setString(7, c.getDireccion());
            ps.setString(8, "activo");
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("Ya existe un cliente con ese tipo y número de documento.");
            return false;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            ConexionBD.cerrar(cn);
        }
    }
        @Override
        public boolean actualizar(Cliente c) {
            String sql = "UPDATE cliente SET tipo_documento=?, nombre=?, apellido=?, " +
                    "dni=?, telefono=?, email=?, direccion=? WHERE id_cliente=?";
            Connection cn = ConexionBD.conectar();
            if (cn == null) return false;
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setString(1, c.getTipoDocumento());
                ps.setString(2, c.getNombre());
                ps.setString(3, c.getApellido());
                ps.setString(4, c.getDni());
                ps.setString(5, c.getTelefono());
                ps.setString(6, c.getEmail());
                ps.setString(7, c.getDireccion());
                ps.setInt(8, c.getIdCliente());
                return ps.executeUpdate() > 0;
            } catch (SQLException e) { e.printStackTrace(); return false; }
            finally { ConexionBD.cerrar(cn); }
        }

        @Override
        public boolean eliminar(int id) {
            String sql = "UPDATE cliente SET estado='inactivo' WHERE id_cliente=?";
            Connection cn = ConexionBD.conectar();
            if (cn == null) return false;
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setInt(1, id);
                return ps.executeUpdate() > 0;
            } catch (SQLException e) { e.printStackTrace(); return false; }
            finally { ConexionBD.cerrar(cn); }
        }
    }