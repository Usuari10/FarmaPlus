package controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

public class ConfiguracionController {

    @FXML private TextField txtNombre, txtRuc, txtDireccion, txtTelefono, txtCorreo, txtImpuesto;
    @FXML private ComboBox<String> cmbMoneda;

    @FXML
    public void initialize() {
        // Llenar las opciones de moneda
        cmbMoneda.getItems().addAll("S/ (Soles)", "$ (Dólares)", "€ (Euros)");

        // Simular la carga de datos existentes
        cargarDatosPorDefecto();
    }

    private void cargarDatosPorDefecto() {
        txtNombre.setText("FarmaPlus Principal");
        txtRuc.setText("20123456789");
        txtDireccion.setText("Av. Principal 123, Centro");
        txtTelefono.setText("+51 987 654 321");
        txtCorreo.setText("contacto@farmaplus.com");

        cmbMoneda.getSelectionModel().selectFirst();
        txtImpuesto.setText("18"); // IGV por defecto
    }

    @FXML
    private void guardarCambios() {
        // Aquí iría la lógica para guardar en la base de datos o archivo de configuración

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Configuración Actualizada");
        alert.setHeaderText(null);
        alert.setContentText("Los cambios del sistema se han guardado exitosamente.");
        alert.showAndWait();
    }
}