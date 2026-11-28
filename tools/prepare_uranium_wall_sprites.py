"""Convert only the new imagegen sheet to native wall sprites; refuse to replace existing artwork."""
from pathlib import Path
from PIL import Image, ImageDraw
ROOT=Path(__file__).resolve().parents[1]
SOURCE=ROOT/'tools/art-sources/uranium-walls-generated.png'
TARGETS=[(ROOT/'sprites/blocks/walls/aravis/depleted-uranium-wall.png',32),(ROOT/'sprites/blocks/walls/aravis/depleted-uranium-wall-large.png',64)]
def main():
    for path,_ in TARGETS:
        if path.exists():raise SystemExit(f'Refusing to overwrite {path.relative_to(ROOT)}')
    sheet=Image.open(SOURCE).convert('RGBA')
    palette=Image.new('P',(1,1));colors=['272c28','424b3e','59614e','727a61','939b7c','b8bba0','785343','a47559']
    rgb=[int(c[i:i+2],16) for c in colors for i in (0,2,4)];palette.putpalette(rgb+rgb[-3:]*(256-len(colors)))
    for i,(path,size) in enumerate(TARGETS):
        image=sheet.crop((i*sheet.width//2,0,(i+1)*sheet.width//2,sheet.height))
        mask=image.getchannel('A').point(lambda a:255 if a>=128 else 0)
        ImageDraw.floodfill(mask,(mask.width//2,mask.height//2),128,thresh=0);mask=mask.point(lambda a:255 if a==128 else 0)
        image.putalpha(mask);image=image.crop(mask.getbbox()).resize((size,size),Image.Resampling.NEAREST)
        result=image.convert('RGB').quantize(palette=palette,dither=Image.Dither.NONE).convert('RGBA');result.putalpha(image.getchannel('A'))
        path.parent.mkdir(parents=True,exist_ok=True);result.save(path);print(path.relative_to(ROOT))
if __name__=='__main__':main()
