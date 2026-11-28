# Dossier Google Play

Tout ce qu'il faut pour remplir la fiche de l'application dans la Play Console.

| Fichier | Usage |
|---|---|
| `fiche-play-store.txt` | textes à copier-coller et réponses aux questionnaires |
| `regles-de-confidentialite.html` / `.txt` | règles de confidentialité, à mettre en ligne puis à déclarer dans la Play Console |
| `icone-512.png` | icône de la fiche (512 x 512) |
| `image-illustration.png` | image d'illustration, « feature graphic » (1024 x 500) |
| `captures/` | 8 captures d'écran téléphone (1080 x 1920) |

## Régénérer les visuels

Après une modification de l'application ou des légendes :

```bash
# 1. captures brutes de l'application -> app/build/store
./gradlew testDebugUnitTest -Pscreenshots --tests '*StoreScreenshotTest*'

# 2. composition des visuels -> store/
npm install playwright && npx playwright install chromium   # une seule fois
node tools/store/build.js

# 3. icône (si le logo a changé)
python3 tools/make_icon.py && cp docs/play-store-icon.png store/icone-512.png
```

Les légendes et les couleurs sont dans `tools/store/build.js` ; les écrans capturés et la
progression affichée sont dans `app/src/test/java/com/mcorp/biobac/StoreScreenshotTest.kt`.
La main de l'image d'illustration est un dessin vectoriel décrit dans `build.js`
(fonction `featurePage`) : aucune photo ni image externe n'est utilisée.
