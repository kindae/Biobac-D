#!/usr/bin/env python3
"""Dessine le logo de BiologieBac et génère toutes les icônes de l'application.

Usage : python3 tools/make_icon.py            (depuis la racine du projet)

Le dessin (une hélice d'ADN qui s'élève d'un livre ouvert, avec une jeune
pousse) est tracé par ce script, puis les écritures d'origine
(tools/logo_text.png) sont placées dessous : modifiez les couleurs ou les formes ici,
relancez-le, et toutes les tailles sont régénérées, y compris l'icône
512 x 512 demandée par Google Play (docs/play-store-icon.png).
"""
import math
import os

from PIL import Image, ImageDraw

SS = 4                     # suréchantillonnage pour des bords lisses
SIZE = 1024
INK = (38, 50, 56)         # contour
GREEN = (124, 179, 66)
DARK_GREEN = (85, 139, 47)
BLUE = (41, 182, 246)
ORANGE = (255, 183, 77)
RED = (239, 108, 96)
PAGE = (255, 253, 244)
COVER = (0, 137, 123)


def draw_art():
    """Retourne le dessin sur fond transparent, 1024 x 1024."""
    n = SIZE * SS
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    s = lambda v: int(v * SS)
    line = s(18)

    def poly(points, fill):
        pts = [(s(x), s(y)) for x, y in points]
        d.polygon(pts, fill=fill)
        d.line(pts + [pts[0]], fill=INK, width=line, joint="curve")

    # --- Livre ouvert ------------------------------------------------------
    cx, top, bottom = 512, 690, 860
    poly([(150, top + 40), (cx, top + 95), (874, top + 40), (874, bottom + 30), (cx, bottom + 85), (150, bottom + 30)], COVER)
    poly([(185, top), (cx, top + 60), (cx, bottom + 50), (185, bottom - 10)], PAGE)
    poly([(839, top), (cx, top + 60), (cx, bottom + 50), (839, bottom - 10)], PAGE)
    for i in range(3):   # lignes de texte
        y = top + 55 + i * 42
        d.line([(s(240), s(y)), (s(455), s(y + 36))], fill=(176, 190, 197), width=s(12))
        d.line([(s(784), s(y)), (s(569), s(y + 36))], fill=(176, 190, 197), width=s(12))
    # marque-page
    poly([(650, top + 30), (720, top + 18), (720, top + 150), (685, top + 118), (650, top + 162)], RED)

    # --- Hélice d'ADN ------------------------------------------------------
    y0, y1, amp, turns = 170, 735, 105, 1.5
    steps = 240

    def strand(phase):
        return [(cx + amp * math.sin(2 * math.pi * turns * t / steps + phase), y0 + (y1 - y0) * t / steps)
                for t in range(steps + 1)]

    a, b = strand(0), strand(math.pi)
    colors = [ORANGE, RED, BLUE, GREEN]
    for k, t in enumerate(range(12, steps - 6, 19)):   # barreaux
        (xa, ya), (xb, yb) = a[t], b[t]
        if abs(xa - xb) < 40:
            continue
        mid = ((xa + xb) / 2, ya)
        d.line([(s(xa), s(ya)), (s(mid[0]), s(mid[1]))], fill=colors[k % 4], width=s(20))
        d.line([(s(mid[0]), s(mid[1])), (s(xb), s(yb))], fill=colors[(k + 2) % 4], width=s(20))

    def tube(points, color):
        pts = [(s(x), s(y)) for x, y in points]
        for width, fill in ((s(50), INK), (s(26), color)):
            d.line(pts, fill=fill, width=width, joint="curve")
            r = width // 2
            for x, y in (pts[0], pts[-1]):
                d.ellipse([x - r, y - r, x + r, y + r], fill=fill)

    # le brin du fond d'abord, par demi-tours, pour un effet d'entrelacement
    half = int(steps / (turns * 2))
    for i in range(0, steps, half):
        seg = slice(i, min(i + half + 1, steps + 1))
        front, back = (a, b) if (i // half) % 2 == 0 else (b, a)
        tube(back[seg], BLUE if back is b else GREEN)
        tube(front[seg], GREEN if front is a else BLUE)

    # --- Jeune pousse ------------------------------------------------------
    def leaf(base, tip, bulge, fill):
        (bx, by), (tx, ty) = base, tip
        mx, my = (bx + tx) / 2, (by + ty) / 2
        nx, ny = -(ty - by), (tx - bx)
        length = math.hypot(nx, ny)
        nx, ny = nx / length * bulge, ny / length * bulge
        pts = []
        for sign in (1, -1):
            for i in range(21):
                t = i / 20 if sign == 1 else 1 - i / 20
                px = (1 - t) ** 2 * bx + 2 * (1 - t) * t * (mx + sign * nx) + t ** 2 * tx
                py = (1 - t) ** 2 * by + 2 * (1 - t) * t * (my + sign * ny) + t ** 2 * ty
                pts.append((px, py))
        poly(pts, fill)
        d.line([(s(bx), s(by)), (s((bx + tx * 2) / 3), s((by + ty * 2) / 3))], fill=INK, width=s(10))

    d.line([(s(270), s(700)), (s(262), s(560))], fill=INK, width=s(18))
    leaf((262, 575), (140, 430), 70, GREEN)
    leaf((262, 560), (360, 405), 62, DARK_GREEN)

    return img.resize((SIZE, SIZE), Image.LANCZOS)


def with_text(art):
    """Ajoute sous le dessin les écritures d'origine (« BiologieBac », « Terminal D »).

    Elles proviennent du logo d'origine et sont conservées telles quelles dans
    tools/logo_text.png ; remplacez ce fichier pour changer le texte.
    """
    text = Image.open(os.path.join(os.path.dirname(__file__), "logo_text.png")).convert("RGBA")
    drawing = art.crop(art.getbbox())
    drawing.thumbnail((SIZE, int(SIZE * 0.60)), Image.LANCZOS)
    width = int(SIZE * 0.86)
    text = text.resize((width, int(text.height * width / text.width)), Image.LANCZOS)
    gap = int(SIZE * 0.05)
    out = Image.new("RGBA", (SIZE, drawing.height + gap + text.height), (0, 0, 0, 0))
    out.alpha_composite(drawing, ((SIZE - drawing.width) // 2, 0))
    out.alpha_composite(text, ((SIZE - width) // 2, drawing.height + gap))
    return out


def canvas(art, size, fraction, background=(255, 255, 255, 255)):
    """Place le dessin, réduit à `fraction` de la toile, au centre d'un carré."""
    out = Image.new("RGBA", (size, size), background)
    box = art.getbbox()
    piece = art.crop(box)
    piece.thumbnail((int(size * fraction), int(size * fraction)), Image.LANCZOS)
    out.alpha_composite(piece, ((size - piece.width) // 2, (size - piece.height) // 2))
    return out


def masked(image, shape):
    size = image.width
    mask = Image.new("L", (size * 4, size * 4), 0)
    draw = ImageDraw.Draw(mask)
    if shape == "round":
        draw.ellipse((4, 4, size * 4 - 4, size * 4 - 4), fill=255)
    else:
        draw.rounded_rectangle((4, 4, size * 4 - 4, size * 4 - 4), radius=size * 4 // 5, fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(image, (0, 0), mask.resize((size, size), Image.LANCZOS))
    return out


def main():
    res = "app/src/main/res"
    art = with_text(draw_art())
    os.makedirs(f"{res}/drawable-nodpi", exist_ok=True)
    os.makedirs("docs", exist_ok=True)
    # Icône adaptative : le dessin tient dans la zone de sécurité centrale (66 %).
    canvas(art, 432, 0.58).save(f"{res}/drawable-nodpi/ic_launcher_foreground.png", optimize=True)
    canvas(art, 576, 0.44).save(f"{res}/drawable-nodpi/splash_icon.png", optimize=True)
    for density, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        os.makedirs(f"{res}/mipmap-{density}", exist_ok=True)
        masked(canvas(art, size, 0.80), "square").save(f"{res}/mipmap-{density}/ic_launcher.png", optimize=True)
        masked(canvas(art, size, 0.66), "round").save(f"{res}/mipmap-{density}/ic_launcher_round.png", optimize=True)
    canvas(art, 512, 0.80).convert("RGB").save("docs/play-store-icon.png", optimize=True)
    print("icônes générées")


if __name__ == "__main__":
    main()
