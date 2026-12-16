package fr.fraternity.ecran;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import fr.fraternity.logic.Joueur;
import fr.fraternity.logic.Palette;

/**
 * Dessin des personnages : style illustré (ombre, reflet, contour sombre),
 * sans ressembler à un modèle réaliste ni à un personnage low poly.
 * Tout est dessiné en formes, donc chaque couleur et chaque chapeau est personnalisable.
 */
public final class Dessin {

    private Dessin() {}

    private static final Color CONTOUR = new Color(0.05f, 0.05f, 0.08f, 1f);
    private static final Color VISIERE = new Color(0.62f, 0.86f, 1f, 1f);
    private static final Color VISIERE_REFLET = new Color(1f, 1f, 1f, 0.7f);

    /** Dessine un joueur centré en (x, y), taille en cases. echelle = 1 pour la taille normale. */
    public static void personnage(ShapeRenderer sr, Joueur j, float echelle, float alpha) {
        float x = j.x, y = j.y;
        float r = Joueur.RAYON * echelle * 1.6f;     // rayon du corps à l'écran
        int c = Palette.COULEURS[Math.floorMod(j.apparence.couleur, Palette.COULEURS.length)];
        Color corps = couleur(c, alpha);
        Color ombre = couleur(assombrir(c, 0.62f), alpha);
        Color reflet = couleur(eclaircir(c, 1.35f), alpha);
        Color contour = new Color(CONTOUR.r, CONTOUR.g, CONTOUR.b, alpha);

        // ombre au sol
        sr.setColor(0f, 0f, 0f, 0.28f * alpha);
        sr.ellipse(x - r * 1.05f, y - r * 1.25f, r * 2.1f, r * 0.7f);

        // sac à dos (derrière)
        sr.setColor(ombre);
        sr.rect(x - r * 1.35f, y - r * 0.1f, r * 0.55f, r * 1.15f);

        // jambes
        sr.setColor(ombre);
        float balance = (float) Math.sin(j.marche) * r * 0.3f;   // les jambes alternent pendant la marche
        sr.rect(x - r * 0.55f + balance, y - r * 1.25f, r * 0.45f, r * 0.7f);
        sr.rect(x + r * 0.1f - balance, y - r * 1.25f, r * 0.45f, r * 0.7f);

        // corps : forme de cloche (cercle + bas arrondi)
        sr.setColor(contour);
        sr.circle(x, y + r * 0.2f, r * 1.12f, 24);
        sr.setColor(corps);
        sr.circle(x, y + r * 0.2f, r, 24);
        sr.setColor(reflet);
        sr.circle(x - r * 0.35f, y + r * 0.55f, r * 0.28f, 12);

        // visière
        sr.setColor(VISIERE.r, VISIERE.g, VISIERE.b, alpha);
        sr.ellipse(x - r * 0.1f, y + r * 0.15f, r * 0.85f, r * 0.55f);
        sr.setColor(VISIERE_REFLET.r, VISIERE_REFLET.g, VISIERE_REFLET.b, VISIERE_REFLET.a * alpha);
        sr.ellipse(x + r * 0.15f, y + r * 0.45f, r * 0.25f, r * 0.12f);

        // chapeau selon l'apparence
        chapeau(sr, j.apparence.chapeau, x, y + r * 1.2f, r, alpha);
    }

    /** Corps au sol, vu de dessus, avec une bande claire comme sur les personnages. */
    public static void corps(ShapeRenderer sr, Joueur j, float echelle) {
        float x = j.x, y = j.y;
        float r = Joueur.RAYON * echelle * 1.6f;
        int c = Palette.COULEURS[Math.floorMod(j.apparence.couleur, Palette.COULEURS.length)];
        sr.setColor(0f, 0f, 0f, 0.35f);
        sr.ellipse(x - r * 1.3f, y - r * 0.75f, r * 2.6f, r * 1.5f);
        sr.setColor(couleur(assombrir(c, 0.55f), 1f));
        sr.ellipse(x - r * 1.2f, y - r * 0.6f, r * 2.4f, r * 1.2f);
        sr.setColor(couleur(c, 1f));
        sr.ellipse(x - r * 1.0f, y - r * 0.35f, r * 1.8f, r * 0.7f);
        sr.setColor(0.9f, 0.9f, 0.85f, 1f);       // os, pour rappeler un corps
        sr.rect(x - r * 1.25f, y - r * 0.05f, r * 0.5f, r * 0.1f);
    }

    private static void chapeau(ShapeRenderer sr, int type, float x, float y, float r, float alpha) {
        switch (type) {
            case 1: // casquette
                sr.setColor(0.12f, 0.12f, 0.16f, alpha);
                sr.rect(x - r * 0.9f, y, r * 1.8f, r * 0.28f);
                sr.rect(x - r * 0.5f, y + r * 0.28f, r * 1.0f, r * 0.4f);
                break;
            case 2: // bonnet de lutin
                sr.setColor(0.8f, 0.1f, 0.12f, alpha);
                sr.triangle(x - r * 0.8f, y, x + r * 0.8f, y, x + r * 0.2f, y + r * 1.1f);
                sr.setColor(1f, 1f, 1f, alpha);
                sr.circle(x + r * 0.2f, y + r * 1.1f, r * 0.14f, 8);
                break;
            default:
                break;
        }
    }

    private static Color couleur(int rgb, float alpha) {
        return new Color(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, alpha);
    }

    private static int assombrir(int rgb, float k) {
        return scale(rgb, k);
    }

    private static int eclaircir(int rgb, float k) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * k));
        int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * k));
        int b = Math.min(255, (int) ((rgb & 0xFF) * k));
        return (r << 16) | (g << 8) | b;
    }

    private static int scale(int rgb, float k) {
        int r = (int) (((rgb >> 16) & 0xFF) * k);
        int g = (int) (((rgb >> 8) & 0xFF) * k);
        int b = (int) ((rgb & 0xFF) * k);
        return (r << 16) | (g << 8) | b;
    }
}
