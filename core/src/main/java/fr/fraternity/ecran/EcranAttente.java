package fr.fraternity.ecran;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

import fr.fraternity.logic.Carte;
import fr.fraternity.logic.Joueur;
import fr.fraternity.logic.Palette;
import fr.fraternity.logic.Regles;
import fr.fraternity.reseau.Config;
import fr.fraternity.reseau.Salon;

/**
 * Salon d'attente : on voit qui est là, et l'hôte (le plus petit identifiant)
 * lance la partie quand il y a au moins 4 joueurs.
 */
public final class EcranAttente implements Screen, Salon.Ecoute {

    private static final float DELAI_PRESENCE = 5f;   // secondes sans nouvelles = parti

    private final Game jeu;
    private final String monId, monNom;
    private int maCouleur;
    private int monChapeau;
    private final Salon salon;

    private final ConcurrentLinkedQueue<Object[]> file = new ConcurrentLinkedQueue<>();
    private final Map<String, JsonObject> presents = new LinkedHashMap<>();
    private final Map<String, Float> vu = new HashMap<>();

    private final ShapeRenderer sr = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont police = new BitmapFont();
    private final GlyphLayout mesure = new GlyphLayout();

    private float tHello = 0f, tBattement = 0f, temps = 0f;
    private String etat = "Connexion au salon...";
    private JsonObject depart = null;

    public EcranAttente(Game jeu) {
        this.jeu = jeu;
        this.monId = UUID.randomUUID().toString().substring(0, 8);
        this.monNom = "Joueur" + (1000 + new Random().nextInt(9000));
        com.badlogic.gdx.Preferences prefs = Gdx.app.getPreferences("fraternity");
        this.maCouleur = prefs.getInteger("couleur", new Random().nextInt(Palette.COULEURS.length));
        this.monChapeau = prefs.getInteger("chapeau", 0);
        this.salon = new Salon(Config.salon, this);
    }

    @Override
    public void show() {
        salon.connecter();
    }

    // ───────── réseau (thread du réseau : on ne fait que mettre en file) ─────────

    @Override
    public void recu(String evenement, JsonObject charge) {
        file.add(new Object[]{evenement, charge});
    }

    @Override
    public void connecte() {
        file.add(new Object[]{"_connecte", null});
    }

    @Override
    public void coupe(String raison) {
        file.add(new Object[]{"_coupe", raison});
    }

    // ───────── boucle (thread de rendu) ─────────

    @Override
    public void render(float dt) {
        temps += dt;
        traiterFile();

        tHello -= dt;
        if (tHello <= 0) { tHello = 1.5f; envoyerHello(); }
        tBattement -= dt;
        if (tBattement <= 0) { tBattement = 20f; salon.battement(); }

        // on oublie ceux qui ne donnent plus de nouvelles
        presents.keySet().removeIf(id -> !id.equals(monId) && temps - vu.getOrDefault(id, 0f) > DELAI_PRESENCE);

        if (depart != null) {
            jeu.setScreen(new EcranJeu(salon, monId, depart));
            return;
        }

        if (Gdx.input.justTouched()) {
            float px = Gdx.input.getX(), py = Gdx.graphics.getHeight() - Gdx.input.getY();
            if (dansZone(zoneCouleur(), px, py)) { maCouleur = (maCouleur + 1) % Palette.COULEURS.length; sauverApparence(); }
            else if (dansZone(zoneChapeau(), px, py)) { monChapeau = (monChapeau + 1) % 3; sauverApparence(); }
        }
        if (Gdx.input.justTouched() && estHote() && presents.size() >= 4 && dansBouton(Gdx.input.getX(), Gdx.input.getY())) {
            lancerPartie();
        }

        dessiner();
    }

    private void traiterFile() {
        Object[] m;
        while ((m = file.poll()) != null) {
            String evt = (String) m[0];
            switch (evt) {
                case "_connecte":
                    etat = "Connecté au salon " + Config.salon;
                    envoyerHello();
                    break;
                case "_coupe":
                    etat = "Connexion perdue : " + m[1];
                    break;
                case "hello": {
                    JsonObject c = (JsonObject) m[1];
                    String id = c.get("id").getAsString();
                    presents.put(id, c);
                    vu.put(id, temps);
                    break;
                }
                case "start":
                    depart = (JsonObject) m[1];
                    break;
                default:
                    break;
            }
        }
    }

    private void envoyerHello() {
        JsonObject c = new JsonObject();
        c.addProperty("id", monId);
        c.addProperty("nom", monNom);
        c.addProperty("couleur", maCouleur);
        c.addProperty("chapeau", monChapeau);
        salon.envoyer("hello", c);
        presents.put(monId, c);
        vu.put(monId, temps);
    }

    private boolean estHote() {
        String plusPetit = monId;
        for (String id : presents.keySet()) if (id.compareTo(plusPetit) < 0) plusPetit = id;
        return plusPetit.equals(monId);
    }

    /** L'hôte calcule les rôles et les points d'apparition, puis les envoie à tout le monde. */
    private void lancerPartie() {
        Carte carte = Carte.parNom(Carte.NOMS[new Random().nextInt(Carte.NOMS.length)]);   // carte tirée au sort par l'hôte
        List<Joueur> liste = new ArrayList<>();
        JsonArray joueursJson = new JsonArray();
        int i = 0;
        for (JsonObject c : presents.values()) {
            String id = c.get("id").getAsString();
            Joueur j = new Joueur(c.get("nom").getAsString(), new Joueur.Apparence(c.get("couleur").getAsInt(), c.get("chapeau").getAsInt(), 0), 0, 0);
            j.id = id;
            liste.add(j);
            JsonObject jo = new JsonObject();
            jo.addProperty("id", id);
            jo.addProperty("nom", j.nom);
            jo.addProperty("couleur", c.get("couleur").getAsInt());
            jo.addProperty("chapeau", c.get("chapeau").getAsInt());
            jo.addProperty("spawn", i % carte.spawns.size());
            joueursJson.add(jo);
            i++;
        }
        int tueurs = liste.size() >= 8 ? 2 : 1;
        Regles.attribuerRoles(liste, tueurs, 0, new Random());

        JsonObject roles = new JsonObject();
        for (Joueur j : liste) roles.addProperty(j.id, j.role.name());

        JsonObject charge = new JsonObject();
        charge.add("joueurs", joueursJson);
        charge.add("roles", roles);
        charge.addProperty("carte", carte.nom);
        salon.envoyer("start", charge);
        depart = charge;
    }

    // ───────── dessin ─────────

    private void dessiner() {
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        Gdx.gl.glClearColor(0.03f, 0.03f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        Matrix4 proj = new Matrix4().setToOrtho2D(0, 0, w, h);
        sr.setProjectionMatrix(proj);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0.10f, 0.08f, 0.09f, 1f);
        sr.rect(w * 0.1f, h * 0.12f, w * 0.8f, h * 0.76f);
        sr.setColor(0.72f, 0.56f, 0.24f, 0.8f);
        sr.rect(w * 0.1f, h * 0.87f, w * 0.8f, 2f);
        // personnalisation : couleur et chapeau (touche pour changer)
        float[] zc = zoneCouleur(), zh = zoneChapeau();
        sr.setColor(0.2f, 0.16f, 0.18f, 1f);
        sr.rect(zc[0], zc[1], zc[2], zc[3]);
        sr.rect(zh[0], zh[1], zh[2], zh[3]);
        Color swatch = new Color(((Palette.COULEURS[maCouleur] >> 16) & 0xFF) / 255f, ((Palette.COULEURS[maCouleur] >> 8) & 0xFF) / 255f, (Palette.COULEURS[maCouleur] & 0xFF) / 255f, 1f);
        sr.setColor(swatch);
        sr.circle(zc[0] + zc[2] - 30f, zc[1] + zc[3] / 2f, 16f, 24);
        // bouton « démarrer » (hôte)
        boolean actif = estHote() && presents.size() >= 4;
        sr.setColor(actif ? new Color(0.55f, 0.08f, 0.10f, 1f) : new Color(0.25f, 0.25f, 0.28f, 1f));
        sr.rect(bX(), bY(), bW(), bH());
        sr.end();

        batch.setProjectionMatrix(proj);
        batch.begin();
        police.getData().setScale(2.2f);
        police.setColor(new Color(0.91f, 0.84f, 0.7f, 1f));
        titre("FRATERNITY", h * 0.93f);
        police.getData().setScale(1.3f);
        police.setColor(Color.WHITE);
        police.draw(batch, etat, w * 0.14f, h * 0.82f);
        police.draw(batch, "Joueurs (" + presents.size() + ") :", w * 0.14f, h * 0.76f);
        float y = h * 0.70f;
        for (JsonObject c : presents.values()) {
            String nom = c.get("nom").getAsString() + (estHoteId(c.get("id").getAsString()) ? "  (hôte)" : "");
            police.draw(batch, nom, w * 0.16f, y);
            y -= 34f;
        }
        police.getData().setScale(1.2f);
        police.setColor(Color.WHITE);
        police.draw(batch, "Couleur : " + Palette.nomCouleur(maCouleur) + "  (touche)", zc[0] + 12f, zc[1] + zc[3] * 0.7f);
        police.draw(batch, "Chapeau : " + new String[]{"Aucun", "Casquette", "Bonnet"}[monChapeau] + "  (touche)", zh[0] + 12f, zh[1] + zh[3] * 0.7f);
        police.getData().setScale(1.5f);
        String texte = estHote() ? (presents.size() >= 4 ? "Démarrer la partie" : "Il faut 4 joueurs minimum") : "En attente de l'hôte...";
        mesure.setText(police, texte);
        police.setColor(actif ? Color.WHITE : new Color(0.6f, 0.6f, 0.6f, 1f));
        police.draw(batch, texte, bX() + (bW() - mesure.width) / 2f, bY() + bH() * 0.65f);
        batch.end();
    }

    private boolean estHoteId(String id) {
        String plusPetit = monId;
        for (String k : presents.keySet()) if (k.compareTo(plusPetit) < 0) plusPetit = k;
        return plusPetit.equals(id);
    }

    private void titre(String t, float y) {
        float w = Gdx.graphics.getWidth();
        mesure.setText(police, t);
        police.draw(batch, t, (w - mesure.width) / 2f, y);
    }

    private float[] zoneCouleur() { return new float[]{Gdx.graphics.getWidth() * 0.62f, Gdx.graphics.getHeight() * 0.66f, Gdx.graphics.getWidth() * 0.24f, Gdx.graphics.getHeight() * 0.06f}; }

    private float[] zoneChapeau() { return new float[]{Gdx.graphics.getWidth() * 0.62f, Gdx.graphics.getHeight() * 0.58f, Gdx.graphics.getWidth() * 0.24f, Gdx.graphics.getHeight() * 0.06f}; }

    private static boolean dansZone(float[] z, float px, float py) {
        return px >= z[0] && px <= z[0] + z[2] && py >= z[1] && py <= z[1] + z[3];
    }

    /** Garde la couleur et le chapeau sur ce téléphone et prévient le salon. */
    private void sauverApparence() {
        com.badlogic.gdx.Preferences prefs = Gdx.app.getPreferences("fraternity");
        prefs.putInteger("couleur", maCouleur);
        prefs.putInteger("chapeau", monChapeau);
        prefs.flush();
        envoyerHello();
    }

    private float bX() { return Gdx.graphics.getWidth() * 0.3f; }
    private float bY() { return Gdx.graphics.getHeight() * 0.16f; }
    private float bW() { return Gdx.graphics.getWidth() * 0.4f; }
    private float bH() { return Gdx.graphics.getHeight() * 0.1f; }

    /** Les coordonnées tactiles ont l'origine en haut à gauche : on convertit. */
    private boolean dansBouton(int x, int yTactile) {
        float y = Gdx.graphics.getHeight() - yTactile;
        return x >= bX() && x <= bX() + bW() && y >= bY() && y <= bY() + bH();
    }

    @Override public void resize(int width, int height) {}
    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}

    @Override
    public void dispose() {
        salon.fermer();
        sr.dispose();
        batch.dispose();
        police.dispose();
    }
}
