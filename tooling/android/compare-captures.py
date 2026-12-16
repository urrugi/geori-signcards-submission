"""Compare owned fixture captures with the frozen HTML reference. No browser/network use."""
import argparse,hashlib,json
from pathlib import Path
from PIL import Image,ImageDraw
parser=argparse.ArgumentParser();parser.add_argument('--input',default='artifacts/phase43-native');args=parser.parse_args()
out=Path('docs/progress/screens/phase43');out.mkdir(parents=True,exist_ok=True)
rows=[]
for lang in ['en','ja']:
 for number in range(18):
  screen=f'S{number:02}';p=Path(args.input)/f'{lang}-{screen}.png'
  image=Image.open(p).convert('RGB').resize((390,844),Image.Resampling.LANCZOS);target=out/p.name;image.save(target)
  refs=sorted(Path('docs/reference/html-baseline').glob(f'{lang}-{screen}-*.png'))
  if refs:
   pair=Image.new('RGB',(780,875),'white');pair.paste(Image.open(refs[0]).convert('RGB'),(0,31));pair.paste(image,(390,31));draw=ImageDraw.Draw(pair);draw.text((8,8),'Frozen HTML 390x844',fill='black');draw.text((398,8),'Native Android 390dp x844dp',fill='black');pair.save(out/f'{lang}-{screen}-pair.png')
  rows.append({'language':lang,'screen':screen,'native':target.as_posix(),'reference':refs[0].as_posix() if refs else None,'sha256':hashlib.sha256(target.read_bytes()).hexdigest()})
 sheet=Image.new('RGB',(1170,855),'white')
 for i in range(18):
  image=Image.open(out/f'{lang}-S{i:02}.png').resize((125,270));x=i%6*195;y=i//6*285;sheet.paste(image,(x,y+15));ImageDraw.Draw(sheet).text((x,y),f'S{i:02}',fill='black')
 sheet.save(out/f'{lang}-contact.png')
Path('docs/progress/phase43-captures.json').write_text(json.dumps({'scope':'Fixture screenshots; not real provider authentication','nativeViewportDp':[390,844],'fontScale':1.0,'androidApi':36,'captures':rows},indent=2)+'\n',encoding='utf8')
print(f'{len(rows)} native screens; {sum(x["reference"] is not None for x in rows)} HTML pairs')
