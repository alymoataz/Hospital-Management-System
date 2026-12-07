package careflow.gui;

import careflow.CareFlowApp;
import careflow.model.User;
import careflow.service.AuthService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    private AuthService authService;
    private CareFlowApp app;

    // called by CareFlowApp right after the FXML is loaded
    public void setServices(AuthService authService, CareFlowApp app) {
        this.authService = authService;
        this.app = app;
    }

    @FXML
    private void handleLogin() {
        errorLabel.setText("");
        try {
            User user = authService.login(usernameField.getText(), passwordField.getText());
            if (user == null) {
                errorLabel.setText("Invalid username or password.");
                return;
            }
            app.showMainWindow(user);
        } catch (IllegalArgumentException e) {
            errorLabel.setText(e.getMessage());
        }
    }
}