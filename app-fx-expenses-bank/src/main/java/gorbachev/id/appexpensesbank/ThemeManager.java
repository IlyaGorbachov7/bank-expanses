package gorbachev.id.appexpensesbank;

import javafx.scene.Scene;

import java.net.URL;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ThemeManager {

    public enum Theme { LIGHT, DARK }

    private static final String BASE_CSS = "css/base.css";
    private static final String LIGHT_CSS = "css/theme-light.css";
    private static final String DARK_CSS = "css/theme-dark.css";

    private static final List<Scene> themedScenes = new CopyOnWriteArrayList<>();
    private static Theme current = Theme.LIGHT;

    private ThemeManager() {
    }

    /** Load persisted theme. Must be called after {@link Bootstrap#configure}. */
    public static void init() {
        String value = Bootstrap.getProperties().getValue(Bootstrap.KEY_THEME, Theme.LIGHT.name());
        try {
            current = Theme.valueOf(value);
        } catch (IllegalArgumentException e) {
            current = Theme.LIGHT;
        }
    }

    public static Theme current() {
        return current;
    }

    /** Attach stylesheets to a scene and remember it so future toggles update it live. */
    public static void applyTo(Scene scene) {
        if (scene == null) {
            return;
        }
        if (!themedScenes.contains(scene)) {
            themedScenes.add(scene);
        }
        apply(scene);
    }

    public static void toggle() {
        setTheme(current == Theme.LIGHT ? Theme.DARK : Theme.LIGHT);
    }

    public static void setTheme(Theme theme) {
        current = theme;
        Bootstrap.getProperties().setValue(Bootstrap.KEY_THEME, theme.name());
        try {
            Bootstrap.getProperties().save();
        } catch (Exception e) {
            e.printStackTrace();
        }
        // drop scenes whose windows were closed
        themedScenes.removeIf(s -> s.getWindow() == null || !s.getWindow().isShowing());
        for (Scene scene : themedScenes) {
            apply(scene);
        }
    }

    private static void apply(Scene scene) {
        String themeCss = css(current == Theme.LIGHT ? LIGHT_CSS : DARK_CSS);
        scene.getStylesheets().setAll(css(BASE_CSS), themeCss);
    }

    private static String css(String resource) {
        URL url = ThemeManager.class.getResource(resource);
        return url == null ? "" : url.toExternalForm();
    }
}
