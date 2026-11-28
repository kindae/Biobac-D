# Modifier le contenu

Tout le contenu se trouve dans `app/src/main/assets`. Aucun texte de leçon n'est dans le code :
on modifie des fichiers JSON, on recompile, c'est tout.

```
assets/
  content/
    catalog.json        liste de tous les écrans (titre, type, rubrique, parent)
    search.json         texte brut de chaque écran, pour la recherche
    pages/<id>.json     un fichier par écran
  img/<nom>.webp        les images
```

Après toute modification, lancer `./gradlew testDebugUnitTest` : les tests vérifient que chaque
lien pointe vers un écran existant, que chaque image existe et que chaque question de QCM a une
bonne réponse.

## Les trois types d'écran

### Sommaire (`"kind": "index"`)

```json
{
  "id": "resumecours", "kind": "index", "section": "cours", "title": "COURS INTEGRAL",
  "groups": [
    { "title": "Immunologie",
      "items": [ { "label": "Leçon 1: Le soi et le non-soi", "target": "immuno1" } ] }
  ]
}
```

`target` est l'`id` de l'écran ouvert. Un groupe sans titre (`"title": ""`) donne une liste simple.

### Page de contenu (`"kind": "page"`)

Leçon, sujet, corrigé, questions de cours.

```json
{
  "id": "sn1", "kind": "page", "section": "cours", "parent": "resumecours",
  "title": "Organisation du système nerveux",
  "subtitle": "facultatif",
  "tip": "citation affichée en haut, facultative",
  "blocks": [
    { "t": "h", "level": 1, "text": "I. Grand titre" },
    { "t": "h", "level": 2, "text": "1. Sous-titre" },
    { "t": "p", "text": "Un paragraphe.\nRetour à la ligne possible.", "b": true, "i": true },
    { "t": "img", "src": "sn1", "w": 640, "h": 380 },
    { "t": "answer", "text": "Réponse masquée jusqu'à ce que l'élève la demande." },
    { "t": "table", "widths": [70, 150],
      "rows": [ [ { "text": "Bases", "b": true, "shade": 2 }, { "text": "Nom", "b": true, "shade": 2 } ],
                [ { "text": "A" }, { "text": "Adénine", "shade": 1 } ] ] }
  ],
  "next": { "label": "Voir la proposition de corrigé", "target": "cor134" }
}
```

| Bloc | Champs |
|---|---|
| `h` | `level` 1 (grand titre coloré) ou 2 ; `text` |
| `p` | `text` ; `b` gras et `i` italique facultatifs |
| `img` | `src` = nom du fichier dans `img/` sans extension ; `w`, `h` = dimensions en pixels |
| `answer` | `text` ; affiché sous forme de bouton « Afficher la réponse » |
| `table` | `widths` largeur des colonnes ; `rows` lignes de cellules ; `shade` 2 = en-tête, 1 = ligne grisée |

`next` ajoute le bouton « Voir le corrigé » en bas de l'écran.

### QCM (`"kind": "quiz"`)

```json
{
  "id": "qcm9", "kind": "quiz", "section": "qcm", "parent": "qcm", "title": "QCM 09",
  "questions": [
    { "text": "1. Les voies génitales sont :",
      "images": ["nom_image"],
      "options": [ { "label": "A. Utérus", "ok": true }, { "label": "B. Ovaires", "ok": false } ] }
  ]
}
```

Plusieurs options peuvent avoir `"ok": true`. Une question est comptée juste si l'élève coche
exactement les bonnes cases.

## Ajouter un nouvel écran

1. Créer `content/pages/<id>.json` (id en minuscules, sans espace ni accent).
2. Ajouter une ligne dans `content/catalog.json` :
   ```json
   { "id": "immuno6", "title": "Les vaccins", "kind": "page", "section": "cours",
     "parent": "resumecours", "label": "Leçon 6: Les vaccins", "group": "Immunologie" }
   ```
   Pour un QCM, ajouter `"count": <nombre de questions>`.
3. Ajouter l'entrée dans le sommaire parent (`items` du bon groupe).
4. Ajouter dans `content/search.json` : `"immuno6": "texte en minuscules sans accents"`
   (facultatif : sans cela l'écran n'est trouvé que par son titre).

Valeurs de `section` : `cours`, `questions`, `qcm`, `exercices`, `sujets`, `methodologie`,
`conseils`, `apropos`. Elles déterminent la couleur, l'icône et le compteur de progression.

## Ajouter une image

Convertir en WebP et placer le fichier dans `assets/img/` :

```bash
cwebp -q 82 schema.png -o app/src/main/assets/img/schema.webp
```

ou avec Python : `Image.open("schema.png").save("schema.webp", quality=82)`.
Noms en minuscules, chiffres et `_` uniquement.

## Régénérer depuis Sketchware

Si le contenu continue d'être édité dans Sketchware, exporter la sauvegarde `.swb` puis :

```bash
pip install cryptography pillow
python3 tools/import_sketchware.py Biobac.swb app/src/main/assets
```

**Attention** : cette commande réécrit tous les fichiers de `content/` et `img/` ; les
modifications faites à la main dans les JSON sont alors perdues. Choisir une seule source :
soit Sketchware + script, soit édition directe des JSON.

Ce que fait le script : il déchiffre les fichiers du projet (`view`, `logic`, `file`),
reconstruit l'arbre des vues de chaque écran, repère la navigation (`intent` vers un autre
écran), les réponses masquées (`setVisible`) et les bonnes réponses des QCM (cases colorées en vert).
Les correspondances propres à ce projet (rubriques de l'accueil, titres de chapitres développés)
sont dans les tables `SECTIONS` et `GROUP_TITLES` en haut du script.
