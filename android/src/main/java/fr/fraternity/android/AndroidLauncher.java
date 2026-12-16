package fr.fraternity.android;

import android.os.Bundle;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

import fr.fraternity.FraternityGame;

public class AndroidLauncher extends AndroidApplication {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useImmersiveMode = true;      // plein écran, sans barres du système
        config.useAccelerometer = false;
        config.useCompass = false;
        config.numSamples = 0;               // pas d'antialiasing : plus fluide sur les téléphones
        initialize(new FraternityGame(), config);
    }
}
