package fr.fraternity.son;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;

import java.util.HashMap;
import java.util.Map;

/** Joue les effets du dossier assets/sons. Un fichier manquant ne plante pas le jeu. */
public final class Sons {

    private static final Map<String, Sound> cache = new HashMap<>();
    public static float volume = 0.7f;
    public static boolean actif = true;

    private Sons() {}

    public static void jouer(String nom, float vol) {
        if (!actif) return;
        try {
            Sound s = cache.get(nom);
            if (s == null) {
                s = Gdx.audio.newSound(Gdx.files.internal("sons/" + nom + ".mp3"));
                cache.put(nom, s);
            }
            s.play(Math.max(0f, Math.min(1f, vol * volume)));
        } catch (Exception e) {
            Gdx.app.log("Sons", "Impossible de jouer " + nom + " : " + e.getMessage());
        }
    }

    public static void liberer() {
        for (Sound s : cache.values()) s.dispose();
        cache.clear();
    }
}
