package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Configuración central de la conexión.
 * Puede sobrescribirse con variables de entorno sin modificar el código:
 * FARMA_DB_URL, FARMA_DB_USER y FARMA_DB_PASSWORD.
 */
public final class ConexionBD {

    private static final String URL = valorConfiguracion(
            "FARMA_DB_URL",
            "jdbc:mysql://127.0.0.1:3306/farmacia_final"
                    + "?useSSL=false"
                    + "&serverTimezone=America/Lima"
                    + "&allowPublicKeyRetrieval=true"
                    + "&characterEncoding=UTF-8"
    );
    private static final String USUARIO = valorConfiguracion("FARMA_DB_USER", "root");
    private static final String PASSWORD = valorConfiguracion("FARMA_DB_PASSWORD", "");

    private ConexionBD() {
    }

    public static Connection conectar() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, USUARIO, PASSWORD);
        } catch (ClassNotFoundException e) {
            System.err.println("No se encontró el controlador JDBC de MySQL.");
        } catch (SQLException e) {
            System.err.println("No se pudo conectar con farmacia_final: " + e.getMessage());
        }
        return null;
    }

    public static void cerrar(Connection connection) {
        if (connection == null) return;
        try {
            if (!connection.isClosed()) connection.close();
        } catch (SQLException e) {
            System.err.println("No se pudo cerrar la conexión: " + e.getMessage());
        }
    }

    public static boolean probarConexion() {
        try (Connection connection = conectar()) {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    private static String valorConfiguracion(String nombre, String valorPredeterminado) {
        String valor = System.getenv(nombre);
        return valor == null || valor.isBlank() ? valorPredeterminado : valor.trim();
    }
}
