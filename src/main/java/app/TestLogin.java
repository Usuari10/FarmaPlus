package app;

import dao.impl.UsuarioDAOImpl;
import dao.interfaces.UsuarioDAO;
import model.Usuario;

public class TestLogin {

    public static void main(String[] args) {

        UsuarioDAO usuarioDAO = new UsuarioDAOImpl();

        Usuario usuario = usuarioDAO.validarLogin("admin", "admin123");

        if (usuario != null) {
            System.out.println("LOGIN CORRECTO");
            System.out.println("ID: " + usuario.getIdUsuario());
            System.out.println("Usuario: " + usuario.getNombreUsuario());
            System.out.println("Nombre: " + usuario.getNombre() + " " + usuario.getApellido());
            System.out.println("Rol: " + usuario.getRol());
            System.out.println("Correo: " + usuario.getCorreo());
        } else {
            System.out.println("Usuario o contraseña incorrectos");
        }
    }
}