"""Prepare new imagegen assets; never overwrite existing sprite files."""
from pathlib import Path
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[1]
ART=ROOT/'tools/art-sources'
PUMP=ROOT/'sprites/blocks/liquid/aravis-deep-water-pump.png'
SOILS=[ROOT/'sprites/blocks/environment/aravis/oasis-soil1.png',ROOT/'sprites/blocks/environment/aravis/vegetated-soil1.png']

def main():
    for path in [PUMP,*SOILS]:
        if path.exists():raise SystemExit(f'Refusing to overwrite existing art: {path.relative_to(ROOT)}')
    pump=Image.open(ART/'deep-pump-generated.png').convert('RGBA')
    alpha=pump.getchannel('A').point(lambda a:255 if a>=128 else 0)
    # Keep the connected machine silhouette, ignoring isolated generator specks outside it.
    ImageDraw.floodfill(alpha,(alpha.width//2,alpha.height//2),128,thresh=0)
    alpha=alpha.point(lambda a:255 if a==128 else 0)
    pump.putalpha(alpha);pump=pump.crop(alpha.getbbox());pump.thumbnail((96,96),Image.Resampling.NEAREST)
    reduced=pump.convert('RGB').quantize(colors=24,dither=Image.Dither.NONE).convert('RGBA');reduced.putalpha(pump.getchannel('A'))
    tile=Image.new('RGBA',(96,96));tile.alpha_composite(reduced,((96-reduced.width)//2,(96-reduced.height)//2));PUMP.parent.mkdir(parents=True,exist_ok=True);tile.save(PUMP)
    soils=Image.open(ART/'deep-soils-generated.png').convert('RGB')
    for i,path in enumerate(SOILS):
        part=soils.crop((i*soils.width//2,0,(i+1)*soils.width//2,soils.height))
        part=part.resize((32,32),Image.Resampling.NEAREST).quantize(colors=12,dither=Image.Dither.NONE).convert('RGBA')
        path.parent.mkdir(parents=True,exist_ok=True);part.save(path)
    for path in [PUMP,*SOILS]:print(path.relative_to(ROOT))
if __name__=='__main__':main()
