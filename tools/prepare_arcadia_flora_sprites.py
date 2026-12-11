"""Hand-authored palette and pixel edits of local source sprites; no image-generation service.
Only creates missing outputs. Existing artwork and source files are never overwritten.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import hashlib, json, math, sys

ROOT = Path(__file__).resolve().parents[1]
SOURCE = Path('/home/h/桌面/sprites/blocks')
OUT = ROOT / 'sprites/blocks/environment/arcadia'
MANIFEST = ROOT / 'tools/arcadia-flora/sources.json'
plans = []
for stem, source, count in [
    ('verdant-carpet','environment/grass',3),('blue-moss','environment/moss',3),
    ('waxleaf-mat','environment/shrubs',2),('violet-rootbed','environment/redmat',3),
    ('river-felt','environment/bluemat',3),('fan-frond','props/redweed',3),
    ('cup-flower','props/spore-cluster',3)]:
    for i in range(1,count+1): plans.append((stem,i,SOURCE/f'{source}{i}.png'))
for i in range(1,4): plans.append(('ribbon-shrub',i,SOURCE/'props/pur-bush.png'))
for i in range(1,3): plans.append(('folded-crown',i,SOURCE/'environment/spore-pine.png'))
plans += [('wax-branch',0,SOURCE/'props/white-tree.png'),('mirror-rosette',0,SOURCE/'environment/pine.png')]

def target(stem,i): return OUT/f'arcadia-{stem}{i if i else ""}.png'
existing = [str(target(s,i)) for s,i,_ in plans if target(s,i).exists()]
if existing or MANIFEST.exists():
    if '--refresh-created' not in sys.argv or not MANIFEST.exists():
        raise SystemExit('Refusing to overwrite existing sprites or source manifest')
    recorded=json.loads(MANIFEST.read_text())['sprites']
    for record in recorded:
        dest=ROOT/record['output']
        if not dest.is_file() or hashlib.sha256(dest.read_bytes()).hexdigest()!=record['output_sha256']:
            raise SystemExit('Refusing to replace changed artwork: '+str(dest))
    if set(existing)!={str(ROOT/r['output']) for r in recorded}:
        raise SystemExit("Existing artwork does not match recorded outputs")
for _,_,source in plans:
    if not source.is_file(): raise SystemExit(f'Missing source: {source}')
OUT.mkdir(parents=True, exist_ok=True)

def rgba(hexcode):return tuple(bytes.fromhex(hexcode))+(255,)
palettes={
 'verdant-carpet':['284c49','438d7a','65a58f','91bfaa'],
 'blue-moss':['1d3542','2b515c','3d7478','699b98'],
 'waxleaf-mat':['3c7b6b','468b76','559b84','65a98f'],
 'violet-rootbed':['263c46','3a565c','765673','9b7893'],
 'river-felt':['203b46','305b63','4a897f','7eb3a1'],
 'fan-frond':['243d47','3b6668','4d9b87','92c6ad'],
 'cup-flower':['393548','5b566d','4d9b87','a0c5b3'],
 'ribbon-shrub':['263d4b','3c5967','428873','84bba1'],
 'folded-crown':['2b4249','35655e','438d7a','83b69e'],
 'wax-branch':['374953','587b7d','86aaa1','b6cdbb'],
 'mirror-rosette':['2c454d','42685f','679b83','b1c6ac'],
}

def recolor(im, palette, stem):
    result=im.copy();ramp=[rgba(c) for c in palette]
    # Preserve the original silhouette and the ordering of its painted shade bands.
    shades=sorted({p[:3] for p in im.getdata() if p[3]},key=lambda c:sum(c))
    lookup={c:ramp[(1+j) if stem in ('verdant-carpet','blue-moss','river-felt','violet-rootbed') and len(shades)==2 else round(j*(len(ramp)-1)/max(1,len(shades)-1))] for j,c in enumerate(shades)}
    result.putdata([lookup[p[:3]][:3]+(p[3],) if p[3] else p for p in im.getdata()])
    return result

def clip_detail(im, paint):
    layer=Image.new('RGBA',im.size);d=ImageDraw.Draw(layer);paint(d)
    # All vein edits stay inside the borrowed leaf silhouette.
    mask=Image.new('L',im.size);mask.putdata([min(a[3],b[3]) for a,b in zip(im.getdata(),layer.getdata())]);layer.putalpha(mask)
    return Image.alpha_composite(im,layer)

records=[]
for stem,i,source in plans:
    original=Image.open(source).convert('RGBA')
    if stem=='wax-branch':original=original.resize((96,96),Image.Resampling.NEAREST)
    if stem=='ribbon-shrub':original=original.rotate((i-1)*90,expand=False,resample=Image.Resampling.NEAREST)
    im=recolor(original,palettes[stem],stem);w,h=im.size
    if stem=='wax-branch':
        # Expand the borrowed fine branches to approximately six original pixels.
        expanded=Image.new('RGBA',im.size,rgba('587b7d'))
        expanded.putalpha(im.getchannel('A').filter(ImageFilter.MaxFilter(7)))
        expanded.alpha_composite(im);im=expanded
    if stem=='verdant-carpet':
        # Short forked veins interrupt the broad terrestrial grass patches.
        def paint(d):
            for x,y in [(7,20),(23,9)]:
                d.line([(x-2,y+4),(x,y),(x+3,y-3)],fill=rgba('397764'),width=6)
                d.line([(x,y),(x-3,y-2)],fill=rgba('79b9a4'),width=6)
        im=clip_detail(im,paint)
    elif stem in ('blue-moss','river-felt','violet-rootbed'):
        def paint(d):
            color='628f9b' if stem=='blue-moss' else '7d6687' if stem=='violet-rootbed' else '79b9a4'
            # Repeated offset seams suggest filament colonies rather than ordinary lawn.
            for x,y in [(5,9),(16,23),(25,12)]:
                d.line([(x-2,y),(x,y-2),(x+3,y-2)],fill=rgba(color),width=6)
        im=clip_detail(im,paint)
    elif stem=='waxleaf-mat':
        # Borrow enclosed leaf patches only: the wall source's edge-connected
        # diagonals would produce a checkerboard when tiled as a floor.
        base=Image.new('RGBA',im.size,rgba('438d7a'));seen=set()
        for sy in range(h):
            for sx in range(w):
                if (sx,sy) in seen:continue
                shade=original.getpixel((sx,sy));stack=[(sx,sy)];component=[];border=False;seen.add((sx,sy))
                while stack:
                    x,y=stack.pop();component.append((x,y));border|=x==0 or y==0 or x==w-1 or y==h-1
                    for nx,ny in ((x-1,y),(x+1,y),(x,y-1),(x,y+1)):
                        if 0<=nx<w and 0<=ny<h and (nx,ny) not in seen and original.getpixel((nx,ny))==shade:
                            seen.add((nx,ny));stack.append((nx,ny))
                if not border:
                    for x,y in component:base.putpixel((x,y),im.getpixel((x,y)))
        im=base
        im=clip_detail(im,lambda d:[d.line([(x,29),(x+4,18),(x+1,9),(x+4,2)],fill=rgba('79b9a4'),width=6) for x in (6,21)])
    elif stem=='fan-frond':
        # Keep the source's branching stem; attach angular, folded pairs of small laminae.
        d=ImageDraw.Draw(im)
        for x,y,side in [(19,24,-1),(24,29,1),(27,18,1),(15,15,-1),(29,36,1)]:
            x+=i-2
            d.polygon([(x,y+4),(x+side*9,y-2),(x+side*10,y-9),(x+side*3,y-5)],fill=rgba('438d7a'))
            d.line([(x,y+3),(x+side*7,y-5)],fill=rgba('92c6ad'),width=6)
            d.line([(x,y+4),(x+side*5,y+1)],fill=rgba('765673'),width=6)
    elif stem=='cup-flower':
        def paint(d):
            for x,y in [(10,9),(28,13),(17,29)]:
                d.arc((x-5,y-5,x+5,y+5),20,165,fill=rgba('a0c5b3'),width=6)
                d.line([(x-3,y+2),(x,y+4),(x+3,y+2)],fill=rgba('244c49'),width=6)
        im=clip_detail(im,paint)
    elif stem=='ribbon-shrub':
        def paint(d):
            for y in (10,14,18,22):d.line([(3,y+3),(15,y),(28,y-5)],fill=rgba('79b9a4'),width=6)
            d.line([(7,23),(15,16),(23,8)],fill=rgba('765673'),width=6)
        im=clip_detail(im,paint)
    elif stem in ('folded-crown','mirror-rosette'):
        def paint(d):
            cx,cy=w//2,h//2
            for k in range(7):
                a=(k*math.tau/7)+(i*.2);b=a+.3
                pts=[(cx,cy),(cx+int(math.cos(a)*17),cy+int(math.sin(a)*17)),(cx+int(math.cos(b)*12),cy+int(math.sin(b)*12))]
                d.polygon(pts,fill=rgba('315e58' if k%2 else '79b9a4'))
                d.line([pts[0],pts[1]],fill=rgba('a0c5b3'),width=6)
            d.ellipse((cx-3,cy-3,cx+3,cy+3),fill=rgba('765673'))
        im=clip_detail(im,paint)
    elif stem=='wax-branch':
        def paint(d):
            # Pale protective tips and violet nodes on the existing alien branch network.
            for x,y in [(38,32),(61,25),(27,56),(66,61),(48,72)]:
                d.polygon([(x-2,y),(x,y-4),(x+3,y),(x,y+2)],fill=rgba('79b9a4'))
                d.ellipse((x-3,y-2,x+2,y+3),fill=rgba('765673'))
        im=clip_detail(im,paint)
    dest=target(stem,i);im.save(dest)
    records.append({'output':str(dest.relative_to(ROOT)),'source':str(source),'source_sha256':hashlib.sha256(source.read_bytes()).hexdigest(),'output_sha256':hashlib.sha256(dest.read_bytes()).hexdigest(),'edit':stem})
MANIFEST.write_text(json.dumps({'method':'Local source sprites with explicit palette remapping and hand-authored pixel veins, folded leaf shapes and waxy tips; no AI image generation.','sprites':records},indent=2)+'\n')
print(f'Prepared {len(records)} derivative sprites. Original source files untouched.')
