# BiologieBac : Terminale D

Application Android de révision de SVT pour le Bac D : cours intégral, questions de cours,
QCM, exercices et sujets du Bac corrigés. Gratuite, sans compte ni connexion à créer,
contenu consultable hors ligne.

![Icône](docs/play-store-icon.png)

| | |
|---|---|
| Identifiant (package) | `com.mcorp.biobac` |
| Version | 1.0 (code 1) |
| SDK minimum | 24 (Android 7.0) |
| SDK cible / compilation | 36 (Android 16) |
| Langage | Kotlin, vues Android classiques (pas de Compose) |
| Publicité | AdMob : bannière, interstitiel, annonce à l'ouverture |

Le projet est un projet **Gradle / Android Studio standard**. Il ne dépend d'aucun service
particulier : il s'ouvre et se compile partout où Android Studio ou le JDK 17 sont disponibles.

## Démarrage rapide

```bash
git clone https://github.com/kindae/Biobac-D.git
cd Biobac-D
./gradlew assembleDebug      # APK de test : app/build/outputs/apk/debug/app-debug.apk
./gradlew bundleRelease      # AAB Google Play : app/build/outputs/bundle/release/app-release.aab
```

Ou bien : Android Studio > *Open* > choisir le dossier du projet > bouton *Run*.

## Documentation

| Document | Contenu |
|---|---|
| [docs/COMPILER-ET-PUBLIER.md](docs/COMPILER-ET-PUBLIER.md) | Installer les outils, compiler, signer, publier sur Google Play, changer de version |
| [docs/CONTENU.md](docs/CONTENU.md) | Ajouter ou corriger une leçon, un QCM, un sujet, une image ; format des fichiers |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Organisation du code, rôle de chaque fichier, où modifier quoi |
| [docs/PUBLICITE.md](docs/PUBLICITE.md) | Identifiants AdMob, fréquence des annonces, consentement |
| [store/](store/README.md) | Dossier Google Play : textes de la fiche, icône, image d'illustration, captures d'écran |

## Fonctionnalités

- **QCM interactifs** : on coche, on valide, on obtient la note sur 20 et la correction en couleur.
  Le meilleur score est conservé.
- **Questions de cours** : chaque réponse se dévoile individuellement, ou toutes depuis le menu.
- **Progression** par rubrique, pourcentage global, reprise de la dernière lecture.
- **Recherche** dans tout le contenu, **favoris**, **partage**.
- **Confort de lecture** : thème sombre, taille du texte réglable, images agrandissables,
  tableaux défilants, mise en page tablette.

## Origine du contenu

Le contenu provient du projet Sketchware d'origine (203 écrans). Il a été extrait par
`tools/import_sketchware.py` et converti en fichiers JSON et en images WebP
(`app/src/main/assets`). L'application n'a plus besoin de Sketchware.

Éléments absents de la sauvegarde Sketchware, donc non repris :

- six images (`tnp5`, `tnp6`, `tnp7`, `tnp9`, `vvv`, `qcm54`) ;
- trois écrans qui n'étaient reliés à aucun menu (`cor213`, `cor214`, `courenfo`).
