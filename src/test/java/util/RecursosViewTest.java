package util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Verifica que los FXML y el CSS estén incluidos en src/main/resources. */
class RecursosViewTest {

    @Test
    void archivosFxmlExistenEnClasspath() {
        String[] rutas = {
                Views.LOGIN,
                Views.MAIN_LAYOUT,
                Views.DASHBOARD,
                Views.POS,
                Views.PRODUCTOS,
                Views.CLIENTES,
                Views.REPORTES,
                Views.CONFIGURACION,
                Views.GESTION
        };

        for (String ruta : rutas) {
            assertNotNull(
                    RecursosViewTest.class.getResource(ruta),
                    "No se encontró el recurso: " + ruta
            );
        }
    }

    @Test
    void archivoCssExisteEnClasspath() {
        assertNotNull(
                RecursosViewTest.class.getResource(Views.STYLES),
                "No se encontró el recurso: " + Views.STYLES
        );
    }
}
