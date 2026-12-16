/* UI only. The first lesson is a small in-memory demo, not the Android learning engine. */
const paths={
 arrow:'<path d="M4 12h15m-5-5 5 5-5 5"/>',back:'<path d="M20 12H5m5-6-6 6 6 6"/>',chevron:'<path d="m9 5 7 7-7 7"/>',down:'<path d="m6 9 6 6 6-6"/>',close:'<path d="m5 5 14 14M5 19 19 5"/>',
 info:'<circle cx="12" cy="12" r="9"/><path d="M12 11v6"/><circle cx="12" cy="7.5" r=".7" fill="currentColor" stroke="none"/>',
 user:'<circle cx="12" cy="8" r="4"/><path d="M4 22v-2a8 8 0 0 1 16 0v2"/>',
 bolt:'<path d="m14 1-11 13h8l-2 9 12-15h-8z" fill="currentColor" stroke="none"/>',
 wifi:'<path d="M2 8a16 16 0 0 1 20 0l-10 13z"/>',battery:'<rect x="6" y="4" width="12" height="17" rx="2"/><path d="M10 1h4"/>',
 book:'<path d="M12 5C8 2 4 3 2 4v16c4-2 7-1 10 1 3-2 6-3 10-1V4c-2-1-6-2-10 1v16"/>',
 list:'<rect x="5" y="3" width="14" height="18" rx="1"/><path d="M8 7h8M8 11h8M8 15h8"/>',
 shield:'<path d="m12 2 8 3v7c0 5-8 10-8 10S4 17 4 12V5z"/>',star:'<path d="m12 3 2.8 5.6 6.2.9-4.5 4.4 1.1 6.2-5.6-3-5.6 3 1.1-6.2L3 9.5l6.2-.9z" fill="currentColor" stroke="none"/>',
 repeat:'<path d="M20 8a8 8 0 1 0 0 9M20 3v6h-6"/>',check:'<path d="m4 12 5 5L21 5" stroke-width="3.5"/>',
 food:'<path d="M5 2v7m3-7v7m-6-7v7c0 3 6 3 6 0M5 12v10M18 2c-4 2-5 7-5 11h5m0-11v20"/>',
 bowl:'<path d="M3 12h18c-1 7-4 9-9 9s-8-2-9-9ZM6 23h12M8 9l8-8m-5 9 9-8M7 5c-3 1-2 4 0 5"/>',
 train:'<rect x="5" y="2" width="14" height="17" rx="4"/><path d="M5 10h14M9 6h6M8 19l-3 4m11-4 3 4"/><circle cx="9" cy="15" r="1"/><circle cx="15" cy="15" r="1"/>',
 bag:'<path d="M5 7h14l2 15H3zM8 8V5a4 4 0 0 1 8 0v3"/>',
 bed:'<path d="M3 3v19m18-11v11M3 17h18M3 10h18v7M6 7h4v3H6z"/>',
 travel:'<path d="m3 16 3-3 5 1 9-11 2 1-7 13-1 5-3 1-1-5z" fill="currentColor" stroke-width="1"/>',
 gear:'<path d="m9 3 1-2h4l1 2 3 2 3 1 1 4-2 2v3l1 3-3 3-3-1h-3l-3 2-4-2v-3l-2-3-2-1 1-4 3-1 2-3z"/><circle cx="12" cy="12" r="3.5"/>',
 speaker:'<path d="M4 9h4l5-5v16l-5-5H4z" fill="currentColor" stroke-width="1"/><path d="M17 8a7 7 0 0 1 0 8m3-11a11 11 0 0 1 0 14"/>',
 search:'<circle cx="10" cy="10" r="7"/><path d="m15 15 6 6"/>',zoom:'<circle cx="10" cy="10" r="7"/><path d="m15 15 6 6M10 6v8m-4-4h8"/>',
 filter:'<path d="M3 3h18l-7 8v10l-4-2V11z"/>',clock:'<circle cx="12" cy="12" r="9"/><path d="M12 6v6l4 2"/>',
 note:'<rect x="3" y="3" width="18" height="18" rx="3" fill="currentColor" stroke="none"/><path d="M7 8h10M7 12h10M7 16h6" stroke="white" stroke-width="1.2"/>',
 pin:'<path d="M19 9c0 5-7 13-7 13S5 14 5 9a7 7 0 1 1 14 0"/><circle cx="12" cy="9" r="2"/>',
 mic:'<rect x="9" y="2" width="6" height="13" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v4m-4 0h8"/>'
};
const icon=(name,cls='')=>`<svg class="${cls}" viewBox="0 0 24 24" aria-hidden="true">${paths[name]||paths.note}</svg>`;
const escapeText=v=>String(v).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const words=new Map(DEMO.words.map(w=>[w.id,w]));
const state={screen:'home',index:0,revealed:false,started:false,resumeScreen:'study',stamina:3,ratings:{},sessionRated:[],history:[],sheet:null,query:'',filter:'all',category:'all',bookDetail:null,fullSize:false,lessonTopic:'all',lessonDetail:null,sound:true,detailReturn:'book',notebookReturn:'home'};
const phone=document.querySelector('#phone');
let player=null;
const currentWord=()=>words.get(state.bookDetail||DEMO.lesson[state.index]||DEMO.lesson[0]);
const primary=(text,action,extra='')=>`<button class="primary ${extra}" data-action="${action}">${text}</button>`;
const iconButton=(name,label,action,cls='')=>`<button class="icon-button ${cls}" aria-label="${escapeText(label)}" title="${escapeText(label)}" data-action="${action}">${icon(name)}</button>`;
function statusBar(){return `<div class="status-bar"><span>8:34</span><div class="status-right">${icon('wifi')}${icon('battery')}</div></div>`;}
function bolts(){return `<div class="bolts" aria-label="${state.stamina} of 3 stamina">${[0,1,2].map(i=>icon('bolt',i>=state.stamina?'empty':'')).join('')}</div>`;}
function appHeader(type='home'){
 let row='';
 if(type==='home')row=`<div class="brand">거리 <small>· GEORI</small></div><div class="header-tools"><button class="language" data-action="language">EN ${icon('down')}</button>${bolts()}${iconButton('info','Daily stamina','stamina')}${iconButton('user','Your account','account','profile')}</div>`;
 if(type==='mistakes')row=`${iconButton('back',state.notebookReturn==='settings'?'Back to settings':'Back to learn',state.notebookReturn,'back')}<div class="page-title">Mistake notebook</div>`;
 if(type==='lessons')row=`${iconButton('back','Back to learn','home','back')}<div class="page-title">Situation lessons</div>${iconButton('info','About lessons','lesson-info')}`;
 if(type==='book'||type==='settings')row=`<div class="page-title">${type==='book'?'Wordbook':'Settings'}</div><button class="language" data-action="language">EN ${icon('down')}</button>${iconButton('user','Your account','account','profile')}`;
 if(type==='study'||type==='review')row=`${iconButton('close','Close lesson','close')}<div class="study-title">${type==='review'?(state.bookDetail?'Word details':'Review again'):'Finding somewhere<br>to eat'}</div>${state.bookDetail?'':`<button class="undo" data-action="undo" ${state.started&&state.history.length?'':'disabled'}>Undo</button>`}`;
 return `<header class="app-header">${statusBar()}<div class="appbar">${row}</div>${type==='study'?`<div class="study-progress"><div class="progress-caption">${state.sessionRated.length} / 10 words rated</div><div class="mini-track"><span style="width:${state.sessionRated.length*10}%"></span></div></div>`:''}</header>`;
}
function bottomNav(active='home'){return `<nav class="bottom-nav" aria-label="Main navigation">${[['home','list','Learn'],['book','book','Wordbook'],['settings','gear','Settings']].map(([route,i,label])=>`<button class="nav-item ${route===active?'active':''}" data-action="${route}"><span class="nav-icon">${icon(i)}</span>${label}</button>`).join('')}<div class="home-indicator"></div></nav>`;}
function home(){
 const learned=Object.keys(state.ratings).length;
 return appHeader()+`<div class="phone-main home-main">
  <article class="hero-card"><img class="hero-photo" src="${words.get('0').image}" alt="분식 storefront"><div class="hero-caption"><div class="hero-emblem">${icon('bowl')}</div><div class="hero-text"><div class="hero-title-row"><h2>Finding somewhere<br>to eat</h2>${icon('chevron')}</div>${primary(`${state.started?'Resume':'Start lesson'} ${icon('arrow')}`,'start')}</div></div></article>
  <div class="stats-strip"><div class="stat"><div class="stat-top">${icon('book')}<span>${learned} / 300</span></div><div class="stat-label">Studied</div><div class="mini-track"><span style="width:${learned/3}%"></span></div></div><div class="stat"><button data-action="badges" aria-label="Badges, ${learned?1:0} of 11"><div class="stat-top">${icon('shield')}<span>${learned?1:0} / 11</span></div><div class="stat-label">Badges</div></button></div></div>
  <section><div class="section-label">Review</div><div class="mode-grid"><button class="mode" data-action="mistakes">${icon('list')}Mistake notebook${icon('chevron','chev')}</button><button class="mode" data-action="mode-old">${icon('repeat')}Oldest first${icon('chevron','chev')}</button></div></section>
  <section class="topics-section"><div class="section-label">Explore by topic<button class="text-link" data-action="lessons">All lessons ${icon('arrow')}</button></div><div class="topic-grid">${[['food','Food'],['train','Transport'],['bag','Shopping'],['bed','Stay'],['travel','Travel'],['shield','Safety']].map(([i,t])=>`<button class="topic" data-action="topic-${t}">${icon(i)}${t}</button>`).join('')}</div></section>
 </div>`+bottomNav();
}
function disclosure(title,i,body){return `<details class="disclosure"><summary>${icon(i)}<span>${escapeText(title)}</span>${icon('down','chevron')}</summary><div class="disclosure-body">${body}</div></details>`;}
function plate(w,yellow=true){return `<div class="word-plate ${yellow?'yellow':''}"><h2 class="word-korean">${escapeText(w.korean)}</h2><div class="word-roman">${escapeText(w.roman)}</div>${yellow?`<button class="speaker" data-action="audio-word" aria-label="Play pronunciation">${icon('speaker')}</button><div class="word-meaning">${escapeText(w.meaning)}</div>`:''}</div>`;}
function study(){
 const w=currentWord();
 return appHeader('study')+`<div class="phone-main study-main"><article class="study-card" id="swipe-card"><div class="study-photo-wrap"><img class="study-photo" src="${w.image}" alt="${escapeText(w.korean)} sign" draggable="false"><div class="target-frame"></div><button class="zoom-photo" data-action="zoom" aria-label="Zoom sign photo">${icon('zoom')}</button></div>${plate(w,state.revealed)}<div class="card-tint"></div><div class="swipe-label" id="swipe-label"></div></article>${state.revealed?disclosure('Meaning & usage','info',`<p>${escapeText(w.context)}</p>`)+`<div class="attribution">Audio generated using Typecast · Hyoeun</div>`:''}</div><footer class="study-footer">${!state.revealed?primary('Reveal meaning','reveal','reveal-button'):`<div class="rating-row"><button class="rate again" data-action="again">${icon('repeat')}Review again</button><button class="rate got" data-action="got">${icon('check')}Got it</button></div>`}</footer>`;
}
function review(){
 const w=currentWord();
 return appHeader('review')+`<div class="phone-main review-main"><div class="review-hero"><img class="review-photo" src="${w.image}" alt="${escapeText(w.korean)} sign">${plate(w)}</div><article class="example-card"><h3>Try this phrase</h3><div class="example-korean">${escapeText(w.example)}</div><div class="example-roman">${escapeText(w.exampleRoman)}</div><div class="example-meaning">${escapeText(w.exampleMeaning)}</div><button class="example-sound" data-action="audio-example" aria-label="Play example">${icon('speaker')}</button></article>${disclosure('Where you’ll see it','pin',escapeText(w.context))}${disclosure('Reading tip','book',escapeText(w.readingTip))}<button class="credits" data-action="credits">${icon('mic')}Voice credits</button></div><footer class="study-footer review-footer">${primary(state.bookDetail?(state.detailReturn==='mistakes'?'Back to notebook':'Back to wordbook'):'Continue',state.bookDetail?'detail-back':'continue')}</footer>`;
}
function getBookWords(){
 return ['출구','약국','분식','편의점'].map(k=>DEMO.words.find(w=>w.korean===k)).filter(w=>{
  const q=state.query.trim().toLowerCase(),r=state.ratings[w.id];
  return (!q||[w.korean,w.roman,w.meaning].some(v=>v.toLowerCase().includes(q))) && (state.filter==='all'||state.filter==='unseen'&&!r||state.filter===r) && (state.category==='all'||w.korean==='분식');
 });
}
function wordRows(){return getBookWords().map(w=>{const r=state.ratings[w.id];return `<button class="word-row" data-action="word-${w.id}"><div class="word-row-head"><strong>${escapeText(w.korean)}</strong><span>${escapeText(w.roman)}</span></div><div class="last-date">${icon('clock')}${r?'Today':'Not studied yet'}</div><div class="book-meaning">${escapeText(w.meaning)}</div>${r?`<div class="status-badge ${r}">${icon(r==='again'?'repeat':'check')}${r==='again'?'Review again':'Got it'}</div>`:''}${icon('chevron','chevron')}</button>`;}).join('')||`<p style="font-size:13px;color:var(--muted)">No words found.</p>`;}
function bookCount(){return state.query||state.filter!=='all'||state.category!=='all'?`${getBookWords().length} ${getBookWords().length===1?'word':'words'}`:'All words (300)';}
function book(){return appHeader('book')+`<div class="phone-main book-main"><label class="search-box">${icon('search')}<input id="book-search" type="search" aria-label="Search Korean or meaning" placeholder="Search Korean or meaning" value="${escapeText(state.query)}"></label><div class="book-tools"><div class="book-all" id="book-count">${bookCount()}</div><button class="filter-button" data-action="filter">${icon('filter')}Filter</button></div><div class="word-list" id="word-list">${wordRows()}</div></div>`+bottomNav('book');}
const TOPICS=[['food','Food','food'],['transport','Transport','train'],['shopping','Shopping','bag'],['stay','Stay','bed'],['tourism','Travel','travel'],['safety','Safety','shield']];
function lessons(){
 const list=LESSONS.filter(l=>state.lessonTopic==='all'||l.topic===state.lessonTopic);
 return appHeader('lessons')+`<div class="phone-main lessons-main"><div class="chips" aria-label="Lesson topics">${[['all','All'],...TOPICS].map(([v,t])=>`<button class="chip ${state.lessonTopic===v?'selected':''}" data-action="lesson-chip-${v}" aria-pressed="${state.lessonTopic===v}">${t}</button>`).join('')}</div><div class="lesson-list-heading"><strong>${list.length} lessons</strong><span>8–10 words each</span></div>${list.map(l=>{const first=l.id===LESSONS[0].id,topic=TOPICS.find(t=>t[0]===l.topic);return `<article class="lesson-card"><img class="lesson-thumb" src="${l.image}" alt="${escapeText(l.words[0].korean)} sign"><div class="lesson-copy"><div class="eyebrow">${topic[1]}</div><h2>${escapeText(l.title)}</h2><div class="lesson-keywords">${l.words.slice(0,3).map(w=>escapeText(w.korean)).join(' · ')}</div><div class="lesson-size">${l.words.length} words</div><button class="lesson-view" data-action="lesson-detail-${l.id}">View words ${icon('chevron')}</button>${first?primary(`${state.started?'Resume':'Start lesson'} ${icon('arrow')}`,'start'):''}</div></article>`}).join('')}</div>`+bottomNav();
}
function settings(){
 const learned=Object.keys(state.ratings).length;
 const row=(i,t,v,a)=>`<button class="settings-row" data-action="${a}"><span class="setting-icon">${icon(i)}</span><span>${t}</span><small>${v}</small>${icon('chevron','chevron')}</button>`;
 return appHeader('settings')+`<div class="phone-main settings-main"><button class="account-summary" data-action="account"><span class="avatar">${icon('user')}</span><span><strong>Your Korean journey</strong><small>Guest · Preview session</small></span>${icon('chevron')}</button><div class="settings-progress"><div><strong>${learned}</strong><small>Words studied</small></div><div><strong>${state.stamina} / 3</strong><small>Stamina</small></div><button data-action="badges"><strong>${learned?1:0} / 11</strong><small>Badges</small></button></div><section class="settings-group"><h2>Learning</h2><div class="settings-rows">${row('speaker','Sound',state.sound?'On':'Off','sound')}${row('book','Language','English','language')}${row('list','Mistake notebook',String(Object.values(state.ratings).filter(r=>r==='again').length),'mistakes')}</div></section><section class="settings-group"><h2>Help & about</h2><div class="settings-rows">${row('info','How to use','','help')}${row('bolt','Daily stamina',`${state.stamina} / 3`,'stamina')}${row('mic','Voice credits','','credits')}</div></section><div class="settings-brand"><strong>거리 · GEORI</strong><span>One sign. One word.</span></div></div>`+bottomNav('settings');
}
function mistakes(){
 const entries=DEMO.words.filter(w=>state.ratings[w.id]==='again');
 return appHeader('mistakes')+`<div class="phone-main mistakes-main"><div class="notebook-summary"><span class="notebook-icon">${icon('repeat')}</span><div><strong>${entries.length} ${entries.length===1?'word':'words'} to revisit</strong><small>One more look, one step closer.</small></div></div>${entries.length?entries.map(w=>`<button class="mistake-card" data-action="word-${w.id}"><img src="${w.image}" alt="${escapeText(w.korean)} sign"><span><strong>${escapeText(w.korean)}</strong><small>${escapeText(w.roman)}</small><span>${escapeText(w.meaning)}</span><em>Review again · Today</em></span>${icon('chevron')}</button>`).join(''):`<div class="notebook-empty">${icon('check')}<h2>A fresh page.</h2><p>Words you mark “Review again”<br>will be kept here.</p>${primary('Browse lessons','lessons')}</div>`}</div>`+bottomNav();
}
function result(){return appHeader()+`<div class="phone-main result-main"><div class="result-emblem">${icon('check')}</div><h2>A little more Korean.</h2><p>10 words explored.<br>You’re ready for your next stop.</p>${primary('Back to learn','home')}</div>`+bottomNav();}
function render(){
 stopSound();
 phone.innerHTML=({home,lessons,study,review,book,settings,result,mistakes}[state.screen]||home)();
 if(state.sheet)renderSheet();
 const preview=state.screen==='study'?(state.revealed?'revealed':'question'):state.screen;
 document.querySelectorAll('[data-preview]').forEach(b=>b.classList.toggle('active',b.dataset.preview===preview));
 const titles={home:'01 / HOME',lessons:'02 / LESSONS',question:'03 / BEFORE REVEAL',revealed:'04 / AFTER REVEAL',review:'05 / REVIEW DETAIL',book:'06 / WORDBOOK',settings:'08 / SETTINGS',mistakes:'07 / MISTAKE NOTEBOOK',result:'LESSON COMPLETE'};
 document.querySelector('#preview-caption').textContent=titles[preview]||preview.toUpperCase();
 setupSwipe();fitPhone();
 const chips=phone.querySelector('.lessons-main .chips'),selected=chips?.querySelector('.selected');
 if(chips&&selected)chips.scrollLeft=Math.max(0,selected.offsetLeft-chips.offsetLeft-8);
}
function openMistakes(){state.notebookReturn=state.screen==='settings'?'settings':'home';navigate('mistakes');}
function navigate(screen){state.screen=screen;state.sheet=null;state.bookDetail=null;render();}
function showStatus(text){document.querySelector('#studio-status').textContent=text;}
function start(){
 state.bookDetail=null;
 if(state.started){state.screen=state.resumeScreen;state.sheet=null;render();return;}
 if(state.stamina<=0){state.sheet='stamina';renderSheet();return;}
 Object.assign(state,{index:0,revealed:false,started:true,resumeScreen:'study',screen:'study',sessionRated:[],history:[],sheet:null,stamina:state.stamina-1});render();
}
function rate(rating){
 if(!state.revealed)return;
 state.history.push({index:state.index,revealed:state.revealed,ratings:{...state.ratings},sessionRated:[...state.sessionRated]});
 const w=currentWord();state.ratings[w.id]=rating;if(!state.sessionRated.includes(w.id))state.sessionRated.push(w.id);
 if(rating==='again'){state.screen='review';state.resumeScreen='review';render();}else next();
}
function next(){state.index++;state.revealed=false;state.bookDetail=null;if(state.index>=DEMO.lesson.length){state.screen='result';state.started=false;}else{state.screen='study';state.resumeScreen='study';}render();}
function undo(){if(state.bookDetail||!state.started||!['study','review'].includes(state.screen))return;const last=state.history.pop();if(!last)return;Object.assign(state,last,{screen:'study',resumeScreen:'study',bookDetail:null});render();}
function stopSound(){if(player){player.pause();player=null;}phone.querySelectorAll('.playing').forEach(e=>e.classList.remove('playing'));}
function playAudio(example=false){stopSound();if(!state.sound)return;const w=currentWord(),src=example?w.exampleAudio:w.audio;if(!src){showStatus('이 항목은 화면 미리보기만 제공합니다.');return;}player=new Audio(src);const b=phone.querySelector(example?'.example-sound':'.speaker');b?.classList.add('playing');player.onended=()=>b?.classList.remove('playing');player.play().catch(()=>{b?.classList.remove('playing');showStatus('브라우저에서 음성 재생을 사용할 수 없습니다. 디자인 검토는 계속할 수 있습니다.');});}
function renderSheet(){
 phone.querySelector('.app-overlay')?.remove();
 const type=state.sheet;if(!type)return;
 let title='',body='',actions=primary('Done','dismiss');
 if(type==='lesson-detail'){
  const l=LESSONS.find(l=>l.id===state.lessonDetail);if(!l)return;
  title=l.title;body=`<div class="lesson-detail-photo"><img src="${l.image}" alt="${escapeText(l.words[0].korean)} sign"><span>${l.words.length} words</span></div><div class="lesson-word-preview">${l.words.map(w=>`<div><strong>${escapeText(w.korean)}</strong><span>${escapeText(w.meaning)}</span></div>`).join('')}</div>`;
  actions=l.id===LESSONS[0].id?`<button class="secondary" data-action="dismiss">Back</button>${primary(state.started?'Resume':'Start lesson','start')}`:primary('Back to lessons','dismiss');
 }
 if(type==='pause'){title='Pause this lesson?';body='<p>Your place is saved. You can resume without using more stamina.</p>';actions=`<button class="secondary" data-action="dismiss">Keep learning</button>${primary('Save & leave','leave')}`;}
 if(type==='stamina'){title='Daily stamina';body='<p>3 each day. Starting a new lesson uses 1.<br>Resuming is free. Refills at midnight.</p>';}
 if(type==='account'){title='Your progress';body='<p>Saved on this device</p><div class="settings-card">'+icon('user')+'<span>Sign in to save progress</span></div>';showStatus('로그인 연결 없이 계정 화면의 디자인만 보여줍니다.');}
 if(type==='language'){title='Your language';body='<div class="sheet-options"><button class="sheet-option selected">English '+icon('check')+'</button><button class="sheet-option" data-action="preview-only">日本語</button></div>';}
 if(type==='lesson-info'){title='Learn by situation';body='<p>Your words and progress are shared across lessons and your wordbook.</p>';}
 if(type==='credits'){title='Voice credits';body='<p>Audio generated using Typecast.<br>Voice: Hyoeun (효은)</p><p>Existing audio for a non-commercial learning prototype.</p>';}
 if(type==='help'){title='One sign. One word.';body='<p>Look at the sign, reveal the meaning, then swipe left to review again or right if you got it.</p>';}
 if(type==='badges'){title='Your badges';body=`<div class="settings-card">${icon('shield')}<span>First Sign<br><small>${Object.keys(state.ratings).length?'Earned':'0 / 1 studied'}</small></span></div><p>Explore Korean, one word at a time.</p>`;}
 if(type==='filter'){
  title='Filter words';body=`<div class="panel-label" style="margin:16px 0 8px">CATEGORY</div><div class="chips">${[['all','All'],['food','Food & Drink']].map(([v,t])=>`<button class="chip ${state.category===v?'selected':''}" data-action="category-${v}">${t}</button>`).join('')}</div><div class="panel-label" style="margin:20px 0 8px">STUDY STATUS</div><div class="sheet-options">${[['all','All words'],['unseen','Not studied yet'],['got','Got it'],['again','Review again']].map(([v,t])=>`<button class="sheet-option ${state.filter===v?'selected':''}" data-action="filter-${v}">${t}${state.filter===v?icon('check'):''}</button>`).join('')}</div>`;
  actions=`<button class="secondary" data-action="reset-filters">Reset filters</button>${primary('Show words','dismiss')}`;
 }
 const overlay=document.createElement('div');overlay.className='app-overlay';overlay.innerHTML=`<section class="sheet" role="dialog" aria-modal="true" aria-label="${escapeText(title)}"><h2>${title}</h2>${body}<div class="sheet-actions">${actions}</div></section>`;overlay.addEventListener('click',e=>{if(e.target===overlay){state.sheet=null;render();}});phone.append(overlay);
}
function zoom(){const w=currentWord();const el=document.createElement('div');el.className='zoom-sheet';el.innerHTML=`<img src="${w.image}" alt="${escapeText(w.korean)} sign, enlarged">${iconButton('close','Close enlarged photo','close-zoom')}`;phone.append(el);}
function setupSwipe(){
 const card=phone.querySelector('#swipe-card');if(!card)return;let origin=null,dx=0,horizontal=false;
 const clear=()=>{card.style.setProperty('--drag','0px');card.style.setProperty('--rotation','0deg');card.style.setProperty('--tint','transparent');card.style.setProperty('--feedback','0');origin=null;dx=0;horizontal=false;};
 card.addEventListener('pointerdown',e=>{if(e.target.closest('button'))return;origin={x:e.clientX,y:e.clientY};dx=0;horizontal=false;});
 card.addEventListener('pointermove',e=>{if(!origin||!state.revealed)return;const scale=card.getBoundingClientRect().width/card.offsetWidth;dx=(e.clientX-origin.x)/scale;const dy=(e.clientY-origin.y)/scale;if(!horizontal){if(Math.abs(dy)>Math.abs(dx)+8){origin=null;return;}if(Math.abs(dx)>9){horizontal=true;card.setPointerCapture(e.pointerId);}}if(!horizontal)return;e.preventDefault();const progress=Math.min(Math.abs(dx)/100,1);card.style.setProperty('--drag',Math.max(-120,Math.min(120,dx))+'px');card.style.setProperty('--rotation',dx/35+'deg');card.style.setProperty('--tint',dx>0?`rgba(22,163,74,${progress*.32})`:`rgba(220,38,38,${progress*.3})`);const label=card.querySelector('#swipe-label');label.textContent=dx>0?'✓ Got it':'↻ Review again';label.classList.toggle('got',dx>0);card.style.setProperty('--feedback',Math.min(progress*1.4,1));});
 card.addEventListener('pointerup',()=>{const choice=horizontal&&Math.abs(dx)>95?(dx>0?'got':'again'):null;clear();if(choice)rate(choice);});card.addEventListener('pointercancel',clear);
}
phone.addEventListener('click',e=>{
 const b=e.target.closest('[data-action]');if(!b||b.disabled)return;const a=b.dataset.action;
 if(['home','lessons','book','settings'].includes(a)){if(a==='lessons')state.lessonTopic='all';navigate(a);return;}
 if(a==='mistakes'){openMistakes();return;}
 if(a==='start'){start();return;}if(a==='reveal'){state.revealed=true;render();return;}
 if(a==='again'||a==='got'){rate(a);return;}if(a==='continue'){next();return;}if(a==='undo'){undo();return;}
 if(a==='close'){if(state.bookDetail){navigate(state.detailReturn);return;}if(state.started){state.sheet='pause';renderSheet();}else navigate('home');return;}
 if(a==='leave'){state.resumeScreen=state.screen;navigate('home');return;}if(a==='dismiss'){state.sheet=null;render();return;}
 if(a==='zoom'){zoom();return;}if(a==='close-zoom'){phone.querySelector('.zoom-sheet')?.remove();return;}
 if(a==='audio-word'){playAudio();return;}if(a==='audio-example'){playAudio(true);return;}
 if(a==='detail-back'){navigate(state.detailReturn);return;}
 if(a.startsWith('word-')){state.detailReturn=state.screen==='mistakes'?'mistakes':'book';state.bookDetail=a.slice(5);state.screen='review';render();return;}
 if(a.startsWith('topic-')){const label=a.slice(6);state.lessonTopic=TOPICS.find(t=>t[1]===label)?.[0]||'all';navigate('lessons');return;}
 if(a.startsWith('lesson-chip-')){state.lessonTopic=a.slice(12);render();return;}
 if(a.startsWith('lesson-detail-')){state.lessonDetail=a.slice(14);state.sheet='lesson-detail';renderSheet();return;}
 if(a==='sound'){state.sound=!state.sound;render();return;}
 if(a.startsWith('filter-')){state.filter=a.slice(7);renderSheet();return;}if(a.startsWith('category-')){state.category=a.slice(9);renderSheet();return;}
 if(a==='reset-filters'){state.filter='all';state.category='all';renderSheet();return;}
 if(a==='preview-only'||a.startsWith('mode-')||a==='sound'){showStatus('디자인 미리보기입니다. 홈의 첫 번째 수업만 연결되어 있습니다.');return;}
 if(['stamina','account','language','lesson-info','credits','help','badges','filter'].includes(a)){state.sheet=a;renderSheet();}
});
phone.addEventListener('input',e=>{if(e.target.id==='book-search'){state.query=e.target.value;phone.querySelector('#word-list').innerHTML=wordRows();phone.querySelector('#book-count').textContent=bookCount();}});
document.querySelector('#view-menu').addEventListener('click',e=>{const b=e.target.closest('[data-preview]');if(!b)return;const view=b.dataset.preview;state.sheet=null;state.bookDetail=null;if(['question','revealed','review'].includes(view)){state.index=0;state.revealed=view!=='question';state.screen=view==='review'?'review':'study';}else state.screen=view;showStatus('');render();});
document.querySelector('#blue-control').addEventListener('input',e=>document.documentElement.style.setProperty('--blue',e.target.value));
document.querySelector('#yellow-control').addEventListener('input',e=>document.documentElement.style.setProperty('--yellow',e.target.value));
document.querySelector('#radius-control').addEventListener('input',e=>{document.documentElement.style.setProperty('--radius',e.target.value+'px');document.querySelector('#radius-value').textContent=e.target.value;});
document.querySelector('#reset-style').addEventListener('click',()=>{document.documentElement.style.removeProperty('--blue');document.documentElement.style.removeProperty('--yellow');document.documentElement.style.removeProperty('--radius');document.querySelector('#blue-control').value='#1738c5';document.querySelector('#yellow-control').value='#ffd32b';document.querySelector('#radius-control').value=12;document.querySelector('#radius-value').textContent='12';});
document.addEventListener('keydown',e=>{if(e.key==='Escape'){phone.querySelector('.zoom-sheet')?.remove();if(state.sheet){state.sheet=null;render();}}});
function fitPhone(){
 const stage=document.querySelector('#stage'),frame=document.querySelector('#phone-frame');const mobile=innerWidth<=700;
 const availableHeight=stage.clientHeight-(mobile?0:82),availableWidth=stage.clientWidth-(mobile?0:52);
 const tokens=getComputedStyle(document.documentElement),width=parseFloat(tokens.getPropertyValue('--phone-width'))||390,height=parseFloat(tokens.getPropertyValue('--phone-height'))||812;
 const scale=state.fullSize?Math.min(1,availableWidth/width):Math.min(1,availableHeight/height,availableWidth/width);
 phone.style.transform=`scale(${scale})`;frame.style.width=width*scale+'px';frame.style.height=height*scale+'px';stage.style.justifyContent=state.fullSize?'flex-start':'center';frame.style.margin=state.fullSize?'0 auto':mobile?'auto':'0 auto';
}
document.querySelector('#zoom-toggle').addEventListener('click',e=>{state.fullSize=!state.fullSize;e.target.textContent=state.fullSize?'화면 맞춤':'원본 크기';fitPhone();});
document.querySelector('#style-toggle').addEventListener('click',()=>document.querySelector('.design-panel').classList.toggle('style-open'));
new ResizeObserver(fitPhone).observe(document.querySelector('#stage'));
render();
