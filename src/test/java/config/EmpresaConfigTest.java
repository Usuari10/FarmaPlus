package config;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class EmpresaConfigTest {

    @Test
    void datosAcademicosPrincipalesEstanConfigurados() {
        assertEquals("Farma Plus", EmpresaConfig.NOMBRE_COMERCIAL);
        assertEquals("Farma Plus S.A.C.", EmpresaConfig.RAZON_SOCIAL);
        assertEquals("13579246810", EmpresaConfig.RUC);
        assertEquals(new BigDecimal("0.10"), EmpresaConfig.TASA_IGV);
    }

    @Test
    void direccionCompletaIncluyeUbicacion() {
        String direccion = EmpresaConfig.direccionCompleta();

        assertTrue(direccion.contains("Av. Intiwatana"));
        assertTrue(direccion.contains("El Tambo"));
        assertTrue(direccion.contains("Huancayo"));
        assertTrue(direccion.contains("Junín"));
    }
}
