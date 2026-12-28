"""Pre-scale existing artwork into missing PNGs; never overwrite mod sprites."""
from io import BytesIO
from pathlib import Path
import struct
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
SPRITES = ROOT / "sprites/blocks/units"
GAME_JAR = Path("/home/h/桌面/mindustry-linux-64-bit/jre/desktop.jar")


def save_missing(image, path, pixels):
    if path.exists():
        print(f"Preserved {path.name}")
        return
    scaled = image.resize((pixels, pixels), Image.Resampling.NEAREST)
    with path.open("xb") as output:
        scaled.save(output, format="PNG")
    print(f"Created {path.name}: {pixels}x{pixels}")


def factory_ports():
    """Unpack native 3x3 input/output layers from the installed game's atlas."""
    result = {}
    with ZipFile(GAME_JAR) as game:
        data = BytesIO(game.read("sprites/sprites.aatls"))

        def read(fmt):
            return struct.unpack(">" + fmt, data.read(struct.calcsize(">" + fmt)))[0]

        def string():
            return data.read(read("H")).decode("utf-8")

        assert data.read(6) == b"AATLS\x00", "Unsupported atlas format"
        while data.read(1):  # each atlas page starts with a marker byte
            page = string()
            data.read(8)  # dimensions, filters, wrapping
            for _ in range(read("i")):
                name = string()
                x, y, w, h = (read("h") for _ in range(4))
                offsets = tuple(read("h") for _ in range(4)) if read("?") else (0, 0, w, h)
                if read("?"):
                    data.read(8)  # splits
                if read("?"):
                    data.read(8)  # pads
                if name not in ("factory-in-3", "factory-out-3"):
                    continue
                ox, oy, ow, oh = offsets
                with Image.open(BytesIO(game.read("sprites/" + page))) as atlas:
                    layer = Image.new("RGBA", (ow, oh))
                    layer.paste(atlas.crop((x, y, x + w, y + h)), (ox, oh - h - oy))
                result[name] = layer
    assert len(result) == 2, "Missing native factory input/output artwork"
    return result


if __name__ == "__main__":
    ports = factory_ports()
    for tier, tiles in ((3, 4), (4, 5), (5, 6)):
        for suffix in ("", "-top"):
            with Image.open(SPRITES / f"t2factory{suffix}.png") as image:
                save_missing(image, SPRITES / f"t{tier}factory{suffix}.png", tiles * 32)
        for suffix in ("-in", "-out"):
            save_missing(ports[f"factory{suffix}-3"],
                         SPRITES / f"t{tier}factory{suffix}.png", tiles * 32)
