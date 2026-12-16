package fr.fraternity.ecran;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

import fr.fraternity.logic.Carte;
import fr.fraternity.logic.Joueur;
import fr.fraternity.logic.Joueur.Role;
import fr.fraternity.logic.Mise;
import fr.fraternity.logic.Palette;
import fr.fraternity.logic.Vote;
import fr.fraternity.logic.Regles;
import fr.fraternity.logic.Taches;
import fr.fraternity.reseau.Salon;
import fr.fraternity.son.Sons;

/**
 * Écran de partie.
 * - En ligne : les positions et les meurtres passent par le salon (Supabase Realtime).
 * - Hors ligne : des faux joueurs se promènent, pour tester la carte et les effets.
 */
public final class EcranJeu implements Screen, Salon.Ecoute {

    private static final float LARGEUR_MONDE = 20f, HAUTEUR_MONDE = 12f;
    private static final float ENVOI_POSITION = 0.1f;    // secondes entre deux positions envoyées

    private final FitViewport vue = new FitViewport(LARGEUR_MONDE, HAUTEUR_MONDE);
    private final ShapeRenderer sr = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont police = new BitmapFont();
    private final GlyphLayout mesure = new GlyphLayout();

    private Carte carte = Carte.manoir();   // la carte réelle est choisie par l'hôte (voir creerDepuisDepart)
    private final List<Joueur> joueurs = new ArrayList<>();
    private final Map<String, Joueur> parId = new LinkedHashMap<>();
    private final Map<String, float[]> cibles = new HashMap<>();   // position d'arrivée des autres joueurs
    private final ConcurrentLinkedQueue<Object[]> file = new ConcurrentLinkedQueue<>();

    private final Salon salon;      // null en mode hors ligne
    private Joueur moi;
    private final Random rnd = new Random();

    // Révélation
    private float tRevelation = 0f, tRevelationPrecedent = 0f;
    private boolean revelationEnCours = true;
    private Mise.EtatRevelation etatRevelation;

    // Ambiance
    private float tPartie = 0f, tPartiePrecedent = 0f;
    private float flash = 0f;
    private float tEnvoi = 0f, tBattement = 0f;

    // Contrôles tactiles : joystick à gauche, bouton « tuer » à droite
    private boolean joystickActif = false;
    private float joyDepartX, joyDepartY, joyDx, joyDy;

    private String messageRole = "";
    private float tMessage = 0f;

    // Réunion d'urgence : vote pour éjecter quelqu'un
    private enum Phase { PARTIE, REUNION, RESULTAT, FIN }
    private Phase phase = Phase.PARTIE;
    private final Map<String, String> votes = new HashMap<>();
    private float tReunion = 0f, tResultat = 0f;
    private boolean reunionDejaFaite = false, botsOntVote = false;
    private String resultatTexte = "", messageFin = "";

    // Tâches des innocents
    private Taches taches;
    private int tacheEnCours = -1;
    private float progressionTache = 0f;
    private final List<float[]> anneaux = new ArrayList<>();   // effet « tâche terminée » : x, y, avancement
    // Effets de meurtre : éclaboussures (x, y, vx, vy, vie) et secousse d'écran
    private final List<float[]> gouttes = new ArrayList<>();
    private float secousse = 0f;
    private float tFin = 0f;   // temps depuis la fin de partie, pour l'animation du tampon
    private final Random hasard = new Random();

    private static final float CARTE_L = 150f, CARTE_H = 200f, CARTE_ECART = 24f;

    /** Mode hors ligne : faux joueurs. */
    public EcranJeu() {
        this.salon = null;
        creerFauxJoueurs();
    }

    /** Mode en ligne : la partie commence avec les rôles décidés par l'hôte. */
    public EcranJeu(Salon salon, String monId, JsonObject depart) {
        this.salon = salon;
        creerDepuisDepart(monId, depart);
        salon.setEcoute(this);   // les messages du salon arrivent maintenant ici
    }

    private void creerFauxJoueurs() {
        String[] noms = {"Moi", "Alice", "Bob", "Chloé", "Lucas", "Inès"};
        for (int i = 0; i < noms.length; i++) {
            float[] p = carte.spawns.get(i % carte.spawns.size());
            Joueur j = new Joueur(noms[i], new Joueur.Apparence(i, i % 3, 0), p[0], p[1]);
            joueurs.add(j);
            parId.put(j.id, j);
        }
        moi = joueurs.get(0);
        Regles.attribuerRoles(joueurs, 1, 1, rnd);
        messageRole = "Ton rôle : " + nomRole(moi.role);
        taches = new Taches(carte, 6);
    }

    private void creerDepuisDepart(String monId, JsonObject depart) {
        carte = Carte.parNom(depart.get("carte").getAsString());
        JsonObject roles = depart.getAsJsonObject("roles");
        for (JsonElement e : depart.getAsJsonArray("joueurs")) {
            JsonObject c = e.getAsJsonObject();
            String id = c.get("id").getAsString();
            float[] p = carte.spawns.get(c.get("spawn").getAsInt() % carte.spawns.size());
            Joueur j = new Joueur(c.get("nom").getAsString(),
                new Joueur.Apparence(c.get("couleur").getAsInt(), c.get("chapeau").getAsInt(), 0), p[0], p[1]);
            j.id = id;
            j.role = Role.valueOf(roles.get(id).getAsString());
            joueurs.add(j);
            parId.put(id, j);
            if (id.equals(monId)) moi = j;
        }
        messageRole = "Ton rôle : " + nomRole(moi.role);
        taches = new Taches(carte, 6);
    }

    private static String nomRole(Role r) {
        switch (r) {
            case TUEUR: return "Tueur";
            case DETECTIVE: return "Détective";
            case COBAYE: return "Cobaye";
            default: return "Innocent";
        }
    }

    private static Color couleurRole(Role r) {
        switch (r) {
            case TUEUR: return new Color(1f, 0.23f, 0.23f, 1f);
            case DETECTIVE: return new Color(0.5f, 0.72f, 1f, 1f);
            case COBAYE: return new Color(1f, 0.82f, 0.48f, 1f);
            default: return new Color(0.91f, 0.95f, 1f, 1f);
        }
    }

    // ───────── réseau ─────────

    @Override
    public void recu(String evenement, JsonObject charge) {
        file.add(new Object[]{evenement, charge});
    }

    @Override public void connecte() {}

    @Override
    public void coupe(String raison) {
        file.add(new Object[]{"_coupe", raison});
    }

    private void traiterReseau() {
        Object[] m;
        while ((m = file.poll()) != null) {
            String evt = (String) m[0];
            if ("_coupe".equals(evt)) { messageRole = "Connexion perdue"; tMessage = 4f; continue; }
            JsonObject c = (JsonObject) m[1];
            switch (evt) {
                case "pos": {
                    String id = c.get("id").getAsString();
                    Joueur j = parId.get(id);
                    if (j == null || j == moi) break;
                    cibles.put(id, new float[]{c.get("x").getAsFloat(), c.get("y").getAsFloat()});
                    j.vivant = c.get("vivant").getAsBoolean();
                    break;
                }
                case "reunion":
                    commencerReunion();
                    break;
                case "tache":
                    marquerTache(c.get("i").getAsInt(), false);
                    break;
                case "vote":
                    if (phase == Phase.REUNION) votes.put(c.get("voter").getAsString(), c.get("cible").getAsString());
                    break;
                case "kill": {
                    Joueur cible = parId.get(c.get("cible").getAsString());
                    if (cible != null && cible.vivant) {
                        cible.vivant = false;
                        Sons.jouer("corps", 0.8f);
                        flash = 0.35f;
                        eclaboussures(cible.x, cible.y);
                        messageRole = cible.nom + " est tombé";
                        tMessage = 2.5f;
                    }
                    break;
                }
                default:
                    break;
            }
        }
    }

    private void envoyerPosition() {
        JsonObject c = new JsonObject();
        c.addProperty("id", moi.id);
        c.addProperty("x", moi.x);
        c.addProperty("y", moi.y);
        c.addProperty("vivant", moi.vivant);
        salon.envoyer("pos", c);
    }

    // ───────── boucle ─────────

    @Override
    public void show() {}

    @Override
    public void render(float dt) {
        dt = Math.min(dt, 0.05f);
        if (salon != null) traiterReseau();
        miseAJour(dt);
        dessiner();
    }

    private void miseAJour(float dt) {
        if (salon != null) {
            tBattement -= dt;
            if (tBattement <= 0) { tBattement = 20f; salon.battement(); }
        }

        if (revelationEnCours) {
            tRevelationPrecedent = tRevelation;
            tRevelation += dt;
            etatRevelation = Mise.revelation(tRevelation, tRevelationPrecedent);
            if (etatRevelation.sonMaintenant) Sons.jouer("revelation", 0.9f);
            if (etatRevelation.fini) revelationEnCours = false;
            return;
        }

        if (phase != Phase.PARTIE) { majReunion(dt); return; }   // l'horloge de la partie est figée pendant la réunion

        tPartiePrecedent = tPartie;
        tPartie += dt;
        flash = Math.max(0f, flash - dt * 2.5f);
        tMessage = Math.max(0f, tMessage - dt);

        if (Mise.lustreTouche(tPartiePrecedent, tPartie)) { Sons.jouer("lustre", 0.9f); flash = 0.25f; }
        if (Mise.coupure(tPartie) && !Mise.coupure(tPartiePrecedent)) { Sons.jouer("coupure", 0.7f); flash = 0.5f; }

        // déplacement : clavier ou joystick tactile
        float dx = 0, dy = 0;
        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) dy += 1;
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) dy -= 1;
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) dx -= 1;
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) dx += 1;
        majJoystick();
        if (joystickActif) { dx += joyDx; dy += joyDy; }
        moi.deplacer(carte, dx, dy, dt);

        for (Joueur j : joueurs) j.majRecharge(dt);

        // les autres joueurs glissent vers leur dernière position reçue
        for (Map.Entry<String, float[]> e : cibles.entrySet()) {
            Joueur j = parId.get(e.getKey());
            if (j == null) continue;
            float k = Math.min(1f, dt * 12f);
            j.x += (e.getValue()[0] - j.x) * k;
            j.y += (e.getValue()[1] - j.y) * k;
        }

        if (boutonTuerTouche() || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) tenterMeurtre();
        if (boutonReunionTouche()) demanderReunion();
        majTaches(dt);
        majEffets(dt);

        if (salon != null) {
            tEnvoi -= dt;
            if (tEnvoi <= 0) { tEnvoi = ENVOI_POSITION; envoyerPosition(); }
        } else {
            for (Joueur j : joueurs) if (j != moi && j.role != Role.TUEUR && j.vivant) {
                j.deplacer(carte, rnd.nextFloat() - 0.5f, rnd.nextFloat() - 0.5f, dt * 0.6f);
            }
        }
    }

    private void tenterMeurtre() {
        if (!moi.peutTuer()) return;
        Joueur cible = null;
        float meilleure = 1.4f;
        for (Joueur j : joueurs) {
            if (j == moi || !j.vivant) continue;
            float d = moi.distance(j);
            if (d < meilleure) { meilleure = d; cible = j; }
        }
        if (cible == null) return;
        cible.vivant = false;
        moi.rechargeTuer = 30f;
        Sons.jouer("couteau", 0.9f);
        Sons.jouer("corps", 0.8f);
        flash = 0.35f;
        eclaboussures(cible.x, cible.y);
        messageRole = cible.nom + " est tombé";
        tMessage = 2.5f;
        if (salon != null) {
            JsonObject c = new JsonObject();
            c.addProperty("cible", cible.id);
            salon.envoyer("kill", c);
        }
    }

    private void majJoystick() {
        boolean touche = Gdx.input.isTouched();
        int x = Gdx.input.getX(), y = Gdx.input.getY();
        if (touche && x < Gdx.graphics.getWidth() * 0.5f) {
            if (!joystickActif) { joystickActif = true; joyDepartX = x; joyDepartY = y; }
            float ddx = x - joyDepartX, ddy = joyDepartY - y;
            float len = (float) Math.hypot(ddx, ddy);
            float max = 90f;
            float k = len > max ? max / len : 1f;
            joyDx = ddx * k / max;
            joyDy = ddy * k / max;
        } else {
            joystickActif = false;
            joyDx = 0; joyDy = 0;
        }
    }

    /** Vrai pendant la frame où l'on touche le bouton « tuer » (coin bas-droit). */
    private boolean boutonTuerTouche() {
        if (!Gdx.input.justTouched()) return false;
        int x = Gdx.input.getX(), y = Gdx.input.getY();
        float cx = Gdx.graphics.getWidth() - 110f, cy = Gdx.graphics.getHeight() - 110f;
        return Math.hypot(x - cx, y - cy) < 80f;
    }

    // ───────── dessin ─────────

    private void dessiner() {
        Gdx.gl.glClearColor(0.03f, 0.03f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        vue.apply();
        Camera cam = vue.getCamera();
        float dx = secousse > 0 ? (hasard.nextFloat() - 0.5f) * secousse : 0f;
        float dy = secousse > 0 ? (hasard.nextFloat() - 0.5f) * secousse : 0f;
        cam.position.set(carte.largeur / 2f + dx, carte.hauteur / 2f + dy, 0);
        cam.update();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.setProjectionMatrix(cam.combined);

        float lumiere = Mise.coupure(tPartie) ? 0.35f : 1f;
        dessinerCarte(lumiere);
        dessinerPersonnages();
        dessinerLustre();

        if (flash > 0) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(1f, 0.92f, 0.75f, flash * 0.5f);
            sr.rect(0, 0, carte.largeur, carte.hauteur);
            sr.end();
        }

        if (revelationEnCours || (etatRevelation != null && etatRevelation.voile > 0f)) {
            dessinerRevelation();
        }

        dessinerInterface();
    }

    private void dessinerCarte(float lumiere) {
        sr.begin(ShapeRenderer.ShapeType.Filled);
        for (int y = 0; y < carte.hauteur; y++) {
            for (int x = 0; x < carte.largeur; x++) {
                if (carte.at(x, y) == Carte.MUR) {
                    sr.setColor(0.16f * lumiere, 0.13f * lumiere, 0.12f * lumiere, 1f);
                } else {
                    float base = ((x + y) % 2 == 0) ? 0.30f : 0.27f;
                    float d = (float) Math.hypot(x - carte.largeur / 2f, y - carte.hauteur / 2f) / 12f;
                    float l = base * (1.1f - d * 0.5f) * lumiere;
                    sr.setColor(l, l * 0.8f, l * 0.62f, 1f);
                }
                sr.rect(x, y, 1, 1);
            }
        }
        for (int y = 0; y < carte.hauteur; y++) for (int x = 0; x < carte.largeur; x++) {
            if (carte.at(x, y) == Carte.PORTE) { sr.setColor(0.55f, 0.36f, 0.2f, 1f); sr.rect(x + 0.4f, y, 0.2f, 1f); }
        }
        sr.end();
    }

    private void dessinerPersonnages() {
        sr.begin(ShapeRenderer.ShapeType.Filled);
        for (Joueur j : joueurs) if (!j.vivant) Dessin.corps(sr, j, 1f);
        for (int i = 0; i < taches.nombre(); i++) {
            float[] p = taches.position(i);
            if (taches.faite(i)) { sr.setColor(0.35f, 0.35f, 0.35f, 0.6f); sr.circle(p[0], p[1], 0.18f, 16); continue; }
            sr.setColor(1f, 0.85f, 0.2f, 0.9f);
            sr.circle(p[0], p[1], 0.2f, 16);
            if (i == tacheEnCours) {
                sr.setColor(1f, 1f, 1f, 0.9f);
                sr.arc(p[0], p[1], 0.38f, -90f, 360f * progressionTache / Taches.DUREE);
            }
        }
        for (float[] g : gouttes) {
            sr.setColor(0.6f, 0.02f, 0.03f, Math.min(1f, g[4]));
            sr.circle(g[0], g[1], 0.08f + (1f - g[4]) * 0.05f, 8);
        }
        for (float[] a : anneaux) {
            sr.setColor(1f, 0.9f, 0.4f, 1f - a[2]);
            sr.circle(a[0], a[1], 0.2f + a[2] * 1.2f, 24);
        }
        for (Joueur j : joueurs) {
            if (j.vivant) Dessin.personnage(sr, j, 1f, 1f);
        }
        sr.end();
    }

    private void dessinerLustre() {
        float h = Mise.hauteurLustre(tPartie);
        if (h < 0) return;
        float x = carte.largeur / 2f, y = h + 4f;
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0.9f, 0.7f, 0.3f, 0.9f);
        sr.rect(x - 0.02f, y, 0.04f, 4f - h + 0.0001f);
        sr.setColor(1f, 0.85f, 0.5f, 0.35f);
        sr.circle(x, h, 1.6f, 32);
        sr.setColor(1f, 0.9f, 0.6f, 1f);
        sr.circle(x, h, 0.3f, 16);
        sr.end();
    }

    private void dessinerRevelation() {
        Mise.EtatRevelation e = etatRevelation != null ? etatRevelation : Mise.revelation(0f, 0f);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0f, 0f, 0f, 1f);
        sr.rect(0, 0, carte.largeur, carte.hauteur);
        sr.end();
        float echelle = 7f / Math.max(0.5f, e.distance);
        Joueur copie = new Joueur(moi.nom, moi.apparence, carte.largeur / 2f, carte.hauteur / 2f - 1.0f);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        Dessin.personnage(sr, copie, echelle * 0.9f, 1f);
        sr.end();
        if (e.voile > 0f) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(0f, 0f, 0f, e.voile);
            sr.rect(0, 0, carte.largeur, carte.hauteur);
            sr.end();
        }
    }

    private void dessinerInterface() {
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        Matrix4 proj = new Matrix4().setToOrtho2D(0, 0, w, h);
        batch.setProjectionMatrix(proj);
        batch.begin();
        if (!revelationEnCours) {
            police.getData().setScale(1.6f);
            police.setColor(couleurRole(moi.role));
            police.draw(batch, "Rôle : " + nomRole(moi.role), 24, h - 24);
            police.getData().setScale(1.2f);
            police.setColor(Color.WHITE);
            String etat = moi.vivant
                ? (moi.role == Role.TUEUR ? "Tuer : " + (moi.rechargeTuer > 0 ? (int) moi.rechargeTuer + " s" : "prêt") : "Vivant")
                : "Spectateur";
            police.draw(batch, etat, 24, h - 62);
        }
        if (tMessage > 0) {
            police.getData().setScale(1.8f);
            police.setColor(1f, 1f, 1f, Math.min(1f, tMessage));
            mesure.setText(police, messageRole);
            police.draw(batch, messageRole, (w - mesure.width) / 2f, h * 0.85f);
        }
        if (revelationEnCours && etatRevelation != null && etatRevelation.banniere) {
            police.getData().setScale(1.4f);
            police.setColor(0.85f, 0.82f, 0.76f, 1f);
            mesure.setText(police, "Ton rôle");
            police.draw(batch, "Ton rôle", (w - mesure.width) / 2f, h * 0.75f);
            police.getData().setScale(3.2f);
            police.setColor(couleurRole(moi.role));
            String t = nomRole(moi.role);
            mesure.setText(police, t);
            police.draw(batch, t, (w - mesure.width) / 2f, h * 0.7f);
        }
        police.getData().setScale(1f);
        batch.end();

        if (phase == Phase.REUNION || phase == Phase.RESULTAT) { dessinerReunion(); return; }
        if (moi.vivant && moi.role != Role.TUEUR && !revelationEnCours) dessinerBoutonTache();
        if (phase == Phase.FIN) { dessinerFin(); return; }
        if (moi.vivant && !revelationEnCours && !reunionDejaFaite) dessinerBoutonReunion();

        if (moi.role == Role.TUEUR && moi.vivant && !revelationEnCours) {
            sr.setProjectionMatrix(proj);
            sr.begin(ShapeRenderer.ShapeType.Filled);
            float cx = w - 110f, cy = 110f;
            sr.setColor(0.45f, 0.05f, 0.06f, 0.9f);
            sr.circle(cx, cy, 70f, 40);
            if (moi.rechargeTuer > 0) {
                sr.setColor(0f, 0f, 0f, 0.5f);
                sr.circle(cx, cy, 70f * (moi.rechargeTuer / 30f), 40);
            }
            sr.end();
        }
    }

    @Override
    public void resize(int width, int height) {
        vue.update(width, height, true);
    }

    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}

    @Override
    public void dispose() {
        if (salon != null) salon.fermer();
        sr.dispose();
        batch.dispose();
        police.dispose();
        Sons.liberer();
    }

    // ───────── réunion d'urgence ─────────

    private boolean boutonReunionTouche() {
        if (!moi.vivant || reunionDejaFaite || phase != Phase.PARTIE || !Gdx.input.justTouched()) return false;
        float x = Gdx.input.getX(), y = Gdx.graphics.getHeight() - Gdx.input.getY();
        return Math.hypot(x - (Gdx.graphics.getWidth() - 110f), y - 260f) < 60f;
    }

    private void demanderReunion() {
        if (!moi.vivant || reunionDejaFaite || phase != Phase.PARTIE) return;
        reunionDejaFaite = true;
        if (salon != null) salon.envoyer("reunion", new JsonObject());
        commencerReunion();
    }

    private void commencerReunion() {
        if (phase != Phase.PARTIE) return;
        phase = Phase.REUNION;
        tReunion = 0f;
        votes.clear();
        botsOntVote = false;
        flash = 0.4f;
        Sons.jouer("notification", 0.9f);
    }

    private List<Joueur> vivantsReunion() {
        List<Joueur> l = new ArrayList<>();
        for (Joueur j : joueurs) if (j.vivant) l.add(j);
        return l;
    }

    private void majReunion(float dt) {
        if (phase == Phase.REUNION) {
            tReunion += dt;
            if (salon == null && !botsOntVote && tReunion > 1.5f) { botsOntVote = true; votesDesBots(); }
            List<Joueur> vivants = vivantsReunion();
            if (moi.vivant && Gdx.input.justTouched()) gererVote(vivants);
            boolean tousVotes = true;
            for (Joueur j : vivants) if (!votes.containsKey(j.id)) { tousVotes = false; break; }
            if (tousVotes || tReunion >= Vote.DUREE_REUNION) terminerReunion();
        } else if (phase == Phase.RESULTAT) {
            tResultat += dt;
            if (tResultat >= Vote.DUREE_RESULTAT) finirResultat();
        } else if (phase == Phase.FIN) {
            tFin += dt;
        }
    }

    /** Mode hors ligne : les faux joueurs votent au hasard. */
    private void votesDesBots() {
        List<Joueur> vivants = vivantsReunion();
        for (Joueur j : vivants) {
            if (j == moi) continue;
            int k = rnd.nextInt(vivants.size() + 1);
            votes.put(j.id, k == vivants.size() ? Vote.PASSER : vivants.get(k).id);
        }
    }

    private float carteX(int i, int n) {
        float total = n * CARTE_L + (n - 1) * CARTE_ECART;
        return (Gdx.graphics.getWidth() - total) / 2f + i * (CARTE_L + CARTE_ECART);
    }

    private float carteY() { return Gdx.graphics.getHeight() * 0.38f; }

    private static boolean dans(float x, float y, float l, float h, float px, float py) {
        return px >= x && px <= x + l && py >= y && py <= y + h;
    }

    private void gererVote(List<Joueur> vivants) {
        float px = Gdx.input.getX(), py = Gdx.graphics.getHeight() - Gdx.input.getY();
        String choix = null;
        for (int i = 0; i < vivants.size(); i++) {
            Joueur j = vivants.get(i);
            if (j == moi) continue;   // on ne vote pas pour soi-même
            if (dans(carteX(i, vivants.size()), carteY(), CARTE_L, CARTE_H, px, py)) { choix = j.id; break; }
        }
        if (choix == null && dans(Gdx.graphics.getWidth() / 2f - 110f, Gdx.graphics.getHeight() * 0.12f, 220f, 60f, px, py)) {
            choix = Vote.PASSER;
        }
        if (choix == null || votes.containsKey(moi.id)) return;   // un seul vote par personne
        votes.put(moi.id, choix);
        if (salon != null) {
            JsonObject c = new JsonObject();
            c.addProperty("voter", moi.id);
            c.addProperty("cible", choix);
            salon.envoyer("vote", c);
        }
    }

    private void terminerReunion() {
        Set<String> ids = new HashSet<>();
        for (Joueur j : joueurs) if (j.vivant) ids.add(j.id);
        String ejecteId = Vote.depouiller(votes, ids);
        if (ejecteId == null) {
            resultatTexte = "Personne n'a été éjecté";
        } else {
            Joueur e = parId.get(ejecteId);
            e.vivant = false;
            resultatTexte = e.nom + " était " + nomRole(e.role);
            Sons.jouer("porte_ouvre", 0.8f);
        }
        phase = Phase.RESULTAT;
        tResultat = 0f;
    }

    private void finirResultat() {
        votes.clear();
        if (Regles.tueursGagnent(joueurs)) {
            phase = Phase.FIN;
            messageFin = "Les Tueurs gagnent";
            Sons.jouer("defaite", 0.9f);
        } else if (Regles.innocentsGagnent(joueurs)) {
            phase = Phase.FIN;
            messageFin = "Les Innocents gagnent";
            Sons.jouer("victoire", 0.9f);
        } else {
            phase = Phase.PARTIE;
        }
    }

    private static Color couleurPerso(int index) {
        int c = Palette.COULEURS[Math.floorMod(index, Palette.COULEURS.length)];
        return new Color(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, 1f);
    }

    private void dessinerBoutonReunion() {
        float w = Gdx.graphics.getWidth();
        Matrix4 proj = new Matrix4().setToOrtho2D(0, 0, w, Gdx.graphics.getHeight());
        sr.setProjectionMatrix(proj);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0.12f, 0.3f, 0.6f, 0.9f);
        sr.circle(w - 110f, 260f, 60f, 40);
        sr.end();
        batch.setProjectionMatrix(proj);
        batch.begin();
        police.getData().setScale(1.1f);
        police.setColor(Color.WHITE);
        mesure.setText(police, "Réunion");
        police.draw(batch, "Réunion", w - 110f - mesure.width / 2f, 260f + mesure.height / 2f);
        police.getData().setScale(1f);
        batch.end();
    }

    private void dessinerReunion() {
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        Matrix4 proj = new Matrix4().setToOrtho2D(0, 0, w, h);
        List<Joueur> vivants = vivantsReunion();
        String monVote = votes.get(moi.id);

        sr.setProjectionMatrix(proj);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0f, 0f, 0f, 0.85f);
        sr.rect(0, 0, w, h);
        for (int i = 0; i < vivants.size(); i++) {
            Joueur j = vivants.get(i);
            float x = carteX(i, vivants.size()), y = carteY();
            sr.setColor(0.12f, 0.12f, 0.16f, 1f);
            sr.rect(x, y, CARTE_L, CARTE_H);
            sr.setColor(couleurPerso(j.apparence.couleur));
            sr.circle(x + CARTE_L / 2f, y + CARTE_H * 0.62f, 36f, 32);
            if (j.id.equals(monVote)) { sr.setColor(0.2f, 0.9f, 0.3f, 1f); sr.rect(x, y, CARTE_L, 6f); }
        }
        boolean actifPasser = phase == Phase.REUNION;
        sr.setColor(actifPasser ? new Color(0.25f, 0.25f, 0.3f, 1f) : new Color(0.15f, 0.15f, 0.18f, 1f));
        sr.rect(w / 2f - 110f, h * 0.12f, 220f, 60f);
        sr.end();

        batch.setProjectionMatrix(proj);
        batch.begin();
        police.getData().setScale(2.4f);
        police.setColor(1f, 0.25f, 0.2f, 1f);
        mesure.setText(police, "RÉUNION");
        police.draw(batch, "RÉUNION", (w - mesure.width) / 2f, h * 0.9f);

        police.getData().setScale(1.3f);
        police.setColor(Color.WHITE);
        if (phase == Phase.REUNION) {
            String t = "Temps : " + Math.max(0, (int) (Vote.DUREE_REUNION - tReunion)) + " s   Votes : " + votes.size() + "/" + vivants.size();
            mesure.setText(police, t);
            police.draw(batch, t, (w - mesure.width) / 2f, h * 0.8f);
        }
        for (int i = 0; i < vivants.size(); i++) {
            Joueur j = vivants.get(i);
            String nom = j == moi ? j.nom + " (toi)" : j.nom;
            mesure.setText(police, nom);
            police.draw(batch, nom, carteX(i, vivants.size()) + (CARTE_L - mesure.width) / 2f, carteY() - 12f);
        }
        mesure.setText(police, "Passer");
        police.draw(batch, "Passer", (w - mesure.width) / 2f, h * 0.12f + 40f);

        if (phase == Phase.RESULTAT) {
            police.getData().setScale(2.2f);
            police.setColor(Color.WHITE);
            mesure.setText(police, resultatTexte);
            police.draw(batch, resultatTexte, (w - mesure.width) / 2f, h * 0.55f);
        }
        police.getData().setScale(1f);
        batch.end();
    }

    private void dessinerFin() {
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        Matrix4 proj = new Matrix4().setToOrtho2D(0, 0, w, h);
        boolean innocents = messageFin.contains("Innocents");
        boolean gagne = (innocents && moi.role != Role.TUEUR) || (!innocents && moi.role == Role.TUEUR);

        // fond : rouge pour les Tueurs, bleu nuit pour les Innocents
        float fondA = Math.min(1f, tFin * 2f) * 0.9f;
        sr.setProjectionMatrix(proj);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        if (innocents) sr.setColor(0.05f, 0.12f, 0.35f, fondA);
        else sr.setColor(0.4f, 0.03f, 0.04f, fondA);
        sr.rect(0, 0, w, h);
        sr.end();

        // le tampon grossit puis se pose : il arrive de haut en 0,4 s
        float zoom = 1f + Math.max(0f, 0.4f - tFin) * 7f;
        float alpha = Math.min(1f, Math.max(0f, (tFin - 0.25f) * 4f));
        batch.setProjectionMatrix(proj);
        batch.begin();
        police.getData().setScale(2.6f * zoom);
        police.setColor(innocents ? new Color(0.55f, 0.8f, 1f, alpha) : new Color(1f, 0.3f, 0.3f, alpha));
        mesure.setText(police, messageFin);
        police.draw(batch, messageFin, (w - mesure.width) / 2f, h * 0.82f);

        // résultat personnel, puis la liste de tous les rôles
        police.getData().setScale(1.6f);
        police.setColor(new Color(1f, 1f, 1f, alpha));
        String perso = gagne ? "Tu as gagné" : "Tu as perdu";
        mesure.setText(police, perso);
        police.draw(batch, perso, (w - mesure.width) / 2f, h * 0.74f);

        police.getData().setScale(1.25f);
        float y = h * 0.66f;
        for (Joueur j : joueurs) {
            Color c = j.role == Role.TUEUR ? new Color(1f, 0.3f, 0.3f, alpha) : new Color(0.85f, 0.9f, 1f, alpha);
            police.setColor(c);
            String ligne = j.nom + " : " + nomRole(j.role) + (j.vivant ? "" : "  (éliminé)");
            mesure.setText(police, ligne);
            police.draw(batch, ligne, (w - mesure.width) / 2f, y);
            y -= 30f;
        }
        police.getData().setScale(1f);
        batch.end();
    }

    // ───────── tâches des innocents ─────────

    private boolean toucheTache() {
        float cx = Gdx.graphics.getWidth() - 260f, cy = 110f;
        for (int p = 0; p < 5; p++) {
            if (!Gdx.input.isTouched(p)) continue;
            float x = Gdx.input.getX(p), y = Gdx.graphics.getHeight() - Gdx.input.getY(p);
            if (Math.hypot(x - cx, y - cy) < 60f) return true;
        }
        return false;
    }

    private void majTaches(float dt) {
        for (Iterator<float[]> it = anneaux.iterator(); it.hasNext(); ) {
            float[] a = it.next();
            a[2] += dt * 1.5f;
            if (a[2] >= 1f) it.remove();
        }
        tacheEnCours = -1;
        if (!moi.vivant || moi.role == Role.TUEUR) { progressionTache = 0f; return; }
        int proche = taches.plusProche(moi.x, moi.y);
        boolean tient = toucheTache() || Gdx.input.isKeyPressed(Input.Keys.E);
        if (proche < 0 || !tient) { progressionTache = 0f; return; }
        tacheEnCours = proche;
        progressionTache += dt;
        if (progressionTache >= Taches.DUREE) {
            progressionTache = 0f;
            marquerTache(proche, true);
            if (salon != null) {
                JsonObject c = new JsonObject();
                c.addProperty("i", proche);
                salon.envoyer("tache", c);
            }
        }
    }

    /** @param local vrai si c'est moi qui viens de la faire (effet et son) */
    private void marquerTache(int i, boolean local) {
        if (i < 0 || i >= taches.nombre() || taches.faite(i)) return;
        taches.marquerFaite(i);
        float[] p = taches.position(i);
        anneaux.add(new float[]{p[0], p[1], 0f});
        Sons.jouer(local ? "clic" : "notification", 0.8f);
        if (phase == Phase.PARTIE && taches.toutesFaites()) {
            phase = Phase.FIN;
            messageFin = "Les Innocents gagnent";
            Sons.jouer("victoire", 0.9f);
        }
    }

    private void dessinerBoutonTache() {
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        Matrix4 proj = new Matrix4().setToOrtho2D(0, 0, w, h);
        sr.setProjectionMatrix(proj);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0.7f, 0.55f, 0.1f, 0.9f);
        sr.circle(w - 260f, 110f, 60f, 40);
        if (tacheEnCours >= 0) {
            sr.setColor(0.1f, 0.1f, 0.1f, 0.85f);
            sr.rect(w * 0.3f, 30f, w * 0.4f, 12f);
            sr.setColor(1f, 0.85f, 0.2f, 1f);
            sr.rect(w * 0.3f, 30f, w * 0.4f * (progressionTache / Taches.DUREE), 12f);
        }
        sr.end();
        batch.setProjectionMatrix(proj);
        batch.begin();
        police.getData().setScale(1.1f);
        police.setColor(Color.WHITE);
        mesure.setText(police, "Tâche");
        police.draw(batch, "Tâche", w - 260f - mesure.width / 2f, 110f + mesure.height / 2f);
        String compte = "Tâches : " + taches.faitesCount() + "/" + taches.nombre();
        mesure.setText(police, compte);
        police.draw(batch, compte, w - 24f - mesure.width, h - 24f);
        police.getData().setScale(1f);
        batch.end();
    }

    // ───────── effets de meurtre ─────────

    private void eclaboussures(float x, float y) {
        for (int i = 0; i < 14; i++) {
            float angle = hasard.nextFloat() * (float) (Math.PI * 2);
            float vitesse = 1f + hasard.nextFloat() * 2.5f;
            gouttes.add(new float[]{x, y, (float) Math.cos(angle) * vitesse, (float) Math.sin(angle) * vitesse, 1f});
        }
        secousse = 0.35f;
    }

    private void majEffets(float dt) {
        secousse = Math.max(0f, secousse - dt);
        for (Iterator<float[]> it = gouttes.iterator(); it.hasNext(); ) {
            float[] g = it.next();
            g[0] += g[2] * dt;
            g[1] += g[3] * dt;
            g[2] *= 0.9f;
            g[3] *= 0.9f;
            g[4] -= dt * 0.6f;
            if (g[4] <= 0f) it.remove();
        }
    }
}
