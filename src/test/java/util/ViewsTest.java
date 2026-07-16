package util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ViewsTest {

    @Test
    void testRutasFXMLNoNulas() {
        assertNotNull(Views.LOGIN);
        assertNotNull(Views.MAIN_LAYOUT);
        assertNotNull(Views.DASHBOARD);
        assertNotNull(Views.POS);
        assertNotNull(Views.PRODUCTOS);
        assertNotNull(Views.CLIENTES);
        assertNotNull(Views.REPORTES);
        assertNotNull(Views.CONFIGURACION);
    }

    @Test
    void testRutasFXMLTerminanEnExtensionCorrecta() {
        assertTrue(Views.LOGIN.endsWith(".fxml"));
        assertTrue(Views.DASHBOARD.endsWith(".fxml"));
        assertTrue(Views.POS.endsWith(".fxml"));
    }

    @Test
    void testRutaCSS() {
        assertEquals("/css/styles.css", Views.STYLES);
    }

    @Test
    void testTitulos() {
        assertEquals("FarmaPlus - Acceso al Sistema", Views.TITLE_LOGIN);
        assertEquals("FarmaPlus - Sistema de Gestión", Views.TITLE_DASHBOARD);
        assertEquals("FarmaPlus - Punto de Venta", Views.TITLE_POS);
    }
}
