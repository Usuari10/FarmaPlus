package model;

import config.EmpresaConfig;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.*;

class VentaTest {

    @Test
    void crearVentaNoDevuelveNull() {
        assertNotNull(new Venta());
    }

    @Test
    void numeroDocumentoConSerieYCorrelativo() {
        Venta venta = new Venta();
        venta.setSerie("B001");
        venta.setCorrelativo(45);

        assertEquals("B001-00000045", venta.getNumeroDocumento());
    }

    @Test
    void numeroDocumentoSinSerieUsaIdPedido() {
        Venta venta = new Venta();
        venta.setIdPedido(99);

        assertEquals("99", venta.getNumeroDocumento());
    }

    @Test
    void folioConSerie() {
        Venta venta = new Venta();
        venta.setSerie("B001");
        venta.setCorrelativo(7);

        assertEquals("B00000007", venta.getFolio());
    }

    @Test
    void calcularTotalesUsaIgvConfigurado() {
        Venta venta = new Venta();
        venta.getDetalles().add(
                new DetalleVenta(1, "Paracetamol", 2, new BigDecimal("11.80"))
        );

        venta.calcularTotales();

        BigDecimal totalEsperado = new BigDecimal("23.60");
        BigDecimal divisor = BigDecimal.ONE.add(EmpresaConfig.TASA_IGV);
        BigDecimal subtotalEsperado = totalEsperado.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal igvEsperado = totalEsperado.subtract(subtotalEsperado)
                .setScale(2, RoundingMode.HALF_UP);

        assertEquals(0, subtotalEsperado.compareTo(venta.getSubtotal()));
        assertEquals(0, igvEsperado.compareTo(venta.getIgv()));
        assertEquals(0, totalEsperado.compareTo(venta.getTotalFinal()));
    }

    @Test
    void calcularTotalesAplicaDescuento() {
        Venta venta = new Venta();
        venta.setDescuento(new BigDecimal("5.00"));
        venta.getDetalles().add(
                new DetalleVenta(1, "Ibuprofeno", 1, new BigDecimal("15.00"))
        );

        venta.calcularTotales();

        assertEquals(0, new BigDecimal("10.00").compareTo(venta.getTotalFinal()));
    }

    @Test
    void calcularTotalesSinDetallesQuedaEnCero() {
        Venta venta = new Venta();

        venta.calcularTotales();

        assertEquals(0, new BigDecimal("0.00").compareTo(venta.getSubtotal()));
        assertEquals(0, new BigDecimal("0.00").compareTo(venta.getIgv()));
        assertEquals(0, new BigDecimal("0.00").compareTo(venta.getTotalFinal()));
    }

    @Test
    void constructorParaReporteAsignaDatos() {
        Venta venta = new Venta(
                "B001-00000010",
                "13/07/2026",
                "Cliente Test",
                150.0,
                "pagado"
        );

        assertEquals("B001", venta.getSerie());
        assertEquals(10, venta.getCorrelativo());
        assertEquals("13/07/2026", venta.getFechaTexto());
        assertEquals("Cliente Test", venta.getClienteNombre());
        assertEquals(0, new BigDecimal("150.0").compareTo(venta.getTotalFinal()));
        assertEquals("pagado", venta.getEstadoPago());
    }

    @Test
    void propiedadesJavaFxNoSonNulas() {
        Venta venta = new Venta(
                "B001-00000001",
                "13/07/2026",
                "Consumidor Final",
                10.0,
                "pagado"
        );

        assertNotNull(venta.folioProperty());
        assertNotNull(venta.fechaProperty());
        assertNotNull(venta.clienteProperty());
        assertNotNull(venta.totalProperty());
        assertNotNull(venta.estadoProperty());
    }
}
