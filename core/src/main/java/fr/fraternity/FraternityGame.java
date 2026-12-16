package fr.fraternity;

import com.badlogic.gdx.Game;

import fr.fraternity.ecran.EcranAttente;
import fr.fraternity.ecran.EcranJeu;
import fr.fraternity.reseau.Config;

/** Point d'entrée commun à Android et au PC. */
public class FraternityGame extends Game {

    @Override
    public void create() {
        Config.charger();
        if (Config.enLigne()) {
            setScreen(new EcranAttente(this));   // salon multijoueur
        } else {
            setScreen(new EcranJeu());           // démo hors ligne
        }
    }
}
