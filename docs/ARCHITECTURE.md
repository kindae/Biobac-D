# Organisation du code

```
Biobac-D/
  build.gradle.kts, settings.gradle.kts   configuration Gradle (versions des plugins)
  gradle.properties                       options Gradle + identifiants AdMob
  gradlew, gradlew.bat, gradle/           lanceur Gradle (ne pas modifier)
  app/
    build.gradle.kts                      identifiant, versions, SDK, bibliothèques, signature
    proguard-rules.pro                    règles de réduction du code (vide)
    src/main/
      AndroidManifest.xml                 écrans déclarés, permissions, identifiant AdMob
      assets/                             contenu (voir CONTENU.md)
      java/com/mcorp/biobac/              code Kotlin
      res/                                mises en page, textes, couleurs, icônes
    src/test/                             tests automatiques
  tools/
    import_sketchware.py                  convertit une sauvegarde Sketchware en contenu
    make_icon.py                          dessine le logo et génère les icônes
  docs/                                   documentation
  .github/workflows/android.yml           compilation automatique sur GitHub (facultatif)
```

## Code Kotlin

| Fichier | Rôle |
|---|---|
| `App.kt` | démarrage : préférences, contenu, thème, suivi pour l'annonce à l'ouverture |
| `data/Models.kt` | types : `Entry` (métadonnées d'un écran), `Page`, `Block`, `Question`… |
| `data/Content.kt` | lit `catalog.json` et les pages, recherche plein texte |
| `data/Prefs.kt` | favoris, contenus terminés, scores, taille du texte, thème (SharedPreferences) |
| `data/Section.kt` | les rubriques de l'accueil : titre, icône, couleur, écran racine |
| `data/Quiz.kt` | règle de notation des QCM |
| `ui/HomeActivity.kt` | accueil : progression, reprise, rubriques, liens |
| `ui/IndexActivity.kt` | sommaire d'une rubrique |
| `ui/PageActivity.kt` + `BlockAdapter.kt` | lecture d'une leçon, d'un sujet, d'un corrigé |
| `ui/QuizActivity.kt` | QCM, validation, note, correction |
| `ui/SearchActivity.kt` | recherche et favoris |
| `ui/ImageActivity.kt` + `ZoomImageView.kt` | image en plein écran avec zoom |
| `ui/RowAdapter.kt` | lignes de liste communes (sommaires, recherche, favoris) |
| `ui/BaseActivity.kt` | affichage bord à bord, barre d'outils, bannière |
| `ui/Ui.kt` | navigation (`Nav`), boîtes de dialogue, petites fonctions utilitaires |
| `ads/Ads.kt` | toute la publicité (voir PUBLICITE.md) |

Principe : **un écran Android par type de contenu**, pas par leçon. `Nav.open(context, id)`
lit le type de l'écran dans le catalogue et ouvre `IndexActivity`, `PageActivity` ou `QuizActivity`.

## Où modifier quoi

| Je veux… | Fichier |
|---|---|
| changer un texte d'interface | `res/values/strings.xml` |
| changer les couleurs | `res/values/colors.xml`, `res/values-night/colors.xml` |
| ajouter une rubrique à l'accueil | `data/Section.kt` puis `HomeActivity.buildSections` |
| changer la notation des QCM | `data/Quiz.kt` |
| changer l'apparence des leçons | `ui/BlockAdapter.kt` |
| changer la fréquence des annonces | constantes en haut de `ads/Ads.kt` |
| retirer la publicité | voir PUBLICITE.md |

## Bibliothèques

AndroidX (core, appcompat, activity, recyclerview, splashscreen), Material Components,
Coil (chargement des images), Google Mobile Ads et User Messaging Platform (consentement).
Les versions sont dans `app/build.gradle.kts`, bloc `dependencies`.

## Données de l'utilisateur

Tout reste sur le téléphone, dans le fichier de préférences `biobac` : favoris, contenus
terminés, meilleurs scores, réglages. Il n'y a ni compte, ni serveur, ni base de données.
La sauvegarde automatique Android de ce fichier est activée (`res/xml/backup_rules.xml`).

## Tests

- `ContentTest` : intégrité du contenu et notation des QCM. Lancé par `./gradlew testDebugUnitTest`.
- `ScreenshotTest` : ouvre chaque écran et enregistre une capture dans `app/build/screenshots`.
  Facultatif, car il télécharge un gros fichier : `./gradlew testDebugUnitTest -Pscreenshots`.
