# Fraternity Android : mise en ligne pas à pas (sans terminal)

## Étape 1 : récupérer les 2 valeurs Supabase
1. Va sur ton projet Supabase (le même que pour le jeu PC).
2. Menu **Settings** puis **API**.
3. Copie **Project URL** (du type https://xxxx.supabase.co) dans `supabase.url`.
4. Copie la clé **anon public** dans `supabase.anon`.
   Ne copie JAMAIS la clé **service_role**.

## Étape 2 : remplir le fichier de configuration
1. Ouvre `android/assets/config.properties` (avec le Bloc-notes).
2. Remplis les 2 lignes `supabase.url=` et `supabase.anon=`.
3. Garde `salon=MANOIR` (tous les joueurs qui mettent le même nom de salon se retrouvent).
4. Enregistre.
Laisse ces lignes vides si tu veux tester hors ligne.

## Étape 3 : créer le dépôt GitHub
1. Va sur github.com, bouton **New** (nouveau dépôt).
2. Nom : `fraternity-android`. Coche **Private** si tu veux.
3. Crée le dépôt (sans README, sans .gitignore : on en a déjà).

## Étape 4 : envoyer le projet
1. Décompresse le zip sur ton PC.
2. Dans le dépôt GitHub, clique **uploading an existing file**.
3. Glisse **tout le contenu** du dossier (y compris le dossier `.github`), pas le dossier lui-même.
4. Clique **Commit changes**.
Vérifie que le fichier `.github/workflows/apk.yml` est bien présent (il déclenche le build).

## Étape 5 : fabriquer l'APK
1. Onglet **Actions** du dépôt. Si GitHub demande, active les workflows.
2. Clique **Compiler l'APK** puis **Run workflow**.
3. Attends une dizaine de minutes (une coche verte = réussi).
4. Clique sur le run, puis **fraternity-apk** en bas : un zip se télécharge.
5. Dézippe-le : tu obtiens un fichier `.apk`.

## Étape 6 : installer sur le téléphone
1. Envoie le `.apk` sur ton téléphone (ou télécharge-le depuis le PC).
2. Ouvre-le et autorise l'installation depuis cette source si Android le demande.
3. Lance **Fraternity**.

## En cas d'erreur
- Build rouge sur GitHub : clique sur la ligne en rouge, copie le message et envoie-le-moi.
- Le jeu ne se connecte pas : vérifie les 2 lignes Supabase (pas d'espace, bonne clé anon).
