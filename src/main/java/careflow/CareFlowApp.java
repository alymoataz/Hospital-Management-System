package careflow;

import careflow.gui.LoginController;
import careflow.gui.MainController;
import careflow.model.User;
import careflow.service.AuthService;
import careflow.service.UserService;
import careflow.util.StorageException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;

public class CareFlowApp extends Application {
    private Scene scene;
    private AuthService authService;
    private UserService userService;
    @Override
    public void start(Stage stage) {
        // create the services once; if the users file cannot be read, tell the user and stop
        try {
            userService = new UserService();
            userService.createDefaultUsers();
            authService = new AuthService(userService);
        } catch (StorageException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage());
            alert.showAndWait();
            return;
        }

        // one scene for the whole app, the stylesheet is attached only here
        scene = new Scene(loadLogin(), 1100, 700);
        scene.getStylesheets().add(getClass().getResource("/careflow/theme.css").toExternalForm());
        stage.setTitle("CareFlow");
        stage.setScene(scene);
        stage.show();
    }


    private Parent loadLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/careflow/login-view.fxml"));
            Parent root = loader.load();
            LoginController controller = loader.getController();
            controller.setServices(authService, this);
            return root;
        } catch (IOException e) {
            throw new RuntimeException("Could not load the login screen", e);
        }
    }

    // called by the login screen after a successful login
    public void showMainWindow(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/careflow/main-view.fxml"));
            Parent root = loader.load();
            MainController controller = loader.getController();
            controller.setUser(user, this);
            scene.setRoot(root);
        } catch (IOException e) {
            throw new RuntimeException("Could not load the main window", e);
        }
    }

    // called by the Log out button
    public void logout() {
        authService.logout();
        scene.setRoot(loadLogin());
    }

    public UserService getUserService() {
        return userService;
    }
}