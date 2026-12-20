package careflow.gui;

import careflow.service.DepartmentService;
import careflow.service.DoctorService;

import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

public class DoctorDepartmentScreen extends TabPane {

    public DoctorDepartmentScreen(DepartmentService departments, DoctorService doctors) {
        DoctorPane doctorPane = new DoctorPane(doctors, departments);
        DepartmentPane departmentPane = new DepartmentPane(departments, doctors);

        Tab doctorTab = new Tab("Doctors", doctorPane);
        Tab departmentTab = new Tab("Departments", departmentPane);
        doctorTab.setClosable(false);
        departmentTab.setClosable(false);
        getTabs().addAll(doctorTab, departmentTab);

        // a rename or deactivation on one tab must show up on the other
        getSelectionModel().selectedItemProperty().addListener((obs, old, tab) -> {
            doctorPane.refresh();
            departmentPane.refresh();
        });
    }
}
