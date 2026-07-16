package service;

import model.DetalleVenta;
import model.Venta;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class VentaServiceTest {

    @Test
    void testVentaServiceInstance() {
        VentaService service = new VentaService();
        assertNotNull(service);
    }

    @Test
    void testProcesarVentaSinDetallesLanzaExcepcion() {
        VentaService service = new VentaService();
        Venta venta = new Venta();
        venta.setMetodoPago("efectivo");

        assertThrows(IllegalArgumentException.class, () -> service.procesarVenta(venta));
    }

    @Test
    void testProcesarVentaSinMetodoPagoLanzaExcepcion() {
        VentaService service = new VentaService();
        Venta venta = new Venta();
        venta.getDetalles().add(new DetalleVenta(1, "Paracetamol", 1, BigDecimal.TEN));

        assertThrows(IllegalArgumentException.class, () -> service.procesarVenta(venta));
    }

    @Test
    void testCalcularTotalIgnoraVentasAnuladas() {
        VentaService service = new VentaService();

        Venta v1 = new Venta("B001-00000001", "13/07/2026", "Cliente A", 50.0, "pagado");
        Venta v2 = new Venta("B001-00000002", "13/07/2026", "Cliente B", 30.0, "anulado");
        Venta v3 = new Venta("B001-00000003", "13/07/2026", "Cliente C", 20.0, "pagado");

        BigDecimal total = service.calcularTotal(List.of(v1, v2, v3));

        assertEquals(0, BigDecimal.valueOf(70.0).compareTo(total));
    }

    @Test
    void testCalcularTotalConListaVaciaEsCero() {
        VentaService service = new VentaService();
        BigDecimal total = service.calcularTotal(List.of());
        assertEquals(0, BigDecimal.ZERO.compareTo(total));
    }
}
