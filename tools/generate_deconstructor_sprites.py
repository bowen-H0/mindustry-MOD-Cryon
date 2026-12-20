"""Create the missing 3x3 deconstructor base and transparent frame; preserve existing art."""
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1] / "sprites/blocks/payload"
root.mkdir(parents=True, exist_ok=True)


def save_missing(image, name):
    path = root / name
    if path.exists():
        print(f"Preserved {name}")
        return
    with path.open("xb") as output:
        image.save(output, format="PNG")
    print(f"Created {name}")


base = Image.new("RGBA", (96, 96))
d = ImageDraw.Draw(base)
d.polygon([(8, 1), (87, 1), (94, 8), (94, 87), (87, 94), (8, 94), (1, 87), (1, 8)], fill="#273440", outline="#7c8d9b", width=2)
d.rectangle((9, 9, 86, 86), fill="#445565", outline="#182632", width=3)
d.rectangle((18, 18, 77, 77), fill="#1c2935", outline="#7d919e", width=2)
for x in range(23, 75, 10):
    d.line((x, 22, x, 73), fill="#304453", width=2)
for y in (24, 67):
    d.rectangle((25, y, 70, y + 4), fill="#60798a")
d.polygon([(38, 37), (49, 31), (58, 36), (53, 36), (52, 44), (46, 41), (45, 37)], fill="#dba178")
d.polygon([(59, 45), (65, 55), (60, 64), (60, 59), (51, 58), (55, 51), (59, 52)], fill="#dba178")
d.polygon([(45, 64), (34, 59), (33, 48), (37, 52), (43, 47), (46, 54), (42, 58)], fill="#dba178")
save_missing(base, "cryo-deconstructor.png")

top = Image.new("RGBA", (96, 96))
d = ImageDraw.Draw(top)
for x in (6, 78):
    d.rectangle((x, 11, x + 11, 84), fill="#7c8c98", outline="#24323f", width=2)
    for y in (21, 41, 61):
        d.polygon([(x + 2, y), (x + 9, y + 5), (x + 9, y + 12), (x + 2, y + 7)], fill="#e4b17c")
for y in (6, 78):
    d.rectangle((20, y, 75, y + 11), fill="#64788b", outline="#253744", width=2)
    d.rectangle((34, y + 4, 61, y + 7), fill="#94d1dc")
for x in (8, 81):
    for y in (8, 81):
        d.rectangle((x, y, x + 5, y + 5), fill="#c0ccd2")
save_missing(top, "cryo-deconstructor-top.png")
