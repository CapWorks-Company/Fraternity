# Fraternity (version Android, lot 1)

Jeu 2D type « Among Us » en Java avec libGDX. Ce lot 1 contient la base :
- une carte (manoir), avec des murs et des pièces ;
- des déplacements fluides (glisser le long des murs) ;
- les rôles (Innocent, Détective, Tueur, Cobaye) ;
- la révélation du rôle (fond noir, personnage au centre, élan, bannière, fondu) ;
- des lustres qui tombent et des coupures de courant ;
- les sons du jeu (dossier `android/assets/sons`) ;
- un bouton « tuer » pour le Tueur, avec délai de recharge ;
- des faux joueurs locaux (pas encore de multijoueur).

## Installer l'APK (sans rien installer sur ton PC)

1. Crée un dépôt GitHub vide (par exemple `FraternityAndroid`).
2. Sur la page du dépôt : **Add file → Upload files**, puis glisse **tout le contenu** de ce dossier (y compris `.github`, `core`, `android`, `desktop`, `settings.gradle`, `build.gradle`, `gradle.properties`). Clique sur **Commit changes**.
3. Ouvre l'onglet **Actions**. Si GitHub le demande, active les workflows.
4. Clique sur **Compiler l'APK**, puis **Run workflow** si rien ne démarre tout seul.
5. Attends le vert (environ 5 à 10 minutes la première fois). Ouvre le run, puis télécharge **fraternity-apk** dans la section *Artifacts*.
6. Dézippe-le : tu obtiens `app-debug.apk`. Envoie-le sur ton téléphone et installe-le (il faut autoriser l'installation depuis une source inconnue).

Si le workflow est rouge, copie-moi le message d'erreur : je corrigerai le code.

## Tester sur PC (optionnel)

`./gradlew :desktop:run` (ou `gradle :desktop:run` si tu as Gradle installé).

## Prochaines étapes

- Lot 2 : multijoueur en direct (Supabase Realtime).
- Lot 3 : réunions, votes, tâches.
- Lot 4 : personnalisation des personnages et effets.
- Lot 5 : finitions et versions de test.

## Lot 2 : multijoueur (salon en ligne)

1. Ouvre `android/assets/config.properties`.
2. Mets dedans **uniquement** `supabase.url` et `supabase.anon` (la clé **anon**, jamais la clé service_role).
3. Si ces deux lignes sont vides, le jeu lance la démo hors ligne.
4. Si elles sont remplies : le premier joueur arrivé est l'hôte. Il peut lancer la partie dès 4 joueurs.
5. Les rôles sont décidés par l'hôte et envoyés à tout le salon.

Attention : le réseau n'a pas pu être testé dans l'environnement de préparation (les bibliothèques ne s'y téléchargent pas). Si GitHub Actions affiche une erreur, copie-la-moi.

## Lot 3 : réunions d'urgence et votes

- Bouton **Réunion** (bleu, à droite, au-dessus du bouton tuer) : une seule réunion par joueur.
- Pendant la réunion, tape sur une carte pour voter (pas pour toi-même), ou sur **Passer**.
- La réunion se termine quand tout le monde a voté, ou au bout de 30 secondes.
- L'éjecté est celui qui a le plus de voix. Égalité ou majorité de « Passer » : personne.
- Après la réunion, on voit qui était éjecté et son rôle. La victoire est vérifiée tout de suite.
- Les tâches sont reportées au lot 4.

Tests : `TestLogique` (24) et `TestVote` (6) doivent passer.

## Lot 4 : tâches et personnalisation

- **Tâches (innocents)** : 6 tâches jaunes sur la carte, placées de la même façon sur tous les téléphones.
  Reste dessus et maintiens le bouton **Tâche** (en bas à droite) ou la touche **E** pendant 3 secondes.
  Quand toutes les tâches sont faites, les innocents gagnent. Les Tueurs n'ont pas de tâches.
- **Personnalisation** : dans le salon d'attente, touche « Couleur » et « Chapeau » pour changer ton personnage.
  Ton choix est gardé sur ce téléphone.

Tests : `TestLogique` (24), `TestVote` (6) et `TestTaches` (14) doivent passer.

## Lot 5 : finition

- Au moment d'un meurtre : éclaboussures de sang et petite secousse d'écran (chez le tueur et chez les autres joueurs).
- Dernière vérification du code : tous les tests de logique passent.

Étapes suivantes : envoie-moi la première erreur de GitHub Actions si le build échoue, et ton retour sur le téléphone.


Mode d'emploi pas à pas : voir `GUIDE_PAS_A_PAS.md`.

## Lot 6 : animations et fin de partie

- Marche : les jambes balancent quand le personnage avance.
- Corps au sol : un joueur éliminé reste visible allongé à l'endroit de sa mort.
- Fin de partie : un tampon arrive en zoomant, avec le résultat perso (« Tu as gagné » / « Tu as perdu ») et la liste de tous les rôles.

## Lot 7 (final) : cartes supplémentaires

- Quatre cartes au total : **Manoir**, **Paquebot**, **Train** et **Chateau**.
- L'hôte tire la carte au hasard au lancement de la partie. Tous les téléphones chargent la même carte.
- Les tâches et les points d'apparition sont calculés à partir de la carte, donc identiques partout.

Tests : `TestLogique` (24), `TestVote` (6), `TestTaches` (14) et `TestCartes` (17) doivent passer.
