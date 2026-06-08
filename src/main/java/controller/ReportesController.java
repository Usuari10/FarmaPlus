package controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import model.Venta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.VentaService;
import util.DataStore;
import util.ExcelExporter;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReportesController {

    private static final Logger log = LoggerFactory.getLogger(ReportesController.class);

    @FXML private TableView<Venta> tablaVentas;
    @FXML private TableColumn<Venta, String> colFolio, colFecha, colCliente, colEstado, colSerie, colCorrelativo;
    @FXML private TableColumn<Venta, Double> colTotal;

    @FXML private Label lblIngresosTotales;
    @FXML private Label lblNumeroVentas;
    @FXML private Label lblProductosVendidos;
    @FXML private Label lblTicketPromedio;

    @FXML private DatePicker datePicker;

    private ObservableList<Venta> listaVentas;
    private VentaService ventaService;
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final DecimalFormat df = new DecimalFormat("###,##0.00");

    // ─────────────────────────────────────────────────────────────
    // Inicialización
    // ─────────────────────────────────────────────────────────────

    @FXML
    public void initialize() {
        log.info("Inicializando ReportesController");
        listaVentas  = FXCollections.observableArrayList();
        ventaService = DataStore.getInstance().getVentaService();
        configurarTabla();

        if (datePicker != null) datePicker.setValue(LocalDate.now());
        cargarDatosReportes(LocalDate.now());
    }

    // ─────────────────────────────────────────────────────────────
    // Configuración de tabla
    // ─────────────────────────────────────────────────────────────

    private void configurarTabla() {
        colFolio.setCellValueFactory(cell -> cell.getValue().folioProperty());

        colFecha.setCellValueFactory(cell -> {
            LocalDateTime fe    = cell.getValue().getFechaEmision();
            String        texto = cell.getValue().getFechaTexto();
            if (texto != null)
                return new javafx.beans.property.SimpleStringProperty(texto);
            if (fe != null)
                return new javafx.beans.property.SimpleStringProperty(fe.format(formatter));
            return new javafx.beans.property.SimpleStringProperty("");
        });

        colCliente.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getClienteNombre() != null
                                ? cell.getValue().getClienteNombre()
                                : "Consumidor Final"
                ));

        colTotal.setCellValueFactory(cell -> cell.getValue().totalProperty().asObject());
        colEstado.setCellValueFactory(cell -> cell.getValue().estadoProperty());

        colSerie.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getSerie() != null ? cell.getValue().getSerie() : ""
                ));

        colCorrelativo.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        String.valueOf(cell.getValue().getCorrelativo())
                ));

        // Colorear filas anuladas en rojo
        tablaVentas.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Venta item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else if ("anulado".equalsIgnoreCase(item.getEstadoPago())) {
                    setStyle("-fx-background-color: #FFF5F5; -fx-text-fill: #C53030;");
                } else {
                    setStyle("");
                }
            }
        });

        tablaVentas.setItems(listaVentas);
    }

    // ─────────────────────────────────────────────────────────────
    // Carga de datos
    // ─────────────────────────────────────────────────────────────

    private void cargarDatosReportes(LocalDate fecha) {
        log.info("Cargando reportes para fecha: {}", fecha);
        try {
            List<Venta> ventas = ventaService.obtenerPorFecha(fecha, fecha);

            BigDecimal ingresos      = BigDecimal.ZERO;
            int        totalProductos = 0;

            for (Venta v : ventas) {
                if ("pagado".equals(v.getEstadoPago()) && v.getTotalFinal() != null)
                    ingresos = ingresos.add(v.getTotalFinal());
                if (v.getDetalles() != null)
                    for (model.DetalleVenta d : v.getDetalles())
                        totalProductos += d.getCantidad();
            }

            int        numVentas      = ventas.size();
            BigDecimal ticketPromedio = numVentas > 0
                    ? ingresos.divide(BigDecimal.valueOf(numVentas), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            if (lblIngresosTotales  != null) lblIngresosTotales.setText("S/ "  + df.format(ingresos));
            if (lblNumeroVentas     != null) lblNumeroVentas.setText(String.valueOf(numVentas));
            if (lblProductosVendidos!= null) lblProductosVendidos.setText(String.valueOf(totalProductos));
            if (lblTicketPromedio   != null) lblTicketPromedio.setText("S/ "   + df.format(ticketPromedio));

            listaVentas.setAll(ventas);
            log.info("Reporte cargado: {} ventas, ingresos S/ {}", numVentas, df.format(ingresos));

        } catch (Exception e) {
            log.error("Error al cargar reportes para {}: {}", fecha, e.getMessage(), e);
            mostrarAlerta("Error", "No se pudieron cargar los reportes: " + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Acciones del usuario
    // ─────────────────────────────────────────────────────────────

    @FXML
    private void actualizarReportes() {
        LocalDate fecha = datePicker != null ? datePicker.getValue() : LocalDate.now();
        if (fecha == null) fecha = LocalDate.now();
        cargarDatosReportes(fecha);
    }

    @FXML
    private void filtrarPorFecha() {
        actualizarReportes();
    }

    @FXML
    private void exportarPDF() {
        log.info("Exportación PDF solicitada — no implementado aún");
        mostrarInfo("Funcionalidad de exportación PDF en desarrollo.");
    }

    /**
     * Exporta las ventas visibles a un archivo .xlsx.
     * Abre un FileChooser para que el usuario elija dónde guardar.
     */
    @FXML
    private void exportarExcel() {
        if (listaVentas.isEmpty()) {
            mostrarAlerta("Sin datos", "No hay ventas para exportar en la fecha seleccionada.");
            return;
        }

        LocalDate fechaReporte = datePicker != null && datePicker.getValue() != null
                ? datePicker.getValue()
                : LocalDate.now();

        // FileChooser
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Guardar reporte Excel");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Excel 2007+ (*.xlsx)", "*.xlsx")
        );
        chooser.setInitialFileName("Reporte_" + fechaReporte + ".xlsx");

        Window ventana = tablaVentas.getScene().getWindow();
        File archivo = chooser.showSaveDialog(ventana);

        if (archivo == null) {
            log.info("Exportación Excel cancelada por el usuario");
            return;
        }

        // Asegurar extensión
        if (!archivo.getName().toLowerCase().endsWith(".xlsx"))
            archivo = new File(archivo.getAbsolutePath() + ".xlsx");

        // Exportar
        log.info("Exportando {} ventas a: {}", listaVentas.size(), archivo.getAbsolutePath());
        try {
            ExcelExporter.exportarVentas(listaVentas, fechaReporte, archivo);
            log.info("Exportación completada: {}", archivo.getAbsolutePath());
            mostrarExito("Archivo generado correctamente:\n" + archivo.getAbsolutePath());
        } catch (Exception e) {
            log.error("Error al exportar Excel: {}", e.getMessage(), e);
            mostrarAlerta("Error al exportar",
                    "No se pudo generar el archivo Excel.\n" + e.getMessage());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Alertas
    // ─────────────────────────────────────────────────────────────

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.WARNING, mensaje);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.show();
    }

    private void mostrarInfo(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, mensaje);
        alert.setHeaderText(null);
        alert.show();
    }

    private void mostrarExito(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Exportación completada");
        alert.setHeaderText("✅ Excel generado");
        alert.setContentText(mensaje);
        alert.show();
    }
}