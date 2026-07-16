package controller;

import dao.impl.ClienteDAOImpl;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import model.Cliente;
import util.DataStore;
import service.AuditoriaService;
// ClientesController.java
// Agrega este import.

import java.util.Locale;
public class ClientesController {

    @FXML private TableView<Cliente> tablaClientes;
    @FXML private TableColumn<Cliente, String> colDni, colNombre, colTelefono, colCorreo;
    @FXML private TextField txtDni, txtNombre, txtTelefono, txtCorreo, txtBuscar;

    private ObservableList<Cliente> listaClientes;
    private final ClienteDAOImpl dao = new ClienteDAOImpl();

    @FXML
    public void initialize() {
        listaClientes = DataStore.getInstance().getClientes();
        configurarTabla();

        // Autocompletar formulario al seleccionar fila
        tablaClientes.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, nuevo) -> {
                    if (nuevo != null) cargarDatosFormulario(nuevo);
                });

        // Buscador dinámico
        txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> buscarCliente(newVal));
    }

    private void configurarTabla() {
        colDni.setCellValueFactory(cell -> cell.getValue().dniProperty());
        colNombre.setCellValueFactory(cell -> cell.getValue().nombreProperty());
        colTelefono.setCellValueFactory(cell -> cell.getValue().telefonoProperty());
        colCorreo.setCellValueFactory(cell -> cell.getValue().correoProperty());
        tablaClientes.setItems(listaClientes);
    }

    private void cargarDatosFormulario(Cliente c) {
        txtDni.setText(c.getDni());
        txtNombre.setText(c.getNombre());
        txtTelefono.setText(c.getTelefono());
        txtCorreo.setText(c.getCorreo());
        txtDni.setDisable(true); // no se cambia el DNI
    }

    @FXML
    private void guardarCliente() {
        String dni     = txtDni.getText().trim();
        String nombre  = txtNombre.getText().trim();
        String telefono = txtTelefono.getText().trim();
        String correo  = txtCorreo.getText().trim();

        if (dni.isEmpty() || nombre.isEmpty()) {
            mostrarAlerta("Campos Obligatorios", "El DNI y Nombre no pueden estar vacíos.");
            return;
        }

        // ¿Ya existe en la lista?
        Cliente existente = listaClientes.stream()
                .filter(c -> c.getDni().equals(dni))
                .findFirst().orElse(null);

        if (existente != null) {
            // ACTUALIZAR en BD
            existente.setNombre(nombre);
            existente.setTelefono(telefono);
            existente.setCorreo(correo);
            boolean ok = dao.actualizar(existente);
            if (ok) {
                tablaClientes.refresh();
                AuditoriaService.registrar("CLIENTES", "ACTUALIZAR", "cliente", String.valueOf(existente.getIdCliente()), existente.getNombreCompleto());
                mostrarInfo("Cliente actualizado correctamente.");
            } else {
                mostrarAlerta("Error", "No se pudo actualizar el cliente en la base de datos.");
                return;
            }
        } else {
            // INSERTAR en BD
            Cliente nuevo = new Cliente(dni, nombre, telefono, correo);
            boolean ok = dao.insertar(nuevo);
            if (ok) {
                DataStore.getInstance().recargarClientes(); // refresca desde BD con id generado
                AuditoriaService.registrar("CLIENTES", "REGISTRAR", "cliente", nuevo.getDni(), nuevo.getNombreCompleto());
                mostrarInfo("Cliente guardado correctamente.");
            } else {
                mostrarAlerta("Error", "No se pudo guardar el cliente. Verifica que el DNI no esté duplicado.");
                return;
            }
        }
        limpiarFormulario();
    }

    @FXML
    private void eliminarCliente() {
        Cliente seleccionado = tablaClientes.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta("Selección", "Seleccione un cliente de la tabla para eliminar.");
            return;
        }
        // Confirmar antes de eliminar
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Eliminar a " + seleccionado.getNombreCompleto() + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirmar eliminación");
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(resp -> {
            if (resp == ButtonType.YES) {
                boolean ok = dao.eliminar(seleccionado.getIdCliente());
                if (ok) {
                    listaClientes.remove(seleccionado);
                    AuditoriaService.registrar("CLIENTES", "DESACTIVAR", "cliente", String.valueOf(seleccionado.getIdCliente()), seleccionado.getNombreCompleto());
                    limpiarFormulario();
                    mostrarInfo("Cliente eliminado.");
                } else {
                    mostrarAlerta("Error", "No se pudo eliminar el cliente.");
                }
            }
        });
    }

    @FXML
    private void limpiarFormulario() {
        txtDni.clear();
        txtNombre.clear();
        txtTelefono.clear();
        txtCorreo.clear();
        txtDni.setDisable(false);
        tablaClientes.getSelectionModel().clearSelection();
    }

    // ClientesController.java
// Reemplaza tu método buscarCliente por este.

    private void buscarCliente(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            tablaClientes.setItems(listaClientes);
            return;
        }

        String busqueda = texto.trim().toLowerCase(Locale.ROOT);

        ObservableList<Cliente> filtrados =
                FXCollections.observableArrayList();

        for (Cliente cliente : listaClientes) {
            String dni = cliente.getDni() == null
                    ? ""
                    : cliente.getDni().toLowerCase(Locale.ROOT);

            String nombre = cliente.getNombre() == null
                    ? ""
                    : cliente.getNombre().toLowerCase(Locale.ROOT);

            String apellido = cliente.getApellido() == null
                    ? ""
                    : cliente.getApellido().toLowerCase(Locale.ROOT);

            String nombreCompleto = cliente.getNombreCompleto() == null
                    ? ""
                    : cliente.getNombreCompleto().toLowerCase(Locale.ROOT);

            String telefono = cliente.getTelefono() == null
                    ? ""
                    : cliente.getTelefono().toLowerCase(Locale.ROOT);

            String correo = cliente.getCorreo() == null
                    ? ""
                    : cliente.getCorreo().toLowerCase(Locale.ROOT);

            if (dni.contains(busqueda)
                    || nombre.contains(busqueda)
                    || apellido.contains(busqueda)
                    || nombreCompleto.contains(busqueda)
                    || telefono.contains(busqueda)
                    || correo.contains(busqueda)) {

                filtrados.add(cliente);
            }
        }

        tablaClientes.setItems(filtrados);
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.WARNING, mensaje);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.show();
    }

    private void mostrarInfo(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, mensaje);
        alert.setTitle("Éxito");
        alert.setHeaderText(null);
        alert.show();
    }
    // ClientesController.java
// Agrega este método antes del último cierre de la clase.

    public void buscarDesdeBarra(String texto) {
        String criterio = texto == null ? "" : texto.trim();

        txtBuscar.setText(criterio);
        buscarCliente(criterio);

        if (!tablaClientes.getItems().isEmpty()) {
            tablaClientes.getSelectionModel().selectFirst();
            tablaClientes.scrollTo(0);
        }

        txtBuscar.requestFocus();
        txtBuscar.positionCaret(txtBuscar.getText().length());
    }
}
