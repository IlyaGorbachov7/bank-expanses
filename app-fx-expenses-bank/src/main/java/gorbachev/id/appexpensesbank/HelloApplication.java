package gorbachev.id.appexpensesbank;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

@Slf4j
public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        ThemeManager.init();
        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 900, 620);
        ThemeManager.applyTo(scene);
        stage.setTitle("Учёт расходов по банкам");
        stage.setScene(scene);
        stage.show();
    }
}