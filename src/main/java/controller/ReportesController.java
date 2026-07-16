package controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import model.DetalleVenta;
import model.Usuario;
import model.Venta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.VentaService;
import service.GestionService;
import util.Permisos;
import util.ComprobantePdfGenerator;
import util.DataStore;
import util.ExcelExporter;
import util.ReporteVentasPdfGenerator;
import util.UblXmlGenerator;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.scene.control.TextInputDialog;

public class ReportesController {

    private static final Logger log = LoggerFactory.getLogger(ReportesController.class);

    @FXML private TableView<Venta> tablaVentas;
    @FXML private TableColumn<Venta, String> colFolio, colFecha, colCliente, colEstado, colSerie, colCorrelativo;
    @FXML private TableColumn<Venta, Double> colTotal;
    @FXML private Label lblIngresosTotales;
    @FXML private Label lblNumeroVentas;
    @FXML private Label lblProductosVendidos;
    @FXML private Label lblTicketPromedio;
    @FXML private Label lblGananciaBruta;
    @FXML private DatePicker datePicker;

    private ObservableList<Venta> listaVentas;
    private VentaService ventaService;
    private final GestionService gestionService = new GestionService();
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final DecimalFormat df = new DecimalFormat("###,##0.00");

    @FXML
    public void initialize() {
        log.info("Inicializando ReportesController");
        listaVentas = FXCollections.observableArrayList();
        ventaService = DataStore.getInstance().getVentaService();
        configurarTabla();
        if (datePicker != null) datePicker.setValue(LocalDate.now());
        cargarDatosReportes(LocalDate.now());
    }

    private void configurarTabla() {
        colFolio.setCellValueFactory(cell -> cell.getValue().folioProperty());
        colFecha.setCellValueFactory(cell -> {
            LocalDateTime fecha = cell.getValue().getFechaEmision();
            String texto = cell.getValue().getFechaTexto();
            if (texto != null) return new javafx.beans.property.SimpleStringProperty(texto);
            if (fecha != null) return new javafx.beans.property.SimpleStringProperty(fecha.format(formatter));
            return new javafx.beans.property.SimpleStringProperty("");
        });
        colCliente.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                cell.getValue().getClienteNombre() == null ? "Consumidor Final" : cell.getValue().getClienteNombre()
        ));
        colTotal.setCellValueFactory(cell -> cell.getValue().totalProperty().asObject());
        colEstado.setCellValueFactory(cell -> cell.getValue().estadoProperty());
        colSerie.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                cell.getValue().getSerie() == null ? "" : cell.getValue().getSerie()
        ));
        colCorrelativo.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(
                String.format("%08d", cell.getValue().getCorrelativo())
        ));
        tablaVentas.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Venta item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) setStyle("");
                else if ("anulado".equalsIgnoreCase(item.getEstadoPago()))
                    setStyle("-fx-background-color: #FFF5F5; -fx-text-fill: #C53030;");
                else setStyle("");
            }
        });
        tablaVentas.setItems(listaVentas);
    }

    private void cargarDatosReportes(LocalDate fecha) {
        log.info("Cargando reportes para fecha: {}", fecha);
        try {
            List<Venta> ventas = ventaService.obtenerPorFecha(fecha, fecha);
            BigDecimal ingresos = BigDecimal.ZERO;
            int totalProductos = 0;
            int ventasPagadas = 0;

            for (Venta venta : ventas) {
                if (!"anulado".equalsIgnoreCase(venta.getEstadoPago())) {
                    ventasPagadas++;
                    if (venta.getTotalFinal() != null) ingresos = ingresos.add(venta.getTotalFinal());
                    if (venta.getDetalles() != null) {
                        for (DetalleVenta detalle : venta.getDetalles()) totalProductos += detalle.getCantidad();
                    }
                }
            }

            BigDecimal promedio = ventasPagadas > 0
                    ? ingresos.divide(BigDecimal.valueOf(ventasPagadas), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            lblIngresosTotales.setText("S/ " + df.format(ingresos));
            lblNumeroVentas.setText(String.valueOf(ventasPagadas));
            lblProductosVendidos.setText(String.valueOf(totalProductos));
            lblTicketPromedio.setText("S/ " + df.format(promedio));
            if (lblGananciaBruta != null) lblGananciaBruta.setText("S/ " + df.format(gestionService.rentabilidadFecha(fecha)));
            listaVentas.setAll(ventas);
            log.info("Reporte cargado: {} ventas, ingresos S/ {}", ventasPagadas, df.format(ingresos));
        } catch (Exception e) {
            log.error("Error al cargar reportes para {}: {}", fecha, e.getMessage(), e);
            mostrarAlerta("Error", "No se pudieron cargar los reportes: " + e.getMessage());
        }
    }

    @FXML
    private void actualizarReportes() {
        LocalDate fecha = datePicker != null ? datePicker.getValue() : LocalDate.now();
        cargarDatosReportes(fecha == null ? LocalDate.now() : fecha);
    }

    @FXML
    private void filtrarPorFecha() {
        actualizarReportes();
    }

    @FXML
    private void exportarPDF() {
        if (listaVentas.isEmpty()) {
            mostrarAlerta("Sin datos", "No hay ventas para exportar en la fecha seleccionada.");
            return;
        }
        LocalDate fecha = fechaSeleccionada();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Guardar reporte PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF (*.pdf)", "*.pdf"));
        chooser.setInitialFileName("Reporte_FarmaPlus_" + fecha + ".pdf");
        File archivo = chooser.showSaveDialog(ventana());
        if (archivo == null) return;
        archivo = asegurarExtension(archivo, ".pdf");

        try {
            Usuario usuario = DataStore.getInstance().getUsuarioActual();
            String nombre = usuario == null ? "Usuario del sistema" : usuario.getNombreCompleto();
            ReporteVentasPdfGenerator.generar(listaVentas, fecha, nombre, archivo);
            mostrarExito("PDF generado correctamente:\n" + archivo.getAbsolutePath());
        } catch (Exception e) {
            log.error("Error al exportar PDF", e);
            mostrarAlerta("Error al exportar", "No se pudo generar el PDF.\n" + e.getMessage());
        }
    }

    @FXML
    private void exportarExcel() {
        if (listaVentas.isEmpty()) {
            mostrarAlerta("Sin datos", "No hay ventas para exportar en la fecha seleccionada.");
            return;
        }
        LocalDate fecha = fechaSeleccionada();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Guardar reporte Excel");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel 2007+ (*.xlsx)", "*.xlsx"));
        chooser.setInitialFileName("Reporte_" + fecha + ".xlsx");
        File archivo = chooser.showSaveDialog(ventana());
        if (archivo == null) return;
        archivo = asegurarExtension(archivo, ".xlsx");

        try {
            ExcelExporter.exportarVentas(listaVentas, fecha, archivo);
            mostrarExito("Excel generado correctamente:\n" + archivo.getAbsolutePath());
        } catch (Exception e) {
            log.error("Error al exportar Excel", e);
            mostrarAlerta("Error al exportar", "No se pudo generar el archivo Excel.\n" + e.getMessage());
        }
    }

    @FXML
    private void reimprimirA4() {
        Venta venta = ventaSeleccionadaCompleta();
        if (venta == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Guardar comprobante A4");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF (*.pdf)", "*.pdf"));
        chooser.setInitialFileName(venta.getTipoDocumento() + "_" + venta.getNumeroDocumento() + "_A4.pdf");
        File archivo = chooser.showSaveDialog(ventana());
        if (archivo == null) return;
        try {
            archivo = asegurarExtension(archivo, ".pdf");
            ComprobantePdfGenerator.generarA4(venta, archivo);
            mostrarExito("Comprobante A4 generado:\n" + archivo.getAbsolutePath());
        } catch (Exception e) {
            mostrarAlerta("Error", "No se pudo generar el comprobante.\n" + e.getMessage());
        }
    }

    @FXML
    private void reimprimirTicket() {
        Venta venta = ventaSeleccionadaCompleta();
        if (venta == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Guardar ticket de 80 mm");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF (*.pdf)", "*.pdf"));
        chooser.setInitialFileName(venta.getTipoDocumento() + "_" + venta.getNumeroDocumento() + "_Ticket80mm.pdf");
        File archivo = chooser.showSaveDialog(ventana());
        if (archivo == null) return;
        try {
            archivo = asegurarExtension(archivo, ".pdf");
            ComprobantePdfGenerator.generarTicket80mm(venta, archivo);
            mostrarExito("Ticket generado:\n" + archivo.getAbsolutePath());
        } catch (Exception e) {
            mostrarAlerta("Error", "No se pudo generar el ticket.\n" + e.getMessage());
        }
    }

    @FXML
    private void generarXmlBeta() {
        Venta venta = ventaSeleccionadaCompleta();
        if (venta == null) return;
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Seleccionar carpeta para XML UBL Beta académico");
        File carpeta = chooser.showDialog(ventana());
        if (carpeta == null) return;
        try {
            File xml = UblXmlGenerator.generarXmlAcademico(venta, carpeta);
            File zip = UblXmlGenerator.generarZipBetaAcademico(venta, carpeta);
            mostrarExito("Archivos UBL académicos generados:\n" + xml.getAbsolutePath() + "\n" + zip.getAbsolutePath()
                    + "\n\nNo fueron firmados ni enviados a SUNAT.");
        } catch (Exception e) {
            mostrarAlerta("Error", "No se pudo generar el XML UBL.\n" + e.getMessage());
        }
    }

    @FXML
    private void anularVenta() {
        Venta seleccionada = tablaVentas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) { mostrarAlerta("Seleccione una venta", "Seleccione una fila para anular."); return; }
        if ("anulado".equalsIgnoreCase(seleccionada.getEstadoPago())) { mostrarAlerta("Venta anulada", "La venta ya está anulada."); return; }
        if (!Permisos.puedeAnularVentas()) { mostrarAlerta("Permiso denegado", "Solo el administrador puede anular ventas."); return; }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Anulación controlada");
        dialog.setHeaderText("Pedido N° " + seleccionada.getIdPedido() + " - " + seleccionada.getNumeroDocumento());
        dialog.setContentText("Motivo obligatorio:");
        dialog.showAndWait().ifPresent(motivo -> {
            try {
                if (ventaService.anular(seleccionada.getIdPedido(), motivo)) {
                    mostrarExito("Venta anulada. El stock fue repuesto y la devolución quedó registrada.");
                    actualizarReportes();
                } else mostrarAlerta("No se pudo anular", "La venta no fue modificada.");
            } catch (Exception e) { mostrarAlerta("Error", e.getMessage()); }
        });
    }

    private Venta ventaSeleccionadaCompleta() {
        Venta seleccionada = tablaVentas.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAlerta("Seleccione una venta", "Seleccione una fila del historial.");
            return null;
        }
        Venta completa = ventaService.obtenerPorId(seleccionada.getIdPedido());
        if (completa == null) {
            mostrarAlerta("Venta no encontrada", "No se pudieron recuperar los detalles del comprobante.");
            return null;
        }
        return completa;
    }

    private LocalDate fechaSeleccionada() {
        return datePicker != null && datePicker.getValue() != null ? datePicker.getValue() : LocalDate.now();
    }

    private Window ventana() {
        return tablaVentas.getScene().getWindow();
    }

    private File asegurarExtension(File archivo, String extension) {
        return archivo.getName().toLowerCase().endsWith(extension)
                ? archivo : new File(archivo.getAbsolutePath() + extension);
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.WARNING, mensaje);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.show();
    }

    private void mostrarExito(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, mensaje);
        alert.setTitle("Operación completada");
        alert.setHeaderText("Archivo generado correctamente");
        alert.show();
    }
}
