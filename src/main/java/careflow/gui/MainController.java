package careflow.gui;

import careflow.CareFlowApp;
import careflow.model.Role;
import careflow.model.User;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.fxml.FXMLLoader;
import java.io.IOException;
import careflow.gui.QueueScreen;
import careflow.gui.ConsultationScreen;
import careflow.service.PharmacyBillingModule;
import careflow.service.ReportService;
public class MainController {
    @FXML private VBox navBox;
    @FXML private StackPane contentPane;
    @FXML private Label pageTitleLabel;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;

    private User user;
    private CareFlowApp app;
    private Button activeButton;

    // called by CareFlowApp right after the FXML is loaded
    public void setUser(User user, CareFlowApp app) {
        this.user = user;
        this.app = app;

        userNameLabel.setText(user.getUsername());
        userRoleLabel.setText(user.getRole().toString());

        // one sidebar button per menu item this role is allowed to see
        String[] items = getMenuItems(user.getRole());
        for (String item : items) {
            Button button = new Button(item);
            button.getStyleClass().add("nav-button");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(e -> showScreen(item, button));
            navBox.getChildren().add(button);
        }

        // open the first screen of the menu
        showScreen(items[0], (Button) navBox.getChildren().get(0));
    }

    // which sidebar items each role sees (from the roles table in the PDF)
    private String[] getMenuItems(Role role) {
        switch (role) {
            case ADMIN:
                return new String[]{"Overview", "Users", "Doctors", "Patients", "Appointments",
                        "Patient Queue", "Consultations", "Pharmacy", "Billing", "Reports"};
            case RECEPTIONIST:
                return new String[]{"Patients", "Appointments", "Patient Queue"};
            case DOCTOR:
                return new String[]{"Appointments", "Patient Queue", "Consultations", "Patients"};
            case PHARMACIST:
                return new String[]{"Pharmacy"};
            case ACCOUNTANT:
                return new String[]{"Billing", "Reports"};
            default:
                return new String[]{};
        }
    }

    private void showScreen(String name, Button button) {
        if (activeButton != null) {
            activeButton.getStyleClass().remove("nav-button-active");
        }
        button.getStyleClass().add("nav-button-active");
        activeButton = button;

        pageTitleLabel.setText(name);
        contentPane.getChildren().clear();
        contentPane.getChildren().add(createScreen(name));
    }

    // placeholder for every screen. Each person replaces their own item with a real screen.
    private Parent createScreen(String name) {

        if (name.equals("Overview")) {
            return loadDashboardScreen();
        }

        if (name.equals("Reports")) {
            return loadReportsScreen();
        }

        if (name.equals("Users")) {
            return loadUsersScreen();
        }

        if (name.equals("Patient Queue")) {

            QueueScreen queueScreen =
                    new QueueScreen(app.getQueueService());

            queueScreen.setOnConsultationStarted(entry -> {

                ConsultationScreen consultationScreen =
                        new ConsultationScreen(app.getConsultationService());

                consultationScreen.open(
                        entry.getPatientId(),
                        entry.getDoctorId()
                );

                pageTitleLabel.setText("Consultations");

                contentPane.getChildren().setAll(consultationScreen);
            });

            return queueScreen;
        }

        if (name.equals("Consultations")) {
            return new ConsultationScreen(app.getConsultationService());
        }
        
        if (name.equals("Patients")) {
            return new PatientScreen(app.getPatientService());
        }

        if (name.equals("Doctors")) {
            return new DoctorDepartmentScreen(app.getDepartmentService(), app.getDoctorService());
        }

        if (name.equals("Appointments")) {
            return new AppointmentScreen(app.getAppointmentService(),
                    app.getPatientService(), app.getDoctorService());
        }

        Label label = new Label(name + " screen is coming soon.");
        label.getStyleClass().add("empty-state");

        return PharmacyBillingScreens.orPlaceholder(name, new StackPane(label));
    }

    private Parent loadDashboardScreen() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/careflow/dashboard-view.fxml"));
            Parent root = loader.load();
            DashboardController controller = loader.getController();
            ReportService reportService = new ReportService(
                    app.getUserService(),
                    app.getQueueService(),
                    PharmacyBillingModule.pharmacy(),
                    PharmacyBillingModule.billing()
            );
            controller.setServices(reportService, user);
            return root;
        } catch (IOException e) {
            throw new RuntimeException("Could not load the dashboard screen", e);
        }
    }

    private Parent loadReportsScreen() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/careflow/reports-view.fxml"));
            Parent root = loader.load();
            ReportsController controller = loader.getController();
            ReportService reportService = new ReportService(
                    app.getUserService(),
                    app.getQueueService(),
                    PharmacyBillingModule.pharmacy(),
                    PharmacyBillingModule.billing()
            );
            controller.setServices(reportService);
            return root;
        } catch (IOException e) {
            throw new RuntimeException("Could not load the reports screen", e);
        }
    }
    private Parent loadUsersScreen() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/careflow/users-view.fxml"));
            Parent root = loader.load();
            UsersController controller = loader.getController();
            controller.setServices(app.getUserService(), user);
            return root;
        } catch (IOException e) {
            throw new RuntimeException("Could not load the users screen", e);
        }
    }
    @FXML
    private void handleLogout() {
        app.logout();
    }
}