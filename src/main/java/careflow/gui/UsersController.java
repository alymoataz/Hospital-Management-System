package careflow.gui;

import careflow.model.Role;
import careflow.model.User;
import careflow.service.UserService;
import careflow.util.StorageException;
import careflow.util.UnauthorizedException;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.Optional;

public class UsersController {
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> idColumn;
    @FXML private TableColumn<User, String> usernameColumn;
    @FXML private TableColumn<User, String> roleColumn;
    @FXML private TableColumn<User, String> statusColumn;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<Role> roleCombo;

    private UserService userService;
    private User currentUser;

    // runs during load, it does not need the services yet
    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getId()));
        usernameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getUsername()));
        roleColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getRole().toString()));
        statusColumn.setCellValueFactory(cell -> {
            if (cell.getValue().isActive()) {
                return new SimpleStringProperty("Active");
            }
            return new SimpleStringProperty("Inactive");
        });

        Label empty = new Label("No users found.");
        empty.getStyleClass().add("empty-state");
        usersTable.setPlaceholder(empty);

        for (Role role : Role.values()) { //fill combo box with all roles except admin
            if (role != Role.ADMIN) {
                roleCombo.getItems().add(role);
            }
        }
    }

    // called by MainController right after the FXML is loaded
    public void setServices(UserService userService, User currentUser) {
        this.userService = userService;
        this.currentUser = currentUser;
        loadUsers();
    }

    private void loadUsers() {
        try {
            usersTable.getItems().setAll(userService.getAllUsers(currentUser));
        } catch (UnauthorizedException e) {
            Dialogs.showError(e.getMessage());
        }
    }

    @FXML
    private void handleAdd() {
        try {
            userService.addUser(currentUser, usernameField.getText(),
                    passwordField.getText(), roleCombo.getValue());
            usernameField.clear();
            passwordField.clear();
            roleCombo.setValue(null);
            loadUsers();
            Dialogs.showSuccess("User added.");
        } catch (IllegalArgumentException e) {
            Dialogs.showError(e.getMessage());
        } catch (UnauthorizedException e) {
            Dialogs.showError(e.getMessage());
        } catch (StorageException e) {
            Dialogs.showError(e.getMessage());
        }
    }

    @FXML
    private void handleChangePassword() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.showError("Select a user from the table first.");
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Change password");
        dialog.setHeaderText(null);
        dialog.setContentText("New password for " + selected.getUsername() + ":");
        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return;                                  // user clicked Cancel
        }

        try {
            userService.changePassword(currentUser, selected, result.get());
            Dialogs.showSuccess("Password changed.");
        } catch (IllegalArgumentException e) {
            Dialogs.showError(e.getMessage());
        } catch (UnauthorizedException e) {
            Dialogs.showError(e.getMessage());
        } catch (StorageException e) {
            Dialogs.showError(e.getMessage());
        }
    }

    @FXML
    private void handleDeactivate() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.showError("Select a user from the table first.");
            return;
        }
        if (!Dialogs.confirm("Deactivate " + selected.getUsername() + "?")) {
            return;                                  // user clicked Cancel
        }

        try {
            userService.deactivateUser(currentUser, selected);
            loadUsers();
            Dialogs.showSuccess("Account deactivated.");
        } catch (IllegalArgumentException e) {
            Dialogs.showError(e.getMessage());
        } catch (UnauthorizedException e) {
            Dialogs.showError(e.getMessage());
        } catch (StorageException e) {
            Dialogs.showError(e.getMessage());
        }
    }

    @FXML
    private void handleActivate() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.showError("Select a user from the table first.");
            return;
        }

        try {
            userService.activateUser(currentUser, selected);
            loadUsers();
            Dialogs.showSuccess("Account activated.");
        } catch (IllegalArgumentException e) {
            Dialogs.showError(e.getMessage());
        } catch (UnauthorizedException e) {
            Dialogs.showError(e.getMessage());
        } catch (StorageException e) {
            Dialogs.showError(e.getMessage());
        }
    }
}