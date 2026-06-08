package dao.impl;

import config.ConexionBD;
import dao.interfaces.UsuarioDAO;
import model.Usuario;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UsuarioDAOImpl implements UsuarioDAO {

    private Usuario mapear(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setIdUsuario(rs.getInt("id_usuario"));
        u.setNombreUsuario(rs.getString("nombre_usuario"));
        u.setNombre(rs.getString("nombre"));
        u.setApellido(rs.getString("apellido"));
        u.setRol(rs.getString("rol"));
        u.setCorreo(rs.getString("correo"));
        u.setTelefono(rs.getString("telefono"));
        u.setEstado(rs.getString("estado"));
        u.setIntentosFallidos(rs.getInt("intentos_fallidos"));
        Timestamp ua = rs.getTimestamp("ultimo_acceso");
        if (ua != null) u.setUltimoAcceso(ua.toLocalDateTime());
        Timestamp fc = rs.getTimestamp("fecha_creacion");
        if (fc != null) u.setFechaCreacion(fc.toLocalDateTime());
        return u;
    }

    @Override
    public List<Usuario> listarTodos() {
        List<Usuario> lista = new ArrayList<>();
        String sql = "SELECT * FROM usuario WHERE estado='activo' ORDER BY nombre";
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
    public Usuario buscarPorId(int id) {
        String sql = "SELECT * FROM usuario WHERE id_usuario=?";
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
    public Usuario autenticar(String nombreUsuario, String contrasenaPlana) {
        String sql = "SELECT * FROM usuario WHERE nombre_usuario=? AND contrasena=SHA2(?,256) " +
                "AND estado='activo' AND intentos_fallidos < 5";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return null;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, nombreUsuario);
            ps.setString(2, contrasenaPlana);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Usuario u = mapear(rs);
                    actualizarUltimoAcceso(u.getIdUsuario());
                    resetearIntentos(nombreUsuario);
                    return u;
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
        return null;
    }

    @Override
    public boolean insertar(Usuario u, String contrasenaPlana) {
        String sql = "INSERT INTO usuario (nombre_usuario, contrasena, nombre, apellido, rol, correo, telefono, estado) " +
                "VALUES (?, SHA2(?,256), ?,?,?,?,?,?)";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, u.getNombreUsuario());
            ps.setString(2, contrasenaPlana);
            ps.setString(3, u.getNombre());
            ps.setString(4, u.getApellido());
            ps.setString(5, u.getRol() != null ? u.getRol() : "vendedor");
            ps.setString(6, u.getCorreo());
            ps.setString(7, u.getTelefono());
            ps.setString(8, "activo");
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
        finally { ConexionBD.cerrar(cn); }
    }

    @Override
    public boolean actualizar(Usuario u) {
        String sql = "UPDATE usuario SET nombre=?, apellido=?, rol=?, correo=?, telefono=? WHERE id_usuario=?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, u.getNombre());
            ps.setString(2, u.getApellido());
            ps.setString(3, u.getRol());
            ps.setString(4, u.getCorreo());
            ps.setString(5, u.getTelefono());
            ps.setInt(6, u.getIdUsuario());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
        finally { ConexionBD.cerrar(cn); }
    }

    @Override
    public boolean cambiarContrasena(int idUsuario, String nuevaContrasenaPlana) {
        String sql = "UPDATE usuario SET contrasena=SHA2(?,256) WHERE id_usuario=?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, nuevaContrasenaPlana);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
        finally { ConexionBD.cerrar(cn); }
    }

    @Override
    public boolean eliminar(int id) {
        String sql = "UPDATE usuario SET estado='inactivo' WHERE id_usuario=?";
        Connection cn = ConexionBD.conectar();
        if (cn == null) return false;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
        finally { ConexionBD.cerrar(cn); }
    }

    @Override
    public void registrarIntentoFallido(String nombreUsuario) {
        String sql = "UPDATE usuario SET intentos_fallidos = intentos_fallidos + 1, " +
                "estado = IF(intentos_fallidos + 1 >= 5, 'inactivo', estado) WHERE nombre_usuario=?";
        Connection cn = ConexionBD.conectar();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, nombreUsuario);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
    }

    @Override
    public void actualizarUltimoAcceso(int idUsuario) {
        String sql = "UPDATE usuario SET ultimo_acceso=NOW() WHERE id_usuario=?";
        Connection cn = ConexionBD.conectar();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
    }

    private void resetearIntentos(String nombreUsuario) {
        String sql = "UPDATE usuario SET intentos_fallidos=0 WHERE nombre_usuario=?";
        Connection cn = ConexionBD.conectar();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, nombreUsuario);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
        finally { ConexionBD.cerrar(cn); }
    }
}
