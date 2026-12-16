package fr.fraternity.logic;

import java.util.List;
import java.util.Random;

import fr.fraternity.logic.Joueur.Role;

/** Attribution des rôles et conditions de victoire. */
public final class Regles {

    private Regles() {}

    /**
     * Donne un rôle à chaque joueur.
     * - nbTueurs (1 à 3) et nbDetectives (0 à 2) sont choisis par l'hôte.
     * - à partir de 4 joueurs, il y a un Cobaye (il brille quand il meurt).
     * - les autres sont des Innocents.
     */
    public static void attribuerRoles(List<Joueur> joueurs, int nbTueurs, int nbDetectives, Random rnd) {
        int n = joueurs.size();
        if (n < 4) throw new IllegalArgumentException("Il faut au moins 4 joueurs");
        nbTueurs = Math.max(1, Math.min(3, nbTueurs));
        nbDetectives = Math.max(0, Math.min(2, nbDetectives));
        if (nbTueurs + nbDetectives >= n) throw new IllegalArgumentException("Trop de rôles spéciaux");

        java.util.List<Joueur> melange = new java.util.ArrayList<>(joueurs);
        java.util.Collections.shuffle(melange, rnd);
        int i = 0;
        for (int k = 0; k < nbTueurs; k++) melange.get(i++).role = Role.TUEUR;
        for (int k = 0; k < nbDetectives; k++) melange.get(i++).role = Role.DETECTIVE;
        melange.get(i++).role = Role.COBAYE;
        for (; i < n; i++) melange.get(i).role = Role.INNOCENT;
    }

    /** Vrai si les Tueurs ont gagné : il ne reste qu'un seul joueur non-Tueur en vie. */
    public static boolean tueursGagnent(List<Joueur> joueurs) {
        int nonTueursVivants = 0;
        for (Joueur j : joueurs) if (j.vivant && j.role != Role.TUEUR) nonTueursVivants++;
        return nonTueursVivants <= 1 && tueursVivants(joueurs) > 0;
    }

    /** Vrai si les innocents (et le Cobaye) ont gagné : tous les Tueurs sont morts. */
    public static boolean innocentsGagnent(List<Joueur> joueurs) {
        return tueursVivants(joueurs) == 0;
    }

    public static int tueursVivants(List<Joueur> joueurs) {
        int c = 0;
        for (Joueur j : joueurs) if (j.vivant && j.role == Role.TUEUR) c++;
        return c;
    }
}
