// MainController.java

package controller;

import app.Main;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import model.Cliente;
import model.Producto;
import model.Usuario;
import util.DataStore;
import util.Permisos;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainController {

    @FXML
    private StackPane contentArea;

    @FXML
    private TextField txtBusquedaGlobal;

    @FXML
    private Button btnDashboard;

    @FXML
    private Button btnPos;

    @FXML
    private Button btnProducts;

    @FXML
    private Button btnCustomers;

    @FXML
    private Button btnReports;

    @FXML
    private Button btnSettings;

    @FXML
    private Button btnGestion;

    @FXML
    private Label lblUsuarioActual, lblRolActual;

    private final ContextMenu menuResultados = new ContextMenu();

    private Runnable primeraAccionBusqueda;

    @FXML
    public void initialize() {
        cargarUsuarioYPermisos();
        loadView("/view/Dashboard.fxml", btnDashboard);

        menuResultados.setAutoHide(true);

        txtBusquedaGlobal.textProperty().addListener(
                (observable, valorAnterior, valorNuevo) ->
                        buscarProductosYClientes(valorNuevo)
        );

        txtBusquedaGlobal.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                menuResultados.hide();
                txtBusquedaGlobal.clear();
            }
        });

        txtBusquedaGlobal.focusedProperty().addListener(
                (observable, valorAnterior, tieneFoco) -> {
                    if (!tieneFoco) {
                        menuResultados.hide();
                    }
                }
        );
    }

    private void buscarProductosYClientes(String texto) {
        menuResultados.hide();
        primeraAccionBusqueda = null;

        String busqueda = normalizar(texto);

        if (busqueda.isBlank()) {
            return;
        }

        List<MenuItem> resultados = new ArrayList<>();

        agregarResultadosProductos(busqueda, resultados);
        agregarResultadosClientes(busqueda, resultados);

        if (resultados.isEmpty()) {
            MenuItem sinResultados = new MenuItem(
                    "No se encontraron productos ni clientes"
            );
            sinResultados.setDisable(true);
            resultados.add(sinResultados);
        }

        menuResultados.getItems().setAll(resultados);

        if (txtBusquedaGlobal.getScene() != null) {
            menuResultados.show(
                    txtBusquedaGlobal,
                    Side.BOTTOM,
                    0,
                    5
            );
        }
    }

    private void agregarResultadosProductos(
            String busqueda,
            List<MenuItem> resultados
    ) {
        List<Producto> productosEncontrados = DataStore.getInstance()
                .getInventario()
                .stream()
                .filter(this::productoActivo)
                .filter(producto -> coincideProducto(producto, busqueda))
                .limit(6)
                .toList();

        if (productosEncontrados.isEmpty()) {
            return;
        }

        MenuItem tituloProductos = new MenuItem("PRODUCTOS");
        tituloProductos.setDisable(true);
        resultados.add(tituloProductos);

        for (Producto producto : productosEncontrados) {
            String codigo = valorSeguro(producto.getCodigo(), "SIN CÓDIGO");
            String nombre = valorSeguro(producto.getNombre(), "Sin nombre");

            MenuItem item = new MenuItem(
                    "Producto: " + codigo
                            + " - " + nombre
                            + " | Stock: " + producto.getStock()
            );

            Runnable accion = () -> abrirProducto(producto);

            if (primeraAccionBusqueda == null) {
                primeraAccionBusqueda = accion;
            }

            item.setOnAction(event -> accion.run());
            resultados.add(item);
        }
    }

    private void agregarResultadosClientes(
            String busqueda,
            List<MenuItem> resultados
    ) {
        List<Cliente> clientesEncontrados = DataStore.getInstance()
                .getClientes()
                .stream()
                .filter(this::clienteActivo)
                .filter(cliente -> coincideCliente(cliente, busqueda))
                .limit(6)
                .toList();

        if (clientesEncontrados.isEmpty()) {
            return;
        }

        MenuItem tituloClientes = new MenuItem("CLIENTES");
        tituloClientes.setDisable(true);
        resultados.add(tituloClientes);

        for (Cliente cliente : clientesEncontrados) {
            String dni = valorSeguro(cliente.getDni(), "SIN DOCUMENTO");
            String nombre = valorSeguro(
                    cliente.getNombreCompleto(),
                    "Sin nombre"
            );

            MenuItem item = new MenuItem(
                    "Cliente: " + dni + " - " + nombre
            );

            Runnable accion = () -> abrirCliente(cliente);

            if (primeraAccionBusqueda == null) {
                primeraAccionBusqueda = accion;
            }

            item.setOnAction(event -> accion.run());
            resultados.add(item);
        }
    }

    private boolean coincideProducto(
            Producto producto,
            String busqueda
    ) {
        return contiene(producto.getCodigo(), busqueda)
                || contiene(producto.getNombre(), busqueda)
                || contiene(producto.getLaboratorio(), busqueda)
                || contiene(producto.getCategoria(), busqueda)
                || contiene(producto.getCategoriaNombre(), busqueda);
    }

    private boolean coincideCliente(
            Cliente cliente,
            String busqueda
    ) {
        return contiene(cliente.getDni(), busqueda)
                || contiene(cliente.getNombre(), busqueda)
                || contiene(cliente.getApellido(), busqueda)
                || contiene(cliente.getNombreCompleto(), busqueda)
                || contiene(cliente.getTelefono(), busqueda)
                || contiene(cliente.getCorreo(), busqueda);
    }

    private boolean productoActivo(Producto producto) {
        return producto != null
                && (
                producto.getEstado() == null
                        || producto.getEstado().isBlank()
                        || producto.getEstado().equalsIgnoreCase("activo")
        );
    }

    private boolean clienteActivo(Cliente cliente) {
        return cliente != null
                && (
                cliente.getEstado() == null
                        || cliente.getEstado().isBlank()
                        || cliente.getEstado().equalsIgnoreCase("activo")
        );
    }

    private boolean contiene(String valor, String busqueda) {
        return valor != null
                && normalizar(valor).contains(busqueda);
    }

    private String normalizar(String valor) {
        if (valor == null) {
            return "";
        }

        return valor
                .trim()
                .toLowerCase(Locale.ROOT);
    }

    private String valorSeguro(String valor, String valorDefecto) {
        if (valor == null || valor.isBlank()) {
            return valorDefecto;
        }

        return valor;
    }

    @FXML
    private void ejecutarBusquedaGlobal() {
        if (primeraAccionBusqueda != null) {
            menuResultados.hide();
            primeraAccionBusqueda.run();
        }
    }

    private void abrirProducto(Producto producto) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/view/Productos.fxml")
            );

            Node vista = loader.load();

            ProductosController controller = loader.getController();

            contentArea.getChildren().setAll(vista);
            updateActiveButton(btnProducts);

            String criterio = producto.getCodigo();

            if (criterio == null || criterio.isBlank()) {
                criterio = producto.getNombre();
            }

            controller.buscarDesdeBarra(criterio);

            txtBusquedaGlobal.clear();
            menuResultados.hide();

        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private void abrirCliente(Cliente cliente) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/view/Clientes.fxml")
            );

            Node vista = loader.load();

            ClientesController controller = loader.getController();

            contentArea.getChildren().setAll(vista);
            updateActiveButton(btnCustomers);

            String criterio = cliente.getDni();

            if (criterio == null || criterio.isBlank()) {
                criterio = cliente.getNombreCompleto();
            }

            controller.buscarDesdeBarra(criterio);

            txtBusquedaGlobal.clear();
            menuResultados.hide();

        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    @FXML
    private void showDashboard() {
        loadView("/view/Dashboard.fxml", btnDashboard);
    }

    @FXML
    private void showPos() {
        loadView("/view/Pos.fxml", btnPos);
    }

    @FXML
    private void showProducts() {
        loadView("/view/Productos.fxml", btnProducts);
    }

    @FXML
    private void showCustomers() {
        loadView("/view/Clientes.fxml", btnCustomers);
    }

    @FXML
    private void showReports() {
        loadView("/view/Reportes.fxml", btnReports);
    }

    @FXML
    private void showGestion() {
        loadView("/view/Gestion.fxml", btnGestion);
    }

    @FXML
    private void showSettings() {
        loadView("/view/Configuracion.fxml", btnSettings);
    }

    @FXML
    private void logout() {
        Main.mostrarLogin();
    }

    private void loadView(
            String fxmlPath,
            Button activeButton
    ) {
        try {
            Node view = FXMLLoader.load(
                    getClass().getResource(fxmlPath)
            );

            contentArea.getChildren().setAll(view);
            updateActiveButton(activeButton);

        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private void updateActiveButton(Button activeButton) {
        Button[] botones = {
                btnDashboard,
                btnPos,
                btnProducts,
                btnCustomers,
                btnReports,
                btnGestion,
                btnSettings
        };

        for (Button boton : botones) {
            if (boton != null) {
                boton.getStyleClass().remove("active");
            }
        }

        if (activeButton != null
                && !activeButton.getStyleClass().contains("active")) {
            activeButton.getStyleClass().add("active");
        }
    }
    private void cargarUsuarioYPermisos() {
        Usuario usuario = DataStore.getInstance().getUsuarioActual();
        if (usuario != null) {
            if (lblUsuarioActual != null) lblUsuarioActual.setText(usuario.getNombreCompleto());
            if (lblRolActual != null) lblRolActual.setText(nombreRol(usuario.getRol()));
        }
        if (btnProducts != null) btnProducts.setDisable(!Permisos.puedeGestionarProductos());
        if (btnReports != null) btnReports.setDisable(!Permisos.puedeVerReportes());
        if (btnSettings != null) btnSettings.setDisable(!Permisos.esAdmin());
    }

    private String nombreRol(String rol) {
        if (rol == null) return "Usuario";
        return switch (rol) {
            case Permisos.ADMIN -> "Administrador";
            case Permisos.FARMACEUTICO -> "Farmacéutico";
            case Permisos.CAJERO -> "Cajero";
            default -> "Vendedor";
        };
    }

}