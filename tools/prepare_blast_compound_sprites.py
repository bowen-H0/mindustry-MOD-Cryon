"""Create missing blast compound synthesizer assets from local vanilla sprites, never overwrite existing artwork."""
from pathlib import Path
from PIL import Image, ImageDraw
import hashlib, json

root=Path(__file__).resolve().parents[1]
source=Path('/home/h/桌面/sprites')
plans=[(source/'blocks/production/blast-mixer.png',root/'sprites/blocks/production/aravis/blast-compound-synthesizer.png')]
manifest=root/'tools/blast-compound-sprite-sources.json'
if manifest.exists() or any(dst.exists() for _,dst in plans):raise SystemExit('Refusing to overwrite existing sprites or provenance.')
if not all(src.exists() for src,_ in plans):raise SystemExit('Missing local source artwork.')
records=[]
for src,dst in plans:
    im=Image.open(src).convert('RGBA')
    im=im.resize((64,64),Image.Resampling.NEAREST)
    im.putdata([(min(230,int(r*.9)+8),min(220,int(g*.9)+8),min(185,int(b*.7)+8),a) for r,g,b,a in im.getdata()])
    d=ImageDraw.Draw(im)
    for box in [(8,8,25,13),(38,50,55,55)]:d.rectangle(box,fill='#cf8258')
    dst.parent.mkdir(parents=True,exist_ok=True);im.save(dst)
    records.append({'source':str(src),'source_sha256':hashlib.sha256(src.read_bytes()).hexdigest(),'output':str(dst.relative_to(root)),'output_sha256':hashlib.sha256(dst.read_bytes()).hexdigest()})
manifest.write_text(json.dumps({'method':'Recolored local blast mixer sprite, 6px machine markings; no AI generation.','sprites':records},indent=2)+'\n')
print('Created missing mixer sprite. Original artwork unchanged.')
