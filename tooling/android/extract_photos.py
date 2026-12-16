import json, hashlib
from pathlib import Path
from PIL import Image, ImageOps, ImageDraw

def extract_cell(image, photo):
    cols,rows,index=photo['columns'],photo['rows'],photo['cellIndex']
    if image.size != (photo['sourceWidth'],photo['sourceHeight']): raise ValueError('Source dimensions differ')
    if not all(isinstance(v,int) for v in (cols,rows,index)) or cols<=0 or rows<=0 or not 0<=index<cols*rows: raise ValueError('Invalid photo cell')
    col,row=index%cols,index//cols
    return image.crop((round(col*image.width/cols),round(row*image.height/rows),round((col+1)*image.width/cols),round((row+1)*image.height/rows)))

def main():
    root=Path(__file__).resolve().parents[2]
    content=json.loads((root/'prototype/assets/native-content.json').read_text(encoding='utf-8'))
    output=root/'adapters/local/src/main/assets'
    manifest=[]; contact=Image.new('RGB',(1200,17*120),'#f5f1e5'); draw=ImageDraw.Draw(contact)
    for i,w in enumerate(content['words']):
        source=root/'prototype'/w['photo']['sourceAsset']
        if hashlib.sha256(source.read_bytes()).hexdigest()!=w['photo']['sourceSha256']: raise ValueError('Source hash differs')
        with Image.open(source) as sheet: cell=extract_cell(sheet,w['photo'])
        image=output/w['photo']['nativeAsset']; image.parent.mkdir(parents=True,exist_ok=True);cell.save(image,'WEBP',lossless=True)
        thumb=output/'content/thumbs'/image.name; thumb.parent.mkdir(parents=True,exist_ok=True);preview=cell.copy();preview.thumbnail((192,192));preview.save(thumb,'WEBP',lossless=True)
        manifest.append({'wordId':w['wordId'],'image':w['photo']['nativeAsset'],'width':cell.width,'height':cell.height,'sha256':hashlib.sha256(image.read_bytes()).hexdigest(),'thumbnail':'content/thumbs/'+image.name})
        small=ImageOps.contain(cell,(140,96));x=(i%8)*150;y=(i//8)*120;contact.paste(small,(x,y));draw.text((x,y+98),w['wordId'],fill='black')
    (output/'photo-manifest.json').write_bytes((json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode())
    (root/'artifacts').mkdir(exist_ok=True);contact.save(root/'artifacts/native-photos-contact.png')
    print('Extracted',len(manifest),'full photos and thumbnails')
if __name__=='__main__':main()
