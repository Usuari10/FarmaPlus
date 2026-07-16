package service;

import model.Producto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProductoServiceTest {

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
