package careflow;

import careflow.gui.LoginController;
import careflow.model.User;
import careflow.service.AuthService;
import careflow.service.UserService;
import careflow.util.StorageException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;

public class CareFlowApp extends Application {
    private Scene scene;
    private AuthService authService;

    @Override
    public void start(Stage stage) {
        try {
            UserService userService = new UserService();
            userService.createDefaultUsers();
            authService = new AuthService(userService);
        } catch (StorageException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage());
            alert.showAndWait();
            return;
        }

        scene = new Scene(loadLogin(), 900, 600);
        scene.getStylesheets().add(getClass().getResource("/careflow/theme.css").toExternalForm());
        stage.setTitle("CareFlow");
        stage.setScene(scene);
        stage.show();
    }

    private Parent loadLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/careflow/login-view.fxml"));
            loader.setController(new LoginController(authService, this));
            return loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Could not load the login screen", e);
        }
    }

    // placeholder until the real main window exists
    public void showMainWindow(User user) {
        Label welcome = new Label("Welcome, " + user.getUsername() + " (" + user.getRole() + ")");
        welcome.getStyleClass().add("page-title");
        scene.setRoot(new StackPane(welcome));
    }
}