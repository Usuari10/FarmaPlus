package controller;

import dao.impl.UsuarioDAOImpl;
import dao.interfaces.UsuarioDAO;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import model.Usuario;
import util.DataStore;
import service.AuditoriaService;

public class LoginController {

    @FXML
    private TextField txtUser;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private Label lblError;

    private final UsuarioDAO usuarioDAO = new UsuarioDAOImpl();

    @FXML
    private void handleLogin(ActionEvent event) {

        String usuarioTexto = txtUser.getText().trim();
        String passwordTexto = txtPassword.getText().trim();

        ocultarError();

        if (usuarioTexto.isEmpty() || passwordTexto.isEmpty()) {
            mostrarError("Debe ingresar usuario y contraseña.");
            return;
        }

        Usuario usuario = usuarioDAO.validarLogin(usuarioTexto, passwordTexto);

        if (usuario != null) {
            System.out.println("LOGIN CORRECTO");
            System.out.println("Usuario: " + usuario.getNombreUsuario());
            System.out.println("Rol: " + usuario.getRol());

            DataStore.getInstance().setUsuarioActual(usuario); // sesión activa
            AuditoriaService.registrar("AUTENTICACION", "LOGIN_EXITOSO", "usuario", String.valueOf(usuario.getIdUsuario()), usuario.getNombreUsuario());

            cargarDashboard();

        } else {
            mostrarError("Usuario o contraseña incorrectos.");
            usuarioDAO.registrarIntentoFallido(usuarioTexto);
            AuditoriaService.registrar("AUTENTICACION", "LOGIN_FALLIDO", "usuario", usuarioTexto, "Credenciales inválidas");
            txtPassword.clear();
        }
    }

    private void cargarDashboard() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/view/MainLayout.fxml"));

            Stage stage = (Stage) txtUser.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("FarmaPlus - Dashboard");
            stage.centerOnScreen();
            stage.show();

        } catch (Exception e) {
            mostrarError("No se pudo abrir el dashboard.");
            System.out.println("Error al cargar dashboard:");
            e.printStackTrace();
        }
    }

    private void mostrarError(String mensaje) {
        lblError.setStyle("-fx-text-fill: #E53E3E; -fx-font-size: 12px;");
        lblError.setText(mensaje);
        lblError.setVisible(true);
    }

    private void ocultarError() {
        lblError.setText("");
        lblError.setVisible(false);
    }
}