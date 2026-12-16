package fr.fraternity;

import fr.fraternity.logic.Carte;
import fr.fraternity.logic.Taches;

/** Tests des tâches des innocents. */
public final class TestTaches {

    static int echecs = 0, reussis = 0;

    static void verifier(boolean ok, String quoi) {
        if (ok) reussis++;
        else { echecs++; System.out.println("ÉCHEC : " + quoi); }
    }

    public static void main(String[] args) {
        Carte c = Carte.manoir();
        Taches t = new Taches(c, 6);
        verifier(t.nombre() >= 4, "au moins 4 tâches sur la carte");

        Taches t2 = new Taches(c, 6);
        boolean memes = true;
        for (int i = 0; i < t.nombre(); i++) {
            if (t.position(i)[0] != t2.position(i)[0] || t.position(i)[1] != t2.position(i)[1]) memes = false;
        }
        verifier(memes, "positions identiques sur tous les téléphones");

        for (int i = 0; i < t.nombre(); i++) {
            float[] p = t.position(i);
            verifier(c.at((int) p[0], (int) p[1]) == Carte.SOL, "tâche posée sur le sol");
        }

        float[] p0 = t.position(0);
        verifier(t.plusProche(p0[0], p0[1]) == 0, "la plus proche est bien la tâche 0");
        verifier(t.plusProche(-50f, -50f) == -1, "rien de proche : -1");

        t.marquerFaite(0);
        verifier(t.faite(0) && t.faitesCount() == 1, "marquer une tâche faite");
        verifier(t.plusProche(p0[0], p0[1]) != 0, "une tâche faite n'est plus proposée");
        verifier(!t.toutesFaites(), "pas toutes faites");
        for (int i = 0; i < t.nombre(); i++) t.marquerFaite(i);
        verifier(t.toutesFaites(), "toutes faites");

        System.out.println(reussis + " tests réussis, " + echecs + " échec(s)");
        if (echecs > 0) System.exit(1);
    }
}
