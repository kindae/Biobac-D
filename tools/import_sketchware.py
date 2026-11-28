#!/usr/bin/env python3
"""Convertit une sauvegarde Sketchware (.swb) de BiologieBac en contenu structuré.

Usage :
    python3 tools/import_sketchware.py Biobac.swb app/src/main/assets

Le script déchiffre les fichiers du projet (view, logic, file), reconstruit
l'arbre des vues de chaque écran et produit :
  - content/pages/<id>.json : un fichier par écran (cours, sujet, corrigé, QCM, liste)
  - content/catalog.json    : métadonnées de tous les écrans (titre, type, parent)
  - content/search.json     : texte brut de chaque écran pour la recherche
  - img/<nom>.webp          : les images réellement utilisées, converties en WebP

Dépendances : cryptography, Pillow.
"""
import collections
import io
import json
import os
import re
import sys
import unicodedata
import zipfile

from cryptography.hazmat.primitives import padding
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from PIL import Image, ImageFile

ImageFile.LOAD_TRUNCATED_IMAGES = True  # quelques PNG du projet sont tronqués

KEY = b"sketchwaresecure"
LIN, HSCROLL, TEXT, IMG, CHECK, VSCROLL, ADVIEW = 0, 2, 4, 6, 11, 12, 17
GREEN = 0xFF64DD17
PLACEHOLDERS = {"textview", "text view"}
ICON_IMAGES = {"ic_expand_less_black", "ic_expand_more_black", "mmm", "default_image"}

# Écrans racine : ce sont les rubriques de l'accueil.
SECTIONS = {
    "qc19": "conseils",
    "quest": "methodologie",
    "resumecours": "cours",
    "question": "questions",
    "qcm": "qcm",
    "exo": "exercices",
    "ques2": "sujets",
    "quisomnous": "apropos",
}


# Les accordéons du cours utilisaient des abréviations : on affiche le nom complet.
GROUP_TITLES = {
    "Chp. Intro": "Chapitre introductif",
    "Cellule": "Organisation de la cellule",
    "Vie Caire": "Quelques aspects de la vie cellulaire",
    "Anat. Gntx": "Anatomie des appareils génitaux",
    "Phys Repro": "Physiologie de la reproduction",
    "Phys.Repro": "Physiologie de la reproduction",
    "Gnt.Mendel": "Génétique : les lois de Mendel",
    "Gnt.Morgan": "Génétique : les travaux de Morgan",
    "Gnt.humaine": "Génétique humaine",
    "T.N - pptés": "Le tissu nerveux et ses propriétés",
    "SN - CM": "Système nerveux et comportement moteur",
    "Act. Card": "L'activité cardiaque",
    "R. Hmrl": "Les relations humorales",
    "M. Int": "Le milieu intérieur",
    "Immuno": "Immunologie",
}


def decrypt(data):
    dec = Cipher(algorithms.AES(KEY), modes.CBC(KEY)).decryptor()
    plain = dec.update(data) + dec.finalize()
    unpad = padding.PKCS7(128).unpadder()
    return (unpad.update(plain) + unpad.finalize()).decode("utf-8")


def sections(text):
    out, name = collections.OrderedDict(), None
    for line in text.split("\n"):
        if line.startswith("@"):
            name = line[1:].strip()
            out[name] = []
        elif line.strip() and name is not None:
            out[name].append(json.loads(line) if line.lstrip().startswith("{") else line)
    return out


def activity_name(screen):
    return screen[0].upper() + screen[1:] + "Activity"


# Corrections appliquées au texte du projet Sketchware : éditeur et contact
# de la page « À propos » (l'application est publiée par M-Corp).
TEXT_FIXES = [
    ("Mise en ligne par Kinda-e", "Mise en ligne par M-Corp"),
    ("+243829347930\n", ""),
    ("henryfiti1@gmail.com", "vtblog82@gmail.com"),
]


def clean(text):
    for old, new in TEXT_FIXES:
        text = text.replace(old, new)
    text = text.replace("\r\n", "\n").replace("\r", "\n").replace(" ", " ")
    text = "\n".join(l.rstrip() for l in text.split("\n"))
    text = re.sub(r"\n{3,}", "\n\n", text)
    return text.strip()


def argb(value):
    return int(value) & 0xFFFFFFFF


def has_bg(view):
    color = argb(view["layout"]["backgroundColor"])
    return (color >> 24) != 0 and color != 0xFFFFFFFF


def hexcolor(value):
    return "#%06X" % (argb(value) & 0xFFFFFF)


class Screen:
    def __init__(self, name, views, logic):
        self.name = name
        self.views = {v["id"]: v for v in views}
        self.children = collections.defaultdict(list)
        for v in views:
            self.children[v["parent"]].append(v)
        for kids in self.children.values():
            kids.sort(key=lambda v: v["index"])
        prefix = activity_name(name) + ".java_"
        self.logic = {k[len(prefix):]: v for k, v in logic.items() if k.startswith(prefix)}
        self.nav = {}        # id de vue -> écran cible
        self.hidden = set()  # vues masquées à l'ouverture (réponses)
        self.correct = set() # cases correctes (QCM)
        self.tip = None      # citation défilante
        self._parse_logic()

    def _parse_logic(self):
        for key, blocks in self.logic.items():
            blocks = [b for b in blocks if isinstance(b, dict) and "opCode" in b]
            target_view = key[: -len("_onClick")] if key.endswith("_onClick") else None
            for b in blocks:
                op, p = b["opCode"], b["parameters"]
                if op == "intentSetScreen" and target_view:
                    self.nav[target_view] = p[1][: -len("Activity")].lower()
                elif op == "setVisible" and key.startswith("onCreate") and p[1] in ("INVISIBLE", "GONE"):
                    self.hidden.add(p[0])
                elif op == "setBgColor" and argb(int(p[1], 16)) == GREEN:
                    self.correct.add(p[0])
                elif op == "definedFunc" and len(p) > 1 and len(p[1]) > 20:
                    self.tip = clean(p[1])

    def walk(self, parent="root"):
        for v in self.children.get(parent, []):
            yield v
            yield from self.walk(v["id"])

    def texts_in(self, vid):
        v = self.views[vid]
        own = [clean(v["text"]["text"])] if v["type"] in (TEXT, CHECK) else []
        return own + [clean(c["text"]["text"]) for c in self.walk(vid) if c["type"] in (TEXT, CHECK)]

    def nav_target(self, v):
        """Cible de navigation d'une vue ou de l'un de ses ancêtres."""
        while v is not None:
            if v["id"] in self.nav:
                return self.nav[v["id"]]
            v = self.views.get(v["parent"])
        return None

    def scroll_root(self):
        for v in self.walk():
            if v["type"] == VSCROLL:
                return v
        return None

    def header_texts(self):
        scroll = self.scroll_root()
        inside = {v["id"] for v in self.walk(scroll["id"])} if scroll else set()
        groups = []
        for top in self.children.get("root", []):
            if scroll and (top["id"] == scroll["id"] or scroll["id"] in {v["id"] for v in self.walk(top["id"])}):
                continue  # le conteneur du contenu n'est pas un en-tête
            else:
                texts = [t for t in self.texts_in(top["id"])]
            texts = [t for t in texts if t and t.lower().strip() not in PLACEHOLDERS]
            if texts:
                groups.append(texts)
        return groups


def is_heading(view, text):
    style = view["text"]["textType"]
    return style in (1, 3) and len(text) <= 160 and "\n\n" not in text and text.count("\n") <= 1


def heading_level(text, banner):
    if banner:
        return 1
    letters = [c for c in text if c.isalpha()]
    upper = sum(1 for c in letters if c.isupper())
    if letters and upper / len(letters) > 0.7 and len(letters) > 3:
        return 1
    if re.match(r"^\s*[IVX]{1,4}\s*[.\-–)]", text):
        return 1
    return 2


def text_block(screen, view, banner=False):
    text = clean(view["text"]["text"])
    if not text or text.lower() in PLACEHOLDERS:
        return None
    style = view["text"]["textType"]
    if banner or is_heading(view, text):
        block = {"t": "h", "level": heading_level(text, banner or has_bg(view)), "text": text}
    else:
        block = {"t": "p", "text": text}
        if style in (1, 3):
            block["b"] = True
        if style in (2, 3):
            block["i"] = True
    if view["id"] in screen.hidden:
        block["t"] = "answer"
        block.pop("level", None)
    return block


def table_block(screen, hscroll):
    """HScroll > Lin horizontal > colonnes verticales de cellules."""
    row = screen.children.get(hscroll["id"], [])
    if not row:
        return None
    columns = [c for c in screen.children.get(row[0]["id"], []) if c["type"] == LIN]
    if not columns:
        return None
    cols = []
    for col in columns:
        cells = []
        for cell in screen.children.get(col["id"], []):
            if cell["type"] != TEXT:
                continue
            c = {"text": clean(cell["text"]["text"])}
            if cell["text"]["textType"] in (1, 3):
                c["b"] = True
            if has_bg(cell):
                c["shade"] = 2 if cell["text"]["textType"] in (1, 3) else 1
            cells.append(c)
        cols.append({"w": max(60, int(col["layout"]["width"]) if col["layout"]["width"] > 0 else 140), "cells": cells})
    n = max(len(c["cells"]) for c in cols)
    rows = [[(c["cells"][r] if r < len(c["cells"]) else {"text": ""}) for c in cols] for r in range(n)]
    return {"t": "table", "widths": [c["w"] for c in cols], "rows": rows}


def content_blocks(screen, parent_id, used_images):
    blocks = []
    for v in screen.children.get(parent_id, []):
        kind = v["type"]
        target = screen.nav.get(v["id"])
        if kind == TEXT:
            if target:
                blocks.append({"t": "link", "label": clean(v["text"]["text"]), "target": target})
                continue
            b = text_block(screen, v)
            if b:
                blocks.append(b)
        elif kind == IMG:
            name = v["image"]["resName"]
            if name and name not in ICON_IMAGES:
                used_images.add(name)
                blocks.append({"t": "img", "src": name})
        elif kind == HSCROLL:
            b = table_block(screen, v)
            if b:
                blocks.append(b)
        elif kind in (LIN, VSCROLL):
            kids = list(screen.walk(v["id"]))
            if target:
                label = " ".join(t for t in screen.texts_in(v["id"]) if t)
                blocks.append({"t": "link", "label": label, "target": target})
            elif kind == LIN and screen.logic.get(v["id"] + "_onClick") is not None:
                continue  # bouton « voir les réponses » : géré par l'application
            elif kind == LIN and has_bg(v) and kids and all(k["type"] == TEXT for k in kids) and len(kids) == 1:
                b = text_block(screen, kids[0], banner=True)
                if b:
                    blocks.append(b)
            else:
                blocks.extend(content_blocks(screen, v["id"], used_images))
    return blocks


def index_groups(screen):
    """Listes de navigation : titres de groupe (accordéons) et entrées cliquables."""
    scroll = screen.scroll_root()
    groups, current, last_title = [], None, None
    for v in screen.walk(scroll["id"]):
        if v["type"] != TEXT:
            continue
        label = clean(v["text"]["text"])
        if not label:
            continue
        target = screen.nav_target(v)
        if target:
            if current is None:
                current = {"title": "", "items": []}
                groups.append(current)
            if not any(i["target"] == target for i in current["items"]):
                current["items"].append({"label": " ".join(label.split()), "target": target})
        elif label.strip() != (last_title or "").strip():
            last_title = label
            title = " ".join(label.split())
            current = {"title": GROUP_TITLES.get(title, title), "items": []}
            groups.append(current)
    return [g for g in groups if g["items"]]


def quiz_questions(screen, used_images):
    scroll = screen.scroll_root()
    questions, current = [], None
    for v in screen.walk(scroll["id"]):
        if v["type"] == TEXT:
            text = clean(v["text"]["text"])
            if not text or v["id"] in screen.logic or screen.logic.get(v["parent"] + "_onClick") is not None:
                continue
            if current is None or current["options"]:
                current = {"text": text, "options": []}
                questions.append(current)
            else:
                current["text"] += "\n" + text
        elif v["type"] == IMG:
            name = v["image"]["resName"]
            if name in ICON_IMAGES:
                continue
            used_images.add(name)
            if current is None or current["options"]:
                current = {"text": "", "options": []}
                questions.append(current)
            current.setdefault("images", []).append(name)
        elif v["type"] == CHECK and current is not None:
            current["options"].append({"label": clean(v["text"]["text"]), "ok": v["id"] in screen.correct})
    return [q for q in questions if q["options"]]


def plain_text(page):
    parts = []
    for b in page.get("blocks", []):
        if "text" in b:
            parts.append(b["text"])
        elif b["t"] == "table":
            parts.extend(c["text"] for row in b["rows"] for c in row)
    for q in page.get("questions", []):
        parts.append(q["text"])
        parts.extend(o["label"] for o in q["options"])
    # Texte d'origine (casse et accents conservés) : l'application le normalise
    # elle-même pour chercher, et l'affiche tel quel dans les extraits.
    return " ".join(unicodedata.normalize("NFC", " ".join(parts)).split())


def main(swb_path, out_dir):
    z = zipfile.ZipFile(swb_path)
    views = sections(decrypt(z.read("data/view")))
    logic = sections(decrypt(z.read("data/logic")))
    files = sections(decrypt(z.read("data/file")))
    names = [f["fileName"] for f in files["activity"]]

    used_images, pages = set(), {}
    for name in names:
        screen = Screen(name, views.get(name + ".xml", []), logic)
        scroll = screen.scroll_root()
        if name in ("main", "menu") or scroll is None:
            continue
        header = screen.header_texts()
        title = " ".join(" ".join(header[-1]).split()) if header else name
        subtitle = " · ".join(" ".join(t.split()) for g in header[:-1] for t in g)
        page = {"id": name, "title": title}
        if subtitle:
            page["subtitle"] = subtitle
        if screen.tip:
            page["tip"] = screen.tip
        checks = [v for v in screen.walk() if v["type"] == CHECK]
        if checks:
            page["kind"] = "quiz"
            page["questions"] = quiz_questions(screen, used_images)
        else:
            blocks = content_blocks(screen, scroll["id"], used_images)
            links = [b for b in blocks if b["t"] == "link"]
            if len(links) >= 3 and len(links) >= len(blocks) / 3:
                page["kind"] = "index"
                page["groups"] = index_groups(screen)
            else:
                page["kind"] = "page"
                page["blocks"] = [b for b in blocks if b["t"] != "link"]
                if links:
                    page["next"] = {"label": links[-1]["label"], "target": links[-1]["target"]}
        pages[name] = page

    # Parenté et rubrique de chaque écran.
    parent = {}
    for page in pages.values():
        for g in page.get("groups", []):
            for item in g["items"]:
                parent.setdefault(item["target"], page["id"])
        if "next" in page:
            parent.setdefault(page["next"]["target"], page["id"])

    def section_of(pid, seen=()):
        if pid in SECTIONS:
            return SECTIONS[pid]
        if pid in parent and pid not in seen:
            return section_of(parent[pid], seen + (pid,))
        return None

    reachable = {pid for pid in pages if section_of(pid)}
    # Les corrigés reprennent le titre de leur sujet, les leçons celui de la liste.
    label_from_parent = {}
    for page in pages.values():
        for g in page.get("groups", []):
            for item in g["items"]:
                label_from_parent[item["target"]] = (item["label"], g["title"])

    os.makedirs(os.path.join(out_dir, "content", "pages"), exist_ok=True)
    os.makedirs(os.path.join(out_dir, "img"), exist_ok=True)

    # Images -> WebP, avec dimensions pour réserver la place à l'affichage.
    sizes = {}
    available = {os.path.splitext(os.path.basename(n))[0]: n for n in z.namelist()
                 if n.startswith("resources/images/")}
    for name in sorted(used_images):
        if name not in available:
            print("image manquante :", name, file=sys.stderr)
            continue
        img = Image.open(io.BytesIO(z.read(available[name])))
        img = img.convert("RGBA") if img.mode in ("P", "LA", "RGBA") else img.convert("RGB")
        if img.mode == "RGBA" and img.getextrema()[3][0] == 255:
            img = img.convert("RGB")
        if max(img.size) > 1600:
            img.thumbnail((1600, 1600), Image.LANCZOS)
        sizes[name] = img.size
        img.save(os.path.join(out_dir, "img", name + ".webp"), "WEBP", quality=82, method=6)

    catalog, search = [], {}
    for pid in names:
        if pid not in pages or pid not in reachable:
            continue
        page = pages[pid]
        for b in page.get("blocks", []):
            if b["t"] == "img" and b["src"] in sizes:
                b["w"], b["h"] = sizes[b["src"]]
        if "blocks" in page:  # images absentes de la sauvegarde : on les retire
            page["blocks"] = [b for b in page["blocks"] if b["t"] != "img" or "w" in b]
        for q in page.get("questions", []):
            if "images" in q:
                q["images"] = [n for n in q["images"] if n in sizes]
        page["section"] = section_of(pid)
        if pid in parent:
            page["parent"] = parent[pid]
        if pid in label_from_parent:
            label, group = label_from_parent[pid]
            page["label"] = label
            if group:
                page["group"] = group
        with open(os.path.join(out_dir, "content", "pages", pid + ".json"), "w", encoding="utf-8") as f:
            json.dump(page, f, ensure_ascii=False, separators=(",", ":"))
        entry = {k: page[k] for k in ("id", "title", "subtitle", "kind", "section", "parent", "label", "group") if k in page}
        if page["kind"] == "quiz":
            entry["count"] = len(page["questions"])
        catalog.append(entry)
        if page["kind"] != "index":
            search[pid] = plain_text(page)

    with open(os.path.join(out_dir, "content", "catalog.json"), "w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False, separators=(",", ":"))
    with open(os.path.join(out_dir, "content", "search.json"), "w", encoding="utf-8") as f:
        json.dump(search, f, ensure_ascii=False, separators=(",", ":"))

    kinds = collections.Counter(e["kind"] for e in catalog)
    print("écrans convertis :", len(catalog), dict(kinds))
    print("écrans ignorés   :", sorted(set(names) - {e["id"] for e in catalog}))
    print("images converties:", len(sizes))


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
