import json,pathlib,re
from korean_romanizer.romanizer import Romanizer
root=pathlib.Path(__file__).resolve().parents[2]
base=json.loads((root/'prototype/assets/native-content.json').read_text(encoding='utf-8'))
locales=['en','ja','zh-Hans','zh-Hant','fil','vi','id','th']
scenes={
'food':['Restaurant menus and counter notices','飲食店のメニューやカウンターの案内','餐厅菜单和柜台告示','餐廳菜單及櫃檯告示','Menu at mga paalala sa kainan','Thực đơn và bảng thông báo tại quán ăn','Menu dan pengumuman di tempat makan','เมนูและป้ายที่เคาน์เตอร์ร้านอาหาร'],
' transport':['Station signs and transport information','駅の表示や交通案内','车站标识和交通信息','車站標示及交通資訊','Mga karatula sa istasyon at impormasyon sa biyahe','Biển chỉ dẫn tại ga và thông tin đi lại','Rambu stasiun dan informasi perjalanan','ป้ายสถานีและข้อมูลการเดินทาง'],
'shops':['Shop signs and product labels','お店の表示や商品ラベル','商店告示和商品标签','商店告示及商品標籤','Mga karatula sa tindahan at label ng produkto','Biển tại cửa hàng và nhãn sản phẩm','Papan toko dan label produk','ป้ายในร้านและฉลากสินค้า'],
'stay':['Accommodation and shared-facility notices','宿泊施設や共用設備の案内','住宿和公共设施告示','住宿及共用設施告示','Mga paalala sa tuluyan at pinagsasaluhang pasilidad','Thông báo tại nơi lưu trú và khu dùng chung','Pemberitahuan penginapan dan fasilitas bersama','ป้ายในที่พักและพื้นที่ส่วนกลาง'],
'tourism':['Visitor information and attraction signs','観光施設の案内や掲示','旅游设施的导览和告示','觀光設施的導覽與告示','Mga karatula at impormasyon para sa bisita','Bảng thông tin và biển tại điểm tham quan','Informasi pengunjung dan papan tempat wisata','ข้อมูลผู้เข้าชมและป้ายสถานที่ท่องเที่ยว'],
'safety':['Safety notices and emergency-location signs','安全表示や緊急設備の案内','安全告示和应急设施标识','安全告示及緊急設備標示','Mga babala at karatula ng kagamitang pang-emergency','Biển an toàn và chỉ dẫn thiết bị khẩn cấp','Peringatan keselamatan dan petunjuk fasilitas darurat','ป้ายความปลอดภัยและตำแหน่งอุปกรณ์ฉุกเฉิน']}
scenes['transport']=scenes.pop(' transport')
def particle(w,a,b):
 c=next((c for c in reversed(w) if '\uac00'<=c<='\ud7a3'),'가');return a if (ord(c)-0xac00)%28 else b
def clean(s):return re.sub(r'[（(].*?[）)]','',s).strip()
def lower(s):
 first=s.split()[0] if s.split() else ''
 return s if first.isupper() or first in ['Korean','Bibimbap','Bulgogi','Tteokbokki','Kimchi','AED'] else s[:1].lower()+s[1:]

english_rows=(root/'content/expansion-300/english-examples.psv').read_text(encoding='utf-8').splitlines()
english_examples=dict(line.split('|',1) for line in english_rows)
assert len(english_rows)==len(english_examples) and all(text.strip() for text in english_examples.values())
assert set(english_examples)=={str(i) for i in range(134,300)}
reading_corrections=json.loads((root/'content/expansion-300/romanization-corrections.json').read_text(encoding='utf-8'))
def romanize(text):
 reading=Romanizer(text.replace('1인 1메뉴','일인 일메뉴')).romanize()
 for rule in reading_corrections.values(): reading=reading.replace(rule['generated'],rule['corrected'])
 return reading
def example(kind,w,m):
 en,ja,zh,zt,fil,vi,ind,th=map(clean,m)
 if kind=='please':return w+' 주세요.',[f'Could I have {lower(en)}, please?',ja+'をください。','请给我'+zh+'。','請給我'+zt+'。','Pahingi po ng '+lower(fil)+'.','Cho tôi '+lower(vi)+' nhé.','Tolong beri saya '+lower(ind)+'.','ขอ'+th+'หน่อยค่ะ']
 if kind=='where':return w+particle(w,'은','는')+' 어디예요?',[f'Where can I find {lower(en)}?',ja+'はどこですか。',zh+'在哪里？',zt+'在哪裡？','Saan po ang '+lower(fil)+'?','Tôi có thể tìm '+lower(vi)+' ở đâu?','Di mana saya bisa menemukan '+lower(ind)+'?',''+th+'อยู่ที่ไหนคะ']
 if kind=='have':return w+' 있어요?',[f'Do you have {lower(en)}?',ja+'はありますか。','有'+zh+'吗？','有'+zt+'嗎？','May '+lower(fil)+' po ba?','Ở đây có '+lower(vi)+' không?','Apakah ada '+lower(ind)+'?','มี'+th+'ไหมคะ']
 if kind=='contains':return w+particle(w,'이','가')+' 들어 있어요?',[f'Does this contain {lower(en)}?','これには'+ja+'が入っていますか。','这里面有'+zh+'吗？','這裡面有'+zt+'嗎？','May '+lower(fil)+' po ba ito?','Món này có '+lower(vi)+' không?','Apakah ini mengandung '+lower(ind)+'?','ในนี้มี'+th+'ไหมคะ']
 if kind=='check':return w+particle(w,'을','를')+' 확인해 주세요.',[f'Could you check {lower(en)}, please?',ja+'を確認してください。','请确认'+zh+'。','請確認'+zt+'。','Pakitingnan po ang '+lower(fil)+'.','Vui lòng kiểm tra '+lower(vi)+'.','Tolong periksa '+lower(ind)+'.','ช่วยตรวจสอบ'+th+'ให้หน่อยค่ะ']
 return '표지에 “'+w+'”'+particle(w,'이라고','라고')+' 쓰여 있어요.',[f'The sign says “{lower(en)}”.','「'+ja+'」と書いてあります。','标牌上写着“'+zh+'”。','標牌上寫著「'+zt+'」。','Nakasulat sa karatula ang “'+lower(fil)+'”.','Trên biển ghi “'+lower(vi)+'”.','Pada papan tertulis “'+lower(ind)+'”.','ป้ายเขียนว่า “'+th+'”']
words=[]
for i,line in enumerate((root/'content/expansion-300/words.psv').read_text(encoding='utf-8-sig').splitlines()):
 w,kind,*m=line.split('|');id=134+i
 topic='food' if i<45 else 'transport' if i<80 else 'shops' if i<110 else 'stay' if i<135 else 'tourism' if i<155 else 'safety'
 category=topic if topic in ['food','transport','shops'] else 'notices'
 ko,examples=example(kind,w,m)
 examples[0]=english_examples[str(id)]
 contexts=[
  f'{scenes[topic][0]} use “{w}” for {lower(m[0])}. Read the nearby numbers, arrows, or conditions as well.',
  scenes[topic][1]+'で見かける表現です。「'+w+'」は'+m[1]+'を示します。周りの数字・矢印・利用条件も確認しましょう。',
  '常见于'+scenes[topic][2]+'。“'+w+'”表示'+m[2]+'，也要一起看旁边的数字、箭头和条件。',
  '常見於'+scenes[topic][3]+'。「'+w+'」表示'+m[3]+'，也請留意旁邊的數字、箭頭及使用條件。',
  'Makikita ito sa '+lower(scenes[topic][4])+'. Ang “'+w+'” ay '+lower(m[4])+'. Tingnan din ang mga numero, palaso, at kondisyon sa tabi nito.',
  'Bạn thường gặp từ này trên '+lower(scenes[topic][5])+'. “'+w+'” nghĩa là '+lower(m[5])+'. Hãy xem cả số, mũi tên và điều kiện đi kèm.',
  'Istilah ini muncul pada '+lower(scenes[topic][6])+'. “'+w+'” berarti '+lower(m[6])+'. Perhatikan juga angka, panah, dan ketentuan di sebelahnya.',
  'มักพบใน'+scenes[topic][7]+' คำว่า “'+w+'” หมายถึง'+m[7]+' ควรดูตัวเลข ลูกศร และเงื่อนไขที่อยู่ใกล้กันด้วย']
 tips=[
  f'Read “{w}” as one expression. Here it means {lower(m[0])}; the example shows how to use or read it in context.',
  '「'+w+'」をひとまとまりで読んでみましょう。この場面では'+m[1]+'という意味です。例文と合わせて覚えましょう。',
  '把“'+w+'”作为一个完整表达来认读；在这里是'+m[2]+'的意思。再结合例句理解用法。',
  '請把「'+w+'」當成一個完整表達來讀，在此表示'+m[3]+'。搭配例句記住實際用法。',
  'Basahin ang “'+w+'” bilang isang buong pahayag: '+lower(m[4])+'. Gamitin ang halimbawang pangungusap para maalala ang sitwasyon.',
  'Hãy đọc “'+w+'” như một cụm trọn vẹn, nghĩa là '+lower(m[5])+'. Dùng câu ví dụ để nhớ đúng tình huống.',
  'Baca “'+w+'” sebagai satu ungkapan: '+lower(m[6])+'. Kalimat contoh membantu mengingat penggunaannya.',
  'ลองอ่าน “'+w+'” เป็นคำหรือวลีเดียว ซึ่งหมายถึง'+m[7]+' แล้วใช้ประโยคตัวอย่างช่วยจำสถานการณ์']
 localized={l:dict(zip(['meaning','context','exampleMeaning','readingTip'],[m[j],contexts[j],examples[j],tips[j]])) for j,l in enumerate(locales)}
 roman=romanize(w);er=romanize(ko)
 words.append({'wordId':str(id),'targetText':w,'romanization':roman,'categoryId':category,'lessonTopic':topic,'difficultyOrder':id+100,'exampleKorean':ko,'exampleRomanization':er,'localized':localized,'photo':{'nativeAsset':f'content/images/word_{id:03}.webp','provenance':'NEW_ASSET_PENDING'}})
assert len(words)==166
assert len({w['targetText'].replace(' ','') for w in base['words']+words})==300
(root/'content/expansion-300/words.json').write_text(json.dumps(words,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print('166 new words, 1328 localized learning bundles. Korean/romanized examples included.')
