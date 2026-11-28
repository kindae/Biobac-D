# Publicité (AdMob)

## Identifiants

Ils sont dans `gradle.properties` :

```properties
admobAppId=ca-app-pub-5597349965916962~2153281694
admobBannerId=ca-app-pub-5597349965916962/9311772326
admobInterstitialId=ca-app-pub-5597349965916962/9784359700
admobAppOpenId=ca-app-pub-5597349965916962/5372527316
```

- La variante **release** (celle qu'on publie) utilise ces identifiants.
- La variante **debug** (APK de test) utilise toujours les identifiants de test de Google.
  C'est voulu : cliquer sur ses propres vraies annonces peut faire suspendre le compte AdMob.

Pour changer de compte AdMob, il suffit de remplacer ces quatre lignes et de recompiler.

## Où apparaissent les annonces

| Format | Emplacement | Fréquence |
|---|---|---|
| Bannière | bas de l'accueil et des sommaires | permanente |
| Interstitiel | à l'ouverture d'un contenu depuis un sommaire | au plus un toutes les 4 minutes, et pas avant le 4e contenu ouvert |
| Annonce à l'ouverture | quand l'application revient au premier plan | au plus une toutes les 3 minutes ; jamais au tout premier lancement |

Aucune annonce pendant la lecture d'une leçon ni pendant un QCM.

Réglages en haut de `app/src/main/java/com/mcorp/biobac/ads/Ads.kt` :
`INTERSTITIAL_INTERVAL_MS`, `OPENS_BEFORE_INTERSTITIAL`, `APP_OPEN_INTERVAL_MS`.

## Consentement

Au lancement, le SDK « User Messaging Platform » de Google affiche le formulaire de
consentement là où la loi l'exige (Europe, Royaume-Uni, Suisse…). Pour qu'il s'affiche, créer un
message dans AdMob > *Confidentialité et messages*. Ailleurs, rien n'est affiché.
Quand il est requis, l'entrée « Confidentialité des annonces » apparaît dans le menu de l'accueil.

## Hors connexion

Sans Internet, les annonces ne se chargent pas et l'application fonctionne normalement.

## Retirer la publicité

1. Supprimer `ads/Ads.kt` et les appels à `Ads.` et `showBanner` (dans `App.kt`, `BaseActivity.kt`,
   `HomeActivity.kt`, `IndexActivity.kt`).
2. Supprimer la balise `meta-data` `com.google.android.gms.ads.APPLICATION_ID` du manifeste.
3. Supprimer `play-services-ads` et `user-messaging-platform` de `app/build.gradle.kts`.
