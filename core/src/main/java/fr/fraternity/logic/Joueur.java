package fr.fraternity.logic;

/** Un joueur : position, apparence, rôle, et ce qu'il peut faire. */
public final class Joueur {

    public enum Role { INNOCENT, DETECTIVE, TUEUR, COBAYE }

    public static final float RAYON = 0.32f;       // rayon du corps, en cases
    public static final float VITESSE = 3.2f;      // cases par seconde

    /** Identifiant unique dans le salon (en ligne) ; par défaut le nom. */
    public String id;
    public final String nom;
    public final Apparence apparence;
    public float x, y;
    public boolean vivant = true;
    public Role role = Role.INNOCENT;
    /** Temps restant avant de pouvoir tuer à nouveau (secondes). */
    public float rechargeTuer = 0f;
    /** Avance de la marche : sert à faire balancer les jambes. */
    public float marche = 0f;

    public Joueur(String nom, Apparence apparence, float x, float y) {
        this.nom = nom;
        this.id = nom;
        this.apparence = apparence;
        this.x = x;
        this.y = y;
    }

    /**
     * Déplace le joueur. Les axes sont testés séparément, ce qui permet de
     * glisser le long des murs au lieu de s'arrêter net.
     */
    public void deplacer(Carte carte, float dx, float dy, float dt) {
        if (!vivant) return;
        float len = (float) Math.hypot(dx, dy);
        if (len < 0.001f) return;
        float pas = VITESSE * dt;
        float ux = dx / len * pas, uy = dy / len * pas;
        if (!carte.bloque(x + ux, y, RAYON)) x += ux;
        if (!carte.bloque(x, y + uy, RAYON)) y += uy;
        marche += dt * 9f;
    }

    public void majRecharge(float dt) {
        if (rechargeTuer > 0) rechargeTuer = Math.max(0, rechargeTuer - dt);
    }

    public boolean peutTuer() {
        return vivant && role == Role.TUEUR && rechargeTuer <= 0;
    }

    public float distance(Joueur autre) {
        return (float) Math.hypot(autre.x - x, autre.y - y);
    }

    /** Apparence personnalisable : couleur du corps, chapeau, accessoire. */
    public static final class Apparence {
        public final int couleur;      // index dans Palette.COULEURS
        public final int chapeau;      // 0 = aucun
        public final int accessoire;   // 0 = aucun

        public Apparence(int couleur, int chapeau, int accessoire) {
            this.couleur = couleur;
            this.chapeau = chapeau;
            this.accessoire = accessoire;
        }
    }
}
