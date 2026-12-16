package fr.fraternity.logic;

/** Couleurs des personnages (valeurs RVB, sans transparence). Ce ne sont pas celles d'Among Us. */
public final class Palette {

    private Palette() {}

    public static final int[] COULEURS = {
        0xC62828, // rouge sang
        0x1565C0, // bleu nuit
        0x2E7D32, // vert forêt
        0xF9A825, // jaune ocre
        0x6A1B9A, // violet
        0xEF6C00, // orange brûlé
        0xECEFF1, // blanc cassé
        0x37474F, // ardoise
        0x00838F, // turquoise
        0xAD1457, // rose framboise
    };

    public static String nomCouleur(int index) {
        String[] noms = {"Rouge", "Bleu", "Vert", "Jaune", "Violet", "Orange", "Blanc", "Ardoise", "Turquoise", "Rose"};
        return noms[Math.floorMod(index, noms.length)];
    }
}
