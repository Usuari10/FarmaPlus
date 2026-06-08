package controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.layout.FlowPane;
import model.DetalleVenta;
import model.Producto;
import util.DataStore;
import dao.impl.ClienteDAOImpl;
import java.time.LocalDateTime;

public class PosController {

    @FXML private FlowPane productsFlowPane;
    @FXML private TextField txtBuscar;
    @FXML private TableView<DetalleVenta> tablaCarrito;
    @FXML private TableColumn<DetalleVenta, String> colProducto;
    @FXML private TableColumn<DetalleVenta, Integer> colCant;
    @FXML private TableColumn<DetalleVenta, Double> colSubtotal;

    @FXML private Label lblSubtotal;
    @FXML private Label lblIgv;
    @FXML private Label lblTotal;

    @FXML private TextField txtDni;
    @FXML private Label lblCliente;
    private model.Cliente clienteActual;

    private ObservableList<DetalleVenta> carrito;

    @FXML
    public void initialize() {
        carrito = FXCollections.observableArrayList();
        configurarTabla();

        // ✅ Recargar inventario fresco desde BD siempre
        DataStore.getInstance().getInventario().setAll(
                new dao.impl.ProductoDAOImpl().listarConStock()
        );
        cargarProductos(DataStore.getInstance().getInventario());
        // Listener para búsqueda dinámica
        txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> filtrarProductos(newVal));
    }

    private void configurarTabla() {
        colProducto.setCellValueFactory(cellData -> {
            DetalleVenta dv = cellData.getValue();
            if (dv.getProducto() != null) return dv.getProducto().nombreProperty();
            return new javafx.beans.property.SimpleStringProperty(dv.getMedicamentoNombre());
        });
        colCant.setCellValueFactory(cellData -> cellData.getValue().cantidadProperty().asObject());
        colSubtotal.setCellValueFactory(cellData -> cellData.getValue().subtotalProperty().asObject());
        tablaCarrito.setItems(carrito);
    }

    private void cargarProductos(ObservableList<Producto> lista) {
        productsFlowPane.getChildren().clear();
        for (Producto p : lista) {
            productsFlowPane.getChildren().add(crearTarjetaProducto(p));
        }
    }

    private VBox crearTarjetaProducto(Producto p) {
        VBox card = new VBox(8);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(15));
        card.setPrefWidth(200);

        Label lblCode = new Label("ID: " + p.getIdMedicamento());
        lblCode.setStyle("-fx-text-fill: #A0AEC0; -fx-font-size: 11px;");

        Label lblNombre = new Label(p.getNombre());
        lblNombre.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #2D3748;");
        lblNombre.setWrapText(true);

        Label lblPrecio = new Label(String.format("S/ %.2f", p.getPrecio()));
        lblPrecio.setStyle("-fx-text-fill: #00796B; -fx-font-weight: bold; -fx-font-size: 16px;");

        Label lblStock = new Label("Stock: " + p.getStock());
        lblStock.setStyle("-fx-text-fill: #718096;");

        Button btnAdd = new Button("+ Agregar");
        btnAdd.getStyleClass().add("btn-primary");
        btnAdd.setMaxWidth(Double.MAX_VALUE);

        // Lógica de stock dinámico
        btnAdd.setDisable(p.getStock() <= 0);
        p.stockProperty().addListener((obs, oldVal, newVal) -> {
            lblStock.setText("Stock: " + newVal);
            btnAdd.setDisable(newVal.intValue() <= 0);
        });

        btnAdd.setOnAction(e -> agregarAlCarrito(p));

        card.getChildren().addAll(lblCode, lblNombre, lblPrecio, lblStock, btnAdd);
        return card;
    }

    private void agregarAlCarrito(Producto p) {
        // Verificar stock disponible
        if (p.getStock() <= 0) {
            mostrarAlerta("Sin stock", "El producto " + p.getNombre() + " no tiene stock disponible.");
            return;
        }

        boolean existe = false;
        for (DetalleVenta dv : carrito) {
            if (dv.getProducto().getIdMedicamento() == p.getIdMedicamento()) {
                // Validar que no exceda el stock
                if (dv.getCantidad() + 1 > p.getStock()) {
                    mostrarAlerta("Stock insuficiente",
                            "No hay suficiente stock de " + p.getNombre() +
                                    "\nStock disponible: " + p.getStock());
                    return;
                }
                dv.setCantidad(dv.getCantidad() + 1);
                existe = true;
                break;
            }
        }
        if (!existe) {
            carrito.add(new DetalleVenta(p, 1));
        }

        // NO descontar stock aquí - el trigger de BD lo hará al guardar
        actualizarTotales();
        tablaCarrito.refresh();
    }

    @FXML
    private void vaciarCarrito() {
        // NO devolver stock porque nunca se descontó en memoria
        carrito.clear();
        actualizarTotales();
        lblCliente.setText("Cliente: Consumidor Final");
        lblCliente.setStyle("-fx-text-fill: #4A5568; -fx-font-size: 12px; -fx-font-style: italic;");
        clienteActual = null;
        txtDni.clear();
    }

    private void actualizarTotales() {
        double total = 0;
        for (DetalleVenta dv : carrito) {
            total += dv.getSubtotal().doubleValue();
        }
        // Los precios ya incluyen IGV — extraer en lugar de sumar
        double base = total / 1.18;
        double igv  = total - base;

        lblSubtotal.setText(String.format("S/ %.2f", base));
        lblIgv.setText(String.format("S/ %.2f", igv));
        lblTotal.setText(String.format("S/ %.2f", total));
    }

    private void filtrarProductos(String query) {
        if (query == null || query.isEmpty()) {
            cargarProductos(DataStore.getInstance().getInventario());
            return;
        }
        ObservableList<Producto> filtrados = FXCollections.observableArrayList();
        for (Producto p : DataStore.getInstance().getInventario()) {
            if (p.getNombre().toLowerCase().contains(query.toLowerCase()) ||
                    String.valueOf(p.getIdMedicamento()).contains(query.toLowerCase())){
                filtrados.add(p);
            }
        }
        cargarProductos(filtrados);
    }

    @FXML
    private void procesarVenta() {
        if (carrito.isEmpty()) {
            mostrarAlerta("Carrito vacío", "Agregue productos antes de cobrar.");
            return;
        }

        // Construir la venta
        model.Venta venta = new model.Venta();
        venta.setTipoDocumento("boleta");
        venta.setMetodoPago("efectivo");
        venta.setIdUsuario(DataStore.getInstance().getIdUsuarioActual());
        venta.setDescuento(java.math.BigDecimal.ZERO);
        venta.setFechaPedido(java.time.LocalDateTime.now());

        if (clienteActual != null) {
            venta.setIdCliente(clienteActual.getIdCliente());
            venta.setClienteNombre(clienteActual.getNombreCompleto());
        } else {
            venta.setClienteNombre("Consumidor Final");
        }

        // Agregar detalles
        for (DetalleVenta dv : carrito) {
            model.DetalleVenta det = new model.DetalleVenta(
                    dv.getProducto().getIdMedicamento(),
                    dv.getProducto().getNombre(),
                    dv.getCantidad(),
                    java.math.BigDecimal.valueOf(dv.getProducto().getPrecio())
            );
            venta.getDetalles().add(det);
        }

        // Calcular totales
        venta.calcularTotales();

        // Guardar en BD (SOLO UNA VEZ)
        try {
            int idPedido = DataStore.getInstance().getVentaService().procesarVenta(venta);

            Alert alert = new Alert(Alert.AlertType.INFORMATION,
                    "¡Venta registrada!\nPedido N°: " + idPedido +
                            "\nTotal: S/ " + String.format("%.2f", venta.getTotalFinal().doubleValue()));
            alert.setHeaderText(null);
            alert.showAndWait();

            // Limpiar carrito
            carrito.clear();
            actualizarTotales();

            // Recargar inventario actualizado desde BD
            DataStore.getInstance().getInventario().setAll(
                    new dao.impl.ProductoDAOImpl().listarConStock()
            );
            cargarProductos(DataStore.getInstance().getInventario());

            // Limpiar datos del cliente
            clienteActual = null;
            txtDni.clear();
            lblCliente.setText("Cliente: Consumidor Final");
            lblCliente.setStyle("-fx-text-fill: #4A5568; -fx-font-size: 12px; -fx-font-style: italic;");

        } catch (IllegalArgumentException e) {
            mostrarAlerta("Error de validación", e.getMessage());
        } catch (RuntimeException e) {
            mostrarAlerta("Error al procesar", e.getMessage());
            // Si falló, devolver stock en memoria
            for (DetalleVenta dv : carrito) {
                dv.getProducto().setStock(dv.getProducto().getStock() + dv.getCantidad());
            }
        }
    }

    @FXML
    private void buscarCliente() {
        String dni = txtDni.getText().trim();
        if (dni.isEmpty()) {
            mostrarAlerta("DNI vacío", "Ingrese un número de DNI.");
            return;
        }
        clienteActual = new ClienteDAOImpl().buscarPorDni(dni);
        if (clienteActual != null) {
            lblCliente.setText("Cliente: " + clienteActual.getNombreCompleto());
            lblCliente.setStyle("-fx-text-fill: #00796B; -fx-font-size: 12px; -fx-font-weight: bold;");
        } else {
            lblCliente.setText("Cliente: No encontrado — se usará Consumidor Final");
            lblCliente.setStyle("-fx-text-fill: #E53E3E; -fx-font-size: 12px;");
            clienteActual = null;
        }
    }
    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.WARNING, mensaje);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.show();
    }
}