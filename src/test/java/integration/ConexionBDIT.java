package integration;

import config.ConexionBD;
import org.junit.jupiter.api.Test;

import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Prueba de integración opcional. Requiere MySQL, farmacia_final y el driver.
 * Maven Surefire no ejecuta archivos *IT durante "mvn test".
 */
class ConexionBDIT {

    @Test
    void conectaConFarmaciaFinal() throws Exception {
        Connection conexion = ConexionBD.conectar();
        assertNotNull(
                conexion,
                "No fue posible conectar con farmacia_final. Inicia MySQL y revisa ConexionBD."
        );

        try (conexion) {
            assertFalse(conexion.isClosed());
        }
    }
}
