package fr.fraternity.logic;

import java.util.ArrayList;
import java.util.List;

/**
 * Une carte en grille. Chaque caractère d'une ligne est une case :
 *   '#' mur      '.' sol      'S' point d'apparition (spawn)      'P' porte (passage)
 * Les cartes sont écrites en texte, ce qui permet d'en ajouter facilement.
 */
public final class Carte {

    public static final char MUR = '#', SOL = '.', SPAWN = 'S', PORTE = 'P';

    public final String nom;
    public final int largeur, hauteur;
    private final char[][] cases;
    public final List<float[]> spawns = new ArrayList<>();

    public Carte(String nom, String... lignes) {
        this.nom = nom;
        this.hauteur = lignes.length;
        this.largeur = lignes[0].length();
        this.cases = new char[hauteur][largeur];
        for (int y = 0; y < hauteur; y++) {
            if (lignes[y].length() != largeur) throw new IllegalArgumentException("Ligne " + y + " de " + nom + " mal taillée");
            for (int x = 0; x < largeur; x++) {
                char c = lignes[y].charAt(x);
                cases[y][x] = c;
                if (c == SPAWN) spawns.add(new float[]{x + 0.5f, y + 0.5f});
            }
        }
        if (spawns.isEmpty()) throw new IllegalArgumentException(nom + " n'a aucun point d'apparition");
    }

    public char at(int x, int y) {
        if (x < 0 || y < 0 || x >= largeur || y >= hauteur) return MUR;
        return cases[y][x];
    }

    /** Vrai si un cercle de rayon r centré en (x, y) touche un mur. */
    public boolean bloque(float x, float y, float r) {
        int x0 = (int) Math.floor(x - r), x1 = (int) Math.floor(x + r);
        int y0 = (int) Math.floor(y - r), y1 = (int) Math.floor(y + r);
        for (int cy = y0; cy <= y1; cy++) {
            for (int cx = x0; cx <= x1; cx++) {
                if (at(cx, cy) != MUR) continue;
                // distance du centre au rectangle de la case
                float px = Math.max(cx, Math.min(x, cx + 1));
                float py = Math.max(cy, Math.min(y, cy + 1));
                float dx = x - px, dy = y - py;
                if (dx * dx + dy * dy < r * r) return true;
            }
        }
        return false;
    }

    /** Carte de démonstration : un petit manoir avec quatre pièces. */
    public static Carte manoir() {
        return new Carte("Manoir",
            "####################",
            "#S.....#....S.....S#",
            "#......#..........##",
            "#..S...#.....S.....#",
            "#......P..........P#",
            "#......#..........##",
            "#####.###.####.#####",
            "#......#..........##",
            "#.S....P....S......#",
            "#......#.........S.#",
            "#......#..........##",
            "####################");
    }

    /** Renvoie la carte dont le nom est donné (le manoir par défaut). */
    public static Carte parNom(String nom) {
        if ("Paquebot".equals(nom)) return paquebot();
        if ("Train".equals(nom)) return train();
        if ("Chateau".equals(nom)) return chateau();
        return manoir();
    }

    /** Noms des cartes disponibles, pour que l'hôte en choisisse une. */
    public static final String[] NOMS = {"Manoir", "Paquebot", "Train", "Chateau"};

    public static Carte paquebot() {
        return new Carte("Paquebot",
            "####################",
            "#S.....#.....S.....#",
            "#......#...........#",
            "#..S...#..S........#",
            "#......P...........#",
            "#......#.....S.....#",
            "#####.###.####.###.#",
            "#......#...........#",
            "#.S....P....S......#",
            "#......#..........S#",
            "#......#...........#",
            "####################");
    }

    public static Carte train() {
        return new Carte("Train",
            "########################",
            "#S......S.......S......#",
            "#......................#",
            "#..S...#.....P....S....#",
            "#......#...............#",
            "#......#...S...........#",
            "#......#...............#",
            "#......#.....########..#",
            "#S.....P.....#.S.......#",
            "########################");
    }

    public static Carte chateau() {
        return new Carte("Chateau",
            "######################",
            "#S.........#........S#",
            "#..........#.........#",
            "#....S.....P....S....#",
            "#..........#.........#",
            "#####.######....######",
            "#........#.........S.#",
            "#.S......#.....S.....#",
            "#........#.........P.#",
            "#........#...........#",
            "#...S.....P....S.....#",
            "#......S....#......S.#",
            "#....................#",
            "######################");
    }
}
