import pathlib,json
r=pathlib.Path('content/expansion-300');langs=['en','ja','zh-Hans','zh-Hant','fil','vi','id','th'];words=json.loads((r/'words.json').read_text(encoding='utf-8'));lookup={w['targetText']:w for w in words}
for line in (r/'context-notes.psv').read_text(encoding='utf-8-sig').splitlines():
 text,*notes=line.split('|');assert len(notes)==8
 for l,note in zip(langs,notes):lookup[text]['localized'][l]['context']=note
for w in words:w.pop('deviceSpeech',None)
# A natural serving-count question instead of a mechanically inflected label.
w=lookup['인분'];w['exampleKorean']='몇 인분이에요?';w['exampleRomanization']='myeot inbunieyo?'
examples=['How many servings is this?','何人前ですか。','这是几人份？','這是幾人份？','Para sa ilang serving po ito?','Phần này dành cho mấy người?','Ini untuk berapa porsi?','นี่สำหรับกี่ที่คะ']
for l,e in zip(langs,examples):w['localized'][l]['exampleMeaning']=e
# A usable direction question, with the same intent in all explanation languages.
w=lookup['건너편'];w['exampleKorean']='건너편으로 어떻게 가요?';w['exampleRomanization']='geonneopyeoneuro eotteoke gayo?'
examples=['How do I get to the other side?','向こう側へはどう行けばいいですか。','到对面怎么走？','到對面怎麼走？','Paano po makapunta sa kabila?','Làm sao để sang bên kia?','Bagaimana cara ke seberang?','จะข้ามไปฝั่งตรงข้ามได้อย่างไรคะ']
for l,e in zip(langs,examples):w['localized'][l]['exampleMeaning']=e
(r/'words.json').write_text(json.dumps(words,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print('Applied word-specific cultural/context explanations; Typecast remains the audio source.')
