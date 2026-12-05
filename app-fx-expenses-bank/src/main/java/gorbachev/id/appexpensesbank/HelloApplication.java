package gorbachev.id.appexpensesbank;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

@Slf4j
public class HelloApplication extends Application {
	@Override
	public void start(Stage stage) throws IOException {
/*        Image image = new Image(new File("Happy Jonah Hill GIF.gif").toURI().toString());
        ImageView imageview = new ImageView(image);

        Group root = new Group(imageview);
        Scene scene = new Scene(root, 400, 400);
        stage.setScene(scene);
        stage.show();*/


/*
        WebView webView = new WebView();
        WebEngine engine = webView.getEngine();

        engine.loadContent(
                "<html><body>" +
                        "<p>The image below should be animating:</p>" +
                        "<img src=\"https://blogs.mathworks.com/matlab/files/2024/02/animatingFlickbook_1.gif\"/>" +
                        "</body></html>");

        stage.setScene(new Scene(webView, 600, 400));
        stage.setTitle("Animated GIF Test");
        stage.show();
*/

		WebView webView = new WebView();
		WebEngine engine = webView.getEngine();
		String gifPath = new java.io.File("C:\\Users\\User\\IdeaProjectbank-expanses\\Happy Jonah Hill GIF.gif").toURI().toString();

		engine.loadContent( "<html><body>" +
				"<p>The image below should be animating:</p>" +
				"<img src=\"" + gifPath + "\"/>" +
				"</body></html>");
		stage.setScene(new Scene(webView, 600, 400));
		stage.setTitle("Animated GIF Test | JavaFX version " + System.getProperty("javafx.version"));
		stage.show();
	}
}