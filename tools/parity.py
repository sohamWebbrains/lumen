import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
REFERENCE = ROOT / "reference-screens"
SHOTS = ROOT / "app/src/test/screenshots/screens"
OUT = ROOT / "qa/parity"
HEIGHT = 1200
GAP = 24
SPECIAL = {
    "34-about-licenses": ["34-about.png", "34-about-end.png"],
    "35-offline-error-empty-states": ["35a-offline.png", "35b-empty-library.png", "35c-no-results.png"],
    "37-light-theme-showcase": ["light/04-home.png", "light/08-your-library.png", "light/13-now-playing.png"],
}
NO_APP_SHOT = {"00-overview", "36-android-media"}


def scaled(path):
    image = Image.open(path).convert("RGB")
    return image.resize((round(image.width * HEIGHT / image.height), HEIGHT), Image.LANCZOS)


def compose(name, reference, shots):
    images = [scaled(reference)] + [scaled(shot) for shot in shots]
    width = sum(image.width for image in images) + GAP * (len(images) + 1)
    sheet = Image.new("RGB", (width, HEIGHT + GAP * 3), "#101014")
    draw = ImageDraw.Draw(sheet)
    x = GAP
    for index, image in enumerate(images):
        draw.text((x, GAP // 2), "reference" if index == 0 else "app", fill="white")
        sheet.paste(image, (x, GAP * 2))
        x += image.width + GAP
    sheet.save(OUT / f"{name}.png")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    missing = []
    made = 0
    for reference in sorted(REFERENCE.glob("*.png")):
        name = reference.stem
        if name in NO_APP_SHOT:
            continue
        shots = [SHOTS / shot for shot in SPECIAL.get(name, [f"{name}.png"])]
        absent = [shot.name for shot in shots if not shot.exists()]
        if absent:
            missing += absent
            continue
        compose(name, reference, shots)
        made += 1
    print(f"{made} sheets in {OUT}")
    if missing:
        print("missing app screenshots:", ", ".join(missing))
        sys.exit(1)


if __name__ == "__main__":
    main()
