"""Derive missing floor assets from local sprites; never repaint or replace an existing asset."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import hashlib
import json
import math
import random

root = Path(__file__).resolve().parents[1]
local = Path('/home/h/桌面/sprites/blocks/environment')
floor = root / 'sprites/blocks/environment/blast-marking-floor.png'
chasm = root / 'sprites/blocks/environment/geothermal-chasm.png'
landscape = root / 'assets/textures/cryon-geothermal-depths.png'
manifest = root / 'tools/chasm-and-blast-floor-sources.json'
for destination in (floor, chasm, landscape, manifest):
    if destination.exists():
        raise SystemExit(f'Refusing to overwrite existing asset: {destination}')

sources = {}
def source(path):
    path = Path(path)
    sources[str(path)] = hashlib.sha256(path.read_bytes()).hexdigest()
    return Image.open(path).convert('RGBA')

# Preserve every neutral metal pixel and the original wide stripe geometry.
marking = source(local / 'metal-floor-5.png')
for y in range(marking.height):
    for x in range(marking.width):
        r, g, b, a = marking.getpixel((x, y))
        if a and r > g + 15 and g > b + 10:
            light = (r + g + b) / 3 / 125
            marking.putpixel((x, y), (min(255, round(211 * light)), min(255, round(66 * light)), min(255, round(57 * light)), a))

ice = [source(root / f'sprites/blocks/environment/cryon-dark-ice-rock{i}.png') for i in range(1, 4)]
basalt = [source(root / f'sprites/blocks/environment/cryon-depths/abyss-pillow-basalt{i}.png') for i in range(1, 4)]
obsidian = [source(root / f'sprites/blocks/environment/cryon-depths/abyss-obsidian{i}.png') for i in range(1, 4)]
hot = [source(local / f'hotrock{i}.png') for i in range(1, 4)]
magma = [source(local / f'magmarock{i}.png') for i in range(1, 4)]
walls = [source(root / f'sprites/blocks/environment/cryon-depths/abyss-basalt-wall{i}.png') for i in range(1, 3)]
vent = source(root / 'sprites/blocks/environment/cryon-rock-vent1.png')

rng = random.Random(39812)
scene = Image.new('RGBA', (512, 512), '#273441')
tau = math.tau
for ty in range(16):
    for tx in range(16):
        nx, ny = tx / 16, ty / 16
        heat = math.sin(nx * tau * 2 + .8 * math.sin(ny * tau)) * .56 + math.cos(ny * tau * 3 - nx * tau) * .44
        ridge = math.sin(nx * tau + .9 * math.cos(ny * tau * 2))
        pool = magma if heat > .83 else hot if heat > .64 else obsidian if ridge > .42 else basalt if ridge > -.4 else ice
        tile = rng.choice(pool)
        scene.alpha_composite(tile, (tx * 32, ty * 32))

# Build clusters from actual rock wall silhouettes, with soft shadows beneath them.
for _ in range(28):
    px, py = rng.randrange(16, 465), rng.randrange(16, 465)
    rock = rng.choice(walls)
    shadow = Image.new('RGBA', scene.size)
    ImageDraw.Draw(shadow).ellipse((px - 2, py + 16, px + 36, py + 37), fill=(0, 0, 0, 120))
    scene.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(3)))
    scene.alpha_composite(rock, (px, py))

# Existing Cryon vent rings surround small warm geothermal throats.
for px, py in [(76, 104), (315, 74), (416, 275), (184, 335), (345, 436)]:
    scene.alpha_composite(vent, (px - vent.width // 2, py - vent.height // 2))
    glow = Image.new('RGBA', scene.size)
    ImageDraw.Draw(glow).ellipse((px - 21, py - 21, px + 21, py + 21), fill=(245, 119, 42, 95))
    scene.alpha_composite(glow.filter(ImageFilter.GaussianBlur(9)))
    pen = ImageDraw.Draw(scene)
    pen.ellipse((px - 12, py - 10, px + 12, py + 10), fill='#6a3928')
    pen.ellipse((px - 7, py - 6, px + 7, py + 6), fill='#efa34e')

scene = scene.convert('RGB')
icon = scene.crop((128, 272, 256, 400)).resize((32, 32), Image.Resampling.NEAREST)
for destination in (floor, chasm, landscape):
    destination.parent.mkdir(parents=True, exist_ok=True)
marking.save(floor)
icon.save(chasm)
scene.save(landscape)
manifest.write_text(json.dumps({
    'sources': sources,
    'outputs': {str(p.relative_to(root)): hashlib.sha256(p.read_bytes()).hexdigest() for p in (floor, chasm, landscape)},
    'method': 'Local sprite derivatives only: recolored original metal stripes; assembled Cryon rock, native magma and vent sprites into a geothermal backdrop. Source files unchanged.'
}, ensure_ascii=False, indent=2) + '\n')
