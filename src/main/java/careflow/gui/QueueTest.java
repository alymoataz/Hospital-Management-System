package careflow.gui;

import careflow.service.QueueService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class QueueTest extends Application {
    @Override
    public void start(Stage stage) {
        stage.setTitle("Queue");
        stage.setScene(new Scene(new QueueScreen(new QueueService()), 900, 600));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}