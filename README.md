# BiologieBac : Terminale D

Application Android de révision de SVT pour le Bac D : cours intégral, questions de cours,
QCM, exercices et sujets du Bac corrigés, consultables hors connexion.

Cette version est une réécriture native (Kotlin) du projet Sketchware d'origine.
Le contenu des 203 écrans Sketchware a été extrait automatiquement et converti en données
structurées ; l'application ne compte plus que 6 écrans génériques qui affichent ces données.

| | |
|---|---|
| Identifiant | `com.kindae.biobacd` |
| Version | 5.0 (code 5) |
| SDK minimum | 24 (Android 7.0) |
| SDK cible / compilation | 36 (Android 16) |

## Ce qui a changé par rapport à la version Sketchware

- **Conforme à Google Play** : `minSdk 24`, `targetSdk 36`, affichage bord à bord, retour prédictif,
  format AAB.
- **Beaucoup plus légère** : environ 15 Mo au lieu de 60 Mo (images converties en WebP, code réduit par R8).
- **QCM réellement interactifs** : on coche, on valide, on obtient la note sur 20 et la correction
  en couleur. Plus d'attente de 30 secondes. Le meilleur score est conservé.
- **Questions de cours** : chaque réponse se dévoile individuellement (ou toutes d'un coup depuis le menu).
- **Progression** : leçons, QCM, exercices et sujets terminés, pourcentage global, « reprendre la lecture ».
- **Recherche** dans tout le contenu, **favoris**, **partage**.
- **Confort de lecture** : thème sombre, taille du texte réglable, images agrandissables (pincer pour zoomer),
  tableaux défilants, mise en page adaptée aux tablettes.
- **Publicité** : bannière et interstitiel AdMob conservés, avec recueil du consentement (UMP) et
  interstitiel limité à un toutes les quelques minutes.
- **Titres de chapitres complets** dans le cours (les abréviations « Vie Caire », « Anat. Gntx »… ont été développées).

## Avant de publier

1. **Identifiant d'application AdMob.** Le projet Sketchware ne le contenait pas. Tant que
   `admobAppId` est vide dans `gradle.properties`, l'application affiche des **annonces de test**.
   Renseignez `admobAppId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY` (AdMob > Applications >
   Paramètres de l'application), ou le secret GitHub `ADMOB_APP_ID`.
2. **Clé de signature.** Pour mettre à jour l'application existante sur Google Play, l'AAB doit être
   signé avec la **même clé d'importation** que les versions précédentes.
3. **Fiche Play Console** : l'application utilise l'identifiant publicitaire (AdMob) ; déclarez-le dans
   « Contenu de l'application ».

## Compiler

### Sans ordinateur : GitHub Actions

Chaque envoi sur GitHub lance le workflow **Android** (onglet *Actions*). Il produit deux fichiers
téléchargeables : l'APK de test et l'AAB pour Google Play.

Pour que l'AAB soit signé, ajoutez ces secrets dans *Settings > Secrets and variables > Actions* :

| Secret | Contenu |
|---|---|
| `KEYSTORE_BASE64` | le fichier `.jks` / `.keystore` encodé en base64 |
| `KEYSTORE_PASSWORD` | mot de passe du keystore |
| `KEY_ALIAS` | alias de la clé |
| `KEY_PASSWORD` | mot de passe de la clé |
| `ADMOB_APP_ID` | identifiant d'application AdMob |

### Avec Android Studio ou en ligne de commande

```bash
./gradlew assembleDebug        # APK de test
./gradlew bundleRelease        # AAB pour Google Play
./gradlew testDebugUnitTest    # tests
./gradlew testDebugUnitTest -Pscreenshots   # + captures d'écran dans app/build/screenshots
```

Pour signer en local, créez `keystore.properties` à la racine (fichier ignoré par git) :

```properties
KEYSTORE_FILE=ma-cle.jks
KEYSTORE_PASSWORD=...
KEY_ALIAS=...
KEY_PASSWORD=...
```

## Modifier le contenu

Le contenu se trouve dans `app/src/main/assets` :

- `content/catalog.json` : liste de tous les écrans ;
- `content/pages/<id>.json` : un fichier par leçon, sujet, corrigé, QCM ou sommaire ;
- `content/search.json` : texte utilisé par la recherche ;
- `img/` : les images au format WebP.

Si vous continuez à éditer le contenu dans Sketchware, exportez la sauvegarde `.swb` puis
régénérez tout :

```bash
pip install cryptography pillow
python3 tools/import_sketchware.py Biobac.swb app/src/main/assets
```

## Organisation du code

```
app/src/main/java/com/kindae/biobacd/
  data/   Content (lecture du contenu, recherche), Prefs (progression, favoris), Quiz (notation)
  ui/     HomeActivity, IndexActivity, PageActivity, QuizActivity, SearchActivity, ImageActivity
  ads/    Ads (consentement, bannière, interstitiel)
tools/import_sketchware.py   convertisseur .swb -> contenu
```

## Contenu absent de la sauvegarde Sketchware

- Six images référencées par le projet n'étaient pas dans la sauvegarde (`tnp5`, `tnp6`, `tnp7`,
  `tnp9`, `vvv`, `qcm54`) : elles sont simplement omises.
- Les écrans `cor213`, `cor214` et `courenfo` n'étaient reliés à aucun menu : ils ne sont pas repris.
