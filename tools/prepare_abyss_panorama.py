"""Build one continuous chasm backdrop from local rock/vent material, without tiled floor cells."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageOps
import random
import math
import json
import hashlib

root = Path(__file__).resolve().parents[1]
output = root / 'assets/textures/cryon-abyss-panorama.png'
manifest = root / 'tools/abyss-panorama-sources.json'
if output.exists() or manifest.exists():
    raise SystemExit('Refusing to overwrite an existing panorama or provenance record.')

sources = {}
def read(path):
    path = Path(path)
    sources[str(path)] = hashlib.sha256(path.read_bytes()).hexdigest()
    return Image.open(path).convert('RGBA')

rock = read(root / 'sprites/blocks/environment/cryon-dark-ice-rock3.png')
basalt = read(root / 'sprites/blocks/environment/cryon-depths/abyss-obsidian2.png')
vent = read(root / 'sprites/blocks/environment/cryon-rock-vent1.png')
hot = read(Path('/home/h/桌面/sprites/blocks/environment/magmarock1.png'))
W, H = 2048, 1024
rng = random.Random(24817)

def noise(w, h):
    image = Image.new('L', (w, h))
    image.putdata([rng.randrange(256) for _ in range(w * h)])
    return image.resize((W, H), Image.Resampling.BICUBIC)

# Whole-source material is stretched into broad geological forms, never repeated as 32px floor cells.
grain = Image.blend(noise(31, 17), noise(111, 57), .25)
grain = Image.blend(grain, rock.convert('L').resize((W, H), Image.Resampling.BICUBIC), .20)
scene = ImageOps.colorize(grain, '#101d2b', '#344e5d').convert('RGBA')
top = []; bottom = []; middle = []
for x in range(-64, W + 65, 16):
    center = H * .51 + 73 * math.sin(x * .0026) + 30 * math.sin(x * .0071 + .9)
    width = 117 + 35 * math.sin(x * .0042 + 1.2)
    top.append((x, center - width)); bottom.append((x, center + width)); middle.append((x, center))

upper = Image.new('L', (W, H))
ImageDraw.Draw(upper).polygon([(0, 0), (W, 0)] + list(reversed(top)), fill=255)
lower = Image.new('L', (W, H))
ImageDraw.Draw(lower).polygon(bottom + [(W, H), (0, H)], fill=255)
cliff_material = Image.blend(grain, basalt.convert('L').resize((W, H), Image.Resampling.BICUBIC), .32)
cliff = ImageOps.colorize(cliff_material, '#203340', '#627885').convert('RGBA')
scene.paste(cliff, (0, 0), upper)
scene.paste(cliff.transpose(Image.Transpose.FLIP_LEFT_RIGHT), (0, 0), lower)

# Connected escarpments curve across the entire image rather than forming individual rocks or tiles.
shade = Image.new('RGBA', (W, H))
pen = ImageDraw.Draw(shade)
pen.line(top, fill=(0, 7, 15, 175), width=64)
pen.line(bottom, fill=(0, 7, 15, 190), width=76)
scene.alpha_composite(shade.filter(ImageFilter.GaussianBlur(16)))
pen = ImageDraw.Draw(scene)
for band in range(5):
    up = [(x, y - band * 22 - 4 * math.sin(x * .011 + band)) for x, y in top]
    down = [(x, y + band * 25 + 6 * math.sin(x * .009 + band)) for x, y in bottom]
    pen.line(up, fill=(62 - band * 3, 83 - band * 4, 96 - band * 4, 255), width=6)
    pen.line(down, fill=(47 - band * 3, 66 - band * 3, 79 - band * 3, 255), width=7)

# One branching geothermal seam runs along the canyon floor.
fissure = [(x, y + 26 * math.sin(x * .012)) for x, y in middle]
halo = Image.new('RGBA', (W, H))
ImageDraw.Draw(halo).line(fissure, fill=(230, 104, 37, 120), width=35)
scene.alpha_composite(halo.filter(ImageFilter.GaussianBlur(26)))
thermal_mask = Image.new('L', (W, H))
ImageDraw.Draw(thermal_mask).line(fissure, fill=255, width=13)
thermal = hot.resize((W, H), Image.Resampling.BICUBIC)
thermal = Image.blend(thermal, Image.new('RGBA', (W, H), '#cf783f'), .65)
scene.paste(thermal, (0, 0), thermal_mask)

for x, size in [(510, 138), (1180, 198), (1660, 116)]:
    center = H * .51 + 73 * math.sin(x * .0026) + 30 * math.sin(x * .0071 + .9)
    y = int(center + 26 * math.sin(x * .012))
    ring = vent.resize((size, size), Image.Resampling.NEAREST)
    scene.alpha_composite(ring, (x - size // 2, y - size // 2))
    light = Image.new('RGBA', (W, H)); d = ImageDraw.Draw(light)
    r = size * .20
    d.ellipse((x-r, y-r, x+r, y+r), fill=(242, 139, 61, 165))
    scene.alpha_composite(light.filter(ImageFilter.GaussianBlur(24)))
    ImageDraw.Draw(scene).ellipse((x-r*.45, y-r*.38, x+r*.45, y+r*.38), fill='#f7b15b')

# Soft layers of cavern haze separate the continuous floor and the tall surrounding cliffs.
mist = Image.new('RGBA', (W, H)); p = ImageDraw.Draw(mist)
for x, y, rx, ry in [(430, 250, 460, 55), (1350, 690, 630, 70), (1680, 300, 470, 46)]:
    p.ellipse((x-rx, y-ry, x+rx, y+ry), fill=(97, 138, 155, 42))
scene.alpha_composite(mist.filter(ImageFilter.GaussianBlur(40)))
output.parent.mkdir(parents=True, exist_ok=True)
scene.convert('RGB').save(output)
manifest.write_text(json.dumps({
    'sources': sources,
    'output': str(output.relative_to(root)),
    'sha256': hashlib.sha256(output.read_bytes()).hexdigest(),
    'method': 'One finite 2048x1024 panorama: local Cryon rock material, continuous hand-shaped canyon contours, a geothermal seam and existing vent silhouettes. No floor-grid tiling and no AI-generated images.'
}, ensure_ascii=False, indent=2) + '\n')
