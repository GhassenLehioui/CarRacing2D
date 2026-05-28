package client;

import java.awt.event.KeyEvent;
import java.util.prefs.Preferences;

/** Configuration des touches gauche/droite, persistée via java.util.prefs. */
public class KeyConfig {
    private static final Preferences PREFS = Preferences.userRoot().node("car_racing_2d");
    public static int leftKey  = PREFS.getInt("leftKey", KeyEvent.VK_LEFT);
    public static int rightKey = PREFS.getInt("rightKey", KeyEvent.VK_RIGHT);

    public static void save() {
        PREFS.putInt("leftKey", leftKey);
        PREFS.putInt("rightKey", rightKey);
    }

    public static String label() {
        return KeyEvent.getKeyText(leftKey) + " / " + KeyEvent.getKeyText(rightKey);
    }
}
