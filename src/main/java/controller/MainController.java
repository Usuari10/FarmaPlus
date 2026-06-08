package controller;

import app.Main;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public class MainController {

    @FXML private StackPane contentArea;
    @FXML private Button btnDashboard, btnPos, btnProducts, btnCustomers, btnReports, btnSettings;

    @FXML
    public void initialize() {
        // Por ahora lo dejamos vacío. Cuando creemos el Dashboard.fxml, lo cargaremos aquí por defecto:
        loadView("/view/Dashboard.fxml", btnDashboard);
    }

    @FXML private void showDashboard() {
        loadView("/view/Dashboard.fxml", btnDashboard);
    }
    @FXML private void showPos() {  loadView("/view/Pos.fxml", btnPos);  }
    @FXML private void showProducts() { loadView("/view/Productos.fxml", btnProducts); }
    @FXML private void showCustomers() { loadView("/view/Clientes.fxml", btnCustomers); }
    @FXML private void showReports() { loadView("/view/Reportes.fxml", btnReports); }
    @FXML private void showSettings() { loadView("/view/Configuracion.fxml", btnSettings); }
    @FXML
    private void logout() {
        Main.mostrarLogin();
    }

    private void loadView(String fxmlPath, Button activeButton) {
        try {
            Node view = FXMLLoader.load(getClass().getResource(fxmlPath));
            contentArea.getChildren().setAll(view);
            updateActiveButton(activeButton);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void updateActiveButton(Button active) {
        Button[] navButtons = {btnDashboard, btnPos, btnProducts, btnCustomers, btnReports, btnSettings};
        for (Button btn : navButtons) {
            if (btn != null) btn.getStyleClass().remove("active");
        }
        if (active != null) active.getStyleClass().add("active");
    }
}