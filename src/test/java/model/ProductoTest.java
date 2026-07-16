package model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class ProductoTest {

    @Test
    void testProductoInstance() {
        Producto producto = new Producto();
        assertNotNull(producto);
    }

    @Test
    void testSetNombre() {
        Producto producto = new Producto();
        producto.setNombre("Paracetamol");
        assertEquals("Paracetamol", producto.getNombre());
    }

    @Test
    void testConstructorUI() {
        Producto producto = new Producto("COD-001", "Ibuprofeno", "Analgésicos", 12.5, 20);

        assertEquals("COD-001", producto.getCodigo());
        assertEquals("Ibuprofeno", producto.getNombre());
        assertEquals("Analgésicos", producto.getCategoria());
        assertEquals(12.5, producto.getPrecio());
        assertEquals(20, producto.getStock());
    }

    @Test
    void testConstructorUICalculaPrecioCompra() {
        Producto producto = new Producto("COD-002", "Amoxicilina", "Antibióticos", 100.0, 5);

        // precioCompra = 60% del precio de venta
        assertEquals(0, BigDecimal.valueOf(60.0).compareTo(producto.getPrecioCompra()));
    }

    @Test
    void testSetPrecioVentaActualizaPrecio() {
        Producto producto = new Producto();
        producto.setPrecioVenta(BigDecimal.valueOf(25.75));

        assertEquals(25.75, producto.getPrecio());
    }

    @Test
    void testSetStockActualizaAlias() {
        Producto producto = new Producto();
        producto.setStock(15);

        assertEquals(15, producto.getStock());
        assertEquals(15, producto.getStockActual());
    }

    @Test
    void testSetStockActualUsaAliasSetStock() {
        Producto producto = new Producto();
        producto.setStockActual(8);

        assertEquals(8, producto.getStock());
    }

    @Test
    void testSetCategoriaActualizaPropiedad() {
        Producto producto = new Producto();
        producto.setCategoria("Vitaminas");

        assertEquals("Vitaminas", producto.getCategoria());
        assertEquals("Vitaminas", producto.categoriaProperty().get());
    }

    @Test
    void testToString() {
        Producto producto = new Producto("COD-003", "Loratadina", "Antialérgicos", 8.0, 10);
        assertEquals("Loratadina (COD-003)", producto.toString());
    }

    @Test
    void testPropiedadesJavaFXNoNulas() {
        Producto producto = new Producto();
        assertNotNull(producto.codigoProperty());
        assertNotNull(producto.nombreProperty());
        assertNotNull(producto.categoriaProperty());
        assertNotNull(producto.precioProperty());
        assertNotNull(producto.stockProperty());
    }
}
