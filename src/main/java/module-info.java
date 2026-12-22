module com.example.jumbleddesktop {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.google.genai;
    requires kotlin.stdlib;
    requires com.fasterxml.jackson.databind;
    opens com.example.jumbleddesktop to javafx.fxml;
    opens com.example.jumbled.core to com.fasterxml.jackson.databind;
    exports com.example.jumbleddesktop;
}
