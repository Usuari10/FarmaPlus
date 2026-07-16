package controller;

import config.EmpresaConfig;
import dao.impl.ClienteDAOImpl;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import model.Cliente;
import model.DetalleVenta;
import model.Producto;
import model.Usuario;
import model.Venta;
import util.ComprobantePdfGenerator;
import util.DataStore;
import util.UblXmlGenerator;
import service.GestionService;
import service.AuditoriaService;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
    @FXML private ComboBox<String> cbTipoDocumento;
    @FXML private ComboBox<String> cbMetodoPago;
    @FXML private ComboBox<String> cbFormatoPdf;
    @FXML private ComboBox<String> cbModoEmision;
    @FXML private VBox facturaBox;
    @FXML private TextField txtRucCliente;
    @FXML private TextField txtRazonSocial;
    @FXML private TextField txtNumeroReceta;

    private Cliente clienteActual;
    private final GestionService gestionService = new GestionService();
    private ObservableList<DetalleVenta> carrito;

    @FXML
    public void initialize() {
        carrito = FXCollections.observableArrayList();
        configurarTabla();
        configurarComprobante();

        DataStore.getInstance().getInventario().setAll(
                new dao.impl.ProductoDAOImpl().listarConStock()
        );
        cargarProductos(DataStore.getInstance().getInventario());
        txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> filtrarProductos(newVal));
    }

    private void configurarComprobante() {
        cbTipoDocumento.setItems(FXCollections.observableArrayList("Boleta", "Factura"));
        cbTipoDocumento.setValue("Boleta");
        cbMetodoPago.setItems(FXCollections.observableArrayList(
                "Efectivo", "Tarjeta", "Transferencia", "Yape", "Plin"
        ));
        cbMetodoPago.setValue("Efectivo");
        cbFormatoPdf.setItems(FXCollections.observableArrayList("A4", "Ticket 80 mm", "Ambos"));
        cbFormatoPdf.setValue("Ambos");
        cbModoEmision.setItems(FXCollections.observableArrayList("Interno", "Beta SUNAT académico"));
        cbModoEmision.setValue("Interno");

        cbTipoDocumento.valueProperty().addListener((obs, anterior, actual) -> {
            boolean factura = "Factura".equalsIgnoreCase(actual);
            facturaBox.setVisible(factura);
            facturaBox.setManaged(factura);
        });
    }

    private void configurarTabla() {
        colProducto.setCellValueFactory(cellData -> {
            DetalleVenta detalle = cellData.getValue();
            if (detalle.getProducto() != null) return detalle.getProducto().nombreProperty();
            return new javafx.beans.property.SimpleStringProperty(detalle.getMedicamentoNombre());
        });
        colCant.setCellValueFactory(cellData -> cellData.getValue().cantidadProperty().asObject());
        colSubtotal.setCellValueFactory(cellData -> cellData.getValue().subtotalProperty().asObject());
        tablaCarrito.setItems(carrito);
    }

    private void cargarProductos(ObservableList<Producto> lista) {
        productsFlowPane.getChildren().clear();
        for (Producto producto : lista) {
            productsFlowPane.getChildren().add(crearTarjetaProducto(producto));
        }
    }

    private VBox crearTarjetaProducto(Producto producto) {
        VBox card = new VBox(8);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(15));
        card.setPrefWidth(200);

        Label codigo = new Label("Código: " + valor(producto.getCodigo(), String.valueOf(producto.getIdMedicamento())));
        codigo.setStyle("-fx-text-fill: #A0AEC0; -fx-font-size: 11px;");

        Label nombre = new Label(producto.getNombre());
        nombre.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #2D3748;");
        nombre.setWrapText(true);

        Label precio = new Label(String.format("S/ %.2f", producto.getPrecio()));
        precio.setStyle("-fx-text-fill: #00796B; -fx-font-weight: bold; -fx-font-size: 16px;");

        Label stock = new Label("Stock: " + producto.getStock());
        Label receta = new Label(producto.isRequiereReceta() ? "REQUIERE RECETA" : "Venta libre");
        receta.setStyle(producto.isRequiereReceta()
                ? "-fx-text-fill:#C05621;-fx-font-size:10px;-fx-font-weight:bold;"
                : "-fx-text-fill:#718096;-fx-font-size:10px;");
        stock.setStyle("-fx-text-fill: #718096;");

        Button agregar = new Button("+ Agregar");
        agregar.getStyleClass().add("btn-primary");
        agregar.setMaxWidth(Double.MAX_VALUE);
        agregar.setDisable(producto.getStock() <= 0);
        producto.stockProperty().addListener((obs, oldVal, newVal) -> {
            stock.setText("Stock: " + newVal);
            agregar.setDisable(newVal.intValue() <= 0);
        });
        agregar.setOnAction(event -> agregarAlCarrito(producto));

        card.getChildren().addAll(codigo, nombre, precio, stock, receta, agregar);
        return card;
    }

    private void agregarAlCarrito(Producto producto) {
        int stockPorLotes = gestionService.obtenerStockVigentePorLotes(producto.getIdMedicamento());
        int stockDisponible = stockPorLotes >= 0
                ? Math.min(producto.getStock(), stockPorLotes)
                : producto.getStock();

        if (stockPorLotes < 0 && producto.getFechaVencimiento() != null
                && producto.getFechaVencimiento().isBefore(LocalDate.now())) {
            mostrarAlerta("Producto vencido", "No se puede vender " + producto.getNombre()
                    + ".\nVenció: " + producto.getFechaVencimiento());
            return;
        }
        if (stockDisponible <= 0) {
            mostrarAlerta("Sin stock vigente", "El producto " + producto.getNombre()
                    + " no tiene unidades disponibles en lotes vigentes.");
            return;
        }

        for (DetalleVenta detalle : carrito) {
            if (detalle.getProducto().getIdMedicamento() == producto.getIdMedicamento()) {
                if (detalle.getCantidad() + 1 > stockDisponible) {
                    mostrarAlerta("Stock vigente insuficiente",
                            "No hay suficiente stock vigente de " + producto.getNombre()
                                    + "\nDisponible por lote: " + stockDisponible);
                    return;
                }
                detalle.setCantidad(detalle.getCantidad() + 1);
                actualizarTotales();
                tablaCarrito.refresh();
                return;
            }
        }

        carrito.add(new DetalleVenta(producto, 1));
        actualizarTotales();
        tablaCarrito.refresh();
    }

    @FXML
    private void vaciarCarrito() {
        carrito.clear();
        actualizarTotales();
        limpiarCliente();
    }

    private void actualizarTotales() {
        double total = carrito.stream().mapToDouble(d -> d.getSubtotal().doubleValue()).sum();
        double divisor = BigDecimal.ONE.add(EmpresaConfig.TASA_IGV).doubleValue();
        double base = total / divisor;
        double igv = total - base;
        lblSubtotal.setText(String.format("S/ %.2f", base));
        lblIgv.setText(String.format("S/ %.2f", igv));
        lblTotal.setText(String.format("S/ %.2f", total));
    }

    private void filtrarProductos(String query) {
        if (query == null || query.isBlank()) {
            cargarProductos(DataStore.getInstance().getInventario());
            return;
        }
        String busqueda = query.trim().toLowerCase();
        ObservableList<Producto> filtrados = FXCollections.observableArrayList();
        for (Producto producto : DataStore.getInstance().getInventario()) {
            if (contiene(producto.getNombre(), busqueda)
                    || contiene(producto.getCodigo(), busqueda)
                    || String.valueOf(producto.getIdMedicamento()).contains(busqueda)) {
                filtrados.add(producto);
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

        boolean factura = "Factura".equalsIgnoreCase(cbTipoDocumento.getValue());
        if (factura && !validarFactura()) return;
        if (gestionService.obtenerCajaAbierta() == null) {
            mostrarAlerta("Caja cerrada", "Debe abrir la caja desde Gestión Integral antes de registrar ventas.");
            return;
        }
        if (!validarRecetasDelCarrito()) return;

        Venta venta = construirVenta(factura);
        final int idPedido;
        try {
            idPedido = DataStore.getInstance().getVentaService().procesarVenta(venta);
        } catch (IllegalArgumentException e) {
            mostrarAlerta("Error de validación", e.getMessage());
            return;
        } catch (RuntimeException e) {
            mostrarAlerta("Error al registrar la venta", e.getMessage());
            return;
        }

        consumirRecetasDelCarrito();
        AuditoriaService.registrar("VENTAS", "REGISTRAR", "pedido", String.valueOf(idPedido), "Total S/ " + venta.getTotalFinal());

        List<File> generados = new ArrayList<>();
        String errorDocumento = null;
        try {
            generados = generarDocumentos(venta);
        } catch (Exception e) {
            errorDocumento = e.getMessage();
        }

        StringBuilder mensaje = new StringBuilder()
                .append("Venta registrada correctamente.\n")
                .append("Pedido N°: ").append(idPedido).append("\n")
                .append("Comprobante: ").append(venta.getNumeroDocumento()).append("\n")
                .append("Total: S/ ").append(String.format("%.2f", venta.getTotalFinal().doubleValue()));

        if (!generados.isEmpty()) {
            mensaje.append("\n\nArchivos generados:");
            for (File archivo : generados) mensaje.append("\n- ").append(archivo.getAbsolutePath());
        }
        if (errorDocumento != null) {
            mensaje.append("\n\nLa venta quedó guardada, pero no se pudo generar algún archivo PDF/XML: ")
                    .append(errorDocumento)
                    .append("\nPuede reimprimirlo desde Reportes.");
        }

        mostrarExito(mensaje.toString());
        finalizarVenta();
    }

    private Venta construirVenta(boolean factura) {
        Venta venta = new Venta();
        venta.setTipoDocumento(factura ? "factura" : "boleta");
        venta.setMetodoPago(cbMetodoPago.getValue().toLowerCase());
        venta.setIdUsuario(DataStore.getInstance().getIdUsuarioActual());
        venta.setDescuento(BigDecimal.ZERO);
        venta.setFechaPedido(LocalDateTime.now());
        venta.setFechaEmision(LocalDateTime.now());

        Usuario usuario = DataStore.getInstance().getUsuarioActual();
        if (usuario != null) venta.setVendedorNombre(usuario.getNombreCompleto());

        if (clienteActual != null) {
            venta.setIdCliente(clienteActual.getIdCliente());
            venta.setClienteNombre(clienteActual.getNombreCompleto());
            venta.setClienteDocumento(clienteActual.getDni());
        } else {
            venta.setClienteNombre("Consumidor Final");
        }

        if (factura) {
            venta.setRucCliente(txtRucCliente.getText().trim());
            venta.setRazonSocial(txtRazonSocial.getText().trim());
            venta.setClienteNombre(txtRazonSocial.getText().trim());
            venta.setClienteDocumento(txtRucCliente.getText().trim());
        }

        for (DetalleVenta item : carrito) {
            venta.getDetalles().add(new DetalleVenta(
                    item.getProducto().getIdMedicamento(),
                    item.getProducto().getNombre(),
                    item.getCantidad(),
                    BigDecimal.valueOf(item.getProducto().getPrecio())
            ));
        }
        venta.calcularTotales();
        return venta;
    }

    private boolean validarFactura() {
        String ruc = txtRucCliente.getText() == null ? "" : txtRucCliente.getText().trim();
        String razon = txtRazonSocial.getText() == null ? "" : txtRazonSocial.getText().trim();
        if (!ruc.matches("\\d{11}")) {
            mostrarAlerta("RUC inválido", "La factura requiere un RUC de 11 dígitos.");
            return false;
        }
        if (razon.length() < 3) {
            mostrarAlerta("Razón social requerida", "Ingrese la razón social del cliente.");
            return false;
        }
        return true;
    }

    private List<File> generarDocumentos(Venta venta) throws Exception {
        List<File> archivos = new ArrayList<>();
        Path carpeta = Paths.get(System.getProperty("user.home"), "FarmaPlus", "Comprobantes", LocalDate.now().toString());
        Files.createDirectories(carpeta);
        String base = venta.getTipoDocumento() + "_" + venta.getNumeroDocumento();
        String formato = cbFormatoPdf.getValue();

        if ("A4".equals(formato) || "Ambos".equals(formato)) {
            File pdfA4 = carpeta.resolve(base + "_A4.pdf").toFile();
            ComprobantePdfGenerator.generarA4(venta, pdfA4);
            archivos.add(pdfA4);
        }
        if ("Ticket 80 mm".equals(formato) || "Ambos".equals(formato)) {
            File ticket = carpeta.resolve(base + "_Ticket80mm.pdf").toFile();
            ComprobantePdfGenerator.generarTicket80mm(venta, ticket);
            archivos.add(ticket);
        }
        if ("Beta SUNAT académico".equals(cbModoEmision.getValue())) {
            File ublDir = carpeta.resolve("UBL_BETA_ACADEMICO").toFile();
            archivos.add(UblXmlGenerator.generarXmlAcademico(venta, ublDir));
            archivos.add(UblXmlGenerator.generarZipBetaAcademico(venta, ublDir));
        }
        return archivos;
    }

    private void finalizarVenta() {
        carrito.clear();
        actualizarTotales();
        DataStore.getInstance().getInventario().setAll(new dao.impl.ProductoDAOImpl().listarConStock());
        cargarProductos(DataStore.getInstance().getInventario());
        limpiarCliente();
        txtRucCliente.clear();
        txtRazonSocial.clear();
        txtNumeroReceta.clear();
    }


    private boolean validarRecetasDelCarrito() {
        for (DetalleVenta item : carrito) {
            Producto producto = item.getProducto();
            if (producto != null && producto.isRequiereReceta()) {
                String numero = txtNumeroReceta.getText() == null ? "" : txtNumeroReceta.getText().trim();
                if (!gestionService.recetaValidaPara(numero, producto.getIdMedicamento(), item.getCantidad())) {
                    mostrarAlerta("Receta requerida", "El medicamento " + producto.getNombre()
                            + " requiere una receta validada y vigente con cantidad disponible.");
                    txtNumeroReceta.requestFocus();
                    return false;
                }
            }
        }
        return true;
    }

    private void consumirRecetasDelCarrito() {
        String numero = txtNumeroReceta.getText() == null ? "" : txtNumeroReceta.getText().trim();
        if (numero.isBlank()) return;
        for (DetalleVenta item : carrito) {
            Producto p = item.getProducto();
            if (p != null && p.isRequiereReceta()) {
                gestionService.consumirReceta(numero, p.getIdMedicamento(), item.getCantidad());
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
            lblCliente.setText("Cliente: No encontrado - se usará Consumidor Final");
            lblCliente.setStyle("-fx-text-fill: #E53E3E; -fx-font-size: 12px;");
            clienteActual = null;
        }
    }

    private void limpiarCliente() {
        lblCliente.setText("Cliente: Consumidor Final");
        lblCliente.setStyle("-fx-text-fill: #4A5568; -fx-font-size: 12px; -fx-font-style: italic;");
        clienteActual = null;
        txtDni.clear();
    }

    private boolean contiene(String valor, String busqueda) {
        return valor != null && valor.toLowerCase().contains(busqueda);
    }

    private String valor(String valor, String defecto) {
        return valor == null || valor.isBlank() ? defecto : valor;
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.WARNING, mensaje);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.show();
    }

    private void mostrarExito(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, mensaje);
        alert.setTitle("Venta y comprobante generados");
        alert.setHeaderText("Operación completada");
        alert.showAndWait();
    }
}
