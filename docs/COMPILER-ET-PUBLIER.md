# Compiler, signer et publier

Ce guide suffit pour reprendre le projet sur n'importe quelle machine ou service.

## 1. Ce qu'il faut

| Outil | Version | Remarque |
|---|---|---|
| JDK | 17 | fourni avec Android Studio |
| Android SDK | plateforme 36, build-tools 36 | téléchargés automatiquement par Android Studio |
| Gradle | 8.14.3 | **rien à installer** : le script `./gradlew` le télécharge |
| Plugin Android (AGP) | 8.13.0 | défini dans `build.gradle.kts` |
| Kotlin | 2.2.20 | défini dans `build.gradle.kts` |

Une connexion Internet est nécessaire à la première compilation (téléchargement des bibliothèques).

## 2. Trois façons de compiler

### A. Android Studio (ordinateur)

1. Installer Android Studio (version récente).
2. *File > Open* et choisir le dossier du projet. Attendre la fin de la synchronisation Gradle.
3. *Run* pour lancer sur un téléphone ou un émulateur.
4. Pour l'AAB signé : *Build > Generate Signed App Bundle / APK*, choisir *Android App Bundle*,
   indiquer votre keystore, variante `release`.

### B. Ligne de commande (Linux, macOS, Windows, Termux, serveur…)

```bash
# indiquer où se trouve le SDK Android (une seule fois)
echo "sdk.dir=/chemin/vers/Android/Sdk" > local.properties

./gradlew assembleDebug          # APK de test
./gradlew assembleRelease        # APK de publication
./gradlew bundleRelease          # AAB de publication (Google Play)
./gradlew testDebugUnitTest      # tests automatiques
```

Sous Windows, remplacer `./gradlew` par `gradlew.bat`.

Sans Android Studio, le SDK s'installe avec les *command-line tools* de Google :

```bash
sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"
```

### C. GitHub Actions (sans ordinateur)

Le fichier `.github/workflows/android.yml` compile le projet à chaque envoi sur GitHub.
Onglet *Actions* du dépôt > dernière exécution > section *Artifacts* :
`BiologieBac-debug-apk` et `BiologieBac-release-aab`.

Ce fichier est facultatif : le supprimer ne change rien au projet. Tout autre service
d'intégration continue (GitLab CI, Bitrise, Codemagic…) peut lancer les mêmes commandes `./gradlew`.

## 3. Signer l'application

Sans configuration, `bundleRelease` produit un AAB **non signé**. Trois possibilités.

**Android Studio** : l'assistant *Generate Signed App Bundle* (voir 2.A). Rien à configurer dans le projet.

**Fichier `keystore.properties`** à la racine du projet (ignoré par git, à ne jamais publier) :

```properties
KEYSTORE_FILE=ma-cle.jks
KEYSTORE_PASSWORD=mot-de-passe-du-keystore
KEY_ALIAS=alias-de-la-cle
KEY_PASSWORD=mot-de-passe-de-la-cle
```

`KEYSTORE_FILE` est un chemin relatif à la racine du projet. `./gradlew bundleRelease` signe alors automatiquement.

**Signature à la main** d'un AAB non signé :

```bash
jarsigner -keystore ma-cle.jks app/build/outputs/bundle/release/app-release.aab alias-de-la-cle
```

Créer une clé si vous n'en avez pas encore :

```bash
keytool -genkeypair -v -keystore ma-cle.jks -alias biobac -keyalg RSA -keysize 2048 -validity 10000
```

> Conservez ce fichier et ses mots de passe en lieu sûr : sans eux, impossible de publier
> une mise à jour (sauf réinitialisation de la clé d'importation dans la Play Console).

Sur GitHub Actions, la signature s'active avec les secrets `KEYSTORE_BASE64` (le fichier `.jks`
encodé en base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

## 4. Publier sur Google Play

1. Play Console > *Créer une application* (nom : BiologieBac : Terminale D, gratuite).
2. Envoyer `app-release.aab` signé dans *Production* (ou *Tests internes* d'abord).
3. Icône de la fiche : `docs/play-store-icon.png` (512 x 512).
4. *Contenu de l'application* :
   - **Annonces** : oui, l'application contient des annonces ;
   - **Identifiant publicitaire** : oui (AdMob) ;
   - **Sécurité des données** : l'application ne collecte rien elle-même ; le SDK AdMob collecte
     l'identifiant publicitaire et des données d'utilisation à des fins publicitaires ;
   - **Règles de confidentialité** : une adresse web est exigée dès qu'il y a des annonces.
5. Dans AdMob, associer l'application à sa fiche Play une fois publiée.

## 5. Publier une mise à jour

Dans `app/build.gradle.kts`, bloc `defaultConfig` :

```kotlin
versionCode = 2        // +1 à chaque envoi sur Google Play, obligatoire
versionName = "1.1"    // ce que voit l'utilisateur
```

Puis recompiler l'AAB et le signer **avec la même clé**.

## 6. Changer l'identité de l'application

| Élément | Où |
|---|---|
| Identifiant `com.mcorp.biobac` | `applicationId` dans `app/build.gradle.kts` (suffit pour Google Play) |
| Nom affiché | `app_name` dans `app/src/main/res/values/strings.xml` |
| Icône | `python3 tools/make_icon.py` (le dessin est décrit dans ce script) |
| Couleurs | `app/src/main/res/values/colors.xml` et `values-night/colors.xml` |
| Liens WhatsApp, Facebook, autres applications | `ui/HomeActivity.kt`, fonction `buildSections` |

Le `namespace` et les dossiers `com/mcorp/biobac` du code Kotlin peuvent rester inchangés
même si `applicationId` change.

## 7. Problèmes fréquents

| Message | Cause et solution |
|---|---|
| `SDK location not found` | créer `local.properties` avec `sdk.dir=...` |
| `Unsupported class file major version` | mauvais JDK : utiliser le JDK 17 |
| Annonces de test dans l'APK | normal en `debug` ; les vraies annonces ne sont que dans `release` |
| Google Play refuse l'AAB (« signé en mode débogage » ou non signé) | signer la variante `release` (section 3) |
| `versionCode` déjà utilisé | augmenter `versionCode` (section 5) |
