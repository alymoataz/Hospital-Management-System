package careflow.gui;

import careflow.service.ConsultationService;
import careflow.util.VisitNotifier;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ConsultationTest extends Application {
    @Override
    public void start(Stage stage) {
        ConsultationService service = new ConsultationService(new VisitNotifier());
        ConsultationScreen screen = new ConsultationScreen(service);
        screen.open("P-1", "D-1");   // test patient and doctor

        stage.setTitle("Consultation");
        stage.setScene(new Scene(screen, 1000, 600));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}