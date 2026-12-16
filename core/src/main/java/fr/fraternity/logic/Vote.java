package fr.fraternity.logic;

import java.util.Map;
import java.util.Set;

/** Règles de vote de la réunion d'urgence. Logique pure, sans affichage. */
public final class Vote {

    private Vote() {}

    /** Identifiant spécial : « je passe mon vote ». */
    public static final String PASSER = "passer";

    public static final float DUREE_REUNION = 30f;   // secondes pour voter
    public static final float DUREE_RESULTAT = 4f;   // secondes d'affichage du résultat

    /**
     * Renvoie l'identifiant du joueur éjecté, ou null.
     * Seuls les votes de joueurs vivants comptent. Égalité ou majorité de « passer » : personne.
     */
    public static String depouiller(Map<String, String> votes, Set<String> vivants) {
        Map<String, Integer> comptes = new java.util.HashMap<>();
        for (Map.Entry<String, String> e : votes.entrySet()) {
            if (!vivants.contains(e.getKey())) continue;
            String cible = e.getValue();
            if (!PASSER.equals(cible) && !vivants.contains(cible)) continue;
            comptes.merge(cible, 1, Integer::sum);
        }
        String meilleure = null;
        int max = 0, ex = 0;
        for (Map.Entry<String, Integer> e : comptes.entrySet()) {
            if (e.getValue() > max) { max = e.getValue(); meilleure = e.getKey(); ex = 0; }
            else if (e.getValue() == max) ex++;
        }
        if (meilleure == null || ex > 0 || PASSER.equals(meilleure)) return null;
        return meilleure;
    }
}
