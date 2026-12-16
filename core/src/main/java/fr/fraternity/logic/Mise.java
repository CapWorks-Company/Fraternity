package fr.fraternity.logic;

/**
 * Chronologies pures (sans dessin ni son) : la révélation du rôle et l'ambiance
 * (lustre qui tombe, coupures de courant). Le rendu lit ces valeurs à chaque image.
 */
public final class Mise {

    private Mise() {}

    // ───────── Révélation du rôle ─────────
    /** Ce qu'il faut afficher à l'instant t (secondes depuis le début de la révélation). */
    public static final class EtatRevelation {
        /** Opacité du voile noir : 1 = noir complet, 0 = rien. */
        public final float voile;
        /** Distance du personnage à la caméra (grande = petit à l'écran). */
        public final float distance;
        public final boolean banniere;
        /** Vrai exactement pendant la frame où le coup de son doit partir. */
        public final boolean sonMaintenant;
        public final boolean fini;

        EtatRevelation(float voile, float distance, boolean banniere, boolean sonMaintenant, boolean fini) {
            this.voile = voile;
            this.distance = distance;
            this.banniere = banniere;
            this.sonMaintenant = sonMaintenant;
            this.fini = fini;
        }
    }

    public static final float REV_DEBUT_FONDU = 0.3f, REV_FIN_FONDU = 1.1f;
    public static final float REV_ELAN_DEBUT = 1.6f, REV_ELAN_FIN = 1.85f;
    public static final float REV_DISTANCE_DEBUT = 7f, REV_DISTANCE_FIN = 3.2f;
    public static final float REV_NOIR_DEBUT = 4.6f, REV_FIN = 5.5f;

    /** Pour la frame où t franchit 1.85 s : le son part une seule fois. */
    public static EtatRevelation revelation(float t, float tPrecedent) {
        float voile = t < REV_DEBUT_FONDU ? 1f : t < REV_FIN_FONDU ? 1f - (t - REV_DEBUT_FONDU) / (REV_FIN_FONDU - REV_DEBUT_FONDU) : 0f;
        if (t >= REV_NOIR_DEBUT && t < REV_FIN) voile = Math.min(1f, (t - REV_NOIR_DEBUT) / 1.2f);
        if (t >= REV_FIN) voile = 0f;

        float d = REV_DISTANCE_DEBUT;
        if (t >= REV_ELAN_DEBUT && t < REV_ELAN_FIN) {
            float k = (t - REV_ELAN_DEBUT) / (REV_ELAN_FIN - REV_ELAN_DEBUT);
            float e = 1f - (float) Math.pow(1f - k, 3);          // élan rapide puis ralenti
            d = REV_DISTANCE_DEBUT - e * (REV_DISTANCE_DEBUT - REV_DISTANCE_FIN);
        } else if (t >= REV_ELAN_FIN) {
            d = REV_DISTANCE_FIN;
        }

        boolean son = tPrecedent < REV_ELAN_FIN && t >= REV_ELAN_FIN;
        return new EtatRevelation(voile, d, t >= REV_ELAN_FIN && t < REV_NOIR_DEBUT, son, t >= REV_FIN);
    }

    // ───────── Ambiance : lustre et coupures ─────────
    public static final float LUSTRE_CYCLE = 90f, LUSTRE_HEURE = 40f, LUSTRE_CHUTE = 1.2f;
    public static final float COUPURE_DEBUT = 25f, COUPURE_CYCLE = 55f, COUPURE_DUREE = 7f;

    /** Hauteur du lustre à l'instant t de la partie (secondes). Négatif = pas de lustre visible. */
    public static float hauteurLustre(float tPartie) {
        if (tPartie < LUSTRE_HEURE) return -1f;
        float pos = (tPartie % LUSTRE_CYCLE) - LUSTRE_HEURE;
        if (pos < 0 || pos > LUSTRE_CHUTE) return -1f;
        float k = Math.min(1f, pos / LUSTRE_CHUTE);
        return 4.2f - 3.9f * k * k;
    }

    /** Vrai si le lustre vient de toucher le sol (le son et le flash partent une seule fois). */
    public static boolean lustreTouche(float tPrecedent, float tPartie) {
        if (tPartie < LUSTRE_HEURE) return false;
        float pos = (tPartie % LUSTRE_CYCLE) - LUSTRE_HEURE;
        float posAvant = (tPrecedent % LUSTRE_CYCLE) - LUSTRE_HEURE;
        return posAvant < LUSTRE_CHUTE && pos >= LUSTRE_CHUTE;
    }

    /** Vrai pendant une coupure de courant. */
    public static boolean coupure(float tPartie) {
        return tPartie > COUPURE_DEBUT && (tPartie % COUPURE_CYCLE) < COUPURE_DUREE;
    }
}
