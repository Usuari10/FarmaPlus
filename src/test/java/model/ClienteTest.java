package model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ClienteTest {

    @Test
    void testClienteInstance() {
        Cliente cliente = new Cliente();
        assertNotNull(cliente);
    }

    @Test
    void testConstructorSimple() {
        Cliente cliente = new Cliente("12345678", "Juan Perez", "999888777", "juan@test.com");

        assertEquals("12345678", cliente.getDni());
        assertEquals("Juan Perez", cliente.getNombre());
        assertEquals("999888777", cliente.getTelefono());
        assertEquals("juan@test.com", cliente.getCorreo());
        assertEquals("DNI", cliente.getTipoDocumento());
        assertEquals("activo", cliente.getEstado());
        assertEquals("", cliente.getApellido());
    }

    @Test
    void testConstructorCompleto() {
        Cliente cliente = new Cliente(1, "DNI", "Ana", "Lopez", "87654321",
                "988877766", "ana@test.com", "Av. Siempre Viva 123", "activo");

        assertEquals(1, cliente.getIdCliente());
        assertEquals("Ana", cliente.getNombre());
        assertEquals("Lopez", cliente.getApellido());
        assertEquals("87654321", cliente.getDni());
        assertEquals("ana@test.com", cliente.getEmail());
        assertEquals("Av. Siempre Viva 123", cliente.getDireccion());
        assertEquals("activo", cliente.getEstado());
    }

    @Test
    void testGetNombreCompletoSinApellido() {
        Cliente cliente = new Cliente("11111111", "Carlos", "900000000", "carlos@test.com");
        assertEquals("Carlos", cliente.getNombreCompleto());
    }

    @Test
    void testGetNombreCompletoConApellido() {
        Cliente cliente = new Cliente(2, "DNI", "Maria", "Torres", "22222222",
                "911111111", "maria@test.com", "Calle Falsa 456", "activo");
        assertEquals("Maria Torres", cliente.getNombreCompleto());
    }

    @Test
    void testEmailYCorreoSonEquivalentes() {
        Cliente cliente = new Cliente();
        cliente.setEmail("test@farmaplus.com");
        assertEquals("test@farmaplus.com", cliente.getCorreo());

        cliente.setCorreo("otro@farmaplus.com");
        assertEquals("otro@farmaplus.com", cliente.getEmail());
    }

    @Test
    void testToString() {
        Cliente cliente = new Cliente("33333333", "Pedro", "955555555", "pedro@test.com");
        assertEquals("Pedro - 33333333", cliente.toString());
    }

    @Test
    void testPropiedadesJavaFXNoNulas() {
        Cliente cliente = new Cliente();
        assertNotNull(cliente.dniProperty());
        assertNotNull(cliente.nombreProperty());
        assertNotNull(cliente.telefonoProperty());
        assertNotNull(cliente.correoProperty());
    }
}
