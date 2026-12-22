package cp.desktop;

import com.badlogic.gdx.backends.lwjgl3.*;
import cp.app.CannonPoolApp;

public class DesktopLauncher {
  public static void main(String[] a) {
    Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration(); c.setTitle("Cannon Pool"); c.setWindowedMode(1280, 720); c.useVsync(true); c.setForegroundFPS(60);
    final CannonPoolApp app = new CannonPoolApp(); app.startInDuel = a.length > 0 && a[0].equals("duel");
    c.setWindowListener(new Lwjgl3WindowAdapter() { @Override public void filesDropped(String[] files) { app.dropFiles(files); } });
    new Lwjgl3Application(app, c);
  }
}
