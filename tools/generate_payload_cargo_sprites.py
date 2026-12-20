"""Create only missing sprites for the payload cargo platforms and Harrier."""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "sprites"


def save_missing(image, relative):
    path = ROOT / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    if path.exists():
        print(f"Preserved {relative}")
        return
    with path.open("xb") as output:
        image.save(output, format="PNG")
    print(f"Created {relative}")


for loading in (True, False):
    image = Image.new("RGBA", (96, 96))
    d = ImageDraw.Draw(image)
    d.polygon([(8, 1), (87, 1), (94, 8), (94, 87), (87, 94), (8, 94), (1, 87), (1, 8)], fill="#252b38")
    d.rectangle((6, 6, 89, 89), fill="#596777", outline="#8998a6", width=2)
    d.rectangle((15, 15, 80, 80), fill="#303d4b", outline="#202734", width=3)
    d.rectangle((23, 23, 72, 72), fill="#202a38", outline="#677887", width=2)
    for x in (10, 81):
        for y in (10, 81):
            d.rectangle((x, y, x + 4, y + 4), fill="#c0c9cf")
    accent = "#8bd9e8" if loading else "#e5bd72"
    for x in (18, 72):
        d.rectangle((x, 29, x + 5, 66), fill="#8d9ca5")
        d.rectangle((x + 1, 38, x + 4, 57), fill=accent)
    if loading:
        for y in (10, 80):
            d.rectangle((33, y, 62, y + 5), fill=accent)
        d.rectangle((34, 34, 61, 61), outline="#8294a1", width=2)
        d.line((37, 47, 58, 47), fill=accent, width=3)
        d.line((47, 37, 47, 58), fill=accent, width=3)
    else:
        d.polygon([(34, 40), (48, 40), (48, 32), (64, 48), (48, 64), (48, 55), (34, 55)], fill=accent)
        d.rectangle((81, 30, 94, 65), fill="#253341")
        for y in (34, 44, 54):
            d.line((83, y, 92, y + 7), fill="#8a9caa", width=2)
    name = "cargo-payload-loader" if loading else "cargo-payload-unload-point"
    save_missing(image, Path("blocks/distribution") / (name + ".png"))

image = Image.new("RGBA", (48, 48))
d = ImageDraw.Draw(image)
for x in (4, 32):
    d.polygon([(x, 13), (x + 11, 9), (x + 11, 36), (x + 7, 40), (x, 34)], fill="#29313f", outline="#748a99", width=2)
    d.rectangle((x + 3, 15, x + 8, 26), fill="#b5c5ce")
    d.rectangle((x + 3, 29, x + 8, 34), fill="#79cfe1")
d.polygon([(14, 20), (22, 5), (26, 5), (34, 20), (31, 37), (17, 37)], fill="#465566", outline="#a4b7c2", width=2)
d.polygon([(21, 13), (26, 13), (28, 23), (19, 23)], fill="#9edfe8")
d.rectangle((20, 27, 27, 35), fill="#242f3c")
d.line((16, 34, 13, 42), fill="#adbfc7", width=3)
d.line((31, 34, 34, 42), fill="#adbfc7", width=3)
save_missing(image, Path("units/harrier.png"))

image = Image.new("RGBA", (96, 96))
d = ImageDraw.Draw(image)
d.polygon([(10, 2), (85, 2), (93, 10), (93, 85), (85, 93), (10, 93), (2, 85), (2, 10)], fill="#293340", outline="#899ba9", width=2)
d.rectangle((12, 12, 83, 83), fill="#475766", outline="#192532", width=3)
d.rectangle((22, 22, 73, 73), fill="#253544", outline="#8cabb9", width=2)
d.ellipse((29, 29, 66, 66), fill="#1c2b3a", outline="#88d9ef", width=3)
d.rectangle((39, 39, 56, 56), fill="#b8ecf4", outline="#559fb7", width=2)
for x, y in ((8, 36), (76, 36)):
    d.rectangle((x, y, x + 11, y + 23), fill="#1d2b3a", outline="#9bb2c2", width=2)
    d.rectangle((x + 4, y + 4, x + 7, y + 19), fill="#8bdfee")
for x, y in ((36, 8), (36, 76)):
    d.rectangle((x, y, x + 23, y + 11), fill="#1d2b3a", outline="#9bb2c2", width=2)
    d.rectangle((x + 4, y + 4, x + 19, y + 7), fill="#8bdfee")
save_missing(image, Path("blocks/distribution/payload-node.png"))
