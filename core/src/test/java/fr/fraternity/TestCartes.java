package fr.fraternity;

import fr.fraternity.logic.Carte;
import fr.fraternity.logic.Taches;

/** Tests des cartes : chacune doit être valide et permettre de jouer. */
public final class TestCartes {

    static int echecs = 0, reussis = 0;

    static void verifier(boolean ok, String quoi) {
        if (ok) reussis++;
        else { echecs++; System.out.println("ÉCHEC : " + quoi); }
    }

    public static void main(String[] args) {
        for (String nom : Carte.NOMS) {
            Carte c = Carte.parNom(nom);
            verifier(c.nom.equals(nom), "nom de la carte " + nom);
            verifier(c.spawns.size() >= 4, nom + " : au moins 4 points d'apparition");
            verifier(new Taches(c, 6).nombre() >= 4, nom + " : au moins 4 tâches posables");
            // les bords doivent être fermés : pas de sol sur le bord de la carte
            boolean bordsFermes = true;
            for (int x = 0; x < c.largeur; x++) {
                if (c.at(x, 0) != Carte.MUR || c.at(x, c.hauteur - 1) != Carte.MUR) bordsFermes = false;
            }
            for (int y = 0; y < c.hauteur; y++) {
                if (c.at(0, y) != Carte.MUR || c.at(c.largeur - 1, y) != Carte.MUR) bordsFermes = false;
            }
            verifier(bordsFermes, nom + " : bords fermés");
        }
        verifier(Carte.parNom("inconnue").nom.equals("Manoir"), "nom inconnu : manoir par défaut");

        System.out.println(reussis + " tests réussis, " + echecs + " échec(s)");
        if (echecs > 0) System.exit(1);
    }
}
