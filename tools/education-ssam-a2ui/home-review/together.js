/* Shared tuition and study rooms. Invitations carry a demo snapshot, never account data. */
(()=>{
'use strict';
const root=$('section-view'), C=window.SSAMCourseCatalog, key='ssam-study-rooms-2', DAY=86400000, E=esc;
const money=n=>n.toLocaleString('ko-KR')+'원', date=t=>new Date(t).toLocaleDateString('ko-KR',{month:'long',day:'numeric',timeZone:'Asia/Seoul'}), now=()=>Date.now();
const names=['민준','서연','지우','현우','수빈'], modes=['친구만','우리 학교','같은 교재','공개 모집'];
const mine=()=>[...C.myCourses().map(c=>c.id),...enrolled().map(i=>'home-'+i)];
function info(id){
 if(!/^home-\d+$/.test(id))return C.courseInfo(id);
 const i=+id.slice(5),d=data[i];return d&&{title:d[2],subject:d[0],focus:d[3],book:bookRef(i).b.title,weeks:[d[2],d[3],'응용과 실전','오답과 복습']};
}
const samples=['c0743',...['영어','국어','과학','사회','역사'].map(sub=>SSAMLibrary.c.find(a=>a[5]===sub&&a[2]==='중등'&&a[3]===2)?.[0])].filter(id=>id&&info(id));
const rows=readStore(key,{}), first=samples[0];
const marketFace=`<path fill="#5749ab" d="M9 35Q5 9 27 13Q38 17 46 12Q70 1 71 29Q71 38 78 45Q89 66 63 69Q55 69 49 80Q40 92 29 78Q24 69 14 69Q-6 65 4 48Z"/><circle cx="68" cy="17" r="7.5" fill="#b9e962"/><g fill="#e1f8c4"><rect x="27" y="37" width="5" height="10" rx="3"/><rect x="49" y="37" width="5" height="10" rx="3"/></g><path d="M35 52q5 6 11 0" stroke="#e1f8c4" stroke-width="2.8" fill="none" stroke-linecap="round"/>`
function marketArt(mission){return `<svg aria-hidden="true" class="tg-art" viewBox="0 0 164 127">
<path opacity="${mission?0:1}" fill="${mission?'#ddd7ff':'#d1f0ba'}" d="M22 127Q-14 65 30 28T164 6V127Z"/>
<g transform="translate(${mission?'42 12':'20 13'}) rotate(-7 40 40)">${marketFace}</g>
<path fill="none" stroke="#fbd046" stroke-width="5" d="M52 17l-5-8m15 4L61 2m10 13 5-9"/>
${mission?`<g transform="rotate(7 90 89)"><rect x="40" y="73" width="92" height="48" rx="10" fill="#8472ec"/><path d="M44 83h83" stroke="#c6bfff" stroke-width="3"/><rect x="105" y="89" width="31" height="20" rx="6" fill="#4839a9"/><circle cx="115" cy="99" r="3" fill="#ffe678"/></g>
<g fill="#ffcd4b" stroke="#fff0a9" stroke-width="3"><circle cx="37" cy="93" r="19"/><circle cx="137" cy="42" r="14"/></g>
<path d="M26 88l6 13 5-14 5 14 5-13m-22 5h24m81-55 4 9 3-10 3 10 4-9m-15 4h16" stroke="#ad6100" stroke-width="2.5" stroke-linejoin="round" fill="none"/>
<path d="M24 38l3 9 9 3-9 3-3 10-3-10-9-3 9-3Z" fill="#fff"/>`:
`<g transform="translate(93 34) scale(.79)">${marketFace}</g><path d="M119 34Q96 9 117 14Q129 10 127 22Z" fill="#df7364"/><path fill="#64a2ba" d="M47 85q-2-8 7-8h70q8 0 6 8l-6 38H54Z"/><circle cx="89" cy="100" r="6" fill="#d1f5b1"/>`}
<g fill="#7261bf"><ellipse cx="${mission?58:49}" cy="93" rx="10" ry="7" transform="rotate(35 ${mission?58:49} 93)"/><ellipse cx="127" cy="86" rx="10" ry="7" transform="rotate(-35 127 86)"/></g></svg>`}

function room(course,n=0,age=0,me=-1,id=crypto.randomUUID()){
 return {course,id,start:now()-age*DAY,me,n,total:50000,mode:0,log:[],chat:[],checks:{},answers:[],votes:[],muted:[],cheers:[]};
}
const bookTypes=['기출문제집','수능특강','교과서'];
const offers=samples.map((c,i)=>({...room(c,[4,3,2,4,1,2][i],i+1,-1,'public'+i),mode:1+i%3,total:[50000,40000,30000,0,50000,40000][i],bookType:bookTypes[i%3]}));
// Profile-based catalog recommendations are also offered as clearly labelled sample rooms.
const profileOffers=new Map();
function availableOffers(){
 const picks=profile?C.missionPicks().filter(id=>info(id)&&!samples.includes(id)).slice(0,6):[];
 picks.forEach((id,i)=>{if(!profileOffers.has(id))profileOffers.set(id,{...room(id,[4,3,2,3,1,2][i],i+1,-1,'sample-'+id),mode:1+i%3,total:[50000,40000,30000,35000,45000,40000][i],bookType:bookTypes[i%3]})});
 return [...picks.map(id=>profileOffers.get(id)),...offers];
}
const period=x=>[1,3,7,14].includes(x.period)?x.period:14; // Legacy rooms retain their original 14-day rule.
const inviteCode=x=>x.code||('SSAM'+x.id.replace(/[^a-z0-9]/gi,'').slice(-8).toUpperCase());

const activeKey='ssam-study-room-active-v2';
const activeRoom=()=>{try{return rows[sessionStorage.getItem(activeKey)]}catch{return null}};
const rememberRoom=x=>{try{if(x?.id)sessionStorage.setItem(activeKey,x.id);else sessionStorage.removeItem(activeKey)}catch{}};
let r=activeRoom()||room(first),demo='',flash='',filter='전체',page='',loop,invited='',note='',last='',pendingCheck=null,query='',sort='deadline',entry='',entryError='';
const save=()=>{if(!demo&&r.me>=0){rows[r.id]=r;rememberRoom(r);writeStore(key,rows)}};
const closeAt=x=>x.start+period(x)*DAY, left=x=>Math.max(0,Math.ceil((closeAt(x)-now())/DAY)),closed=x=>x.n===5||!left(x);
const age=x=>Math.max(0,Math.floor((now()-x.start)/DAY)), price=x=>x.total/5;
const share=(x,count,index)=>Math.floor(x.total/count)+(index<x.total%count?1:0);
const balance=x=>share(x,Math.max(x.n,1),Math.max(x.me,0))-price(x);
const stamp=()=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Seoul'}).format(new Date()),who=i=>i===r.me?'나':names[i];
const A='혼자 개설|기존 방 참여|친구 초대|참여자도 초대|다시 공유|비회원 초대장|동시 신청|마지막 자리 마감|공개로 전환|우리 학교|같은 교재|친구 탈퇴|정원 충족|마감 3일 전|마감 하루 전|혼자 마감|3명 정산|마지막 날 합류|중복 참여|방장 인계'.split('|');
const B='첫날 공부|새 친구 참여|중간 합류|실력 진단|같이 시작|집중방 합류|집중 타이머|공부 초대|완료 인증|전원 완료|연속 달성|응원하기|문제 공유|친구의 설명|나도 궁금해요|쌤의 공동 풀이|개인 과외|서로 다른 진도|심화학습|기초 보충|결석 후 복귀|시험 일정 조율|함께 시험|나중에 응시|공동 오답 분석|내 오답 복습|자료 공유|대화 알림|신고와 차단|목표 제안|일정 투표|중도 탈퇴|용돈미션 연결|수료|다음 쌤'.split('|');
const pagesA='plan detail invite invite invite detail detail full manage find find manage bill room room bill bill detail detail leave'.split(' ');
const pagesB='study room catchup diagnose focus focus focus friends study friends friends friends chat chat chat chat chat schedule study study catchup vote exam exam result result materials chat safety vote vote leave mission finish next'.split(' ');
function example(code){
 const a=code[0]==='A',i=Number(code.slice(1));
 if(!(a?A:B)[i-1])return;
 demo=code;filter='전체';query='';sort='deadline';note='';
 r=room(first,3,6,0);
 if(a){
  r.n=[0,2,1,2,3,3,4,5,2,2,3,3,5,3,4,1,3,2,2,3][i-1];
  if([1,2,6,7,8,18].includes(i))r.me=-1;
  if([4,5].includes(i))r.me=1;
  if(i===1)r.start=now();
  if(i===10||i===11)filter=modes[i-9];
  if(i>=14&&i<=18)r.start=now()-[11,13,14,14,13][i-14]*DAY;
  if(i===7)r.race=true;
  if(i===6)note='초대장을 저장했어요. 체험 계정으로 이어갈 수 있어요.';
  if(i===19)note='이미 참여한 방이에요. 다시 결제하지 않아도 돼요.';
 }else{
  r.n=i===1?1:i===2?2:5;r.start=now()-(i===1?0:i>=34?28:7)*DAY;
  if(i===2)r.log=['서연님이 방에 들어왔어요.'];
  if(i===3||i===4)r.me=4;
  if(i===7)r.timer=now()-83000;
  if(i===9)r.checks[stamp()]=[0,1,2];
  if(i===10||i===11){r.everyone=true;r.checks[stamp()]=[0,1,2];r.streak=i===11?4:1}
  if(i===14)r.chat=['서연 · 같은 항을 먼저 모아 보면 어떨까요?'];
  if(i===15)r.curious=2;
  if(i===16||i===17)r.explain=true;
  if(i===19||i===20)r.track=i===19?'심화':'기초 보충';
  if(i===21)note='이틀 쉬었어요. 놓친 핵심 개념부터 이어가세요.';
  if(i===24)r.later=true;
  if(i===25||i===26)r.answers=[1,0,1];
  if(i===30)r.goalVote=true;
  if(i===31)r.votes=['서연','지우'];
  if(i>=34)r.finished=true;
 }
 go((a?pagesA:pagesB)[i-1]);
}
const btn=(t,a,v='',cl='plain')=>'<button type="button" class="wm-btn '+cl+'" data-tg="'+a+'" data-v="'+E(v)+'">'+t+'</button>';
const solid=(t,a,v)=>btn(t,a,v,'solid'), outline=(t,a,v)=>btn(t,a,v,'outline'), h=t=>'<h2>'+t+'</h2>', small=t=>'<p class="wm-note">'+t+'</p>',tag=t=>'<small class="wm-tag">'+t+'</small>',box=t=>'<section class="wm-panel">'+t+'</section>';
const line=(t,v)=>'<div class="wm-row"><span>'+t+'</span><strong>'+v+'</strong></div>',link=(t,v)=>btn('<span>'+t+'</span><span>›</span>','go',v,'line');
const hero=(k,t,d)=>'<div class="wm-hero"><div>'+k+'<strong>'+t+'</strong>'+d+'</div><div class="wm-art">'+document.querySelector('nav .fallback').outerHTML.replace(/style="[^"]*"/,'style="display:block;stroke:none"')+'</div></div>';
function book(id,sub=''){
 const c=info(id);
 return '<span class="wm-book"><span class="tg-cover">'+(id.startsWith('home-')?cover(bookRef(+id.slice(5)).i,bookRef(+id.slice(5)).j):C.missionCover(id))+'</span><span><b>'+E(c.title)+'</b><small>'+E(sub||c.book||c.focus)+'</small></span></span>';
}
const list=()=>Object.values(rows).filter(x=>x&&info(x.course)).reverse();
const viewOffers=()=>availableOffers().filter(x=>!rows[x.id]&&!closed(x)&&!list().some(y=>y.course===x.course&&!y.finished));
function matches(x){
 const c=info(x.course),text=[c.title,c.subject,c.focus,c.book,x.bookType,modes[x.mode]].filter(Boolean).join(' ').toLocaleLowerCase('ko-KR');
 const q=query.trim().toLocaleLowerCase('ko-KR');
 return (!q||q.split(/\s+/).every(t=>text.includes(t)))&&(filter==='전체'||filter==='한 자리'&&x.n===4||filter==='무료'&&!x.total||filter==='우리 학교'&&x.mode===1||filter==='같은 교재'&&x.mode===2||bookTypes.includes(filter)&&x.bookType===filter);
}
function marketList(){
 const found=viewOffers().filter(matches).sort((a,b)=>sort==='price'?price(a)-price(b)||closeAt(a)-closeAt(b):sort==='members'?b.n-a.n||closeAt(a)-closeAt(b):closeAt(a)-closeAt(b));
 return '<div class="tg-market-title">'+h('모집 중인 공부방')+'<select id="tg-sort" aria-label="공부방 정렬">'+[['deadline','마감순'],['price','낮은 가격순'],['members','참여 많은 순']].map(([v,t])=>'<option value="'+v+'" '+(v===sort?'selected':'')+'>'+t+'</option>').join('')+'</select></div>'+
 '<div class="tg-filter" aria-label="공부방 필터">'+[['전체','전체'],['한 자리','한 자리 남음'],['우리 학교','우리 학교'],['같은 교재','같은 교재'],['무료','무료']].map(([v,t])=>btn(t,'filter',v,'chip'+(v===filter?' active':''))).join('')+btn((bookTypes.includes(filter)?filter:'교재별')+' ﹀','go','books','chip'+(bookTypes.includes(filter)?' active':''))+'</div>'+
 (filter==='우리 학교'?small(profile?E(profile.school)+' · 우리 학교 모집 예시':'학교·학년을 설정하면 학교 기준을 확인할 수 있어요.'):'' )+
 (query?'<div class="tg-search-caption">'+E(query)+' 검색 결과 '+found.length+'개 '+btn('검색 해제','clear-search')+'</div>':'')+
 (found.length?found.map(card).join(''):'<div class="tg-empty">'+h('조건에 맞는 공부방이 없어요')+small('다른 검색어 또는 필터를 선택해 보세요.')+outline('전체 공부방 보기','clear-filter')+'</div>');
}
function marketTabs(active){return '<div class="tg-market-tabs" aria-label="함께 메뉴">'+[['home','방 찾기'],['list','내 공부방']].map(([v,t])=>'<button class="wm-btn '+(active===v?'active':'')+'" data-tg="go" data-v="'+v+'" aria-pressed="'+(active===v)+'">'+t+'</button>').join('')+'</div>'}
function marketActions(){return '<div class="tg-actions">'+solid('＋ 공부방 만들기','go','choose')+outline('초대 코드 입력','go','code')+'</div>'}
function marketHero(){return btn('<span class="tg-banner-text"><strong>수강료는 <em>함께</em> 나누고<br>AI 과외는 <em>1:1로</em></strong><small>5명 모이면 수강료가 1/5</small></span>'+marketArt(false),'go','help','tg-banner')}
function marketHome(){return marketTabs('home')+marketHero()+marketActions()+marketList()+(mine().length?h('내가 고른 쌤과 함께')+mine().slice(0,2).map(id=>btn(book(id),'pick',id,'select')).join(''):'')+link('받은 초대장','inbox')}
function marketMine(all){return marketTabs('list')+(all.length?h('내 공부방')+all.map(card).join(''):'<div class="tg-empty">'+h('아직 참여한 공부방이 없어요')+small('듣고 싶은 강좌를 골라 친구와 수강료를 나눠 보세요.')+solid('모집 중인 공부방 찾기','go','home')+'</div>')+marketActions()+link('받은 초대장','inbox')}

function card(x){
 const joined=x.me>=0,amount=x.total;
 return btn(book(x.course,(joined?(x.finished?'수료':age(x)+1+'일째 공부 중'):modes[x.mode]+' · '+(x.bookType||'공동 수강')))+'<div class="tg-roster"><span class="tg-bars" aria-hidden="true">'+Array.from({length:5},(_,i)=>'<i class="'+(i<x.n?'on':'')+'"></i>').join('')+'</span><small>'+x.n+'/5명</small><span class="tg-rate"><small>5명일 때</small> <b>'+money(price(x))+'</b></span></div>'+ '<div class="tg-roster"><span>'+tag(closed(x)?'모집 종료':(5-x.n)+'자리 남음')+' <small>'+ (closed(x)?'':left(x)===1?'내일 마감':left(x)+'일 뒤 마감')+'</small></span><small>'+ (joined?closed(x)?balance(x)&&!x.paid?'차액 확인':'정산 완료':'공부방 입장':'혼자 '+money(amount))+'</small></div>',joined?'open':'offer',x.id,'tg-card');
}
function seats(){
 return '<div class="tg-seats">'+names.map((n,i)=>i<r.n?'<div><i>'+who(i)[0]+'</i>'+who(i)+(i===0?' · 방장':'')+'</div>':closed(r)?'<div><i>−</i>마감</div>':btn('<i>＋</i>초대','go','invite')).join('')+'</div>';
}
const feeTable=()=>h('마감 인원별 1인 수강료')+[5,4,3,2,1].map(n=>line(n+'명',n===3&&r.total?'약 '+money(Math.round(r.total/3)):money(share(r,n,0)))).join('')+small('1원 단위 차이는 신청 순서대로 나눠요. 최초 납부액을 뺀 차액만 정산해요.');
function summary(){
 const n=r.n+(r.me<0&&r.n<5?1:0),diff=share(r,n,r.me<0?n-1:r.me)-price(r);
 return line('전체 수강료 · 정원 5명',money(r.total))+line(r.me<0?'지금 낼 금액':'처음 낸 금액',money(price(r)))+line(closed(r)?'최종 부담금':'현재 인원 기준 · '+n+'명',money(diff+price(r)))+line(r.paid?'정산 완료':closed(r)?'추가 납부액':'예상 추가금',money(r.paid?0:diff))+
 small('개설 '+date(r.start)+' · 마감 '+date(closeAt(r))+' '+new Date(closeAt(r)).toLocaleTimeString('ko-KR',{hour:'2-digit',minute:'2-digit',timeZone:'Asia/Seoul'})+' 또는 5명 충족 시')+
 (!closed(r)&&r.total?small('개설 후 '+period(r)+'일 동안 모집해요. 혼자 마감하면 최대 '+money(r.total-price(r))+'을 더 내요. 자동 결제는 없어요.'):'');
}
function tabs(){
 return '<div class="tg-tabs">'+['공부방','일정','친구들','자료','대화'].map((t,i)=>{let v=['room','schedule','friends','materials','chat'][i];return btn(t,'go',v,page===v?'here':'plain')}).join('')+'</div>';
}
function shareURL(){
 const u=new URL(location.pathname,location.origin);u.search='?browse=1';
 u.hash='together/join/'+[r.id,r.course,r.start,r.n,r.total,r.mode,period(r)].join('~');return u.href;
}
function parseInvite(token){
 const [id,course,t,n,total,mode,days,...rest]=(token||'').split('~');
 if(rest.length||!/^[a-zA-Z0-9-]{1,50}$/.test(id)||!/^([cs]\d+|home-\d+)$/.test(course)||!info(course)||!/^\d{13}$/.test(t)||+t>now()+60000||!(/^[1-5]$/.test(n))||!/^\d{1,6}$/.test(total)||![0,30000,35000,40000,45000,50000].includes(+total)||!(/^[0-3]$/.test(mode))||(days!==undefined&&!/^(1|3|7|14)$/.test(days)))return null;
 return Object.hasOwn(rows,id)?rows[id]:{...room(course,+n,0,-1,id),start:+t,total:+total,mode:+mode,period:days===undefined?14:+days};
}
function redeem(raw){
 entry=raw.trim();entryError='';const code=entry.toUpperCase();
 if(!code){entryError='초대 코드를 입력해 주세요.';draw();return}
 const stored=list().find(x=>inviteCode(x)===code);
 if(stored){r=stored;rememberRoom(r);go('room');return}
 if(code==='SSAM25'){
  r={...room(samples[3]||first,3,1,-1,'invite-example'),mode:0,period:7,code:'SSAM25'};go('detail');return;
 }
 try{
  const u=new URL(entry,location.origin);
  if(u.origin===location.origin&&u.pathname===location.pathname&&u.hash.startsWith('#together/join/')){
   const parsed=parseInvite(u.hash.slice('#together/join/'.length));if(parsed){r=parsed;go(r.me>=0?'room':'detail');return}
  }
 }catch{}
 entryError='초대 코드를 확인해 주세요. 다른 기기에서 받은 초대는 전체 링크를 붙여 넣어 주세요.';draw();
}
function qr(url){
 const q=new StudyQR(-1,1);q.addData(url);q.make();let path='';
 q.modules.forEach((row,y)=>row.forEach((on,x)=>{if(on)path+='M'+x+' '+y+'h1v1h-1z'}));
 return '<svg class="tg-qr" aria-label="초대장 QR" viewBox="-4 -4 '+(q.modules.length+8)+' '+(q.modules.length+8)+'" shape-rendering="crispEdges"><path fill="black" d="'+path+'"/></svg>';
}
const work=['개념 살펴보기','대표 문제 풀기','오답 다시 보기'];
function tutor(text){
 return '<a class="wm-btn outline" href="../../intelligent-ui/?ssam=1&amp;course='+encodeURIComponent(info(r.course).title)+'&amp;unit='+encodeURIComponent(topic())+'">'+text+'</a>';
}
const topic=()=>info(r.course).weeks[Math.min(3,Math.floor(age(r)/7))]||info(r.course).focus;
const done=()=>r.checks[stamp()]||[];
const dayDone=()=>done().length===3;
function checkPanel(i){
 if(pendingCheck!==i||done().includes(i))return '';
 return box(tag('완료 확인')+h(work[i])+small('1:1 쌤과 학습한 뒤, 실제로 마친 경우에만 완료를 기록해 주세요.')+tutor('1:1 쌤과 공부하기')+solid('학습 완료 확인','check-confirm',i)+outline('다음에 하기','check-cancel',i));
}
const studyBlock=()=>h('오늘의 공부')+small(E(topic())+' · '+E(r.track||'기본')+' 과정')+'<progress max="3" value="'+done().length+'"></progress>'+solid(dayDone()?'오늘 공부 완료 · 기록 보기':done().length?'이어서 공부하기':'오늘 공부하기','go','study')+link('친구와 집중하기','focus');
function recruiting(){
 return h('함께 공부하는 친구들 · '+r.n+'/5명')+seats()+(closed(r)?
 box(tag('모집 종료')+line(r.paid?'정산 완료':'추가 납부액',money(r.paid?0:balance(r)))+link('정산 내역','bill')):
 small('마감까지 '+left(r)+'일 · '+(5-r.n)+'명 더 모이면 추가금이 없어요.')+line('현재 예상 추가금',money(balance(r)))+outline('친구 초대하기','go','invite')+link('수강료와 모집 관리','manage'));
}

const prompts=[['3x + 2 = 14일 때 x는?','4','6'],['x + y = 8, x = 3일 때 y는?','11','5'],['2(x + 3) = 10일 때 x는?','2','4']];
function quiz(){return info(r.course).subject==='수학'?prompts:[['새 개념을 익힌 뒤 이해를 확인하는 방법은?','내 말로 설명하기','제목만 읽기'],['틀린 문제를 복습할 때는?','답만 외우기','틀린 이유부터 찾기'],['공부를 마친 뒤에는?','책을 덮고 떠올리기','페이지 수만 세기']]}
const explanations=['양변에서 2를 빼고 3으로 나누면 4예요.','8에서 3을 빼면 5예요.','양변을 2로 나누고 3을 빼면 2예요.'];
const explanation=i=>quiz()===prompts?explanations[i]:quiz()[i][1+i%2];
const materials=()=>book(r.course)+line('이번 주 범위',E(topic()))+btn('공부방에 교재와 범위 공유','resource','','outline')+link('공유한 자료 확인','chat');
const choices=(labels,act)=>labels.map((x,i)=>outline(x,act,i)).join('');
function screen(){
 const c=info(r.course),all=list(),open=viewOffers(),n=r.n;
 const members=names.slice(0,n).map((_,i)=>who(i)), peer=members.find(t=>t!=='나')||'친구';
 const courseRow=id=>btn(book(id),'pick',id,'select');
 const goRoom=solid('공부방으로','go','room');
 switch(page){
 case 'cases':return h('모집과 정산 · 20')+A.map((t,i)=>btn('A'+(i+1)+'　'+t+'  ›','example','A'+(i+1),'line')).join('')+h('함께 공부하기 · 35')+B.map((t,i)=>btn('B'+(i+1)+'　'+t+'  ›','example','B'+(i+1),'line')).join('');
 case 'home':return marketHome();
 case 'list':return marketMine(all);
 case 'choose':return h('어떤 쌤과 공부할까요?')+(mine().length?mine().map(courseRow).join(''):small('먼저 함께 공부할 쌤을 골라주세요.'))+h('추천 쌤')+[...new Set([...samples,...C.missionPicks()])].slice(0,8).map(courseRow).join('')+outline('전체 과정에서 고르기','catalog');
 case 'find':return marketHome();
 case 'search':return h('공부방 검색')+'<form id="tg-search-form"><label for="tg-query">과목, 쌤, 강좌명, 교재</label><input id="tg-query" type="search" autocomplete="off" maxlength="80" value="'+E(query)+'" placeholder="예: 수학, 영어, 교과서">'+ '<button class="wm-btn solid" type="submit">검색</button></form>'+outline('취소','go','home');
 case 'books':return h('교재별 보기')+bookTypes.map(v=>btn(v,'filter',v,'line')).join('')+btn('같은 교재로 공부하는 방','filter','같은 교재','line')+outline('전체 보기','clear-filter');
 case 'help':return marketHero()+h('공동 수강 안내')+small('수강료는 모집 마감 인원으로 나누고, AI 수업은 각자 1:1로 진행해요.')+small('정원은 5명이며, 모집 종료 시 인원에 따라 차액을 확인해요. 공동 일정과 대화는 공부방에서 이용할 수 있어요.')+small('현재 참여, 결제, 초대 코드, 메시지는 브라우저 체험 기능이며 실제 결제나 기기 간 동기화는 이루어지지 않아요.')+solid('공부방 찾기','go','home');
 case 'code':return h('초대 코드 입력')+'<form id="tg-code-form"><label for="tg-entry">친구가 보낸 코드 또는 전체 초대 링크</label><input id="tg-entry" value="'+E(entry)+'" autocomplete="off" placeholder="초대 코드" maxlength="600">'+(entryError?'<p class="tg-error" role="alert">'+E(entryError)+'</p>':'')+box(tag('체험용 초대장 · SSAM25')+small('친구의 공부방 참여 조건을 확인해 보세요.')+btn('예시 코드 넣기','fill-code'))+'<button class="wm-btn solid" type="submit">초대장 확인</button></form>'+outline('취소','go','home');
 case 'inbox':return h('받은 초대장')+small('친구가 보낸 링크를 열면 수업과 참여 조건을 확인할 수 있어요.')+open.slice(0,2).map((x,i)=>tag(names[i]+'님의 예시 초대')+card(x)).join('')+link('이미 참여한 방','list');
 case 'plan':return book(r.course)+h('모집 방식 정하기')+'<div class="tg-seg" aria-label="모집 방식">'+[[3,'공개 모집'],[0,'초대 전용'],[1,'우리 학교'],[2,'같은 교재']].map(([v,t])=>btn(t,'mode',v,r.mode===v?'active':'')).join('')+'</div>'+small(r.mode===0?'초대코드 또는 링크로만 참여하는 방이에요.':'방 찾기에 표시되며 친구에게 초대 링크도 보낼 수 있어요.')+h('모집 기간')+'<div class="tg-seg" aria-label="모집 기간">'+[1,3,7,...(period(r)===14?[14]:[])].map(v=>btn(v+'일','period',v,period(r)===v?'active':'')).join('')+'</div>'+line('방장인 나 포함','1/5명')+solid('내 수강료 확인','go','detail')+h('쌤이 준비한 4주 계획')+c.weeks.slice(0,4).map((w,i)=>line(i+1+'주차',E(w))).join('')+open.filter(x=>x.course===r.course).map(x=>h('이 쌤의 빈자리')+card(x)).join('');
 case 'detail':return book(r.course)+(r.me>=0?small('이미 참여한 공부방이에요.')+goRoom:closed(r)?screenFull():tag(modes[r.mode]+' · '+(n+1)+'/5명 (나 포함)')+small('지금 참여하면 바로 공부할 수 있어요. '+(n?'공부방 '+(age(r)+1)+'일 차':'오늘부터 모집 시작'))+box(line('나를 포함한 인원',(n+1)+'/5명')+line('현재 인원으로 마감하면',money(share(r,n+1,n)))+line('5명이 모이면',money(price(r)))+line('현재 예상 추가 부담',money(share(r,n+1,n)-price(r))))+summary()+solid(r.total?money(price(r))+' 납부하고 바로 시작 · 체험':'무료로 시작하기','join')+(n?btn('친구에게 다시 공유','go','invite'):'')+feeTable()+h('공동 학습 계획')+c.weeks.slice(0,4).map((w,i)=>line(i+1+'주차',E(w))).join(''));
 case 'full':return screenFull();
 case 'invite':{
 if(closed(r))return screenFull();
 const u=shareURL();
 return hero('친구 초대장','나랑 같이 공부할래?',(5-n)+'자리 남음 · 마감까지 '+left(r)+'일')+book(r.course)+line('친구의 첫 납부액',money(price(r)))+small('방장과 참여자 모두 초대할 수 있어요. 링크에는 현재 인원과 과정 정보만 담겨요. 다른 기기와 실시간으로 연결되지는 않아요.')+solid('카카오톡 · 휴대폰으로 공유','share')+'<a class="wm-btn outline" href="sms:?body='+encodeURIComponent('같이 공부할래? '+u)+'">문자로 초대</a>'+outline('링크 복사','copy')+box(line('초대 코드',E(inviteCode(r)))+small('코드는 이 브라우저에서 확인할 수 있으며, 다른 기기는 전체 링크를 이용해 주세요.')+outline('초대 코드 복사','copy-code'))+'<input readonly aria-label="초대 링크" value="'+E(u)+'">'+qr(u)+(r.me>=0?outline('친구가 참여한 상황 체험','add')+goRoom:link('참여 조건 확인','detail'))}
 case 'room':return tabs()+book(r.course,'공부방 '+(age(r)+1)+'일 차 · '+modes[r.mode])+(r.finished?link('수료 기록','finish'):studyBlock())+recruiting()+h('공부방 소식')+(r.log.slice(0,4).map(t=>small(E(t))).join('')||small('쌤이 이번 주 공부할 범위를 준비했어요.'))+link('함께 보는 시험','exam')+link('용돈미션 연결','mission')+link('공부방 관리','manage');
 case 'manage':return seats()+summary()+(!closed(r)?outline('친구 초대하기','go','invite')+(r.me===0&&r.mode!==3?outline('공개 모집으로 전환','public'):'')+(n>1?btn('한 명이 나간 상황 체험','drop'):'')+btn(period(r)+'일 마감 체험','expire'):'')+link('정산 내역','bill')+link('알림 · 신고 · 차단','safety')+link('공부방 나가기','leave')+feeTable();
 case 'bill':return hero(closed(r)?'모집 종료 · '+n+'명':'모집 중 · '+n+'명',r.paid?'정산 완료':money(balance(r)),closed(r)?'남은 차액':'현재 예상 추가금')+summary()+(closed(r)&&balance(r)&&!r.paid?solid('차액 납부 체험','pay'):goRoom)+feeTable();
 case 'leave':return h('공부방을 나갈까요?')+small((r.me===0&&n>1?'서연님에게 방장 권한을 넘겨요. ':'')+'개인 학습 기록은 내 수업에 남아요. '+(closed(r)?'확정된 다른 참여자의 부담금은 바뀌지 않아요.':'모집 중인 빈자리는 다시 열려요.')+' 환불은 처리하지 않는 체험입니다.')+outline('계속 공부하기','go','room')+btn('나가기 확인','leave');
 case 'catchup':return hero('공부방 '+(age(r)+1)+'일 차','어디서 시작할까요?',E(topic()))+small('친구들 일정은 그대로 두고 내 진도만 정해요.')+outline('처음부터 차근차근','track','기초 보충')+outline('친구들 진도에 맞추기','track','함께 복습')+solid('쌤에게 진단받기','go','diagnose');
 case 'diagnose':return h('한 문제로 시작해요')+small(quiz()[0][0])+choices(quiz()[0].slice(1),'diagnose');
 case 'study':return book(r.course)+tag(E(r.track||'기본')+' · 나만의 진도')+h(E(topic()))+small(r.track==='심화'?'풀이 방법 두 가지를 비교하고 응용 문제까지 도전해요.':r.track==='기초 보충'?'예제를 먼저 읽고 놓친 개념을 하나씩 익혀요.':'공동 목표에 맞춰 내 속도로 풀어요.')+work.map((t,i)=>btn((done().includes(i)?'✓ ':'○ ')+t+' · '+['10분',r.track==='심화'?'10문제':'5문제','3문제'][i],'check',i,'line')+checkPanel(i)).join('')+small('항목을 눌러 학습 방법을 확인하고, 학습을 마친 뒤 완료를 기록하세요. 개인 점수와 오답은 공개되지 않아요.')+tutor('1:1 쌤에게 질문하기')+(dayDone()?box(tag('오늘 공부 완료')+link('친구들 활동 보기','friends')+link('용돈미션 확인','mission')):'')+link('진도 다시 맞추기','catchup')+link('함께 시험 보기','exam')+goRoom;
 case 'schedule':return tabs()+h('이번 주 공동 목표')+small(E(r.goal||topic()))+line('공동 시험',E(r.testTime||'일요일 오후 7시'))+c.weeks.slice(0,4).map((w,i)=>line((i+1)+'주차',E(w))).join('')+link('목표와 일정 제안','vote')+link('내 진도 조정','catchup')+link('함께 시험 보기','exam')+link('과정 수료 확인','finish');
 case 'friends':return tabs()+h('오늘 함께한 친구들')+seats()+line('공부 완료',((r.everyone?n-1:Math.floor((n-1)/2))+(dayDone()?1:0))+'/'+n+'명')+line('전원 연속 완료',(r.streak||0)+'일')+members.map((m,i)=>i===r.me?line('나',dayDone()?'완료':'공부 중'):line(m+' · '+(r.everyone||members.filter(t=>t!=='나').indexOf(m)<Math.floor((n-1)/2)?'완료':'공부 중'),btn(r.cheers.includes(m)?'응원했어요':'응원하기','cheer',m))).join('')+solid('같이 집중하기','go','focus')+outline('공부 시작 권유하기','nudge')+(!closed(r)?link('친구 초대','invite'):'')+link('안전 관리','safety');
 case 'focus':return hero('함께 집중하기','<span id="tg-clock">'+clock()+'</span>',n>1?peer+'님과 각자의 문제를 풀어요.':'첫 집중 시간을 시작해 보세요.')+solid(r.timer?'집중 마치기':'집중 시작','timer')+line('누적 집중 시간',Math.floor((r.seconds||0)/60)+'분')+outline('친구에게 시작 알리기','nudge')+link('내 공부로 이동','study');
 case 'materials':return tabs()+h('쌤이 고른 교재')+materials()+link('공동 시험과 복습','exam');
 case 'chat':return tabs()+h('함께 질문해요')+(!r.muted.includes(peer)&&n>1?box(tag(peer+' · 질문')+small(quiz()[0][0]+' 어떻게 풀면 좋을까요?')+btn('나도 궁금해요 '+(r.curious||0),'curious')+outline('쌤에게 같이 물어보기','explain')):'')+(r.explain?box(tag('쌤의 풀이')+small(explanation(0))+tutor('혼자 더 물어보기')):'')+r.chat.map(t=>box(E(t))).join('')+'<textarea id="tg-text" maxlength="300" placeholder="질문이나 풀이를 남겨주세요" aria-label="공부방 메시지"></textarea>'+solid('공부방에 올리기','post')+outline('오늘 문제 공유','question')+link('알림 · 신고 · 차단','safety');
 case 'safety':return h('공부방 관리')+outline('대화 알림 '+(r.quiet?'꺼짐':'켜짐'),'quiet')+members.filter(m=>m!=='나').map(m=>box(E(m)+btn(r.muted.includes(m)?'차단 해제':'신고하고 차단 · 체험','block',m))).join('')+small('차단한 친구의 대화를 숨겨요. 외부로 신고가 발송되지 않아요.')+link('대화로 돌아가기','chat');
 case 'vote':return h('함께 정하는 학습 일정')+small('과반수가 동의하면 공동 일정에 반영돼요.')+choices(['토요일 오후 5시 시험','일요일 오전 10시 시험','이번 주 오답 복습 추가'],'propose')+box(tag('투표 중')+h(E(r.proposal||(r.goalVote?'이번 주 오답 복습 추가':'토요일 오후 5시 시험')))+line('찬성',r.votes.length+'/'+n+'명')+solid('찬성하기','agree')+outline('다른 친구 찬성 체험','vote'))+link('공동 일정 확인','schedule');
 case 'exam':{
 const i=r.answers.length;if(i===3)return link('시험 결과 보기','result');
 return tag('함께 보는 시험 · 예시 3문제')+h(r.later?'개별 응시':(n>1?peer+'님이 준비했어요':'확인 시험'))+small((i+1)+' / 3')+box(quiz()[i][0]+choices(quiz()[i].slice(1),'answer'))+btn('나중에 응시하기','later')}
 case 'result':return h('우리 방이 어려워한 문제')+small('예시 집계 · 2번 문제를 가장 많이 틀렸어요.')+box(quiz()[1][0]+small(explanation(1)))+h('나만 보는 결과')+line('정답',r.answers.filter((a,i)=>a===i%2).length+' / 3')+r.answers.map((a,i)=>a!==i%2?box(quiz()[i][0]+small(explanation(i))):'').join('')+outline('다시 풀기','retry')+tutor('오답을 쌤과 복습하기')+goRoom;
 case 'mission':return h('내 공부가 용돈미션으로')+book(r.course)+line('오늘 공부',dayDone()?'완료':'진행 중')+small('내가 완료한 학습만 반영해요. 친구에게 용돈과 개인 성적은 보이지 않아요.')+(demo?box('예시 · 주간 수학쌤 2단계'+line('오늘 기록',dayDone()?'인정':'학습 대기')):solid('용돈미션에서 확인','mission'))+link('오늘 공부하기','study');
 case 'finish':return r.finished?hero('과정 수료','함께 끝냈어요!',E(c.title))+line('함께한 친구',n+'명')+link('친구들과 다음 쌤 고르기','next'):h('나의 학습 기록')+line('완료한 날',Object.values(r.checks).filter(a=>a.length===3).length+'일')+outline('수료 상황 체험','finish');
 case 'next':return h('다음에 함께할 쌤')+small('새 과정의 참여 조건을 확인하고 친구들을 다시 초대해요.')+samples.filter(x=>x!==r.course).map(courseRow).join('');
 default:return link('함께로 돌아가기','home');
 }
}
function screenFull(){return h('모집이 끝났어요')+small('다른 방의 빈자리를 확인해 보세요.')+link('다른 공부방 찾기','find')}
function clock(){let t=r.timer?Math.max(0,Math.floor((now()-r.timer)/1000)):0;return String(Math.floor(t/60)).padStart(2,'0')+':'+String(t%60).padStart(2,'0')}

const titles={home:'함께',cases:'상황별 보기',choose:'쌤 고르기',find:'빈자리 찾기',list:'내 공부방',inbox:'받은 초대장',plan:'공동 학습 계획',detail:'수강 조건 확인',full:'모집 종료',room:'우리 공부방',study:'오늘의 공부',manage:'모집 관리',bill:'수강료 정산',invite:'친구 초대',chat:'공부방 대화',friends:'친구들',schedule:'공동 일정',materials:'함께 보는 자료',focus:'집중 공부',search:'공부방 검색',books:'교재별 보기',help:'공동 수강 안내',code:'초대 코드 입력',safety:'안전 관리',mission:'용돈미션',vote:'목표와 일정',leave:'공부방 나가기',catchup:'진도 맞추기',diagnose:'실력 확인',exam:'확인 시험',result:'시험 결과',finish:'수료 기록',next:'다음 쌤'};
function go(p){
 if(p!=='study')pendingCheck=null;
 const hash='together'+(p==='home'?'':'/'+p);
 if(location.hash==='#'+hash)draw();else location.hash=hash;
}
function restore(resetFilter=true){demo='';r=activeRoom()||list()[0]||room(first);note='';if(resetFilter){filter='전체';query='';sort='deadline'}}
function draw(){
 clearInterval(loop);
 if(currentMobileRoute()!=='together')return false;
 if(/^#group-/.test(location.hash)){
  page='legacy';document.body.classList.remove('myview','down','nav-away','store-view');document.body.classList.add('sectionview');
  root.hidden=false;$('myclass').hidden=true;document.querySelector('nav').inert=false;
  document.querySelectorAll('nav [aria-current]').forEach(el=>el.removeAttribute('aria-current'));
  document.querySelector('nav [data-nav=together]').setAttribute('aria-current','page');
  root.innerHTML='<div class="cat-head"><button data-nav="home">‹ 홈</button><h1>이전 공부방 링크</h1></div><div class="wm tg"><section class="wm-panel"><h2>상세 정보를 복원할 수 없어요</h2><p class="wm-note">이전 버전의 주소에는 현재 공부방을 복원할 정보가 없어요. 함께 홈에서 내 공부방을 확인하거나 새로 시작해 주세요.</p><button class="wm-btn solid" data-nav="together">함께 홈으로</button></section></div>';
  return true;
 }
 const [,route,token]=location.hash.split('/');
 page=Object.hasOwn(titles,route)?route:'home';
 if(route==='join'){
  page='detail';
  if(invited!==token){
   invited=token;restore();
   const parsed=parseInvite(token);if(!parsed)page='full';else{r=parsed;if(r.me>=0)page='room'};
  }
 }else invited='';
 if(page==='home'&&demo)restore();
 if(page==='home')last='';
 if(!['home','cases','choose','find','list','inbox','plan','detail','full','invite','next','search','books','help','code'].includes(page)&&r.me<0){
  if(!demo&&list().length)r=activeRoom()||list()[0];else page='home';
 }
 if(page==='invite'&&!r.n)page='home';
 if(page==='detail'&&!r.n)r.start=now();
 document.body.classList.remove('myview','down','nav-away','store-view');document.body.classList.add('sectionview');
 root.hidden=false;$('myclass').hidden=true;document.querySelector('nav').inert=false;
 document.querySelectorAll('nav [aria-current]').forEach(el=>el.removeAttribute('aria-current'));
 document.querySelector('nav [data-nav=together]').setAttribute('aria-current','page');
 const top=['home','find','list'].includes(page);
 root.innerHTML='<div class="cat-head '+(top?'tg-head':'')+'">'+btn('‹ 뒤로','back')+'<h1>'+(top?'함께':titles[page])+'</h1>'+(top?'<button class="tg-profile" data-nav="profile">'+(profile?E(profile.school+' '+profile.grade+'학년'):'학교·학년 설정')+'</button>'+btn('<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.5" cy="10.5" r="6.5"/><path d="m15.5 15.5 5 5"/></svg>','go','search','tg-head-icon').replace('<button ','<button aria-label="공부방 검색" ')+btn('<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="9"/><path d="M9 9a3 3 0 1 1 4 3c-1 1-1 2-1 2m0 3h.1"/></svg>','go','help','tg-head-icon').replace('<button ','<button aria-label="공동 수강 안내" '):'')+'</div><div class="wm tg '+(top?'tg-market':'')+'">'+
 '<div class="wm-demo">'+(demo?tag(demo+' · '+(demo[0]==='A'?A:B)[+demo.slice(1)-1])+btn('다른 예시','go','cases')+btn('종료','exit'):tag('체험용 · 실제 결제 없음')+btn('상황별 보기 55 ›','go','cases'))+'</div>'+
 (flash||note?'<div role="status">'+E(flash||note)+'</div>':'')+screen()+'<div class="wm-foot">학습·참여·결제는 이 브라우저에서 체험할 수 있어요.</div></div>';
 flash='';note='';window.scrollTo(0,0);
 if(page==='focus'&&r.timer)loop=setInterval(()=>{const t=$('tg-clock');if(t)t.textContent=clock();else clearInterval(loop)},1000);
 return true;
}
function record(){
 if(demo||!dayDone())return;
 const plan=C.dailyPlan(r.course),d=plan.find(x=>x.date===stamp());
 if(d)C.updateDay(r.course,d.id,{...d,done:true});
 window.SSAMMissionJourney?.completeStudy?.(r.course);
}
document.addEventListener('click',async e=>{
 const b=e.target.closest('[data-tg]');if(!b)return;
 const {tg:a,v}=b.dataset;
 switch(a){
 case 'back':if(page==='home')return goMobileRoute('home');
  if(['cases','list','inbox','choose','find','search','books','help','code'].includes(page))return go('home');
  if(demo)return go('cases');
  return go(({room:'home',plan:'choose',detail:r.n?'find':'plan',invite:r.me<0?'detail':'room',diagnose:'catchup',result:'room',next:'finish'})[page]||'room');
 case 'go':if(v==='cases')restore();if(v==='code'){entry='';entryError=''}return go(v);
 case 'exit':restore();return go('home');
 case 'example':return example(v);
 case 'catalog':return goMobileRoute('discover');
 case 'filter':filter=v;return go('find');
 case 'clear-filter':query='';filter='전체';return go('find');
 case 'clear-search':query='';return go('find');
 case 'fill-code':entry='SSAM25';entryError='';$('tg-entry').value=entry;$('tg-entry').focus();return;
 case 'open':if(!rows[v])return go('list');r=rows[v];rememberRoom(r);return go('room');
 case 'offer':{const offer=availableOffers().find(x=>x.id===v);if(!offer)return;r=structuredClone(offer);return go('detail')}
 case 'pick':{
  if(currentMobileRoute()!=='together')restore();
  const old=!demo&&list().find(x=>x.course===v&&!x.finished);
  if(old){r=old;rememberRoom(r);flash='이미 참여한 공부방이에요.';return go('room')}
  r={...room(v),period:3,mode:3};return go('plan')}
 case 'mode':r.mode=+v;break;
 case 'period':if([1,3,7,14].includes(+v))r.period=+v;break;
 case 'join':{
  if(r.me>=0){rememberRoom(r);return go('room')}
  if(r.race){r.n=5;flash='다른 학생이 먼저 신청했어요. 납부액은 0원이에요.';return go('full')}
  if(closed(r))return go('full');
  const old=!demo&&list().find(x=>x.course===r.course&&!x.finished);
  if(old){r=old;rememberRoom(r);flash='이미 같은 쌤과 공부하고 있어요.';return go('room')}
  if(!r.n)r.start=now();
  r.me=r.n++;r.log.unshift('내가 참여했어요. 첫 납부 '+money(price(r)));
  if(!demo){if(r.course.startsWith('home-'))saveCourses([...new Set([...enrolled(),+r.course.slice(5)])]);else {C.ensureMine(r.course);C.dailyPlan(r.course)}}
  save();flash=money(price(r))+' 납부 체험 완료 · 바로 공부할 수 있어요.';return go(age(r)>1?'catchup':'room')}
 case 'add':if(!closed(r)){r.log.unshift(names[r.n]+'님이 초대에 응했어요.');r.n++}save();return go('room');
 case 'drop':if(r.n>1&&!closed(r)){r.n--;r.me=Math.min(r.me,r.n-1);flash='빈자리와 추가금을 갱신했어요.'}break;
 case 'public':r.mode=3;flash='공개 모집으로 전환했어요.';break;
 case 'expire':r.start=now()-period(r)*DAY;save();return go('bill');
 case 'pay':if(closed(r)&&!r.paid&&balance(r)>0){r.paid=true;flash='추가금 납부 체험을 마쳤어요.'}break;
 case 'leave':if(!demo){delete rows[r.id];rememberRoom(null);writeStore(key,rows)}
 flash=r.me===0&&r.n>1?'서연님에게 방장을 넘기고 나왔어요.':'공부방에서 나왔어요.';restore();return go('home');
 case 'copy-code':try{await navigator.clipboard.writeText(inviteCode(r));flash='초대 코드를 복사했어요.'}catch{flash='표시된 초대 코드를 직접 복사해 주세요.'}break;
 case 'share':case 'copy':try{
  if(a==='share'&&navigator.share)await navigator.share({title:'쌤 · 친구 초대',text:'같이 공부할래?',url:shareURL()});
  else{await navigator.clipboard.writeText(shareURL());flash='초대 링크를 복사했어요.'}
 }catch{flash='아래 링크를 길게 눌러 복사해 주세요.'}break;
 case 'diagnose':case 'track':r.track=a==='track'?v:+v?'기초 보충':'심화';save();return go('study');
 case 'check':if(done().includes(+v)){flash='이미 완료한 항목이에요.'}else{pendingCheck=+v;flash=''}break;
 case 'check-cancel':pendingCheck=null;break;
 case 'check-confirm':if(pendingCheck===+v&&!done().includes(+v)){markLearningActivity();r.checks[stamp()]=[...done(),+v];pendingCheck=null;if(dayDone()){r.log.unshift('오늘 공부를 완료했어요.');record();flash='오늘 공부를 마쳤어요!'}}break;
 case 'cheer':if(!r.cheers.includes(v)){r.cheers.push(v);r.log.unshift(v+'님에게 응원을 보냈어요.')}break;
 case 'nudge':flash='친구들에게 함께 공부하자고 알렸어요. · 예시';r.log.unshift('같이 집중할 친구를 찾고 있어요.');break;
 case 'timer':if(r.timer){r.seconds=(r.seconds||0)+Math.floor((now()-r.timer)/1000);r.timer=0;flash='집중 기록을 저장했어요.'}else r.timer=now();break;
 case 'resource':r.chat.push('교재 · '+(info(r.course).book||info(r.course).title)+' / '+topic());save();return go('chat');
 case 'question':r.chat.push('내 질문 · '+quiz()[0][0]);break;
 case 'post':{const t=$('tg-text').value.trim();if(!t){flash='내용을 입력해 주세요.';break}r.chat.push('나 · '+t);break}
 case 'curious':if(!r.asked){r.asked=true;r.curious=(r.curious||0)+1}break;
 case 'explain':r.explain=true;break;
 case 'quiet':r.quiet=!r.quiet;break;
 case 'block':r.muted=r.muted.includes(v)?r.muted.filter(t=>t!==v):[...r.muted,v];break;
 case 'propose':r.proposal=['토요일 오후 5시 시험','일요일 오전 10시 시험','이번 주 오답 복습 추가'][v];r.votes=[];r.goalVote=v==='2';break;
 case 'vote':case 'agree':{
  const voter=a==='agree'?'나':names.slice(0,r.n).find((t,i)=>i!==r.me&&!r.votes.includes(t));
  if(voter&&!r.votes.includes(voter))r.votes.push(voter);
  if(r.votes.length>r.n/2){if(r.goalVote)r.goal='이번 주 오답 복습 추가';else r.testTime=r.proposal||'토요일 오후 5시 시험';flash='과반수 동의로 반영했어요.';save();return go('schedule')}break}
 case 'answer':r.answers.push(+v);save();if(r.answers.length===3)return go('result');break;
 case 'later':r.later=true;save();return go('schedule');
 case 'retry':r.answers=[];save();return go('exam');
 case 'mission':return window.SSAMMissionJourney.openCourse(r.course,'course');
 case 'finish':r.finished=true;save();break;
 }
 save();draw();
});
document.addEventListener('change',e=>{if(e.target.id==='tg-sort'){sort=e.target.value;draw()}});
document.addEventListener('submit',e=>{
 if(e.target.id==='tg-search-form'){e.preventDefault();query=$('tg-query').value.trim();filter='전체';go('find')}
 if(e.target.id==='tg-code-form'){e.preventDefault();redeem($('tg-entry').value)}
});
window.drawGroupRoute=draw;
 $('sheet')?.addEventListener('close',()=>{if(currentMobileRoute()==='together'&&['home','find','list'].includes(page))draw()});
document.addEventListener('DOMContentLoaded',draw);
})();
