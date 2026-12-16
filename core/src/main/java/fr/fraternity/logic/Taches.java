package fr.fraternity.logic;

import java.util.ArrayList;
import java.util.List;

/**
 * Tâches des innocents. Les positions sont calculées à partir de la carte,
 * donc identiques sur tous les téléphones (rien à envoyer au départ).
 */
public final class Taches {

    public static final float PORTEE = 1.2f;   // distance max pour réaliser une tâche, en cases
    public static final float DUREE = 3f;      // secondes de maintien pour terminer une tâche

    private final List<float[]> positions = new ArrayList<>();
    private final boolean[] faites;

    public Taches(Carte carte, int nombre) {
        // on prend des cases de sol espacées de façon régulière
        for (int y = 1; y < carte.hauteur - 1 && positions.size() < nombre; y++) {
            for (int x = 1; x < carte.largeur - 1 && positions.size() < nombre; x++) {
                if (carte.at(x, y) == Carte.SOL && (x * 7 + y * 3) % 11 == 0 && !trop(x, y)) {
                    positions.add(new float[]{x + 0.5f, y + 0.5f});
                }
            }
        }
        faites = new boolean[positions.size()];
    }

    private boolean trop(int x, int y) {
        for (float[] p : positions) {
            if (Math.abs(p[0] - (x + 0.5f)) < 3 && Math.abs(p[1] - (y + 0.5f)) < 3) return true;
        }
        return false;
    }

    public int nombre() { return positions.size(); }

    public float[] position(int i) { return positions.get(i); }

    public boolean faite(int i) { return faites[i]; }

    public void marquerFaite(int i) {
        if (i >= 0 && i < faites.length) faites[i] = true;
    }

    public int faitesCount() {
        int c = 0;
        for (boolean b : faites) if (b) c++;
        return c;
    }

    public boolean toutesFaites() {
        return faites.length > 0 && faitesCount() == faites.length;
    }

    /** Indice de la tâche non faite la plus proche de (x, y) dans la portée, ou -1. */
    public int plusProche(float x, float y) {
        int meilleure = -1;
        float dmin = PORTEE;
        for (int i = 0; i < positions.size(); i++) {
            if (faites[i]) continue;
            float[] p = positions.get(i);
            float d = (float) Math.hypot(p[0] - x, p[1] - y);
            if (d <= dmin) { dmin = d; meilleure = i; }
        }
        return meilleure;
    }
}
