"""Create only a missing valve sprite from the user's local vanilla sprite collection."""
from pathlib import Path
from PIL import Image, ImageDraw
import hashlib
import json

root = Path(__file__).resolve().parents[1]
source = Path('/home/h/桌面/sprites/blocks/liquid/liquid-router.png')
target = root / 'sprites/blocks/RBMK/pressure-relief-valve.png'
manifest = root / 'tools/pressure-relief-valve-sprite-sources.json'
if target.exists() or manifest.exists():
    raise SystemExit('Refusing to overwrite an existing sprite or provenance file.')

image = Image.open(source).convert('RGBA')
if image.size != (32, 32):
    raise SystemExit('Expected a 32 px source sprite.')
draw = ImageDraw.Draw(image)
# Retain the housing; add a broad exhaust throat and a six-pixel valve handle.
draw.rectangle((10, 0, 21, 12), fill='#454b59')
draw.rectangle((13, 0, 18, 12), fill='#b8c8d8')
draw.rectangle((8, 12, 23, 23), fill='#373e4c')
draw.rectangle((6, 13, 25, 18), fill='#e9ad64')
draw.rectangle((13, 8, 18, 25), fill='#e9ad64')
draw.rectangle((13, 13, 18, 18), fill='#ffe1a8')
target.parent.mkdir(parents=True, exist_ok=True)
image.save(target)
manifest.write_text(json.dumps({
    'source': str(source),
    'source_sha256': hashlib.sha256(source.read_bytes()).hexdigest(),
    'output': str(target.relative_to(root)),
    'output_sha256': hashlib.sha256(target.read_bytes()).hexdigest(),
    'method': 'Local sprite derivative: preserved router housing with six-pixel valve handle and exhaust.'
}, ensure_ascii=False, indent=2) + '\n')
