package config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Pruebas unitarias que no requieren una base de datos activa.
 * La conexión real se valida en ConexionBDIT.
 */
class ConexionBDTest {

    @Test
    void cerrarConNullNoLanzaExcepcion() {
        assertDoesNotThrow(() -> ConexionBD.cerrar(null));
    }
}
