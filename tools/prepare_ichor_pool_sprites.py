"""Create missing Ichor pool tiles from local arkycite artwork, without overwriting sprites."""
from pathlib import Path
from PIL import Image, ImageDraw
import json, hashlib

root=Path(__file__).resolve().parents[1]
source=Path('/home/h/桌面/sprites/blocks/environment/arkycite-floor.png')
outputs=[root/f'sprites/blocks/environment/ichor-pool{i}.png' for i in range(1,4)]
manifest=root/'tools/ichor-pool-sprite-sources.json'
if manifest.exists() or any(p.exists() for p in outputs):raise SystemExit('Refusing to overwrite existing sprites or provenance.')
base=Image.open(source).convert('RGBA');records=[]
for variant,dest in enumerate(outputs):
    image=base.transpose([Image.Transpose.FLIP_LEFT_RIGHT,Image.Transpose.FLIP_TOP_BOTTOM,Image.Transpose.ROTATE_90][variant])
    pixels=[]
    for r,g,b,a in image.getdata():
        shade=max(r,g,b)/255
        pixels.append((int(168+shade*55),int(119+shade*55),int(51+shade*35),a))
    image.putdata(pixels);draw=ImageDraw.Draw(image)
    for cx,cy in [[(7,9),(25,25)],[(11,23),(27,7)],[(8,7),(24,21)]][variant]:
        draw.ellipse((cx-5,cy-5,cx+5,cy+5),fill='#e2bb6c')
        draw.ellipse((cx-3,cy-3,cx+3,cy+3),fill='#9b692e')
    dest.parent.mkdir(parents=True,exist_ok=True);image.save(dest)
    records.append({'source':str(source),'source_sha256':hashlib.sha256(source.read_bytes()).hexdigest(),'output':str(dest.relative_to(root)),'output_sha256':hashlib.sha256(dest.read_bytes()).hexdigest()})
manifest.write_text(json.dumps({'method':'Local arkycite floor texture flipped/rotated and repainted gold; bold cellular details with 6px-wide nuclei. No AI generation.','sprites':records},indent=2)+'\n')
print('Created three missing golden pool variants; source unchanged.')
