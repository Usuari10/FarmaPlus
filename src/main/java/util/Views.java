package util;

/**
 * Clase centralizada para todas las rutas de recursos de la aplicación
 */
public class Views {
    // Rutas FXML
    public static final String LOGIN = "/view/Login.fxml";
    public static final String MAIN_LAYOUT = "/view/MainLayout.fxml";
    public static final String DASHBOARD = "/view/Dashboard.fxml";
    public static final String POS = "/view/Pos.fxml";
    public static final String PRODUCTOS = "/view/Productos.fxml";
    public static final String CLIENTES = "/view/Clientes.fxml";
    public static final String REPORTES = "/view/Reportes.fxml";
    public static final String CONFIGURACION = "/view/Configuracion.fxml";
    public static final String GESTION = "/view/Gestion.fxml";

    // Rutas CSS
    public static final String STYLES = "/css/styles.css";

    // Títulos de ventanas
    public static final String TITLE_LOGIN = "FarmaPlus - Acceso al Sistema";
    public static final String TITLE_DASHBOARD = "FarmaPlus - Sistema de Gestión";
    public static final String TITLE_POS = "FarmaPlus - Punto de Venta";

    private Views() {
        // Constructor privado para evitar instanciación
    }
}