const {test}=require('node:test');const assert=require('node:assert/strict');const fs=require('node:fs');
const catalog=JSON.parse(fs.readFileSync('adapters/local/src/main/assets/catalog.json','utf8'));
const folders={en:'values',ja:'values-ja','zh-Hans':'values-b+zh+Hans','zh-Hant':'values-b+zh+Hant',fil:'values-b+fil',vi:'values-vi',id:'values-in',th:'values-th'};
const expected={
 en:['No words are due for review right now.','Resend sign-in link','Email address'],
 ja:['今のところ、復習する単語はありません。','ログインリンクを再送信','メールアドレス'],
 'zh-Hans':['今天没有需要复习的单词。','重新发送登录链接','电子邮箱'],
 'zh-Hant':['今天沒有需要複習的單字。','重新傳送登入連結','電子郵件地址'],
 fil:['Wala pang salitang kailangang balikan ngayon.','Ipadala muli ang link para mag-sign in','Email address'],
 vi:['Hiện không có từ nào đến hạn ôn tập.','Gửi lại liên kết đăng nhập','Địa chỉ email'],
 id:['Saat ini tidak ada kata yang perlu diulang.','Kirim ulang tautan masuk','Alamat email'],
 th:['ขณะนี้ยังไม่มีคำที่ถึงกำหนดทบทวน','ส่งลิงก์เข้าสู่ระบบอีกครั้ง','ที่อยู่อีเมล']
};
for(const [lang,[review,resend,email]] of Object.entries(expected)){
 test('QA-02 review is not overall completion '+lang,()=>assert.equal(catalog.ui[lang].upToDate,review));
 test('QA-03 resend is a sign-in link '+lang,()=>assert.equal(catalog.ui[lang].resend,resend));
 test('QA-04 input label is an address '+lang,()=>assert.equal(catalog.ui[lang].emailAddress,email));
 test('QA-01 native credential help and QA-06 quantity resources '+lang,()=>{
  const xml=fs.readFileSync('presentation/src/main/res/'+folders[lang]+'/strings.xml','utf8');
  assert.match(xml,/<string name="auth_no_credentials">[^<]+<\/string>/);
  assert.match(xml,/<plurals name="available_word_count">/);
  if(lang==='en')assert.match(xml,/<item quantity="one">%d available word<\/item>/);
  assert.doesNotMatch(xml,/<string name="auth_invalid_code">[^<]*sign-in code/);
 });
}
test('QA-05 Indonesian uses learning repetition consistently',()=>{for(const key of ['noDue','extra','nextReview','repeatRemain','review'])assert.doesNotMatch(catalog.ui.id[key],/ulasan/i)});
test('QA-07 standard Korean example and reading',()=>{const word=catalog.words.find(w=>w.wordId==='46');assert.equal(word.exampleKorean,'지금 영업 중이에요?');assert.equal(word.exampleRomanization,'jigeum yeongeop jungieyo?')});
