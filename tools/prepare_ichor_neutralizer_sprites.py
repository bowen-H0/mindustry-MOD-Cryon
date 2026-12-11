"""Derive only missing neutralizer sprites from local artwork, preserving every source."""
from pathlib import Path
from PIL import Image, ImageDraw
import hashlib, json

root=Path(__file__).resolve().parents[1]
source=Path('/home/h/桌面/sprites')
manifest=root/'tools/ichor-neutralizer-sprite-sources.json'
plans=[(source/f'blocks/production/separator{s}.png',root/f'sprites/blocks/production/aravis/ichor-neutralizer{s}.png') for s in ['', '-bottom', '-spinner']]
if manifest.exists() or any(dst.exists() for _,dst in plans):raise SystemExit('Refusing to overwrite existing sprites or provenance.')
if not all(src.exists() for src,_ in plans):raise SystemExit('Missing local source artwork.')
records=[]
for src,dst in plans:
    im=Image.open(src).convert('RGBA')
    im=im.resize((96,96),Image.Resampling.NEAREST)
    im.putdata([(min(240,int(r*.9)+10),min(225,int(g*.87)+10),min(190,int(b*.72)+10),a) for r,g,b,a in im.getdata()])
    if dst.stem=='ichor-neutralizer':
        draw=ImageDraw.Draw(im)
        for rect in [(12,12,35,17),(60,78,83,83)]:draw.rectangle(rect,fill='#c7b779')
    dst.parent.mkdir(parents=True,exist_ok=True);im.save(dst)
    records.append({'source':str(src),'source_sha256':hashlib.sha256(src.read_bytes()).hexdigest(),'output':str(dst.relative_to(root)),'output_sha256':hashlib.sha256(dst.read_bytes()).hexdigest()})
manifest.write_text(json.dumps({'method':'Local separator layers resized with nearest-neighbor, tinted, with 6px markings; No AI generation.','sprites':records},indent=2)+'\n')
print('Created three missing sprites; source artwork unchanged.')
