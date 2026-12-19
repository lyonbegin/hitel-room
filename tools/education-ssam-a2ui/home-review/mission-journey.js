/* Weekly allowance prototype. A family shares one browser store. Examples never write to real classes. */
(()=>{
'use strict';
const C=window.SSAMCourseCatalog, root=$('section-view'), K='ssam-weekly-mission-3', E=esc;
const days=[...'월화수목금토일'], levels=['가볍게','꾸준하게','집중해서','실력 도전'];
const cases=['처음 방문','수학쌤 한 과목','네 과목 통합','답장 대기','조건 변경','거절 후 재신청','적응 기간','공부 진행 중','주간 마무리','보충 학습','질병 예외','시험 대비','주간 성공','미달성','지급 대기','수령 완료','세 명의 응원','한 번만 응원','교재 완주','기록 누락','여행 중','다음 주 난이도','응원 종료','중복 초대','학습 재확인'];
const states={new:'시작 전',pending:'답장 대기',counter:'조건 변경',rejected:'신청 거절',warm:'적응 기간',active:'진행 중',paused:'쉬는 중',ended:'종료',won:'미션 성공',lost:'미달성'};
const money=n=>Number(n).toLocaleString('ko-KR')+'원';
const date=(offset=0)=>shift(new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Seoul'}).format(new Date()),offset);
const shift=(iso,n)=>{let d=new Date(iso+'T12:00:00');d.setDate(d.getDate()+n);return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-')};
const weekday=(new Date(date()+'T00:00:00Z').getUTCDay()+6)%7, monday=date(-weekday), fmt=d=>d.slice(5).replace('-','.');
const homeIndex=id=>/^home-[0-9]+$/.test(id)?Number(id.slice(5)):-1;
function info(id){
 const i=homeIndex(id);
 if(i<0)return C.courseInfo(id);
 if(!data[i])return null;
 const [subject,,title,focus]=data[i];
 return {id,subject,title,focus,book:bookRef(i).b.title,weeks:[title,focus,'응용 연습','오답 점검']};
}
const mine=()=>[...C.myCourses().map(x=>x.id),...enrolled().map(i=>'home-'+i)];
const imageFor=id=>homeIndex(id)<0?C.missionCover(id):'<span class="kb-thumb">'+cover(bookRef(homeIndex(id)).i,bookRef(homeIndex(id)).j)+'</span>';
const sampleIds=['수학','영어','국어','과학'].map(sub=>window.SSAMLibrary.c.find(r=>r[5]===sub&&r[2]==='중등'&&r[3]===2&&info(r[0]))?.[0]||window.SSAMLibrary.c.find(r=>r[5]===sub&&info(r[0]))?.[0]).filter(Boolean);
const fresh=()=>({ids:[],level:2,amount:10000,state:'new',week:monday,part:0,day:weekday,done:{},people:[],history:[],message:'매일 꾸준히 공부할게요. 이번 주 미션에 성공하면 용돈으로 응원해 주세요!',mode:'기본',moves:{},demo:0,recipient:'엄마'});
let s=readStore(K,null)||fresh(), view='home', selected='',draft=null, notice='',payIndex=0,filter='전체',extra=false,external=false;
const save=()=>{if(!s.demo&&!external)writeStore(K,s)};
const total=()=>s.people.reduce((n,p)=>n+p.amount,0);
const person=(name,amount,once=false)=>({name,amount,once,paid:false});
function example(n){
 s=fresh();s.demo=n;s.ids=sampleIds.slice(0,[0,0,1,4][n]??3);s.day=3;
 s.state=({1:'new',2:'new',3:'new',4:'pending',5:'counter',6:'rejected',7:'warm',13:'won',14:'lost',15:'won',16:'won',17:'won',21:'paused',23:'ended'})[n]||'active';
 if(n===4)s.recipient='엄마';
 if(n>=7)s.people=[person('김○○',10000)];
 if([8,9,13,15,16,17,18].includes(n))s.people.push(person('이○○',10000),person('박○○',5000,true));
 if(n===18)s.people=[person('박○○',5000,true)];
 if(n===5)s.offer={level:3,amount:15000,reason:'조금 더 도전하면 용돈도 올려 줄게요.'};
 if(n===6)s.reason='공부할 시간을 조금 줄여 볼까요?';
 if(n===7)s.week=shift(monday,7);
 if(n===12)s.mode='시험 대비';
 if(n===22)s.next={level:1,ids:s.ids,amount:10000};
 if(n===19)s.part=3;
 if(n===24)s.duplicate=true;
 if(n===25)s.review=true;
 if(n>=8){
  s.history=[1,2,3].map((i)=>({week:shift(monday,-7*i),state:'won',people:[{...person('김○○',i===2?25000:20000),paid:true}],percent:100}));
  if([9,10,11,13,14,15,16,17,19].includes(n))s.day=n===9?5:6;
  for(let i=0;i<(s.state==='won'?7:n===14?6:n===10?4:s.day);i++)for(let id of s.ids)s.done[id+'-'+i]=true;
  if(n===10)s.day=5;
  if(n===16)s.people.forEach(p=>p.paid=true);
  if(n===15)s.people[0].paid=true;
 }
}
function task(id,d,obj=s){
 const c=info(id),i=obj.level-1,sub=c.subject;
 const [counts,times,unit]=({영어:[[14,30,40,50],[12,25,30,40],'단어'],국어:[[1,3,4,5],[13,20,25,30],'지문']})[sub]||[[10,20,30,40],[15,30,45,60],'문제'];
 const topic=c.weeks[obj.part%4]||c.focus, name=['개념 익히기','기본 연습','유형 익히기','응용하기','종합 복습','오답 다시 풀기','주간 확인 시험'][d];
 const amount=d<5?counts[i]:Math.ceil(counts[i]/(d===5?3:2));
 const activity=obj.mode==='시험 대비'?['범위 진단','빈출 유형','실전 연습','서술형 연습','모의시험','취약 유형','재시험'][d]:obj.mode==='방학'?['선행 개념','예습','기초 다지기','확장 연습','자율 탐구','복습','주간 점검'][d]:name;
 return {topic,name:activity,qty:amount,unit,minutes:Math.max(5,Math.round(times[i]*(d===5?.8:d===6?.7:1)))};
}
const due=(id,d)=>s.moves[id+'-'+d]??d;
const tasks=()=>s.ids.flatMap(id=>days.map((_,d)=>({id,d,key:id+'-'+d,day:due(id,d),...task(id,d)}))).filter(t=>t.day>=0);
const done=t=>!!s.done[t.key];
const pct=(all=tasks())=>all.length?Math.floor(100*all.filter(done).length/all.length):0;
const planTime=(o=s)=>o.ids.reduce((n,id)=>n+task(id,0,o).minutes,0);
const span=()=>fmt(s.week)+' ~ '+fmt(shift(s.week,6));
const status=()=>states[s.state];
function finish(){
 if(s.issue||s.review)return false;
 s.state=pct()===100?'won':'lost';s.result=pct();return true;
}
function advance(){
 s.history.unshift({week:s.week,state:s.state,percent:s.result??pct(),people:s.people.map(p=>({...p}))});
 s.week=shift(s.week,7);s.part++;s.day=0;s.moves={};s.done={};s.review=false;s.issue=null;
 s.people=s.people.filter(p=>!p.once).map(p=>({...p,paid:false,sent:false,reminded:false}));
 if(s.next){Object.assign(s,s.next);s.next=null;if(s.people[0])s.people[0].amount=s.amount}
 s.state=s.people.length?'active':'ended';
}
function roll(){
 if(s.demo||external)return;
 if(s.state==='warm'&&s.week<=monday)s.state='active';
 while(['active','won','lost'].includes(s.state)&&s.week<monday){
  if(s.state==='active'&&!finish())break;advance();
 }
 if(s.state==='active')s.day=s.week<monday?6:weekday;
 if(s.state==='active'&&weekday===6&&pct()===100)finish();
 save();
}
const b=(label,a,cl='',v='')=>'<button type="button" class="wm-btn '+cl+'" data-wm="'+a+'" data-val="'+E(v)+'">'+label+'</button>';
const go=(label,page,cl='')=>b(label,'go',cl,page), primary=(label,page)=>go(label,page,'solid');
const note=t=>'<p class="wm-note">'+t+'</p>', h=(t,id='')=>'<h2'+(id?' id="'+id+'"':'')+'>'+t+'</h2>', panel=t=>'<section class="wm-panel">'+t+'</section>';
const row=(l,r)=>'<div class="wm-row"><span>'+l+'</span><strong>'+r+'</strong></div>';
const list=(l,page,r='')=>go('<span>'+l+'</span><span>'+r+'  ›</span>',page,'line');
const tag=t=>'<small class="wm-tag">'+t+'</small>';
const icon=(p)=>'<svg viewBox="0 0 24 24" aria-hidden="true"><path d="'+p+'"/></svg>';
const art=()=>'<div class="wm-art" aria-hidden="true"><i>₩</i>'+document.querySelector('nav .fallback').outerHTML.replace(/style="[^"]*"/,'style="display:block;stroke:none"')+'<i>₩</i></div>';
const hero=(l,t,sub='')=>'<div class="wm-hero"><div>'+l+'<strong>'+t+'</strong>'+sub+'</div>'+art()+'</div>';
const book=id=>'<div class="wm-book">'+imageFor(id)+'<div><b>'+E(info(id).title)+'</b>'+note(E(info(id).book||info(id).focus))+'</div></div>';
const pick=(label,a,v,on)=>b(label,a,'chip'+(on?' on':''),v);
const group=t=>'<div class="wm-group">'+t+'</div>';
const bar=n=>'<div class="wm-track"><i style="width:'+n+'%"></i></div>';
const cards=(o=s)=>o.ids.map(id=>{let t=task(id,0,o);return book(id)+note(E(t.topic)+' · 평일 '+t.qty+t.unit+'씩 · '+t.minutes+'분')}).join('');
const summary=(o=s)=>panel(row('참여 쌤',o.ids.length+'과목')+row('난이도',o.level+'단계 · '+levels[o.level-1])+row('평일 학습',planTime(o)+'분')+row('주간 용돈',money(o.amount))+list('요일별 학습 계획','week'));
const weeks=()=>'<div class="wm-week">'+days.map((day,i)=>{let all=tasks().filter(t=>t.day===i);return b(day+'<b>'+(all.length&&pct(all)===100?'✓':!all.length?'–':i<s.day?'!':+shift(s.week,i).slice(-2))+'</b>','day',i===(view==='week'?selectedDay??s.day:s.day)?'on':'',i)}).join('')+'</div>';
const tiles=(items)=>'<div class="wm-tiles">'+items.map(([label,page,path,desc])=>go(icon(path)+'<b>'+label+'</b><small>'+desc+'</small>',page,'tile')).join('')+'</div>';
const records=()=>[...(s.state==='won'?[{week:s.week,state:'won',people:s.people,percent:100}]:[]),...s.history];
const debts=()=>records().filter(r=>r.state==='won').flatMap(r=>r.people.map(p=>({p,week:r.week})));
const sum=a=>a.reduce((n,x)=>n+x.p.amount,0);
const roster=()=>s.people.map((p,i)=>row(E(p.name)+' '+tag(i?'추가 응원':'대표 승인'),money(p.amount)+' · '+(p.once?'이번 주':'매주'))).join('');
const suggestions=()=>C.missionPicks().filter(id=>s.demo||!mine().includes(id)).map(id=>b(book(id)+'<strong>내 수업에 담고 시작하기 ›</strong>','enroll','recommend',id)).join('');
const topTabs=active=>'<div class="wm-tabs" aria-label="용돈미션 메뉴">'+[['home','오늘'],['people','약속'],['history','기록']].map(([v,label])=>b(label,'go','wm-tab '+(active===v?'active':''),v)).join('')+'</div>';
const planLevels=o=>'<div class="wm-levels">'+levels.map((l,i)=>b(l,'level','chip '+(o.level===i+1?'on':''),i+1)).join('')+'</div>';
const planAmounts=o=>group([5000,10000,20000].map(v=>pick(money(v),'money',v,o.amount===v)).join(''));
function planning(){
 const ids=s.demo?[...new Set([...sampleIds,...s.ids])]:[...new Set([...mine(),...C.missionPicks(),...s.ids])].filter(id=>info(id));
 const listIds=ids.filter(id=>s.ids.includes(id)).concat(ids.filter(id=>!s.ids.includes(id)));
 return hero('우리 가족의 주간 약속','매일 쌤과 공부하고<br>용돈을 받아요')+
 '<div class="wm-row wm-section-title"><h2>미션으로 공부할 쌤</h2>'+go('다른 쌤 찾기','find','plain')+'</div>'+
 '<div class="wm-plan-courses">'+listIds.slice(0,Math.max(6,s.ids.length)).map(id=>b(book(id)+'<span class="wm-check">'+(s.ids.includes(id)?'✓':'＋')+'</span>','toggle-plan','select '+(s.ids.includes(id)?'chosen':''),id)).join('')+'</div>'+
 (listIds.length>Math.max(6,s.ids.length)?go('전체 수업 보기','pick','plain'):'')+
 '<div class="wm-row wm-section-title"><h2>하루 공부량</h2>'+go('주간 계획 보기','readplan','plain')+'</div>'+planLevels(s)+
 panel('<b>평일 약 '+planTime()+'분</b>'+note(s.ids.length?s.ids.map(id=>E(info(id).subject)+' '+task(id,0).qty+task(id,0).unit).join(' · '):'먼저 수업을 선택해 주세요.'))+
 h('일주일에 얼마를 받을까요?')+planAmounts(s)+'<label class="wm-label wm-custom">직접 입력 (원)<input id="wm-money" type="number" min="1" max="1000000" inputmode="numeric" value="'+s.amount+'"></label>'+
 note('일요일까지 약속한 학습을 다 마치면 용돈을 요청해요.')+
 '<div class="wm-plan-action">'+row(s.ids.length+'개 과목 · 평일 '+planTime()+'분',money(s.amount))+b('후원자 고르기','to-letter','solid')+'</div>'+list('이용 방법','guide');
}
function home(){
 if(s.state==='new'||s.state==='ended')return planning()+(s.history.length?list('지난 용돈 기록','history'):'');
 if(s.state!=='active')return topTabs('home')+statusView();
 const today=tasks().filter(t=>t.day===s.day),remaining=today.filter(t=>!done(t)),late=tasks().filter(t=>t.day<s.day&&!done(t)),next=remaining[0],daily=pct(today);
 return topTabs('home')+
 '<div class="wm-hero wm-today"><div><small>'+days[s.day]+'요일 · '+fmt(shift(s.week,s.day))+'</small><strong>'+(next?'오늘 과제 '+remaining.length+'개 남았어요':today.length?'오늘 목표 달성!':'오늘은 쉬는 날')+'</strong>'+note(today.filter(done).length+' / '+today.length+'개 완료 · 약 '+remaining.reduce((n,t)=>n+t.minutes,0)+'분 남음')+'</div><div class="wm-ring" style="--pct:'+daily+'%"><div><b>'+daily+'%</b><small>오늘 진도</small></div></div>'+
 (next?b(E(info(next.id).subject)+' 미션 수행하기','study','solid',next.key):late.length?primary('밀린 과제 보충하기','makeup'):s.day===6?b('주간 결과 확인하기','finish','solid'):go('내일 일정 미리 보기','week','plain'))+'</div>'+
 (late.length?list('밀린 과제 '+late.length+'개','makeup','보충하기'):'')+
 '<div class="wm-row wm-section-title"><h2>오늘의 수업</h2>'+go('일정 조정','week','plain')+'</div>'+dayRows()+
 '<section class="wm-week-card"><div class="wm-row wm-section-title"><h2>이번 주 약속</h2>'+go('일정 보기','week','plain')+'</div>'+row(money(total()),tasks().filter(done).length+' / '+tasks().length+'개 · '+pct()+'%')+bar(pct())+weeks()+note(span()+' · 주간 과제를 모두 마치면 지급 요청')+'</section>';
}
function dayRows(){
 const a=tasks().filter(t=>t.day===(view==='week'?selectedDay??s.day:s.day));
 return a.map(t=>b(book(t.id)+'<span class="wm-task-meta">'+(t.d!==t.day?'보충 · ':'')+E(t.name)+'<br><b>'+(done(t)?'완료':t.qty+t.unit+' · '+t.minutes+'분')+'</b></span>','study','wm-task',t.key)).join('')||note('이날은 쉬는 날이에요.');
}
function choose(){
 const a=s.demo===1?[]:s.demo?[...new Set([...sampleIds,...s.ids])]:mine(),o=draft||s;
 return h('어떤 쌤과 도전할까요?')+note('여러 과목을 한 미션에 담을 수 있어요.')+
 (a.length?b('모두 선택','all','plain')+a.map(id=>b(book(id)+'<b>'+(o.ids.includes(id)?'✓':'＋')+'</b>','toggle','select '+(o.ids.includes(id)?'chosen':''),id)).join(''):suggestions())+
 list('다른 쌤 찾아보기','find')+row(o.ids.length+'개 과목 선택','평일 '+planTime(o)+'분')+
 (o.ids.length?b('쌤에게 미션 받기','generate','solid'):'');
}
const difficulty=o=>levels.map((l,i)=>b('<b>'+(i+1)+'단계 · '+l+'</b> '+(i===1?tag('쌤 추천'):'')+note('평일 '+planTime({...o,level:i+1})+'분 · '+['기초','기본과 응용','응용','심화'][i]),'level','level '+(o.level===i+1?'chosen':''),i+1)).join('');
const amount=o=>'<label class="wm-label">주당 용돈 (원)<input id="wm-money" inputmode="numeric" type="number" min="1" value="'+o.amount+'"></label>'+group([5000,10000,20000].map(v=>pick(money(v),'money',v,o.amount===v)).join(''));
const message=(t,v='')=>'<label class="wm-label">'+t+'<textarea id="wm-text" maxlength="180" rows="3">'+E(v)+'</textarea></label>';
const mode=()=>group(pick('매주 성공할 때','once',0,!draft.once)+pick('이번 주 한 번','once',1,draft.once));
const titleMap={readplan:'요일별 학습 계획',home:'용돈미션',cases:'미션 체험',pick:'내 쌤 선택',generate:'쌤의 주간 계획',level:'미션 난이도',plan:'나의 미션',week:'주간 학습 일정',adjust:'쌤과 일정 조정',money:'용돈 정하기',letter:'용돈 조르기',share:'초대장 공유',status:'미션 현황',invite:'미션 초대장',parent:'응원 조건',counter:'조건 협의',reject:'다음에 응원하기',approved:'응원 약속',study:'오늘의 공부',cert:'학습 기록',makeup:'보충 미션',exception:'공부가 어려워요',review:'확인 요청',result:'주간 결과',report:'주간 학습 보고서',pay:'용돈 보내기',wallet:'용돈 내역',thanks:'용돈 수령',people:'나의 응원자',history:'미션 기록',settings:'미션 관리',pause:'쉬어가기',end:'미션 종료',issue:'기록 확인 요청',extra:'응원자 추가',privacy:'공개 정보',daily:'쌤 매일 일정'};
let prior=[],ticket='',selectedDay=null;
function link(){
 const url=new URL(location.href);url.search='?browse=1';
 const data={ids:s.ids,level:s.level,amount:s.amount,extra,token:s.token,once:!!s.once};
 url.hash='missions/invite/'+encodeURIComponent(JSON.stringify(data));return url.href;
}
const sendOptions=()=>panel(h('어떻게 보낼까요?','wm-share-title')+note('카카오톡은 휴대폰 공유 메뉴에서 선택해 주세요. 링크에는 과목, 단계, 금액이 담깁니다.')+
 b('카카오톡 · 다른 앱으로 공유','native','solid')+'<a class="wm-btn outline" href="sms:?body='+encodeURIComponent(s.message+' '+link())+'">문자로 보내기</a>'+b('초대 링크 복사','copy','outline')+
 '<input aria-label="초대 링크" readonly id="wm-url" value="'+E(link())+'">');
function statusView(){
 switch(s.state){
 case 'new':case 'ended':return hero('나의 미션',status())+primary('쌤 고르기','pick');
 case 'pending':return hero('용돈 조르기','답장을 기다려요')+summary()+primary('상대방 화면 체험','invite')+list('다시 공유하기','share')+list('신청 내용 수정','letter')+list('다른 분께 다시 공유','share')+b('요청 취소','cancel','plain');
 case 'counter':return comparison();
 case 'rejected':return hero('이번 신청','다음에 응원할게요')+panel(E(s.reason))+primary('조건 바꿔 다시 신청','level');
 case 'warm':return hero('이번 주는 적응 기간이에요','미리 공부해 볼까요?')+note('적응 기간에는 용돈이 지급되지 않아요.')+row('정식 시작',fmt(s.week)+' 월요일')+row('첫 정산',fmt(shift(s.week,6))+' 일요일')+list('미리 공부하기','week')+(s.demo?b('월요일 시작 체험','start','solid'):'');
 case 'paused':return hero('잠시 쉬고 있어요',E(s.pauseReason||'여행 중'))+b('다음 주부터 재개','resume','solid');
 case 'active':return summary()+primary('오늘의 미션','week')+list('미션 관리','settings');
 default:return result();
 }
}
function comparison(){
 let o=s.offer;
 return hero('응원자의 답장','새 조건이 왔어요')+panel(row('난이도',s.level+' → '+o.level+'단계')+row('평일 공부',planTime()+' → '+planTime({...s,...o})+'분')+row('주당 용돈',money(s.amount)+' → '+money(o.amount))+note(E(o.reason||'')))+cards({...s,...o})+b('좋아요! 도전할게요','agree','solid')+b('다시 제안하기','retry','outline')+b('신청 취소','cancel','plain');
}
function result(){
 const won=s.state==='won';
 return hero(span(),won?'이번 주 미션 성공!':'이번 주도 수고했어요',tag((s.result??pct())+'% 달성'))+bar(s.result??pct())+row('이번 주 지급 요청',money(won?total():0))+
 (won?note('예시 지급 요청이 준비됐어요. 실제 메시지와 송금은 발생하지 않아요.')+primary('응원자 보고서 보기','report')+list('용돈 현황','wallet'):note('남은 학습을 확인하고 다음 주 계획을 조정해 보세요.')+list('기록 확인 요청','issue'))+
 b('다음 주로 넘겨 보기','next','outline');
}
function report(){
 return hero(span(),status(),tag(pct()+'% 달성'))+s.ids.map(id=>{const a=tasks().filter(t=>t.id===id);return row(E(info(id).subject)+'쌤',a.filter(done).length+' / '+a.length+'회')}).join('')+
 row('완료 분량의 예상 시간',tasks().filter(done).reduce((n,t)=>n+t.minutes,0)+'분')+
 note('쌤의 주간 평가 · '+(pct()===100?'이번 주 계획을 모두 지켰어요. 다음 주에는 응용 연습을 이어가요.':'어려웠던 단원은 다음 주에 다시 다뤄요.'))+
 (s.state==='won'?s.people.map((p,i)=>p.paid||p.sent?row(E(p.name),p.paid?'지급 완료':'수령 확인 중'):b(E(p.name)+' · '+money(p.amount)+' 지급하기','pay','solid',i)).join(''):'')+list('다음 주 조건 관리','settings');
}
function wallet(){
 const a=debts();
 return hero('받은 용돈',money(sum(a.filter(x=>x.p.paid))),note('기다리는 용돈 '+money(sum(a.filter(x=>!x.p.paid)))))+
 group(['전체','받음','대기'].map(f=>pick(f,'filter',f,f===filter)).join(''))+
 (a.map(({p,week},i)=>filter!=='전체'&&filter!==(p.paid?'받음':'대기')?'':panel(row(fmt(week)+' 주 · '+E(p.name),money(p.amount))+note(p.paid?'수령 완료':p.sent?'직접 송금 · 수령 확인 대기':'지급 요청 대기')+
 (p.paid?'':p.sent?b('수령 확인하기','receive','outline',i):b('지급 화면 체험','debt','outline',i)+(p.reminded?note('알림 요청을 기록했어요.'):b('다시 알려드리기','remind','plain',i))))).join('')||note('해당하는 용돈 내역이 없어요.'));
}
function screen(){
 const o=draft||s;
 switch(view){
 case 'home':return home();
 case 'family':return hero('가족 후원자 화면','응원할 약속을 확인해 주세요')+
 (s.state==='pending'?primary('도착한 요청 확인','invite'):'')+
 (s.issue?list('학습·일정 확인 요청','review'):'')+
 (s.change?panel(h('다음 주 변경 요청')+row('학습량',s.change.ids.length+'과목 · '+s.change.level+'단계')+row('용돈',money(s.change.amount))+b('다음 주부터 적용','confirmChange','solid')+b('변경 거절','declineChange','plain')):'')+
 (debts().length?list('지급 내역 확인','wallet'):'')+primary('학생 화면으로','home');
 case 'guide':return h('용돈미션 이용 방법')+panel('<b>1. 수업과 희망 용돈 정하기</b>'+note('내 수업에서 주간 목표를 만들고 가족에게 약속을 요청해요.')+'<b>2. 가족의 약속 확인</b>'+note('승인 또는 변경 제안을 확인하고 월요일에 시작해요.')+'<b>3. 매일 1:1 쌤과 공부</b>'+note('미션 수행하기를 누르면 서비스의 1:1 쌤이 열려요. 공부 확인 후 결과에 반영해요.')+'<b>4. 주간 결과와 수령</b>'+note('일요일에 학습 결과와 용돈 내역을 확인해요. 실제 송금은 이 앱 밖에서 이뤄져요.'))+primary('용돈미션으로','home');
 case 'cases':return h('어떤 상황을 살펴볼까요?')+note('예시는 내 수업과 분리되어 있어요.')+cases.map((t,i)=>b((i+1)+'. '+t+' ›','example','line',i+1)).join('');
 case 'pick':return choose();
 case 'generate':return hero('쌤이 계획을 준비했어요',o.ids.length+'과목 통합 미션')+panel(o.ids.map(id=>row(E(info(id).subject),E(info(id).weeks[o.part%4]||info(id).focus))).join(''))+note('선택한 과정의 주간 계획에 개념 학습, 연습, 오답 복습과 평가를 배분한 예시입니다.')+primary('난이도 선택하기','level');
 case 'level':return h('얼마나 도전해 볼까요?')+difficulty(o)+(draft?amount(o):'')+cards(o)+(draft?b('다음 주 변경 요청','change','solid'):primary('미션 확인하기','plan'));
 case 'plan':return hero('쌤이 준비한 이번 주 미션','매일 꾸준히 공부하기',tag(s.level+'단계 · '+planTime()+'분'))+cards()+list('일주일 학습 일정','week')+list('쌤과 일정 조정','adjust')+list('난이도 변경','level')+primary('이대로 할래요','money');
 case 'readplan':return cards()+days.map((day,i)=>panel(h(day+'요일')+tasks().filter(t=>t.day===i).map(t=>row(E(info(t.id).subject),E(t.name)+' · '+t.qty+t.unit)).join(''))).join('')+primary('이전으로',s.state==='new'||s.state==='ended'?'home':'invite');
 case 'week':return h(span())+weeks()+row(days[selectedDay??s.day]+'요일',tasks().filter(t=>t.day===(selectedDay??s.day)).reduce((n,t)=>n+t.minutes,0)+'분')+dayRows()+
 (s.state==='warm'?s.ids.map(id=>b(E(info(id).subject)+' 미리 공부하기','course','outline',id)).join(''):'')+
 (s.state==='active'?list('남은 공부 보충하기','makeup')+list('공부가 어려워요','exception')+list('학습 기록','cert')+
 (s.day===6?b('주간 결과 확인','finish','solid'):''):'')+list('쌤과 일정 조정','adjust');
 case 'adjust':return h('언제 공부하기 어려워요?')+weeks()+note(days[selectedDay??s.day]+'요일의 남은 분량을 다른 날에 나눠요. 주간 학습량은 유지됩니다.')+b('학원 일정 반영하기','move','solid')+group(['시험 대비','방학','기본'].map(v=>pick(v,'mode',v,s.mode===v)).join(''))+cards()+primary('조정한 일정 보기','week');
 case 'money':return hero('매주 성공할 때마다','얼마씩 받고 싶어요?')+amount(s)+note('일요일마다 약속한 학습량을 채우면 지급을 요청해요.')+b('신청서 확인','letter','solid');
 case 'letter':return panel('<b>'+s.ids.map(id=>E(info(id).subject)).join(' · ')+'</b>'+note(levels[s.level-1]+' · 평일 약 '+planTime()+'분 · 월~일')+row('희망 용돈',money(s.amount))+list('요일별 공부량 확인','readplan'))+
 h('누구에게 부탁할까요?')+group(['엄마','아빠','할머니','할아버지','보호자'].map(n=>pick(n,'recipient',n,(s.recipient||'엄마')===n)).join(''))+'<label class="wm-label">후원자 이름 또는 관계<input id="wm-recipient" maxlength="20" value="'+E(s.recipient||'엄마')+'"></label>'+
 group(pick('매주','repeat',0,!s.once)+pick('한 주만','repeat',1,!!s.once))+message('함께 보낼 말',s.message)+b('쌤에게 문장 추천받기','compose','plain')+note('주중에 승인하면 다음 월요일부터 시작해요. 추가 후원자는 약속 후에 초대할 수 있어요.')+
 b(E(s.recipient||'가족')+'에게 요청하기','request','solid');
 case 'extra':return h('한 분 더 응원받기')+roster()+note('학습 조건은 그대로 유지돼요. 추가 응원자는 자신의 금액과 횟수를 정해요.')+b('응원 초대장 만들기','add','solid');
 case 'share':return hero('초대장을 준비했어요',money(s.amount)+' 응원 요청')+primary('상대방 화면 체험','invite')+list('요청 관리','status')+'<dialog id="wm-share" aria-labelledby="wm-share-title"><div class="wm">'+sendOptions()+b('닫기','closeShare','plain')+'</div></dialog>'+b('카카오톡 · 문자 · 링크','openShare','solid');
 case 'status':case 'counter':return statusView();
 case 'invite':return (external?note('외부 기기의 독립된 예시입니다. 답장은 원래 기기로 전송되지 않아요.'):'')+hero('함께 응원해 주세요','매일 공부할게요!',note(s.ids.map(id=>E(info(id).subject)).join(' · ')))+summary()+note(E(s.message))+
 (s.duplicate?note('이미 응답한 초대장이에요.'):b('응원 조건 확인하기','respond','solid')+(extra?'':list('다음에 할게요','reject')));
 case 'parent':return h(extra?'추가 응원':'응원 조건 확인')+(extra?note('학습 조건은 대표 승인자가 관리해요.'):difficulty(o)+cards(o))+amount(o)+mode()+message('응원 메시지',o.reason||'')+note('주중 승인 시 다음 월요일에 시작해요. 지금은 결제되지 않아요.')+b(!extra&&(o.level!==s.level||o.amount!==s.amount)?'변경 조건 제안하기':'응원할게요','accept','solid');
 case 'reject':return h('이유를 알려주세요')+message('전할 말','공부 계획을 조금 조정하면 좋겠어요.')+b('답장하기','reject','solid');
 case 'approved':return hero('약속을 기록했어요','응원 감사합니다!')+roster()+primary('학생 화면에서 확인','status');
 case 'study':{
  const t=tasks().find(t=>t.key===selected);if(!t)return dayRows();
  return book(t.id)+h(E(t.topic))+panel(row(E(t.name),t.qty+t.unit)+note('예상 '+t.minutes+'분'))+
  (done(t)?note('완료 기록이 있어요.'):b('1:1 쌤과 이어서 공부하기','tutor-start','solid',t.key)+
  (s.demo?b('예시 학습 완료 기록','complete','outline',t.key):tutorEvidence(t)?b('학습 결과 확인 요청','verify-study','outline',t.key):note('1:1 쌤과 대화한 뒤 학습을 마치면 결과 확인을 요청할 수 있어요.')))+list('오늘 미션으로','home');
 }
 case 'cert':return hero('이번 주 공부 기록',pct()+'% 완료')+weeks()+tasks().filter(done).map(t=>row(days[t.day]+' · '+E(info(t.id).subject),t.qty+t.unit+' ✓')).join('')+primary('계속 공부하기','week')+list('기록 오류 신고','issue');
 case 'makeup':return h('아직 기회가 있어요!')+tasks().filter(t=>!done(t)&&t.day<s.day).map(t=>row(days[t.day]+' · '+E(info(t.id).subject),t.qty+t.unit)).join('')+b('남은 날에 나눠서 보충하기','recover','solid')+list('다른 방법 찾기','exception');
 case 'exception':case 'issue':return h(view==='issue'?'누락된 공부를 알려주세요':'어떤 일이 있었나요?')+weeks()+(view==='issue'?'<label class="wm-label">공부한 항목<select id="wm-record">'+tasks().filter(t=>!done(t)).map(t=>'<option value="'+E(t.key)+'">'+days[t.day]+' · '+E(info(t.id).subject)+' · '+E(t.name)+'</option>').join('')+'</select></label>':'')+message('확인할 내용',view==='issue'?'완료한 공부가 기록되지 않았어요.':'몸이 아파서 오늘 일정 제외를 요청해요.')+b('대표 승인자에게 확인 요청','issue','solid')+list('보충 학습으로 변경','makeup');
 case 'review':return h('대표 승인자 확인')+panel(E(s.issue?.text||'학습 기록을 다시 확인해 주세요.'))+note('예시 검토 화면입니다. 결과를 적용하기 전에 학습 기록을 확인하세요.')+list('기록 확인','cert')+b('확인 후 반영','resolve','solid')+b('반려','deny','outline');
 case 'result':return result();
 case 'report':return report();
 case 'pay':{let p=debts()[payIndex]?.p;return !p?wallet():hero(E(p.name)+' · 지급 예시',money(p.amount))+message('응원 한마디','이번 주도 정말 잘했어요!')+note('실제 송금은 발생하지 않습니다.')+b('예시 지급 완료','paid','solid')+b('직접 송금 기록','sent','outline')}
 case 'wallet':return wallet();
 case 'thanks':return hero('수령을 확인했어요','용돈이 도착했어요!')+note(E(s.cheer||''))+message('감사 인사','응원해 주셔서 감사해요!')+b('감사 인사 남기기','thank','solid')+list('내역 보기','wallet');
 case 'people':return topTabs('people')+(s.state==='pending'?primary('요청 내용 확인','status'):'')+hero('이번 주 약속한 용돈',money(total()))+roster()+list('공개 정보 설정','privacy')+(s.state==='active'?primary('다른 분께 조르기','extra'):'')+list('학습 조건 · 일정 관리','settings')+list('지난 용돈 내역','wallet');
 case 'privacy':return h('공유되는 정보')+note('초대 링크에는 과목, 난이도, 용돈이 포함돼요. 학습 기록과 연락처는 포함되지 않아요.')+row('추가 응원자','성공 여부만')+row('대표 승인자','학습 계획 · 주간 결과');
 case 'history':return topTabs('history')+hero('지금까지 받은 용돈',money(sum(debts().filter(x=>x.p.paid))),note('기다리는 용돈 '+money(sum(debts().filter(x=>!x.p.paid)))))+h('주간 미션 기록')+(records().map(r=>panel(row(fmt(r.week)+' 주',states[r.state])+bar(r.percent)+note(r.percent+'% 달성'))).join('')||note('아직 끝난 주가 없어요.'))+list('내 용돈','wallet');
 case 'settings':return h('미션 관리')+row('진행 상태',status())+list('응원자 관리','people')+list('용돈 내역','wallet')+
 (s.state==='active'?b('난이도 · 용돈 변경','edit','line')+b('참여 과목 변경','subjects','line')+list('시험 · 방학 일정 조정','adjust')+list('미션 일시정지','pause')+list('학습 기록 오류 신고','issue'):'')+
 (s.ids.length?h('교재 · 과정 변경')+s.ids.map(id=>b(E(info(id).title)+' ›','course','line',id)).join(''):'')+
 (s.state==='paused'?list('미션 재개','status'):'')+list('반복 약속 종료','end')+list('25가지 상황 체험','cases');
 case 'pause':return h('잠시 쉬어갈까요?')+message('쉬는 이유','가족 여행')+note('이번 주 지급 요청을 쉬고, 재개 시 다음 월요일부터 시작해요.')+b('잠시 쉬기','pause','solid');
 case 'end':return h('반복 약속을 종료할까요?')+note('완료한 주의 지급 기록과 내 수업은 유지돼요.')+b('종료하기','end','outline')+primary('계속하기','home');
 case 'daily':return book(selected)+C.dailyPlan(selected).map(d=>row(E(d.date.slice(5)),E(d.topic)+' · '+(d.done?'완료':d.quantity+'개'))).join('')+b('이 쌤으로 미션 시작','single','solid',selected);
 default:return home();
 }
}
function linkedTasks(id){
 const current=s.demo||external?readStore(K,null):s;
 if(!current||current.state!=='active'||!current.ids.includes(id))return null;
 return days.map((day,d)=>{
  const key=id+'-'+d,t=task(id,d,current),when=current.moves[key]??d;
  return {date:shift(current.week,when),topic:t.topic+' · '+t.name,quantity:t.qty,unit:t.unit,done:!!current.done[key],excluded:when<0};
 }).filter(t=>!t.excluded).sort((a,b)=>a.date.localeCompare(b.date));
}
const linked=id=>{
 const current=s.demo||external?readStore(K,null):s;
 return !!current&&current.ids.includes(id)&&!['new','ended','rejected'].includes(current.state);
};
let mascot,faceCanvas;
function draw(){
 if(location.hash==='#missions/study'&&!selected)restoreTutor();
 if(mascot&&!faceCanvas.hidden&&faceCanvas.isConnected)mascot.pause();
 const route=currentMobileRoute();
 if(route!=='missions'&&!route.startsWith('mission-')&&route!=='legacy-missions')return false;
 if(['mission-detail','mission-share'].includes(route)){
  document.body.classList.remove('myview','down','nav-away','store-view');document.body.classList.add('sectionview');
  root.hidden=false;$('myclass').hidden=true;document.querySelector('nav').inert=false;
  document.querySelectorAll('nav [aria-current]').forEach(n=>n.removeAttribute('aria-current'));
  document.querySelector('nav [data-nav=missions]').setAttribute('aria-current','page');
  root.innerHTML='<div class="cat-head"><button data-nav="home">‹ 홈</button><h1>이전 미션 링크</h1></div><div class="wm"><section class="wm-panel"><h2>상세 정보를 복원할 수 없어요</h2><p class="wm-note">이전 버전의 주소에는 현재 미션을 복원할 정보가 없어요. 용돈미션 홈에서 현재 상태를 확인해 주세요.</p><button class="wm-btn solid" data-nav="missions">용돈미션 홈으로</button></section></div>';
  return true;
 }
 const parts=location.hash.split('/');
 view=parts[1]|| (route==='mission-new'?'pick':'home');
 if(view==='invite'&&parts[2]&&ticket!==parts[2]){
  ticket=parts[2];
  try{
   const q=JSON.parse(decodeURIComponent(ticket));
   if(!Array.isArray(q.ids)||!q.ids.length||q.ids.length>50||!q.ids.every(id=>typeof id==='string'&&info(id))||![1,2,3,4].includes(q.level)||!valid(q.amount)||typeof q.token!=='string')throw Error();
   if(q.token!==s.token){external=true;s={...fresh(),ids:[...new Set(q.ids)],level:q.level,amount:q.amount,once:!!q.once,state:'pending',message:'매주 공부할게요!',token:q.token};extra=!!q.extra}
   s.duplicate=!!readStore('wm-used-'+q.token,false);
  }catch{view='home';notice='초대 링크를 확인해 주세요.'}
 }
 if(view==='home'){draft=null;extra=false;prior=[];if(external){external=false;s=readStore(K,null)||fresh();ticket=''}}
 if(view==='parent'&&!draft)view='invite';
 if(view==='letter'&&s.state==='pending')extra=false;
 if(view==='share'&&!s.token&&s.demo)s.token=crypto.randomUUID();
 if(s.state==='pending'&&view==='home')s.duplicate=false;
 if(view==='pick'&&['active','pending','counter','warm','won','paused'].includes(s.state)&&!draft)view='status';
 if(['active','paused','warm','ended','won','lost'].includes(s.state)&&['generate','level','plan','money','letter'].includes(view)&&!draft)view='status';
 if(view==='approved'&&s.state==='pending')view='status';
 if(view==='counter'&&!s.offer)view='status';
 if(view==='invite'&&s.state==='active'&&!extra)s.duplicate=true;
 if(view==='share'&&s.state==='active')extra=true;
 if(view==='home'&&s.state==='active'&&!s.demo)s.day=s.week<monday?6:weekday;
 if(!s.ids.length&&!['pick','cases','home','wallet','history','settings','people','daily','privacy','guide','family'].includes(view))view='home';
 if(view==='daily'&&!info(selected))view='home';
 if(['week','home'].includes(view)&&s.state==='active'&&!s.demo&&!external){
  for(const id of s.ids)for(const d of C.dailyPlan(id,false)){
   if(!d.done||d.date>date())continue;
   const t=tasks().find(t=>t.id===id&&shift(s.week,t.day)===d.date);
   if(t)s.done[t.key]=true;
  }
 }
 document.body.classList.remove('myview','down','nav-away','store-view');document.body.classList.add('sectionview');
 root.hidden=false;$('myclass').hidden=true;document.querySelector('nav').inert=false;
 document.querySelectorAll('nav [aria-current]').forEach(n=>n.removeAttribute('aria-current'));
 document.querySelector('nav [data-nav=missions]').setAttribute('aria-current','page');
 root.innerHTML='<div class="cat-head">'+b('‹ 뒤로','back')+'<h1>'+E(titleMap[view]||'용돈미션')+'</h1></div><div class="wm">'+
 '<div class="wm-demo">'+(s.demo?tag('예시 '+s.demo+' · '+cases[s.demo-1])+b('체험 종료','exit','plain'):go('상황별 보기 25 ›','cases','plain')+go('후원자','family','plain')+go('이용 방법','guide','plain'))+'</div>'+
 (notice?'<div role="status">'+E(notice)+'</div>':'')+
 (s.issue?note('후원자가 학습 기록을 확인 중이에요.'):'')+(s.change?note('다음 주 약속 변경에 대한 답장을 기다려요.'):'')+
 (s.next?note('다음 주부터 '+s.next.level+'단계 · '+money(s.next.amount)):'')+
 (s.review?note('추가 학습 확인이 필요해요.')+list('확인 요청하기','issue'):'')+
 screen()+'<p class="wm-foot">약속·지급 확인은 이 브라우저에 기록됩니다. 외부 기기 동기화 및 자동 송금은 지원하지 않습니다.</p></div>';
 const artBox=root.querySelector('.wm-art');
 if(artBox&&window.rive&&!matchMedia('(prefers-reduced-motion: reduce)').matches){
  if(faceCanvas){
   artBox.append(faceCanvas);
   if(!faceCanvas.hidden){artBox.querySelector('svg').style.display='none';mascot.play()}
  }else{
  const canvas=faceCanvas=document.createElement('canvas');
  canvas.width=300;canvas.height=200;canvas.hidden=true;artBox.append(canvas);
  mascot=new rive.Rive({src:'../ssam-assets/ssam-v5.riv',canvas,autoplay:true,stateMachines:'SSAM Reaction',
   onLoad:()=>{canvas.hidden=false;if(canvas.isConnected)canvas.parentElement.querySelector('svg').style.display='none';else mascot.pause()}});
  }
 }
 notice='';return true;
}
function nav(page,back=false){
 if(!back&&page!==view)prior.push(view);
 if(page==='find'){if(s.demo){s=readStore(K,null)||fresh();draft=null}C.startMissionPick();return}
 if(page==='home')prior=[];
 save();
 const hash=page==='home'?'#missions':'#missions/'+page;
 if(location.hash===hash)draw();else location.hash=hash;
 window.scrollTo(0,0);
}
const tutorKey='ssam-week-tutor-v1';
function learningSession(){
 try{return JSON.parse(sessionStorage.getItem(tutorKey)||'null')}catch{return null}
}
function launchTutor(t){
 if(!t)return;
 if(done(t)){selected=t.key;return nav('study')}
 if(s.state!=='active'||t.day!==s.day){notice='오늘 예정된 과제만 시작할 수 있어요. 다른 날 과제는 일정 조정 후 공부해 주세요.';return draw()}
 selected=t.key;save();
 const entry={attempt:crypto.randomUUID(),week:s.week,key:t.key,qty:t.qty,unit:t.unit,course:info(t.id).title,topic:t.topic+' · '+t.name,demo:s.demo?s:null};
 try{sessionStorage.setItem(tutorKey,JSON.stringify(entry));sessionStorage.removeItem(tutorKey+'-result')}catch{notice='학습을 저장하려면 브라우저 저장소를 허용해 주세요.';return draw()}
 const url=new URL(document.querySelector('nav .tutor').href);
 url.searchParams.set('course',entry.course);url.searchParams.set('unit',entry.topic);
 url.searchParams.set('mission',entry.attempt);url.searchParams.set('target',entry.qty+entry.unit);
 location.assign(url.href);
}
function restoreTutor(){
 if(!location.hash.startsWith('#missions/study'))return;
 const entry=learningSession();if(!entry)return;
 if(entry.demo&&entry.demo.demo&&!s.demo){s=entry.demo}
 if(entry.week===s.week&&tasks().some(t=>t.key===entry.key))selected=entry.key;
}
function tutorEvidence(t){
 const entry=learningSession();
 if(!entry||entry.week!==s.week||entry.key!==t.key||entry.demo||s.demo)return false;
 try{return JSON.parse(sessionStorage.getItem(tutorKey+'-result')||'null')?.attempt===entry.attempt}catch{return false}
}
function startCourse(id,source){
 if(source==='course'){if(s.demo||external){s=readStore(K,null)||fresh();external=false}selected=id;nav(linked(id)?'week':'daily');return}
 if(!draft&&!['new','rejected','ended'].includes(s.state))return nav('status');
 if(s.state==='ended')s={...fresh(),history:s.history,demo:s.demo};
 if(!s.demo&&homeIndex(id)<0)C.ensureMine(id);else if(s.demo===1)s.demo=2;
 const o=draft||s;
 if(!o.ids.includes(id))o.ids.push(id);
 nav('pick');
}
function activate(){
 s.state=weekday?'warm':'active';s.week=weekday?shift(monday,7):monday;s.day=0;
 s.people=[person(s.recipient||'대표 응원자',s.amount,!!s.once)];s.offer=null;
}
const valid=n=>Number.isSafeInteger(n)&&n>0&&n<=1000000;
function reschedule(makeup){
 const from=selectedDay??s.day;const a=tasks().filter(t=>!done(t)&&(makeup?t.day<s.day:t.day===from));
 if(!a.length){notice='옮길 학습이 없어요.';draw();return}
 let load=days.map((_,i)=>tasks().filter(t=>t.day===i).reduce((n,t)=>n+t.minutes,0)),moves={...s.moves};
 for(let t of a){
  const i=load.map((v,i)=>i).filter(i=>i>=(makeup?s.day:Math.max(from+1,s.day))&&load[i]+t.minutes<=Math.min(180,planTime()*1.6)).sort((i,j)=>load[i]-load[j])[0];
  if(i===undefined){notice='남은 날짜에 분량이 너무 많아요. 일정 예외를 요청해 주세요.';draw();return}
  moves[t.key]=i;load[i]+=t.minutes;
 }
 s.moves=moves;notice='주간 분량을 유지하고 남은 날짜로 옮겼어요.';nav('week');
}
function reset(){s=readStore(K,null)||fresh();draft=null;external=false;extra=false;prior=[];selectedDay=null;selected='';nav('home')}
function launch(n){
 extra=false;draft=null;prior=[];selectedDay=null;selected='';example(n);
 nav(({2:'pick',3:'pick',4:'status',5:'counter',6:'status',7:'status',9:'week',10:'makeup',11:'exception',12:'week',13:'result',14:'result',15:'wallet',16:'thanks',17:'report',18:'people',19:'settings',20:'issue',21:'status',22:'settings',23:'status',24:'invite',25:'week'})[n]||'home');
}
root.addEventListener('input',e=>{
 if(e.target.id==='wm-recipient'){s.recipient=e.target.value;save();}
 if(e.target.id==='wm-money')(draft||s).amount=Number(e.target.value);
 if(e.target.id==='wm-text'){
  if(view==='letter')s.message=e.target.value;
  if(view==='parent'&&draft)draft.reason=e.target.value;
 }
});
root.addEventListener('click',async e=>{
 const el=e.target.closest('[data-wm]');if(!el)return;
 const a=el.dataset.wm,v=el.dataset.val,n=+v,o=draft||s,txt=$('wm-text')?.value||'';
 switch(a){
 case 'back':if(['approved','counter','thanks','result'].includes(view))return nav('home');if(view==='home'){goMobileRoute('home');return}return nav(prior.pop()||'home',true);
 case 'exit':return reset();
 case 'go':
  if(v==='week')selectedDay=null;
  if(v==='status'&&external){notice='외부 체험은 이 브라우저에서만 확인할 수 있어요.'}
  if(v==='pick'&&s.state==='rejected')s.state='new';
  if(v==='pick'&&s.state==='active'){return nav('settings')}
  if(v==='week'&&view==='invite'){return nav('readplan')}
  if(v==='pick'&&s.state==='ended'){s={...fresh(),demo:s.demo,history:s.history}}

  if(v==='settings'||v==='home')draft=null;
  return nav(v);
 case 'example':return launch(n);
 case 'enroll':case 'single':return startCourse(v);
 case 'all':{const arr=s.demo?sampleIds:mine();o.ids=o.ids.length===arr.length?[]:arr;break}
 case 'recipient':s.recipient=v;break;
 case 'repeat':s.once=!!n;break;
 case 'toggle-plan':
  if(!info(v))return;
  if(s.ids.includes(v))s.ids=s.ids.filter(id=>id!==v);else {
   if(!s.demo&&homeIndex(v)<0)C.ensureMine(v);
   s.ids.push(v);
  }break;
 case 'to-letter':
  if(!s.ids.length){notice='수업을 하나 이상 골라 주세요.';break}
  if(planTime()>180){notice='하루 180분 이내로 과목이나 공부량을 조정해 주세요.';break}
  if(!valid(s.amount)){notice='1원에서 100만원 사이로 입력해 주세요.';break}
  if(s.state==='ended')s={...fresh(),ids:s.ids,level:s.level,amount:s.amount,history:s.history,demo:s.demo};
  return nav('letter');
 case 'toggle':o.ids=o.ids.includes(v)?o.ids.filter(id=>id!==v):[...o.ids,v];break;
 case 'generate':if(planTime(o)>180){notice='하루 180분을 넘어요. 과목 수를 줄여 주세요.';break}return nav('generate');
 case 'level':if(planTime({...o,level:n})>180){notice='하루 180분 이내로 선택해 주세요.';break}o.level=n;break;
 case 'mode':s.mode=v;notice=v+' 학습 순서로 바꿨어요.';break;
 case 'move':case 'recover':return reschedule(a==='recover');
 case 'money':o.amount=n;break;
 case 'once':o.once=!!n;break;
 case 'day':if(!Number.isInteger(n)||n<0||n>6)return;selectedDay=n;if(!['adjust','issue','exception'].includes(view))return nav('week');break;
 case 'letter':if(!valid(s.amount)){notice='1원에서 100만원 사이로 입력해 주세요.';break}return nav('letter');
 case 'compose':s.message=s.ids.map(id=>info(id).subject).join('·')+' 공부를 매일 이어갈게요. 일요일에 결과를 확인하고 응원해 주세요!';break;
 case 'request':case 'add':
  if(a==='request'&&(!s.ids.length||!valid(s.amount)||planTime()>180)){notice='수업, 공부량, 용돈을 다시 확인해 주세요.';break}
  if(a==='request'&&s.state==='pending'&&s.token&&!s.demo)writeStore('wm-used-'+s.token,true);
  extra=a==='add';if(!extra){s.recipient=(s.recipient||'').trim()||'가족';s.state='pending';s.message=txt}
  s.token=crypto.randomUUID();s.duplicate=false;draft=null;return nav('share');
 case 'openShare':$('wm-share').showModal();return;
 case 'closeShare':$('wm-share').close();return;
 case 'native':case 'copy':try{
  if(a==='native'&&navigator.share){await navigator.share({title:'쌤 용돈미션',text:s.message,url:link()});notice='공유 메뉴를 닫았어요.'}
  else {await navigator.clipboard.writeText(link());notice='링크를 복사했어요. 카카오톡이나 문자에 붙여 넣으세요.'}
 }catch{notice='공유를 마치지 못했어요. 초대 링크를 직접 복사할 수 있어요.'}
  if($('wm-share')?.open){$('wm-share').querySelector('h2').textContent=notice;notice='';return}break;
 case 'cancel':if(s.token&&!s.demo&&!external)writeStore('wm-used-'+s.token,true);s.state='new';draft=null;return nav('home');
 case 'respond':draft={...s,once:extra||!!s.once,reason:''};return nav('parent');
 case 'accept':
  if(!draft||!valid(o.amount)){notice='금액을 확인해 주세요.';break}
  if(s.token&&!s.demo){if(readStore('wm-used-'+s.token,false)){notice='이미 응답한 초대예요.';break}writeStore('wm-used-'+s.token,true)}
  s.duplicate=true;s.cheer=txt;
  if(extra){s.people.push(person('응원자 '+(s.people.length+1),o.amount,o.once));extra=false}
  else if(o.level!==s.level||o.amount!==s.amount){s.offer={level:o.level,amount:o.amount,once:o.once,reason:txt};s.state='counter';draft=null;return nav('counter')}
  else{s.once=o.once;activate()}
  draft=null;return nav('approved');
 case 'agree':if(s.offer){Object.assign(s,s.offer);activate()}return nav('approved');
 case 'retry':s.state='new';s.offer=null;draft=null;return nav('level');
 case 'reject':if(s.token&&!s.demo)writeStore('wm-used-'+s.token,true);s.duplicate=true;s.reason=txt;s.state='rejected';draft=null;return nav('status');
 case 'start':if(!s.demo&&s.week>date()){notice='월요일부터 정식 미션을 시작할 수 있어요.';break}s.state='active';s.day=0;return nav('week');
 case 'study':{const t=tasks().find(t=>t.key===v);if(!t)return;selected=t.key;return nav('study')}
 case 'tutor-start':return launchTutor(tasks().find(t=>t.key===v));
 case 'course':if(s.demo){notice='예시 과목입니다. 참여 과목 변경에서 다른 쌤을 고를 수 있어요.';break}if(homeIndex(v)>=0){goMobileRoute('my-class');return}return C.openById(v);
 case 'verify-study':{
  const t=tasks().find(t=>t.key===v);
  if(!t||s.issue||!tutorEvidence(t)||s.state!=='active'){notice='확인 가능한 학습 기록 또는 기존 요청을 먼저 확인해 주세요.';break}
  s.issue={day:t.day,key:t.key,record:true,text:info(t.id).title+' · '+t.qty+t.unit+' 학습 확인 요청. 1:1 쌤 대화 기록을 확인해 주세요.'};
  return nav('home');
 }
 case 'complete':{
  if(!s.demo)return;
  const t=tasks().find(t=>t.key===v);if(!t||s.state!=='active')return;
  s.done[v]=true;if(!s.demo&&!external&&homeIndex(t.id)<0){const d=C.dailyPlan(t.id).find(d=>d.date===shift(s.week,t.day));if(d)C.updateDay(t.id,d.id,{...d,done:true})};
  if(pct()===100&&s.day===6){finish();return nav('result')}
  return nav('cert');
 }
 case 'finish':if(s.state==='active'&&(s.demo?s.day===6:weekday===6&&s.week===monday||s.week<monday)){if(!finish()){notice='학습 기록 확인이 끝나면 주간 결과를 정해요.';break}return nav('result')}return;
 case 'issue':if(s.issue){notice='이미 확인을 요청했어요.';break}s.issue={day:selectedDay??s.day,text:txt,record:view==='issue',key:$('wm-record')?.value};return nav('review');
 case 'deny':case 'resolve':
  if(a==='resolve'&&s.issue){s.review=false;for(const t of tasks().filter(t=>(s.issue.record?t.key===s.issue.key:t.day===s.issue.day)&&!done(t))){if(s.issue.record){s.done[t.key]=true;if(!s.demo&&!external&&homeIndex(t.id)<0){const d=C.dailyPlan(t.id).find(d=>d.date===shift(s.week,t.day));if(d)C.updateDay(t.id,d.id,{...d,done:true})}}else s.moves[t.key]=-1}
  }
  s.issue=null;if(s.state==='lost'&&a==='resolve'||s.state==='active'&&s.day===6&&pct()===100)finish();notice=a==='deny'?'반려됐어요.':'확인 결과를 반영했어요.';return nav('home');
 case 'next':if(['won','lost'].includes(s.state)){advance();return nav('home')}return;
 case 'pay':payIndex=debts().findIndex(x=>x.p===s.people[n]);return nav('pay');
 case 'debt':payIndex=n;return nav('pay');
 case 'remind':debts()[n].p.reminded=true;break;
 case 'paid':case 'sent':case 'receive':{
  const p=debts()[a==='receive'?n:payIndex]?.p;if(!p||p.paid)return;
  if(a==='sent')p.sent=true;else p.paid=true;
  if(txt)s.cheer=txt;return nav(p.paid?'thanks':'wallet');
 }
 case 'thank':s.thanks=txt;notice='감사 인사를 기록했어요.';return nav('wallet');
 case 'filter':filter=v;break;
 case 'edit':case 'subjects':draft={...s,ids:[...s.ids]};return nav(a==='subjects'?'pick':'level');
 case 'change':if(!valid(o.amount)){notice='금액을 확인해 주세요.';break}s.change={level:o.level,amount:o.amount,ids:o.ids};draft=null;return nav('settings');
 case 'confirmChange':s.next=s.change;s.change=null;notice='다음 주부터 적용해요.';break;
 case 'declineChange':s.change=null;break;
 case 'pause':s.pauseReason=txt;s.state='paused';return nav('status');
 case 'resume':s.state='warm';s.week=shift(monday,7);s.done={};s.moves={};return nav('status');
 case 'end':if(['won','lost'].includes(s.state))advance();s.state='ended';s.people=[];return nav('home');
 }
 save();draw();
});
function completeStudy(id){
 const current=s.demo||external?readStore(K,null):s;
 if(!current||current.state!=='active'||!current.ids.includes(id))return;
 const day=days.findIndex((_,d)=>{const k=id+'-'+d,when=current.moves[k]??d;return !current.done[k]&&when>=0&&shift(current.week,when)===date()});
 if(day>=0)current.done[id+'-'+day]=true;
 writeStore(K,current);
}
window.SSAMMissionJourney={openCourse:startCourse,linked,linkedTasks,completeStudy};
window.drawMissionRoute=draw;
document.addEventListener('DOMContentLoaded',()=>{roll();restoreTutor();draw()});
window.addEventListener('pageshow',e=>{if(e.persisted){restoreTutor();draw()}});
})();
