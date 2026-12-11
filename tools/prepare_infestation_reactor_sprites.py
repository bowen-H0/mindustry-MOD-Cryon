"""Create only missing golden reactor layers from local vanilla artwork; never replace artwork."""
from pathlib import Path
from PIL import Image, ImageDraw
import hashlib, json

root = Path(__file__).resolve().parents[1]
source = Path('/home/h/桌面/sprites/blocks/power')
output = root / 'sprites/blocks/power/aravis'
manifest = root / 'tools/infestation-reactor-sprite-sources.json'
suffixes = ['', '-bottom', '-center', '-middle', '-glow', '-heat', '-top1', '-top2']
plans = [(source / f'neoplasia-reactor{s}.png', output / f'infestation-reactor{s}.png') for s in suffixes]
if manifest.exists() or any(dest.exists() for _, dest in plans):
    raise SystemExit('Refusing to overwrite existing artwork or provenance.')
if not all(src.exists() for src, _ in plans):
    raise SystemExit('Missing local source artwork.')
output.mkdir(parents=True, exist_ok=True)
records = []
for src, dest in plans:
    image = Image.open(src).convert('RGBA')
    pixels = []
    for r, g, b, a in image.getdata():
        if r > g * 1.18 and r > b * 1.12:
            pixels.append((min(246, int(r * .95) + 20), min(217, int(r * .75) + 15), min(142, int(r * .4) + 10), a))
        else:
            pixels.append((r, g, b, a))
    image.putdata(pixels)
    if dest.stem == 'infestation-reactor':
        draw = ImageDraw.Draw(image)
        w, h = image.size
        for x, y in [(12, 12), (w-30, h-18)]:
            draw.rectangle((x, y, x+18, y+5), fill='#f6d98e')
    image.save(dest)
    records.append({'source': str(src), 'source_sha256': hashlib.sha256(src.read_bytes()).hexdigest(),
                    'output': str(dest.relative_to(root)), 'output_sha256': hashlib.sha256(dest.read_bytes()).hexdigest()})
manifest.write_text(json.dumps({'method': 'Local neoplasia reactor layers with golden repaint and 6px markings; no AI generation.', 'sprites': records}, indent=2)+'\n')
print('Created eight missing layers. Source artwork unchanged.')
