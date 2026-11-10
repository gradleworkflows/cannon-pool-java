package cp.android;

import android.os.Bundle;
import com.badlogic.gdx.backends.android.*;
import cp.app.CannonPoolApp;

public class AndroidLauncher extends AndroidApplication {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b); AndroidApplicationConfiguration c = new AndroidApplicationConfiguration(); c.useImmersiveMode = true; c.useAccelerometer = false; c.useCompass = false;
    initialize(new CannonPoolApp(), c);
  }
}
