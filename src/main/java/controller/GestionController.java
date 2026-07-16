package controller;

import dao.impl.ProductoDAOImpl;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import model.*;
import service.AuditoriaService;
import service.GestionService;
import util.Permisos;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class GestionController {
    private final GestionService service = new GestionService();
    private final ProductoDAOImpl productoDAO = new ProductoDAOImpl();
    private final ObservableList<LoteMedicamento> todosLosLotes = FXCollections.observableArrayList();
    private final ObservableList<LoteMedicamento> lotes = FXCollections.observableArrayList();
    private final ObservableList<Receta> recetas = FXCollections.observableArrayList();
    private final ObservableList<AuditoriaRegistro> auditorias = FXCollections.observableArrayList();
    private final DateTimeFormatter fechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML private TabPane tabGestion;

    @FXML private ComboBox<Proveedor> cbProveedorCompra;
    @FXML private ComboBox<Producto> cbProductoCompra;
    @FXML private TextField txtDocumentoCompra, txtNumeroLote, txtCantidadCompra, txtCostoCompra;
    @FXML private DatePicker dpVencimientoLote;
    @FXML private TableView<LoteMedicamento> tablaLotes;
    @FXML private TableColumn<LoteMedicamento,String> colLoteProducto,colLoteNumero,colLoteProveedor,colLoteVencimiento,colLoteEstado;
    @FXML private TableColumn<LoteMedicamento,Integer> colLoteStock;
    @FXML private Label lblAlertasLotes, lblLoteSeleccionado;
    @FXML private DatePicker dpNuevaFechaLote;
    @FXML private TextField txtMotivoLote;
    @FXML private CheckBox chkOcultarAgotados;
    @FXML private Button btnCorregirFechaLote, btnBloquearLote, btnDarBajaLote, btnReactivarLote;

    @FXML private TextField txtProveedorNombre,txtProveedorRuc,txtProveedorTelefono,txtProveedorCorreo;

    @FXML private TextField txtNumeroReceta,txtPacienteReceta,txtMedicoReceta,txtCmpReceta,txtCantidadReceta,txtObservacionReceta;
    @FXML private ComboBox<Producto> cbProductoReceta;
    @FXML private DatePicker dpEmisionReceta,dpVencimientoReceta;
    @FXML private TableView<Receta> tablaRecetas;
    @FXML private TableColumn<Receta,String> colRecetaNumero,colRecetaPaciente,colRecetaMedicamento,colRecetaEstado,colRecetaFecha;

    @FXML private ComboBox<Producto> cbProductoInventario;
    @FXML private Label lblStockSistema,lblDiferenciaInventario;
    @FXML private TextField txtStockFisico,txtMotivoInventario;

    @FXML private Label lblEstadoCaja,lblResumenCaja;
    @FXML private TextField txtMontoInicial,txtMontoContado,txtObservacionCaja;

    @FXML private TableView<AuditoriaRegistro> tablaAuditoria;
    @FXML private TableColumn<AuditoriaRegistro,String> colAuditFecha,colAuditUsuario,colAuditModulo,colAuditAccion,colAuditDetalle;
    @FXML private Button btnBackup,btnRestaurarBackup,btnValidarReceta,btnRegistrarCompra,btnRegistrarProveedor;

    @FXML
    public void initialize() {
        configurarTablas();
        dpVencimientoLote.setValue(LocalDate.now().plusMonths(12));
        dpEmisionReceta.setValue(LocalDate.now());
        dpVencimientoReceta.setValue(LocalDate.now().plusDays(30));
        txtCantidadCompra.setText("1");
        txtCantidadReceta.setText("1");

        tablaLotes.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> actualizarLoteSeleccionado(actual));
        chkOcultarAgotados.selectedProperty().addListener((obs, anterior, actual) -> aplicarFiltroLotes());
        cbProductoInventario.valueProperty().addListener((obs,a,b)->actualizarStockSeleccionado());
        txtStockFisico.textProperty().addListener((obs,a,b)->actualizarDiferencia());

        aplicarPermisos();
        refrescarTodo();
    }

    private void configurarTablas() {
        colLoteProducto.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getMedicamento()));
        colLoteNumero.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getNumeroLote()));
        colLoteProveedor.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getProveedor()));
        colLoteVencimiento.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(
                c.getValue().getFechaVencimiento()==null?"":c.getValue().getFechaVencimiento()+" ("+c.getValue().getDiasParaVencer()+" días)"));
        colLoteStock.setCellValueFactory(c->new javafx.beans.property.SimpleIntegerProperty(c.getValue().getStockActual()).asObject());
        colLoteEstado.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getEstado()));
        tablaLotes.setItems(lotes);
        tablaLotes.setRowFactory(t->new TableRow<>(){
            @Override
            protected void updateItem(LoteMedicamento lote, boolean empty) {
                super.updateItem(lote, empty);
                if (empty || lote == null) {
                    setStyle("");
                } else if ("bloqueado".equalsIgnoreCase(lote.getEstado())) {
                    setStyle("-fx-background-color:#E2E8F0;");
                } else if (lote.getDiasParaVencer() < 0) {
                    setStyle("-fx-background-color:#FED7D7;");
                } else if (lote.getDiasParaVencer() <= 30) {
                    setStyle("-fx-background-color:#FEEBC8;");
                } else if (lote.getStockActual() <= 0) {
                    setStyle("-fx-background-color:#F7FAFC;");
                } else {
                    setStyle("");
                }
            }
        });

        colRecetaNumero.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getNumeroReceta()));
        colRecetaPaciente.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getPaciente()));
        colRecetaMedicamento.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getMedicamento()));
        colRecetaEstado.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getEstado()));
        colRecetaFecha.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getFechaEmision()==null?"":c.getValue().getFechaEmision().toString()));
        tablaRecetas.setItems(recetas);

        colAuditFecha.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getFechaEvento()==null?"":c.getValue().getFechaEvento().format(fechaHora)));
        colAuditUsuario.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getUsuario()));
        colAuditModulo.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getModulo()));
        colAuditAccion.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getAccion()));
        colAuditDetalle.setCellValueFactory(c->new javafx.beans.property.SimpleStringProperty(c.getValue().getDetalle()));
        tablaAuditoria.setItems(auditorias);
    }

    private void aplicarPermisos() {
        btnRegistrarCompra.setDisable(!Permisos.puedeGestionarCompras());
        btnRegistrarProveedor.setDisable(!Permisos.puedeGestionarCompras());
        btnValidarReceta.setDisable(!Permisos.puedeValidarRecetas());
        btnBackup.setDisable(!Permisos.puedeGestionarBackups());
        btnRestaurarBackup.setDisable(!Permisos.puedeGestionarBackups());
        if (!Permisos.puedeVerAuditoria()) {
            tablaAuditoria.setPlaceholder(new Label("Solo el administrador puede revisar la auditoría."));
        }
        actualizarEstadoBotonesLote(null);
    }

    @FXML
    private void refrescarTodo() {
        try {
            var productos=FXCollections.observableArrayList(productoDAO.listarConStock());
            cbProductoCompra.setItems(productos);
            cbProductoReceta.setItems(productos);
            cbProductoInventario.setItems(productos);
            cbProveedorCompra.setItems(FXCollections.observableArrayList(service.listarProveedores()));

            todosLosLotes.setAll(service.listarLotes(120));
            aplicarFiltroLotes();
            recetas.setAll(service.listarRecetas());
            if(Permisos.puedeVerAuditoria()) auditorias.setAll(AuditoriaService.listarRecientes(200)); else auditorias.clear();

            long proximos = todosLosLotes.stream().filter(l -> l.getStockActual() > 0 && l.getDiasParaVencer() >= 0).count();
            long vencidos = todosLosLotes.stream().filter(l -> l.getStockActual() > 0 && l.getDiasParaVencer() < 0).count();
            long agotados = todosLosLotes.stream().filter(l -> l.getStockActual() <= 0).count();
            lblAlertasLotes.setText("Próximos a vencer (120 días): "+proximos+" | Vencidos con stock: "+vencidos+" | Agotados: "+agotados);

            limpiarGestionLote();
            actualizarEstadoCaja();
        } catch (Exception e) {
            mostrarError("No se pudieron cargar los nuevos módulos. Ejecute actualizacion_farmaplus_12_mejoras.sql.\n"+e.getMessage());
        }
    }

    private void aplicarFiltroLotes() {
        if (chkOcultarAgotados != null && chkOcultarAgotados.isSelected()) {
            lotes.setAll(todosLosLotes.filtered(l -> l.getStockActual() > 0 && !"agotado".equalsIgnoreCase(l.getEstado())));
        } else {
            lotes.setAll(todosLosLotes);
        }
    }

    private void actualizarLoteSeleccionado(LoteMedicamento lote) {
        if (lote == null) {
            lblLoteSeleccionado.setText("Seleccione un lote de la tabla.");
            dpNuevaFechaLote.setValue(null);
        } else {
            lblLoteSeleccionado.setText(lote.getMedicamento()+" | Lote "+lote.getNumeroLote()+" | Stock "+lote.getStockActual()+" | "+lote.getEstado());
            dpNuevaFechaLote.setValue(lote.getFechaVencimiento());
            txtMotivoLote.clear();
        }
        actualizarEstadoBotonesLote(lote);
    }

    private void actualizarEstadoBotonesLote(LoteMedicamento lote) {
        boolean sinPermiso = !Permisos.puedeGestionarProductos();
        boolean sinSeleccion = lote == null;
        btnCorregirFechaLote.setDisable(sinPermiso || sinSeleccion);
        btnBloquearLote.setDisable(sinPermiso || sinSeleccion || lote.getStockActual() <= 0 || "bloqueado".equalsIgnoreCase(lote.getEstado()));
        btnDarBajaLote.setDisable(sinPermiso || sinSeleccion || lote.getStockActual() <= 0);
        btnReactivarLote.setDisable(sinPermiso || sinSeleccion || !"bloqueado".equalsIgnoreCase(lote.getEstado())
                || lote.getStockActual() <= 0 || lote.getFechaVencimiento() == null || lote.getFechaVencimiento().isBefore(LocalDate.now()));
    }

    private LoteMedicamento loteSeleccionado() {
        LoteMedicamento lote = tablaLotes.getSelectionModel().getSelectedItem();
        if (lote == null) throw new IllegalArgumentException("Seleccione un lote de la tabla.");
        return lote;
    }

    private String motivoLote() {
        String motivo = txtMotivoLote.getText();
        if (motivo == null || motivo.isBlank()) throw new IllegalArgumentException("Ingrese el motivo u observación de la operación.");
        return motivo.trim();
    }

    @FXML
    private void corregirFechaLote() {
        try {
            LoteMedicamento lote = loteSeleccionado();
            LocalDate nuevaFecha = dpNuevaFechaLote.getValue();
            if (nuevaFecha == null) throw new IllegalArgumentException("Seleccione la fecha de vencimiento correcta.");
            String motivo = motivoLote();
            if (!confirmar("Corregir fecha de vencimiento",
                    "Se cambiará la fecha del lote "+lote.getNumeroLote()+" de "+lote.getFechaVencimiento()+" a "+nuevaFecha+".")) return;
            service.corregirFechaLote(lote.getIdLote(), nuevaFecha, motivo);
            mostrarExito("Fecha del lote corregida y registrada en auditoría.");
            refrescarTodo();
        } catch (Exception e) { mostrarError(e.getMessage()); }
    }

    @FXML
    private void bloquearLote() {
        try {
            LoteMedicamento lote = loteSeleccionado();
            String motivo = motivoLote();
            if (!confirmar("Bloquear lote", "El lote "+lote.getNumeroLote()+" dejará de estar disponible para ventas.")) return;
            service.bloquearLote(lote.getIdLote(), motivo);
            mostrarExito("Lote bloqueado. Sus unidades ya no podrán venderse.");
            refrescarTodo();
        } catch (Exception e) { mostrarError(e.getMessage()); }
    }

    @FXML
    private void darBajaLote() {
        try {
            LoteMedicamento lote = loteSeleccionado();
            String motivo = motivoLote();
            if (!confirmar("Dar de baja el lote",
                    "Se retirarán "+lote.getStockActual()+" unidades del lote "+lote.getNumeroLote()+". Esta acción afectará el stock.")) return;
            int retiradas = service.darBajaLote(lote.getIdLote(), motivo);
            mostrarExito("Lote dado de baja. Unidades retiradas: "+retiradas+".");
            refrescarTodo();
        } catch (Exception e) { mostrarError(e.getMessage()); }
    }

    @FXML
    private void reactivarLote() {
        try {
            LoteMedicamento lote = loteSeleccionado();
            String motivo = motivoLote();
            if (!confirmar("Reactivar lote", "El lote "+lote.getNumeroLote()+" volverá a estar disponible para ventas.")) return;
            service.reactivarLote(lote.getIdLote(), motivo);
            mostrarExito("Lote reactivado correctamente.");
            refrescarTodo();
        } catch (Exception e) { mostrarError(e.getMessage()); }
    }

    private void limpiarGestionLote() {
        tablaLotes.getSelectionModel().clearSelection();
        lblLoteSeleccionado.setText("Seleccione un lote de la tabla.");
        dpNuevaFechaLote.setValue(null);
        txtMotivoLote.clear();
        actualizarEstadoBotonesLote(null);
    }

    @FXML private void registrarProveedor() {
        try {
            Proveedor p=new Proveedor();p.setNombre(txtProveedorNombre.getText());p.setRuc(txtProveedorRuc.getText());p.setTelefono(txtProveedorTelefono.getText());p.setCorreo(txtProveedorCorreo.getText());
            service.registrarProveedor(p); txtProveedorNombre.clear();txtProveedorRuc.clear();txtProveedorTelefono.clear();txtProveedorCorreo.clear();
            cbProveedorCompra.setItems(FXCollections.observableArrayList(service.listarProveedores())); mostrarExito("Proveedor registrado correctamente.");
        } catch(Exception e){mostrarError(e.getMessage());}
    }

    @FXML private void registrarCompra() {
        try {
            int cantidad=Integer.parseInt(txtCantidadCompra.getText().trim()); BigDecimal costo=new BigDecimal(txtCostoCompra.getText().trim());
            int id=service.registrarCompra(cbProveedorCompra.getValue(),cbProductoCompra.getValue(),txtDocumentoCompra.getText(),txtNumeroLote.getText(),dpVencimientoLote.getValue(),cantidad,costo);
            mostrarExito("Compra N° "+id+" registrada. El stock y el lote fueron actualizados.");
            txtDocumentoCompra.clear();txtNumeroLote.clear();txtCantidadCompra.setText("1");txtCostoCompra.clear();refrescarTodo();
        } catch(NumberFormatException e){mostrarError("Cantidad o costo con formato inválido.");}catch(Exception e){mostrarError(e.getMessage());}
    }

    @FXML private void registrarReceta() {
        try {
            Receta r=new Receta();r.setNumeroReceta(txtNumeroReceta.getText());r.setPaciente(txtPacienteReceta.getText());r.setMedico(txtMedicoReceta.getText());r.setCmp(txtCmpReceta.getText());r.setFechaEmision(dpEmisionReceta.getValue());r.setFechaVencimiento(dpVencimientoReceta.getValue());
            Producto p=cbProductoReceta.getValue();if(p!=null)r.setIdMedicamento(p.getIdMedicamento());r.setCantidadAutorizada(Integer.parseInt(txtCantidadReceta.getText().trim()));r.setObservacion(txtObservacionReceta.getText());
            int id=service.registrarReceta(r);mostrarExito("Receta N° "+id+" registrada como pendiente.");limpiarReceta();refrescarTodo();
        } catch(NumberFormatException e){mostrarError("La cantidad autorizada debe ser numérica.");}catch(Exception e){mostrarError(e.getMessage());}
    }

    @FXML private void validarReceta() {
        Receta r=tablaRecetas.getSelectionModel().getSelectedItem();if(r==null){mostrarError("Seleccione una receta pendiente.");return;}
        try{if(service.validarReceta(r.getIdReceta())){mostrarExito("Receta validada.");refrescarTodo();}else mostrarError("La receta no está pendiente o no pudo validarse.");}catch(Exception e){mostrarError(e.getMessage());}
    }

    private void limpiarReceta(){txtNumeroReceta.clear();txtPacienteReceta.clear();txtMedicoReceta.clear();txtCmpReceta.clear();txtCantidadReceta.setText("1");txtObservacionReceta.clear();}

    private void actualizarStockSeleccionado(){Producto p=cbProductoInventario.getValue();lblStockSistema.setText(p==null?"Stock sistema: -":"Stock sistema: "+p.getStock());actualizarDiferencia();}
    private void actualizarDiferencia(){try{Producto p=cbProductoInventario.getValue();int fisico=Integer.parseInt(txtStockFisico.getText().trim());lblDiferenciaInventario.setText(p==null?"Diferencia: -":"Diferencia: "+(fisico-p.getStock()));}catch(Exception e){lblDiferenciaInventario.setText("Diferencia: -");}}

    @FXML private void ajustarInventario(){try{int stock=Integer.parseInt(txtStockFisico.getText().trim());int id=service.ajustarInventario(cbProductoInventario.getValue(),stock,txtMotivoInventario.getText());mostrarExito("Inventario N° "+id+" cerrado y stock ajustado.");txtStockFisico.clear();txtMotivoInventario.clear();refrescarTodo();}catch(NumberFormatException e){mostrarError("Ingrese un stock físico válido.");}catch(Exception e){mostrarError(e.getMessage());}}

    @FXML private void abrirCaja(){try{BigDecimal monto=new BigDecimal(txtMontoInicial.getText().trim());int id=service.abrirCaja(monto);mostrarExito("Caja N° "+id+" abierta.");actualizarEstadoCaja();}catch(NumberFormatException e){mostrarError("Monto inicial inválido.");}catch(Exception e){mostrarError(e.getMessage());}}
    @FXML private void cerrarCaja(){try{BigDecimal monto=new BigDecimal(txtMontoContado.getText().trim());if(service.cerrarCaja(monto,txtObservacionCaja.getText())){mostrarExito("Caja cerrada correctamente.");txtMontoContado.clear();txtObservacionCaja.clear();actualizarEstadoCaja();}}catch(NumberFormatException e){mostrarError("Monto contado inválido.");}catch(Exception e){mostrarError(e.getMessage());}}
    private void actualizarEstadoCaja(){CajaSesion c=service.obtenerCajaAbierta();if(c==null){lblEstadoCaja.setText("CAJA CERRADA");lblResumenCaja.setText("No existe una caja abierta.");}else{lblEstadoCaja.setText("CAJA ABIERTA N° "+c.getIdCaja());lblResumenCaja.setText("Inicial: S/ "+c.getMontoInicial()+" | Ingresos: S/ "+c.getVentas()+" | Egresos: S/ "+c.getEgresos());}}

    @FXML private void crearBackup(){FileChooser fc=new FileChooser();fc.setTitle("Guardar respaldo de FarmaPlus");fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Respaldo SQL (*.sql)","*.sql"));fc.setInitialFileName("farmacia_final_"+LocalDate.now()+".sql");File f=fc.showSaveDialog(tabGestion.getScene().getWindow());if(f==null)return;if(!f.getName().toLowerCase().endsWith(".sql"))f=new File(f.getAbsolutePath()+".sql");try{service.crearBackup(f);mostrarExito("Respaldo creado:\n"+f.getAbsolutePath());refrescarTodo();}catch(Exception e){mostrarError(e.getMessage());}}

    @FXML private void restaurarBackup(){
        FileChooser fc=new FileChooser();
        fc.setTitle("Seleccionar respaldo SQL de FarmaPlus");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Respaldo SQL (*.sql)","*.sql"));
        File f=fc.showOpenDialog(tabGestion.getScene().getWindow());
        if(f==null)return;
        Alert confirmacion=new Alert(Alert.AlertType.CONFIRMATION,"La restauración reemplazará datos de farmacia_final. Continúe solo si creó un respaldo reciente.",ButtonType.YES,ButtonType.NO);
        confirmacion.setTitle("Confirmar restauración");confirmacion.setHeaderText("Operación administrativa sensible");
        if(confirmacion.showAndWait().orElse(ButtonType.NO)!=ButtonType.YES)return;
        try{service.restaurarBackup(f);mostrarExito("Respaldo restaurado. Reinicie FarmaPlus para recargar todos los datos.");}
        catch(Exception e){mostrarError(e.getMessage());}
    }

    private boolean confirmar(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensaje, ButtonType.YES, ButtonType.NO);
        alerta.setTitle("FarmaPlus");
        alerta.setHeaderText(titulo);
        return alerta.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private void mostrarError(String mensaje){Alert a=new Alert(Alert.AlertType.WARNING,mensaje);a.setTitle("FarmaPlus");a.setHeaderText("No se pudo completar la operación");a.showAndWait();}
    private void mostrarExito(String mensaje){Alert a=new Alert(Alert.AlertType.INFORMATION,mensaje);a.setTitle("FarmaPlus");a.setHeaderText("Operación completada");a.showAndWait();}
}
