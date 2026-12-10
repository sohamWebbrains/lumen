import math
import random
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

S = 1280
OUT = 640


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def background(deep, mid):
    y, x = np.mgrid[0:S, 0:S].astype(np.float32) / S
    t = np.clip((x * 0.6 + y * 0.4), 0, 1)[..., None]
    a = np.array(rgb(deep), np.float32)
    b = np.array(rgb(mid), np.float32) * 0.35 + a * 0.65
    img = a * (1 - t) + b * t
    d = np.sqrt((x - 0.5) ** 2 + (y - 0.5) ** 2)[..., None]
    img = img * (1 - np.clip(d - 0.25, 0, 1) * 0.9)
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).convert("RGBA")


def gradient_layer(mask, c1, c2, angle=90.0, alpha=1.0):
    y, x = np.mgrid[0:S, 0:S].astype(np.float32) / S
    r = math.radians(angle)
    t = np.clip((x - 0.5) * math.cos(r) + (y - 0.5) * math.sin(r) + 0.5, 0, 1)[..., None]
    a = np.array(rgb(c1), np.float32)
    b = np.array(rgb(c2), np.float32)
    col = a * (1 - t) + b * t
    m = np.asarray(mask, np.float32)[..., None] / 255.0 * alpha
    rgba = np.concatenate([col, m * 255], axis=2)
    return Image.fromarray(np.clip(rgba, 0, 255).astype(np.uint8), "RGBA")


def radial_layer(mask, inner, outer, cx, cy, radius, alpha=1.0):
    y, x = np.mgrid[0:S, 0:S].astype(np.float32)
    t = np.clip(np.sqrt((x - cx) ** 2 + (y - cy) ** 2) / radius, 0, 1)[..., None]
    a = np.array(rgb(inner), np.float32)
    b = np.array(rgb(outer), np.float32)
    col = a * (1 - t) + b * t
    m = np.asarray(mask, np.float32)[..., None] / 255.0 * alpha
    rgba = np.concatenate([col, m * 255], axis=2)
    return Image.fromarray(np.clip(rgba, 0, 255).astype(np.uint8), "RGBA")


def new_mask():
    return Image.new("L", (S, S), 0)


def glow(img, color, mask, radius=40, strength=0.8):
    blurred = mask.filter(ImageFilter.GaussianBlur(radius))
    layer = Image.new("RGBA", (S, S), rgb(color) + (0,))
    layer.putalpha(blurred.point(lambda v: int(v * strength)))
    return Image.alpha_composite(img, layer)


def lofi():
    img = background("#12052A", "#5B2BB0")
    cx, cy, R, r = S * 0.52, S * 0.5, S * 0.26, S * 0.2
    m_all = new_mask()
    rings = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(rings)
    n = 90
    for i in range(n):
        th = 2 * math.pi * i / n
        px = cx + R * math.cos(th)
        py = cy + R * math.sin(th) * 0.92
        k = (math.sin(th - 0.8) + 1) / 2
        c1, c2 = np.array(rgb("#B78CFF")), np.array(rgb("#5EE6FF"))
        col = tuple(int(v) for v in c1 * (1 - k) + c2 * k)
        rr = r * (0.85 + 0.15 * math.cos(th))
        d.ellipse([px - rr, py - rr * 0.98, px + rr, py + rr * 0.98], outline=col + (120,), width=5)
        ImageDraw.Draw(m_all).ellipse([px - rr, py - rr, px + rr, py + rr], outline=255, width=10)
    img = glow(img, "#8B6CFF", m_all, 50, 0.55)
    img = Image.alpha_composite(img, rings)
    hole = new_mask()
    ImageDraw.Draw(hole).ellipse([cx - R * 0.45, cy - R * 0.42, cx + R * 0.45, cy + R * 0.42], fill=255)
    hole = hole.filter(ImageFilter.GaussianBlur(28))
    img = Image.alpha_composite(img, radial_layer(hole, "#05010F", "#1A0835", cx, cy, R * 0.5, 0.95))
    return img


def electronic():
    img = background("#02080F", "#0E6C8A")
    rnd = random.Random(3)
    for i in range(7):
        base_x = S * (0.18 + i * 0.11)
        h = S * (0.45 + 0.07 * i)
        w = S * 0.13
        m = new_mask()
        pts = []
        for s in range(41):
            t = s / 40
            x = base_x + w * math.sin(t * math.pi) * 0.9 + t * S * 0.05
            y = S * 0.98 - h * t
            pts.append((x, y))
        for s in range(40, -1, -1):
            t = s / 40
            x = base_x + t * S * 0.05 - w * 0.15
            y = S * 0.98 - h * t
            pts.append((x, y))
        ImageDraw.Draw(m).polygon(pts, fill=255)
        m = m.filter(ImageFilter.GaussianBlur(2))
        img = glow(img, "#2FE0FF", m, 30, 0.25)
        img = Image.alpha_composite(img, gradient_layer(m, "#0A3D66", "#5EF0FF", -80 + rnd.uniform(-10, 10), 0.55))
        edge = new_mask()
        ImageDraw.Draw(edge).line(pts[:41], fill=255, width=4)
        img = Image.alpha_composite(img, gradient_layer(edge, "#9FF6FF", "#FFFFFF", -90, 0.8))
    return img


def ambient():
    img = background("#03161A", "#1E8C96")
    for i in range(5):
        cx = S * (0.36 + i * 0.07)
        cy = S * (0.74 - i * 0.12)
        rx, ry = S * 0.27, S * 0.1
        m = new_mask()
        ImageDraw.Draw(m).ellipse([cx - rx, cy - ry, cx + rx, cy + ry], fill=255)
        m = m.filter(ImageFilter.GaussianBlur(3))
        sh = new_mask()
        ImageDraw.Draw(sh).ellipse([cx - rx, cy - ry + 26, cx + rx, cy + ry + 26], fill=200)
        sh = sh.filter(ImageFilter.GaussianBlur(24))
        img = Image.alpha_composite(img, gradient_layer(sh, "#000000", "#000000", 90, 0.5))
        img = Image.alpha_composite(img, radial_layer(m, "#C8FFF6", "#0E5F66", cx - rx * 0.3, cy - ry * 0.6, rx * 1.2, 0.92))
        rim = new_mask()
        ImageDraw.Draw(rim).ellipse([cx - rx, cy - ry, cx + rx, cy + ry], outline=255, width=5)
        img = Image.alpha_composite(img, gradient_layer(rim, "#E6FFFB", "#3FB8B8", 90, 0.6))
    return img


def indie():
    img = background("#1A0408", "#B0283A")
    px, py = S * 0.18, S * 1.02
    n = 14
    for i in range(n):
        a0 = math.radians(-92 + i * 6.4)
        a1 = math.radians(-92 + (i + 1) * 6.4)
        L = S * 0.92
        m = new_mask()
        ImageDraw.Draw(m).polygon([(px, py), (px + L * math.cos(a0), py + L * math.sin(a0)),
                                   (px + L * math.cos(a1), py + L * math.sin(a1))], fill=255)
        light = i % 2 == 0
        c1, c2 = ("#FF8A8A", "#C21F32") if light else ("#A0101F", "#4A040C")
        img = Image.alpha_composite(img, gradient_layer(m, c1, c2, math.degrees((a0 + a1) / 2) + 90, 0.96))
    return img


def jazz():
    img = background("#1E0A02", "#C2540E")
    for i in range(7):
        m = new_mask()
        base = S * (0.35 + i * 0.1)
        amp = S * (0.06 + 0.01 * i)
        ph = i * 0.9
        pts = [(x, base + amp * math.sin(x / S * 2 * math.pi * 1.1 + ph) + amp * 0.4 * math.sin(x / S * 9 + ph))
               for x in range(0, S + 1, 8)]
        ImageDraw.Draw(m).polygon(pts + [(S, S), (0, S)], fill=255)
        img = Image.alpha_composite(img, gradient_layer(m, "#FFB45C", "#5A1C03", 90, 0.85))
        crest = new_mask()
        ImageDraw.Draw(crest).line(pts, fill=255, width=6)
        crest = crest.filter(ImageFilter.GaussianBlur(3))
        img = Image.alpha_composite(img, gradient_layer(crest, "#FFE1A8", "#FF9A3C", 0, 0.7))
    return img


def acoustic():
    img = background("#121206", "#6E6A2A")
    d = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    dr = ImageDraw.Draw(d)
    gold = rgb("#E0C070") + (200,)
    for i, (cx, cy, rad) in enumerate([(0.62, 0.42, 0.32), (0.72, 0.6, 0.22), (0.55, 0.7, 0.16)]):
        dr.arc([S * (cx - rad), S * (cy - rad), S * (cx + rad), S * (cy + rad)], 200 + i * 20, 330 + i * 10, fill=gold, width=5)
    img = Image.alpha_composite(img, d)
    for cx, cy, rad in [(0.34, 0.56, 0.17), (0.86, 0.76, 0.05), (0.66, 0.86, 0.04), (0.8, 0.3, 0.035)]:
        m = new_mask()
        ImageDraw.Draw(m).ellipse([S * (cx - rad), S * (cy - rad), S * (cx + rad), S * (cy + rad)], fill=255)
        m = m.filter(ImageFilter.GaussianBlur(2))
        sh = m.filter(ImageFilter.GaussianBlur(30))
        img = Image.alpha_composite(img, gradient_layer(sh, "#000000", "#000000", 90, 0.4))
        img = Image.alpha_composite(img, radial_layer(m, "#F4F0C8", "#4E4A1E", S * (cx - rad * 0.4), S * (cy - rad * 0.45), S * rad * 1.6))
    return img


def chill():
    img = background("#1E0A2A", "#C2508A")
    sun = new_mask()
    cx, cy, rad = S * 0.5, S * 0.46, S * 0.27
    ImageDraw.Draw(sun).ellipse([cx - rad, cy - rad, cx + rad, cy + rad], fill=255)
    img = glow(img, "#FF9A5C", sun, 70, 0.6)
    img = Image.alpha_composite(img, gradient_layer(sun, "#FFC27A", "#FF6A3C", 90))
    for i in range(3):
        m = new_mask()
        off = S * (0.5 + i * 0.1)
        ImageDraw.Draw(m).rounded_rectangle([S * (0.05 + i * 0.12), off, S * (1.2 - i * 0.05), S * 1.2], radius=int(S * 0.3), fill=255)
        img = Image.alpha_composite(img, gradient_layer(m, "#E8A0FF", "#6A3AA8", 60, 0.38))
        rim = new_mask()
        ImageDraw.Draw(rim).rounded_rectangle([S * (0.05 + i * 0.12), off, S * (1.2 - i * 0.05), S * 1.2],
                                              radius=int(S * 0.3), outline=255, width=4)
        img = Image.alpha_composite(img, gradient_layer(rim, "#FFE6FF", "#FFFFFF", 0, 0.5))
    return img


def cinematic():
    img = background("#020A2A", "#1E4FD9")
    cx = S * 0.52
    for top in (True, False):
        m = new_mask()
        if top:
            pts = [(cx - S * 0.3, S * 0.12), (cx + S * 0.3, S * 0.12), (cx + S * 0.02, S * 0.5), (cx - S * 0.02, S * 0.5)]
        else:
            pts = [(cx - S * 0.02, S * 0.5), (cx + S * 0.02, S * 0.5), (cx + S * 0.3, S * 0.88), (cx - S * 0.3, S * 0.88)]
        ImageDraw.Draw(m).polygon(pts, fill=255)
        m = m.filter(ImageFilter.GaussianBlur(3))
        img = glow(img, "#3F7BFF", m, 45, 0.45)
        img = Image.alpha_composite(img, gradient_layer(m, "#0A1E8A", "#6FB0FF", 0, 0.92))
        hl = new_mask()
        ImageDraw.Draw(hl).line([pts[0], pts[3]] if top else [pts[0], pts[3]], fill=255, width=8)
        img = Image.alpha_composite(img, gradient_layer(hl.filter(ImageFilter.GaussianBlur(4)), "#CFE4FF", "#FFFFFF", 90, 0.7))
    for y in (S * 0.12, S * 0.88):
        m = new_mask()
        ImageDraw.Draw(m).ellipse([cx - S * 0.3, y - S * 0.04, cx + S * 0.3, y + S * 0.04], fill=255)
        img = Image.alpha_composite(img, gradient_layer(m, "#9CC8FF", "#2A5AD9", 90, 0.85))
    return img


def hiphop():
    img = background("#22051A", "#C2307A")
    rnd = random.Random(7)
    cx, cy = S * 0.52, S * 0.5
    for i in range(46):
        a = rnd.uniform(0, 2 * math.pi)
        dist = rnd.uniform(0, S * 0.3)
        ox, oy = cx + dist * math.cos(a), cy + dist * math.sin(a)
        size = rnd.uniform(S * 0.08, S * 0.2)
        pts = [(ox + size * math.cos(a + rnd.uniform(0, 2 * math.pi)), oy + size * math.sin(a + rnd.uniform(0, 2 * math.pi))) for _ in range(3)]
        m = new_mask()
        ImageDraw.Draw(m).polygon(pts, fill=255)
        c = rnd.choice([("#FFB3E0", "#C21F6E"), ("#FF6FB0", "#5A0838"), ("#FFE0F2", "#E04A9A")])
        img = Image.alpha_composite(img, gradient_layer(m, c[0], c[1], rnd.uniform(0, 360), rnd.uniform(0.3, 0.65)))
    return img


def house():
    img = background("#06061E", "#4F45E0")
    heights = [0.3, 0.52, 0.7, 0.44, 0.82, 0.6, 0.38, 0.66]
    w = S / (len(heights) * 1.6)
    for i, h in enumerate(heights):
        x0 = S * 0.12 + i * w * 1.6
        m = new_mask()
        ImageDraw.Draw(m).rounded_rectangle([x0, S * (0.92 - h), x0 + w, S * 0.92], radius=int(w / 2), fill=255)
        img = glow(img, "#7A6CFF", m, 40, 0.5)
        img = Image.alpha_composite(img, gradient_layer(m, "#C8D0FF", "#4F45E0", 90, 0.92))
    return img


def rnb():
    img = background("#200612", "#D9506E")
    for i in range(6):
        m = new_mask()
        base = S * (0.25 + i * 0.11)
        pts_top = [(x, base + S * 0.09 * math.sin(x / S * 5 + i * 0.7)) for x in range(-20, S + 21, 8)]
        pts_bot = [(x, y + S * (0.05 + 0.02 * math.sin(x / S * 3 + i))) for x, y in reversed(pts_top)]
        ImageDraw.Draw(m).polygon(pts_top + pts_bot, fill=255)
        m = m.filter(ImageFilter.GaussianBlur(4))
        img = Image.alpha_composite(img, gradient_layer(m, "#FFD0DA", "#8A1430", 20 + i * 12, 0.62))
    return img


def world():
    img = background("#0A1606", "#5E8A22")
    for cx, cy, rad, col in [(0.38, 0.42, 0.22, ("#F1E08A", "#8AA82A")), (0.62, 0.42, 0.22, ("#C8F08A", "#3E7A1E")),
                             (0.5, 0.62, 0.22, ("#FFE0A0", "#B0782A"))]:
        m = new_mask()
        ImageDraw.Draw(m).ellipse([S * (cx - rad), S * (cy - rad), S * (cx + rad), S * (cy + rad)], outline=255, width=int(S * 0.035))
        m = m.filter(ImageFilter.GaussianBlur(2))
        img = glow(img, col[0], m, 30, 0.35)
        img = Image.alpha_composite(img, gradient_layer(m, col[0], col[1], 45))
    return img


GENRES = {
    "lofi": lofi, "electronic": electronic, "ambient": ambient, "indie": indie, "jazz": jazz, "acoustic": acoustic,
    "chill": chill, "cinematic": cinematic, "hiphop": hiphop, "house": house, "rnb": rnb, "world": world,
}

if __name__ == "__main__":
    out_dir = sys.argv[1]
    for name, fn in GENRES.items():
        image = fn().convert("RGB").resize((OUT, OUT), Image.LANCZOS)
        image.save(f"{out_dir}/genre_{name}.webp", "WEBP", quality=80, method=6)
        print(name)
