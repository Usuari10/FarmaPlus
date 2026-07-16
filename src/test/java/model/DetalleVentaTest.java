package model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class DetalleVentaTest {

    @Test
    void testDetalleVentaInstance() {
        DetalleVenta detalle = new DetalleVenta();
        assertNotNull(detalle);
    }

    @Test
    void testConstructorBasico() {
        DetalleVenta detalle = new DetalleVenta(1, "Paracetamol", 3, BigDecimal.valueOf(5.0));

        assertEquals(1, detalle.getIdMedicamento());
        assertEquals("Paracetamol", detalle.getMedicamentoNombre());
        assertEquals(3, detalle.getCantidad());
        assertEquals(0, BigDecimal.valueOf(5.0).compareTo(detalle.getPrecioUnitario()));
    }

    @Test
    void testGetSubtotal() {
        DetalleVenta detalle = new DetalleVenta(1, "Ibuprofeno", 4, BigDecimal.valueOf(2.5));
        assertEquals(0, BigDecimal.valueOf(10.0).compareTo(detalle.getSubtotal()));
    }

    @Test
    void testGetSubtotalSinPrecioEsCero() {
        DetalleVenta detalle = new DetalleVenta();
        detalle.setCantidad(5);
        assertEquals(0, BigDecimal.ZERO.compareTo(detalle.getSubtotal()));
    }

    @Test
    void testConstructorConProducto() {
        Producto producto = new Producto("COD-010", "Amoxicilina", "Antibióticos", 20.0, 30);
        DetalleVenta detalle = new DetalleVenta(producto, 2);

        assertEquals(producto, detalle.getProducto());
        assertEquals(producto.getIdMedicamento(), detalle.getIdMedicamento());
        assertEquals(producto.getNombre(), detalle.getMedicamentoNombre());
        assertEquals(2, detalle.getCantidad());
        assertEquals(0, BigDecimal.valueOf(40.0).compareTo(detalle.getSubtotal()));
    }

    @Test
    void testPropiedadesJavaFXNoNulas() {
        DetalleVenta detalle = new DetalleVenta(1, "Loratadina", 1, BigDecimal.valueOf(8.0));
        assertNotNull(detalle.cantidadProperty());
        assertNotNull(detalle.subtotalProperty());
    }
}
