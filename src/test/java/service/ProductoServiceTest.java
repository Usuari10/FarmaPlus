package service;

import model.Producto;
import model.Usuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import util.DataStore;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProductoServiceTest {

    @BeforeEach
    void iniciarSesionComoAdministrador() {
        Usuario admin = new Usuario();
        admin.setIdUsuario(1);
        admin.setNombreUsuario("admin-test");
        admin.setRol("ROLE_ADMIN");
        admin.setEstado("activo");
        DataStore.getInstance().setUsuarioActual(admin);
    }

    @AfterEach
    void cerrarSesionDePrueba() {
        DataStore.getInstance().setUsuarioActual(null);
    }

    @Test
    void crearServicioNoDevuelveNull() {
        assertNotNull(new ProductoService());
    }

    @Test
    void guardarRechazaNombreNulo() {
        ProductoService service = new ProductoService();
        Producto producto = new Producto();
        producto.setPrecioVenta(BigDecimal.TEN);

        assertFalse(service.guardar(producto));
    }

    @Test
    void guardarRechazaNombreVacio() {
        ProductoService service = new ProductoService();
        Producto producto = new Producto();
        producto.setNombre("   ");
        producto.setPrecioVenta(BigDecimal.TEN);

        assertFalse(service.guardar(producto));
    }

    @Test
    void guardarRechazaPrecioNulo() {
        ProductoService service = new ProductoService();
        Producto producto = new Producto();
        producto.setNombre("Paracetamol");

        assertFalse(service.guardar(producto));
    }
}
