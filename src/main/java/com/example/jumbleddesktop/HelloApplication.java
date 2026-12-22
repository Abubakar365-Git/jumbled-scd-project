package com.example.jumbleddesktop;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        loadFont("/com/example/jumbleddesktop/fonts/PlusJakartaSans-Bold.ttf");
        loadFont("/com/example/jumbleddesktop/fonts/PlusJakartaSans-ExtraBold.ttf");
        loadFont("/com/example/jumbleddesktop/fonts/Inter-Regular.ttf");
        loadFont("/com/example/jumbleddesktop/fonts/Inter-Medium.ttf");
        loadFont("/com/example/jumbleddesktop/fonts/Inter-SemiBold.ttf");
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1440, 920);
        stage.setMinWidth(1080);
        stage.setMinHeight(700);
        stage.setTitle("Jumbled");
        stage.getIcons().add(new Image(HelloApplication.class.getResourceAsStream("branding/jumbled-app-icon-256.png")));
        stage.setScene(scene);
        stage.show();
    }

    private static void loadFont(String resource) throws IOException {
        Font font;
        try (var stream = HelloApplication.class.getResourceAsStream(resource)) {
            if (stream == null) throw new IOException("Missing bundled font resource: " + resource);
            font = Font.loadFont(stream, 14);
        }
        if (font == null) throw new IOException("Could not load bundled font: " + resource
                + ". Confirm the resource is a supported static TrueType font and was copied to the runtime classpath.");
        System.out.println("Loaded font: " + font.getFamily() + " / " + font.getName());
    }
}
