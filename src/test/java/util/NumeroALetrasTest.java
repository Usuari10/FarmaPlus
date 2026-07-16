package util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NumeroALetrasTest {

    @Test
    void convierteImporteConCentimos() {
        assertEquals(
                "NUEVE CON 50/100 SOLES",
                NumeroALetras.importe(new BigDecimal("9.50"))
        );
    }

    @Test
    void convierteCero() {
        assertEquals(
                "CERO CON 00/100 SOLES",
                NumeroALetras.importe(BigDecimal.ZERO)
        );
    }

    @Test
    void valorNuloSeTrataComoCero() {
        assertEquals(
                "CERO CON 00/100 SOLES",
                NumeroALetras.importe(null)
        );
    }
}
