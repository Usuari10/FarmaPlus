package app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import util.Views;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Main extends Application {
    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        mostrarLogin();
    }

    public static void mostrarLogin() {
        if (primaryStage == null) {
            LOGGER.severe("Error: primaryStage no inicializado");
            return;
        }
        try {
            Parent root = FXMLLoader.load(Main.class.getResource(Views.LOGIN));
            Scene scene = new Scene(root, 400, 550);
            scene.getStylesheets().add(Main.class.getResource(Views.STYLES).toExternalForm());
            primaryStage.setTitle(Views.TITLE_LOGIN);
            primaryStage.setScene(scene);
            primaryStage.setResizable(false);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error al cargar Login.fxml", e);
        }
    }

    public static void mostrarDashboard() {
        if (primaryStage == null) {
            LOGGER.severe("Error: primaryStage no inicializado");
            return;
        }
        try {
            Parent root = FXMLLoader.load(Main.class.getResource(Views.MAIN_LAYOUT));
            Scene scene = new Scene(root, 1280, 800);
            scene.getStylesheets().add(Main.class.getResource(Views.STYLES).toExternalForm());
            primaryStage.setTitle(Views.TITLE_DASHBOARD);
            primaryStage.setScene(scene);
            primaryStage.setResizable(true);
            primaryStage.centerOnScreen();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Error al cargar MainLayout.fxml", e);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}