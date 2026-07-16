package model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class GestionModelTest {

    @Test
    void loteConVencimientoPasadoQuedaIdentificable() {
        LoteMedicamento lote = new LoteMedicamento();
        lote.setNumeroLote("L-001");
        lote.setFechaVencimiento(LocalDate.now().minusDays(1));
        lote.setStockActual(5);
        lote.setDiasParaVencer(-1);
        assertTrue(lote.getDiasParaVencer() < 0);
        assertEquals(5, lote.getStockActual());
    }

    @Test
    void cajaCalculaMontoEsperado() {
        CajaSesion caja = new CajaSesion();
        caja.setMontoInicial(new BigDecimal("100.00"));
        caja.setVentas(new BigDecimal("250.50"));
        caja.setEgresos(new BigDecimal("20.00"));
        assertEquals(new BigDecimal("330.50"), caja.getMontoEsperado());
    }
}
