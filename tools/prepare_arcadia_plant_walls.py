"""Local wall-sprite derivatives with authored 6px veins. Never replaces existing artwork."""
from pathlib import Path
from PIL import Image, ImageDraw
import hashlib,json
ROOT=Path(__file__).resolve().parents[1]
SOURCE=Path('/home/h/桌面/sprites/blocks/environment')
OUT=ROOT/'sprites/blocks/environment/arcadia'
MANIFEST=ROOT/'tools/arcadia-flora/wall-sources.json'
styles=[('foliage-wall','shrubs',['284c49','397764','579b82'],'79b9a4'),
        ('blue-moss-wall','spore-wall',['233c47','30525d','467776','6a9c91','91b8a7'],'6a9c91'),
        ('root-wall','dirt-wall',['303b47','5f4e63','765673'],'79b9a4')]
plans=[(name,base,suffix,palette,vein) for name,base,palette,vein in styles for suffix in ('1','2','-large')]
for name,base,suffix,_,_ in plans:
    if (OUT/f'arcadia-{name}{suffix}.png').exists():raise SystemExit('Refusing to overwrite existing wall sprite')
    if not (SOURCE/f'{base}{suffix}.png').exists():raise SystemExit('Missing local source')
if MANIFEST.exists():raise SystemExit('Refusing to replace source manifest')
records=[]
def rgba(c):return tuple(bytes.fromhex(c))+(255,)
for name,base,suffix,palette,vein in plans:
    source=SOURCE/f'{base}{suffix}.png';dest=OUT/f'arcadia-{name}{suffix}.png';im=Image.open(source).convert('RGBA');w,h=im.size
    colors=sorted({p[:3] for p in im.getdata() if p[3]},key=sum)
    lookup={c:rgba(palette[round(i*(len(palette)-1)/max(1,len(colors)-1))]) for i,c in enumerate(colors)}
    im.putdata([lookup[p[:3]][:3]+(p[3],) if p[3] else p for p in im.getdata()])
    d=ImageDraw.Draw(im)
    # Broad interconnected, folded ribs; original shade bands remain underneath.
    paths=[[(8,27),(14,20),(19,13),(24,7)],[(14,20),(7,16)],[(19,13),(27,17)]]
    for ox,oy in ([(0,0)] if suffix!='-large' else [(0,0),(30,30),(30,0),(0,30)]):
        for path in paths:d.line([(x+ox,y+oy) for x,y in path],fill=rgba(vein),width=6,joint='curve')
    im.save(dest)
    records.append({'source':str(source),'source_sha256':hashlib.sha256(source.read_bytes()).hexdigest(),'output':str(dest.relative_to(ROOT)),'output_sha256':hashlib.sha256(dest.read_bytes()).hexdigest(),'stroke_width_px':6})
MANIFEST.write_text(json.dumps({'method':'Local sprites repainted with explicit palettes and 6px authored branching veins; no AI image generation.','sprites':records},indent=2)+'\n')
print('Prepared 9 missing wall sprites; original files unchanged.')
