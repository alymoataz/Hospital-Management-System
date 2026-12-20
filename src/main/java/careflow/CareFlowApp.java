package careflow;

import careflow.gui.Dialogs;
import careflow.gui.LoginController;
import careflow.gui.MainController;
import careflow.model.User;
import careflow.service.AuthService;
import careflow.service.UserService;
import careflow.service.UserServiceImpl;
import careflow.service.UserServiceProxy;
import careflow.util.StorageException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import careflow.service.QueueService;
import careflow.service.ConsultationService;
import careflow.util.VisitNotifier;
import careflow.service.PatientService;
import careflow.service.DepartmentService;
import careflow.service.DoctorService;
import careflow.service.AppointmentService;

import java.io.IOException;

public class CareFlowApp extends Application {
    private Scene scene;
    private AuthService authService;
    private UserService userService;
    private VisitNotifier visitNotifier;
    private QueueService queueService;
    private ConsultationService consultationService;
    private PatientService patientService;
    private DepartmentService departmentService;
    private DoctorService doctorService;
    private AppointmentService appointmentService;
    @Override
    public void start(Stage stage) {
        // create the services once; if the users file cannot be read, tell the user and stop
        try {
            UserServiceImpl realUserService = new UserServiceImpl();
            realUserService.createDefaultAdmin();
            authService = new AuthService(realUserService);          // login needs no admin check
            userService = new UserServiceProxy(realUserService); // the screens only get the proxy
            visitNotifier = new VisitNotifier();
            queueService = new QueueService();
            consultationService = new ConsultationService(visitNotifier);
            visitNotifier.addListener(queueService);
            patientService = new PatientService();
            departmentService = new DepartmentService();
            doctorService = new DoctorService(departmentService);
            appointmentService = new AppointmentService(patientService, doctorService);
            visitNotifier.addListener(event ->
                    appointmentService.getByPatient(event.getPatientId()).stream()
                            .filter(a -> a.getDoctorId().equals(event.getDoctorId())
                                    && a.getStatus() == careflow.model.AppointmentStatus.IN_PROGRESS)
                            .findFirst()
                            .ifPresent(a -> appointmentService.complete(a.getId())));
        } catch (StorageException e) {
            Dialogs.showError(e.getMessage());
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
    public QueueService getQueueService() {
        return queueService;
    }
    public ConsultationService getConsultationService() {
        return consultationService;
    }
    public PatientService getPatientService() {
        return patientService;
    }

    public DepartmentService getDepartmentService() {
        return departmentService;
    }

    public DoctorService getDoctorService() {
        return doctorService;
    }

    public AppointmentService getAppointmentService() {
        return appointmentService;
    }
}