package fr.fraternity.reseau;

import com.badlogic.gdx.Gdx;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Lit assets/config.properties : adresse Supabase, clé anon et nom du salon. */
public final class Config {

    public static String url = "", anon = "", salon = "MANOIR";

    private Config() {}

    public static void charger() {
        Properties p = new Properties();
        try (InputStream in = Gdx.files.internal("config.properties").read()) {
            p.load(in);
        } catch (IOException | RuntimeException e) {
            Gdx.app.log("Config", "config.properties illisible : " + e.getMessage());
        }
        url = p.getProperty("supabase.url", "").trim();
        anon = p.getProperty("supabase.anon", "").trim();
        salon = p.getProperty("salon", "MANOIR").trim();
    }

    /** Vrai si l'adresse et la clé sont remplies : on peut jouer en ligne. */
    public static boolean enLigne() {
        return !url.isEmpty() && !anon.isEmpty();
    }
}
