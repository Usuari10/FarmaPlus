package service;

import model.DetalleVenta;
import model.Producto;
import model.Venta;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Flujo de negocio sin conexión a MySQL. */
class FlujoVentaTest {

    @Test
    void productoDetalleVentaCalculanTotal() {
        Producto producto = new Producto(
                "COD-100",
                "Paracetamol 500 mg",
                "Analgésicos",
                5.90,
                50
        );
        DetalleVenta detalle = new DetalleVenta(producto, 3);

        Venta venta = new Venta();
        venta.setMetodoPago("efectivo");
        venta.setTipoDocumento("boleta");
        venta.getDetalles().add(detalle);
        venta.calcularTotales();

        assertEquals(0, new BigDecimal("17.70").compareTo(detalle.getSubtotal()));
        assertNotNull(venta.getTotalFinal());
        assertEquals(0, new BigDecimal("17.70").compareTo(venta.getTotalFinal()));
    }
}
