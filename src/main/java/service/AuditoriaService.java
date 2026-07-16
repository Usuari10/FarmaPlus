package service;

import config.ConexionBD;
import model.AuditoriaRegistro;
import model.Usuario;
import util.DataStore;

import java.net.InetAddress;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class AuditoriaService {
    private AuditoriaService() {}

    public static void registrar(String modulo, String accion, String entidad, String idEntidad, String detalle) {
        Usuario usuario = DataStore.getInstance().getUsuarioActual();
        int idUsuario = usuario == null ? 0 : usuario.getIdUsuario();
        String nombre = usuario == null ? "SISTEMA" : usuario.getNombreUsuario();
        String equipo = "local";
        try { equipo = InetAddress.getLocalHost().getHostName(); } catch (Exception ignored) { }

        String sql = """
                INSERT INTO auditoria
                (id_usuario, usuario_nombre, modulo, accion, entidad, id_entidad, detalle, equipo)
                VALUES (?,?,?,?,?,?,?,?)
                """;
        Connection cn = ConexionBD.conectar();
        if (cn == null) return;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            if (idUsuario > 0) ps.setInt(1, idUsuario); else ps.setNull(1, Types.INTEGER);
            ps.setString(2, nombre);
            ps.setString(3, modulo);
            ps.setString(4, accion);
            ps.setString(5, entidad);
            ps.setString(6, idEntidad);
            ps.setString(7, detalle);
            ps.setString(8, equipo);
            ps.executeUpdate();
        } catch (SQLException ignored) {
            // La auditoría no debe interrumpir una operación principal.
        } finally {
            ConexionBD.cerrar(cn);
        }
    }

    public static List<AuditoriaRegistro> listarRecientes(int limite) {
        List<AuditoriaRegistro> lista = new ArrayList<>();
        String sql = """
                SELECT id_auditoria, COALESCE(usuario_nombre,'SISTEMA') usuario, modulo, accion,
                       entidad, id_entidad, detalle, fecha_evento
                  FROM auditoria ORDER BY fecha_evento DESC LIMIT ?
                """;
        Connection cn = ConexionBD.conectar();
        if (cn == null) return lista;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditoriaRegistro a = new AuditoriaRegistro();
                    a.setIdAuditoria(rs.getLong("id_auditoria"));
                    a.setUsuario(rs.getString("usuario"));
                    a.setModulo(rs.getString("modulo"));
                    a.setAccion(rs.getString("accion"));
                    a.setEntidad(rs.getString("entidad"));
                    a.setIdEntidad(rs.getString("id_entidad"));
                    a.setDetalle(rs.getString("detalle"));
                    Timestamp ts = rs.getTimestamp("fecha_evento");
                    if (ts != null) a.setFechaEvento(ts.toLocalDateTime());
                    lista.add(a);
                }
            }
        } catch (SQLException ignored) {
        } finally {
            ConexionBD.cerrar(cn);
        }
        return lista;
    }
}
