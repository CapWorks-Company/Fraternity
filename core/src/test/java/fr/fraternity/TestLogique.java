package fr.fraternity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import fr.fraternity.logic.Carte;
import fr.fraternity.logic.Joueur;
import fr.fraternity.logic.Joueur.Role;
import fr.fraternity.logic.Mise;
import fr.fraternity.logic.Regles;

/** Tests de la logique pure. À lancer avec : javac puis java (voir README). */
public final class TestLogique {

    static int echecs = 0, reussis = 0;

    static void verifier(boolean ok, String quoi) {
        if (ok) reussis++;
        else { echecs++; System.out.println("ÉCHEC : " + quoi); }
    }

    public static void main(String[] args) {
        Carte c = Carte.manoir();
        verifier(c.largeur == 20 && c.hauteur == 12, "taille de la carte manoir");
        verifier(c.spawns.size() >= 4, "au moins 4 points d'apparition");

        // Collision : on ne traverse pas un mur
        Joueur j = new Joueur("Test", new Joueur.Apparence(0, 0, 0), 2.5f, 2.5f);
        for (int i = 0; i < 200; i++) j.deplacer(c, -1f, 0f, 0.05f);   // vers la gauche, mur en x=0
        verifier(j.x >= 1f, "le joueur reste à l'intérieur de la pièce (x=" + j.x + ")");

        // Glisser le long d'un mur : un déplacement diagonal avance quand même sur un axe
        Joueur g = new Joueur("Glisse", new Joueur.Apparence(0, 0, 0), 2.5f, 1.5f);
        float yAvant = g.y;
        for (int i = 0; i < 40; i++) g.deplacer(c, -1f, 1f, 0.05f);   // diagonale contre le mur gauche
        verifier(g.y > yAvant + 0.3f, "glisser le long du mur fait avancer en y");

        // Un joueur mort ne bouge plus
        Joueur m = new Joueur("Mort", new Joueur.Apparence(0, 0, 0), 3.5f, 3.5f);
        m.vivant = false;
        float xAvant = m.x;
        m.deplacer(c, 1f, 0f, 0.5f);
        verifier(m.x == xAvant, "un mort ne se déplace pas");

        // Rôles : 4 joueurs = 1 Tueur, 1 Cobaye, 2 Innocents
        List<Joueur> quatre = new ArrayList<>();
        for (int i = 0; i < 4; i++) quatre.add(new Joueur("J" + i, new Joueur.Apparence(i, 0, 0), 0, 0));
        Regles.attribuerRoles(quatre, 1, 0, new Random(1));
        int tueurs = 0, cobayes = 0, innocents = 0;
        for (Joueur p : quatre) {
            if (p.role == Role.TUEUR) tueurs++;
            else if (p.role == Role.COBAYE) cobayes++;
            else if (p.role == Role.INNOCENT) innocents++;
        }
        verifier(tueurs == 1 && cobayes == 1 && innocents == 2, "répartition 4 joueurs : 1 tueur, 1 cobaye, 2 innocents");

        // Trop de rôles spéciaux : refusé
        boolean refuse = false;
        try { Regles.attribuerRoles(quatre, 3, 2, new Random(1)); } catch (IllegalArgumentException e) { refuse = true; }
        verifier(refuse, "trop de rôles spéciaux est refusé");

        // Victoire des tueurs : il ne reste qu'un non-tueur
        List<Joueur> fin = new ArrayList<>(quatre);
        for (Joueur p : fin) if (p.role != Role.TUEUR) { /* garder un seul non-tueur */ }
        int gardes = 0;
        for (Joueur p : fin) {
            if (p.role != Role.TUEUR) {
                if (gardes == 0) gardes++;      // celui-ci reste en vie
                else p.vivant = false;
            }
        }
        verifier(Regles.tueursGagnent(fin), "les tueurs gagnent quand il ne reste qu'un innocent");

        // Victoire des innocents : tous les tueurs morts
        for (Joueur p : fin) if (p.role == Role.TUEUR) p.vivant = false;
        verifier(Regles.innocentsGagnent(fin), "les innocents gagnent quand le tueur est mort");

        // Recharge du tueur
        Joueur tueur = null;
        for (Joueur p : quatre) if (p.role == Role.TUEUR) tueur = p;
        tueur.vivant = true;
        tueur.rechargeTuer = 2f;
        verifier(!tueur.peutTuer(), "le tueur ne peut pas tuer pendant la recharge");
        tueur.majRecharge(2.5f);
        verifier(tueur.peutTuer(), "le tueur peut tuer après la recharge");

        // Révélation : fond noir au début, personnage petit, son une seule fois
        Mise.EtatRevelation debut = Mise.revelation(0f, 0f);
        verifier(debut.voile == 1f && debut.distance == 7f, "révélation : départ en noir, personnage petit");
        Mise.EtatRevelation avantElan = Mise.revelation(1.5f, 1.4f);
        verifier(!avantElan.sonMaintenant && avantElan.distance > 3.5f, "révélation : pas encore d'élan");
        Mise.EtatRevelation elan = Mise.revelation(1.85f, 1.84f);
        verifier(elan.sonMaintenant && elan.banniere && elan.distance == 3.2f, "révélation : élan, son, bannière au même instant");
        Mise.EtatRevelation apresSon = Mise.revelation(1.9f, 1.85f);
        verifier(!apresSon.sonMaintenant, "révélation : le son ne part qu'une fois");
        Mise.EtatRevelation noir = Mise.revelation(5.0f, 4.9f);
        verifier(noir.voile > 0.2f && noir.voile < 1f, "révélation : fondu vers le noir en cours");
        Mise.EtatRevelation fin2 = Mise.revelation(5.6f, 5.5f);
        verifier(fin2.fini && fin2.voile == 0f, "révélation : fini, retour au jeu");

        // Lustre : pas avant 40 s, puis il tombe
        verifier(Mise.hauteurLustre(10f) < 0, "pas de lustre avant 40 s");
        verifier(Mise.hauteurLustre(40.5f) > 0 && Mise.hauteurLustre(40.5f) < 4.2f, "le lustre descend");
        verifier(Mise.lustreTouche(41.1f, 41.3f), "le lustre touche le sol : son une seule fois");
        verifier(!Mise.lustreTouche(41.3f, 41.4f), "le lustre ne touche le sol qu'une fois");

        // Coupures : plus fréquentes qu'avant (25 s, toutes les 55 s, 7 s)
        verifier(!Mise.coupure(10f), "pas de coupure avant 25 s");
        verifier(Mise.coupure(56f), "première coupure à 55 s (comme dans le jeu actuel)");
        verifier(!Mise.coupure(40f), "pas de coupure à 40 s");

        System.out.println(reussis + " tests réussis, " + echecs + " échec(s)");
        if (echecs > 0) System.exit(1);
    }
}
