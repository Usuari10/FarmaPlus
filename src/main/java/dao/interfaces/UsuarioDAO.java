package dao.interfaces;

import model.Usuario;
import java.util.List;

public interface UsuarioDAO {
    List<Usuario> listarTodos();
    Usuario buscarPorId(int idUsuario);
    /** Login: verifica usuario + SHA2(contraseña) */
    Usuario autenticar(String nombreUsuario, String contrasena);
    boolean insertar(Usuario usuario, String contrasenaPlana);
    boolean actualizar(Usuario usuario);
    boolean cambiarContrasena(int idUsuario, String nuevaContrasenaPlana);
    boolean eliminar(int idUsuario);
    /** Incrementa intentos fallidos y bloquea si llega a 5 */
    void registrarIntentoFallido(String nombreUsuario);
    void actualizarUltimoAcceso(int idUsuario);
    /** Alias para compatibilidad con LoginController */
    default Usuario validarLogin(String usuario, String contrasena) {
        return autenticar(usuario, contrasena);
    }
}
