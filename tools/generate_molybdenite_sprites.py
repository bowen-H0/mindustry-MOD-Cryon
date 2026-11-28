"""Extend the Aravis mech palette; exclusively create missing sprites, never overwrite art."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageOps

root = Path(__file__).resolve().parents[1]
outline, dark, armor, shade, edge = '#5c4d33', '#393b43', '#9c927c', '#716956', '#ded1ab'
ember, pale = '#f18b45', '#fff0be'

def save(im, relative):
    path = root / relative
    if path.exists():
        print('Preserved', path.name)
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open('xb') as stream:
        im.save(stream, format='PNG')
    print('Created', path.name)

def canvas(size):
    im = Image.new('RGBA', size)
    return im, ImageDraw.Draw(im)

def plate(d, points, color=armor):
    d.polygon(points, fill=color, outline=outline, width=3)

body, d = canvas((192,192))
plate(d, [(48,65),(68,45),(124,45),(144,65),(151,118),(126,143),(66,143),(41,118)])
plate(d, [(65,59),(80,50),(112,50),(127,59),(134,110),(116,128),(76,128),(58,110)], dark)
for mirror in (False, True):
    layer, p = canvas((192,192))
    plate(p, [(32,69),(45,52),(64,56),(77,82),(70,117),(49,128),(32,110)], shade)
    plate(p, [(38,71),(47,61),(56,63),(67,82),(61,96),(40,90)], armor)
    p.line([(40,70),(48,65),(56,69)], fill=edge, width=4)
    plate(p, [(44,100),(60,106),(62,119),(51,125),(41,115)], armor)
    p.line([(47,105),(57,109)], fill=ember, width=3)
    body.alpha_composite(ImageOps.mirror(layer) if mirror else layer)
d = ImageDraw.Draw(body)
plate(d, [(77,68),(96,57),(115,68),(121,102),(110,120),(82,120),(71,102)], armor)
plate(d, [(83,72),(96,65),(109,72),(110,88),(96,100),(82,88)], edge)
d.polygon([(86,76),(96,70),(106,76),(106,82),(96,88),(86,82)], fill=dark)
d.line([(88,78),(96,74),(104,78)], fill=ember, width=4)
for x in (79,107):
    d.polygon([(x,98),(x+6,98),(x+4,113),(x-2,113)],fill=dark)
    d.line([(x+1,101),(x,109)],fill=ember,width=2)
plate(d, [(75,127),(117,127),(124,137),(112,146),(80,146),(68,137)], shade)
d.line([(82,134),(110,134)],fill=edge,width=3)
save(body, 'sprites/units/aravis/aravis-molybdenite.png')

cell, d = canvas((192,192))
d.polygon([(90,103),(96,99),(102,103),(102,111),(96,115),(90,111)],fill='white')
save(cell,'sprites/units/aravis/aravis-molybdenite-cell.png')
base,d=canvas((192,192))
plate(d,[(55,86),(70,72),(122,72),(137,86),(135,136),(121,147),(71,147),(57,136)],shade)
d.rectangle((67,91,125,134),fill=dark)
for x in (66,114):
    plate(d,[(x,89),(x+12,89),(x+15,131),(x+4,139),(x-4,127)],armor)
    d.line([(x+3,98),(x+8,98)],fill=edge,width=3)
save(base,'sprites/units/aravis/aravis-molybdenite-base.png')
leg,d=canvas((192,192))
plate(d,[(130,67),(149,63),(161,82),(158,112),(167,137),(163,160),(132,162),(121,148),(125,125),(119,95)],shade)
plate(d,[(134,73),(146,70),(153,83),(151,110),(130,110),(126,94)],armor)
d.line([(135,78),(145,76),(149,84)],fill=edge,width=4)
plate(d,[(131,120),(153,119),(161,140),(157,154),(135,156),(128,146)],armor)
d.line([(136,129),(153,127)],fill=dark,width=4)
d.line([(137,136),(155,134)],fill=ember,width=3)
save(leg,'sprites/units/aravis/aravis-molybdenite-leg.png')
gun,d=canvas((64,128))
plate(d,[(17,40),(47,40),(57,63),(53,106),(42,118),(22,118),(11,106),(7,63)],shade)
plate(d,[(17,49),(47,49),(50,92),(42,105),(22,105),(14,92)],armor)
d.rectangle((22,17,42,67),fill=dark,outline=outline,width=3)
d.rectangle((27,22,37,65),fill=edge)
plate(d,[(17,5),(47,5),(50,19),(44,29),(20,29),(14,19)],armor)
d.rectangle((22,8,42,17),fill=dark)
d.line([(25,10),(39,10)],fill=ember,width=3)
for y in (55,65,75):
    d.line([(18,y),(25,y+2)],fill=dark,width=4)
    d.line([(39,y+2),(46,y)],fill=dark,width=4)
    d.line([(19,y),(23,y+1)],fill=ember,width=2)
plate(d,[(24,87),(40,87),(44,98),(37,108),(27,108),(20,98)],dark)
d.ellipse((27,93,37,103),fill=ember)
save(gun,'sprites/units/weapons/aravis-molybdenite-dragon-cannon.png')

for tier,size in ((4,7),(5,9)):
    n=size*32
    block,d=canvas((n,n))
    d.rectangle((0,0,n-1,n-1),fill=outline)
    d.rectangle((4,4,n-5,n-5),fill=shade)
    d.rectangle((12,12,n-13,n-13),fill=dark,outline=armor,width=4)
    d.rectangle((32,32,n-33,n-33),fill='#292a31',outline=outline,width=5)
    for x in (10,n-38):
        for y in (10,n-38):
            d.rectangle((x,y,x+27,y+27),fill=armor,outline=outline,width=3)
            d.line((x+5,y+6,x+21,y+6),fill=edge,width=3)
    for offset in range(48,n-48,24):
        for y in (17,n-24):
            d.rectangle((offset,y,offset+13,y+6),fill=ember)
        for x in (17,n-24):
            d.rectangle((x,offset,x+6,offset+13),fill=ember)
    name='aravis-'+('heavy' if tier==4 else 'ultimate')+'-mech-reconstructor'
    save(block,'sprites/blocks/units/aravis/'+name+'.png')
    top,d=canvas((n,n))
    for x in (26,n-47):
        d.rectangle((x,35,x+20,n-36),fill=shade,outline=outline,width=3)
        d.rectangle((x+5,44,x+15,n-45),fill=armor)
    save(top,'sprites/blocks/units/aravis/'+name+'-top.png')

# Independent preview outside the mod source trees.
preview=Image.new('RGBA',(640,320),'#20232c')
unit=Image.new('RGBA',(280,256))
unit.alpha_composite(leg,(44,32));unit.alpha_composite(ImageOps.mirror(leg),(44,32))
unit.alpha_composite(base,(44,32));unit.alpha_composite(body,(44,32))
unit.alpha_composite(gun,(28,61));unit.alpha_composite(ImageOps.mirror(gun),(188,61))
preview.alpha_composite(unit,(10,35))
for name,x in [('heavy',320),('ultimate',474)]:
    p=root/('sprites/blocks/units/aravis/aravis-'+name+'-mech-reconstructor.png')
    im=Image.open(p).convert('RGBA').resize((144,144),Image.Resampling.NEAREST)
    preview.alpha_composite(im,(x,80))
d=ImageDraw.Draw(preview)
d.text((34,18),'T5 MOLYBDENITE / DRAGON BREATH',fill='white')
d.text((332,236),'T3 -> T4',fill='white');d.text((492,236),'T4 -> T5',fill='white')
preview.save('/tmp/aravis-molybdenite-preview.png')
