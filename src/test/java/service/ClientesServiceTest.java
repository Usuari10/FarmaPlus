package service;

import model.Cliente;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClientesServiceTest {

    @Test
    void crearServicioNoDevuelveNull() {
        assertNotNull(new ClientesService());
    }

    @Test
    void guardarRechazaNombreNulo() {
        ClientesService service = new ClientesService();
        Cliente cliente = new Cliente();
        cliente.setDni("12345678");

        assertFalse(service.guardar(cliente));
    }

    @Test
    void guardarRechazaNombreVacio() {
        ClientesService service = new ClientesService();
        Cliente cliente = new Cliente();
        cliente.setNombre("   ");
        cliente.setDni("12345678");

        assertFalse(service.guardar(cliente));
    }

    @Test
    void guardarRechazaDniNulo() {
        ClientesService service = new ClientesService();
        Cliente cliente = new Cliente();
        cliente.setNombre("Juan Pérez");

        assertFalse(service.guardar(cliente));
    }

    @Test
    void guardarRechazaDniVacio() {
        ClientesService service = new ClientesService();
        Cliente cliente = new Cliente();
        cliente.setNombre("Juan Pérez");
        cliente.setDni("  ");

        assertFalse(service.guardar(cliente));
    }
}
