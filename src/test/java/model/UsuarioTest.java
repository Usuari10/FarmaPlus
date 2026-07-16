package model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class UsuarioTest {

    @Test
    void testUsuarioInstance() {
        Usuario usuario = new Usuario();
        assertNotNull(usuario);
    }

    @Test
    void testConstructor() {
        Usuario usuario = new Usuario(1, "jperez", "Juan", "Perez", "vendedor",
                "jperez@farmaplus.com", "activo");

        assertEquals(1, usuario.getIdUsuario());
        assertEquals("jperez", usuario.getNombreUsuario());
        assertEquals("Juan", usuario.getNombre());
        assertEquals("Perez", usuario.getApellido());
        assertEquals("vendedor", usuario.getRol());
        assertEquals("jperez@farmaplus.com", usuario.getCorreo());
        assertEquals("activo", usuario.getEstado());
    }

    @Test
    void testGetNombreCompleto() {
        Usuario usuario = new Usuario(2, "amaria", "Ana", "Maria", "admin",
                "amaria@farmaplus.com", "activo");
        assertEquals("Ana Maria", usuario.getNombreCompleto());
    }

    @Test
    void testSetContrasena() {
        Usuario usuario = new Usuario();
        usuario.setContrasena("hash-sha256");
        assertEquals("hash-sha256", usuario.getContrasena());
    }

    @Test
    void testIntentosFallidos() {
        Usuario usuario = new Usuario();
        usuario.setIntentosFallidos(3);
        assertEquals(3, usuario.getIntentosFallidos());
    }

    @Test
    void testToString() {
        Usuario usuario = new Usuario(3, "cadmin", "Carlos", "Admin", "admin",
                "cadmin@farmaplus.com", "activo");
        assertEquals("cadmin (admin)", usuario.toString());
    }
}
