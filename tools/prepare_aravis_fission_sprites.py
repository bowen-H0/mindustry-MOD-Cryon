"""Repaint local thorium-reactor layers for the 4x4 Aravis reactor. No source overwrites."""
from pathlib import Path
from PIL import Image,ImageDraw
import hashlib,json
root=Path(__file__).resolve().parents[1];source=Path('/home/h/桌面/sprites/blocks/power');out=root/'sprites/blocks/power/aravis'
manifest=root/'tools/aravis-fission-sprite-sources.json'
plans=[(source/f'thorium-reactor{s}.png',out/f'aravis-fission-reactor{s}.png') for s in ['', '-top','-lights']]
if manifest.exists() or any(p.exists() for _,p in plans):raise SystemExit('Refusing to overwrite existing artwork or manifest')
for p,_ in plans:
 if not p.exists():raise SystemExit('Missing local source sprite')
out.mkdir(parents=True,exist_ok=True);records=[]
for src,dest in plans:
 im=Image.open(src).convert('RGBA').resize((128,128),Image.Resampling.NEAREST)
 if dest.stem=='aravis-fission-reactor':
  colors=[]
  for r,g,b,a in im.getdata():
   if b>r*1.15 and r>g*1.1:colors.append((min(220,int(r*.88)+22),min(225,int(b*.85)),int(g*.58)+25,a))
   else:colors.append((int(r*.78),int(g*.82)+3,int(b*.84)+5,a))
  im.putdata(colors);d=ImageDraw.Draw(im)
  for box in [(9,9,37,15),(91,113,119,119),(9,91,15,119),(113,9,119,37)]:d.rectangle(box,fill='#a6b56c')
 im.save(dest);records.append({'source':str(src),'source_sha256':hashlib.sha256(src.read_bytes()).hexdigest(),'output':str(dest.relative_to(root)),'output_sha256':hashlib.sha256(dest.read_bytes()).hexdigest()})
manifest.write_text(json.dumps({'method':'Local thorium-reactor layers resized with nearest-neighbor, repainted uranium accents and roughly 6px markings; no AI image generation.','sprites':records},indent=2)+'\n')
print('Prepared three missing reactor layers; original source images unchanged.')
