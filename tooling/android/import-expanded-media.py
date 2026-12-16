"""Import pre-generated expansion assets; never calls a paid service."""
import hashlib
import json
import shutil
import sys
from pathlib import Path
from PIL import Image
from mutagen.mp3 import MP3
from extract_photos import extract_cell

ROOT = Path(__file__).resolve().parents[2]
CONTENT = ROOT / 'content/expansion-300'
ASSETS = ROOT / 'adapters/local/src/main/assets'
def read(path): return json.loads(path.read_text(encoding='utf-8'))
def write(path, value): path.write_text(json.dumps(value, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()

def main(audio_dir):
    words = read(CONTENT/'words.json')
    prompts = read(CONTENT/'photo-prompts.json')
    progress = read(audio_dir/'progress.json')
    assert len(words) == 166 and len(prompts) == 28 and len(progress) == 332
    photos = [p for p in read(ASSETS/'photo-manifest.json') if int(p['wordId']) < 134]
    audio = read(ASSETS/'audio-manifest.json')
    audio['entries'] = [e for e in audio['entries'] if int(e['id']) < 134]
    media = {}
    for i, word in enumerate(words):
        word_id = word['wordId']; batch, cell_index = divmod(i, 6)
        source = CONTENT/f'photos/sheet-{batch:02}.png'
        assert prompts[batch]['ids'][cell_index] == word_id
        with Image.open(source) as sheet:
            photo = dict(sourceAsset=source.relative_to(ROOT).as_posix(), sourceWidth=sheet.width,
                         sourceHeight=sheet.height, sourceSha256=sha(source), columns=3, rows=2,
                         cellIndex=cell_index, normalizedCrop=dict(x=(cell_index%3)/3,y=(cell_index//3)/2,width=1/3,height=1/2),
                         nativeAsset=f'content/images/word_{word_id}.webp', provenance='AI-generated with built-in image_gen')
            cell = extract_cell(sheet, photo).convert('RGB')
        image = ASSETS/photo['nativeAsset']; image.parent.mkdir(parents=True,exist_ok=True)
        cell.save(image, 'WEBP', lossless=True)
        thumb = ASSETS/f'content/thumbs/{image.name}'; thumb.parent.mkdir(parents=True,exist_ok=True)
        preview=cell.copy(); preview.thumbnail((192,192)); preview.save(thumb,'WEBP',lossless=True)
        photos.append(dict(wordId=word_id,image=photo['nativeAsset'],width=cell.width,height=cell.height,sha256=sha(image),thumbnail=thumb.relative_to(ASSETS).as_posix()))
        entry={'photo':photo}
        for kind, field in [('word','targetText'),('example','exampleKorean')]:
            generated=progress[f'{word_id}/{kind}']; clip=audio_dir/generated['file']
            assert generated['text']==word[field] and sha(clip)==generated['sha256'] and clip.stat().st_size==generated['bytes']
            assert MP3(clip).info.length > 0
            target=ASSETS/'content/audio'/generated['file']; shutil.copy2(clip,target)
            audio['entries'].append({k:v for k,v in generated.items() if k not in ('textSha256',)})
            entry['wordAudio' if kind=='word' else 'exampleAudio']=dict(asset=target.relative_to(ROOT).as_posix(),nativeAsset=target.relative_to(ASSETS).as_posix(),sha256=sha(target),bytes=target.stat().st_size)
        media[word_id]=entry
    write(CONTENT/'media.json',media);write(ASSETS/'photo-manifest.json',photos);write(ASSETS/'audio-manifest.json',audio)
    print(f'Imported {len(media)} photos and {len(progress)} Typecast clips; original 134 retained.')

if __name__=='__main__': main(Path(sys.argv[1]))
