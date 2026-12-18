'use strict';
const won=n=>n.toLocaleString('ko-KR')+'원';
function shares(total,n){
 return Array.from({length:n},(_,i)=>Math.floor(total/n)+(i<total%n?1:0));
}
function group(title){
 const fee=field('한 반 수강료 (원)',null,'50000'),count=field('참여 인원',Array.from({length:10},(_,i)=>String(i+1)),'4');
 const capacity=field('정원',Array.from({length:10},(_,i)=>String(i+1)),'5'),start=field('시작일',null,datePlus(7));
 start.input.type='date';start.input.min=dayKey();fee.input.type='number';fee.input.min='0';fee.input.max='100000000';
 const result=el('div'),type=field('모집 방식',['공개 모집','초대 전용'],'공개 모집');
 const details=el('details');details.append(el('summary','인원별 부담액'));
 function calculate(){
  const total=+fee.input.value,n=+count.input.value,max=+capacity.input.value;
  if(!fee.input.value||!fee.input.checkValidity()||!start.input.value||!start.input.checkValidity()||max<n){result.textContent='금액·인원·시작일을 확인하세요.';return false}
  const now=shares(total,n),next=shares(total,n+1);
  details.replaceChildren(el('summary','인원별 부담액'),...now.map((v,i)=>el('p',(i+1)+'번째 · '+won(v))));
  result.replaceChildren(el('h3',total?'현재 '+n+'명 · 첫 참여자 '+won(now[0]):'무료 수강'),el('p',max>n?'한 명 더 참여하면 '+(n+1)+'명 · 신규 참여자 '+won(next.at(-1)):'정원 마감 · 대기 또는 다른 반을 선택하세요.'),
    el('small','합계 '+won(now.reduce((a,b)=>a+b,0))+' · 남는 1원은 신청 순서대로 배분합니다.'),details);
  return true;
 }
 for(const f of [fee,count,capacity,start])f.input.oninput=calculate;
 calculate();
 modal('함께 수강하기',el('p',title),fee.label,count.label,capacity.label,result,start.label,type.label,el('small','기기 내 수강 계획입니다. 결제 연결 전에는 금액을 청구하지 않습니다.'))
 .append(button('계획 저장',()=>{
   if(!calculate())return;
   state.groups.push({id:crypto.randomUUID(),title,school:state.school,grade:state.grade,start:start.input.value,mode:type.input.value,capacity:+capacity.input.value,count:+count.input.value,total:+fee.input.value});
   save();go('함께');
 }),button('개인 무료 수업',()=>openLesson(title)));
}
function groupsView(){
 if(connected)main.append(button("공동 수강과 응원 요청",openRooms));
 const q=field('학교, 학년, 교재, 시작일 검색',null,''),body=el('div');
 let tab='내 모집방';
 function draw(){
  body.replaceChildren();
  for(const g of state.groups){
    if(!clean([g.school,g.grade,g.title,g.start].join(' ')).includes(clean(q.input.value)))continue;
    if(tab!=='내 모집방'&&(g.mode!=='공개 모집'||g.closed||g.count>=g.capacity||tab==='우리 학교'&&g.school!==state.school||tab==='마감 임박'&&g.capacity-g.count>1))continue;
    if(!g.id){body.append(block(g.title,el('p',g.description)));continue}
    const a=block(g.title,el('p',[g.grade,g.start,g.mode].join(' · ')),el('small',g.count+'명 / 정원 '+g.capacity+'명 · '+won(g.total)));
    const status=g.closed?g.enrolled?'수강 등록': '모집 마감 · 결제 미연결':'모집 계획';
    a.append(badge(status),actions(button('조건 보기',()=>groupDetail(g)),button('개인 과외',()=>openLesson(g.title+' · 공동 학습'))));body.append(a);
  }
  if(!body.children.length)body.append(el('p','조건에 맞는 수강 계획이 없습니다.'));
 }
 q.input.oninput=draw;
 main.append(button('함께 수강 계획 만들기',()=>group(courses[0].title),'primary'),
 strip(...['내 모집방','빈자리 찾기','마감 임박','우리 학교'].map(t=>button(t,()=>{tab=t;draw()}))),q.label,el('small','이 기기에 저장한 계획을 검색합니다.'),body);draw();
}
function groupDetail(g){
 const a=modal(g.title,el('p',g.start+' · 정원 '+g.capacity+'명'),el('p','총 '+won(g.total)+' · '+g.count+'명'),...shares(g.total,g.count).map((v,i)=>el('small',(i+1)+'번째 참여자 '+won(v))));
 function commit(){save();sheet.close();render()}
 if(connected&&g.remote)a.append(button('등록한 방에서 관리',openRooms));
 if(connected&&!g.remote)a.append(button("모집방 등록",()=>publishRoom(g,"class")));
 if(!g.closed&&!g.remote)a.append(button('모집 마감',()=>{g.closed=true;g.enrolled=g.total===0;commit()}));
 if(!g.remote&&!g.enrolled&&g.count>1)a.append(button('인원 변경 후 다시 확인',()=>{g.count--;g.closed=false;commit()}));
 if(g.closed&&!g.enrolled)a.append(el('p','결제 서비스에 연결되지 않아 수강료를 확정하거나 청구하지 않았습니다.'));
 if(!g.remote&&!g.closed&&g.count<g.capacity)a.append(button('참여 예정자 1명 추가',()=>{g.count++;commit()}));
}
function mission(book=''){
 const goal=field('학습 목표',null,'수학 문제 풀이'),days=field('목표 일수',['3','5','7','14','28'],'7'),amount=field('희망 응원금 (원)',null,'10000'),count=field('서로 다른 문항 수',null,'5'),score=field('목표 정답률 (%)',null,'80');
 const books=['수학 일반 연습',...state.saved.map(x=>x.book)],scope=field('수업',books,book||books[0]);
 for(const [f,min,max] of [[amount,0,10000000],[count,1,1000],[score,0,100]]){
  f.input.type='number';f.input.min=min;f.input.max=max;f.input.required=true;
 }
 const unit=field('평가할 연습 범위',['전체','일차함수','좌표 읽기','일차식','직선의 기울기'],'전체');
 const note=el('small','수학 일반 연습의 자동 채점 결과만 집계합니다. 응원금은 별도 승인·선결제가 필요합니다.');
 modal('용돈미션 만들기',goal.label,scope.label,unit.label,days.label,count.label,score.label,amount.label,note).append(button('미션 시작',()=>{
   if(!goal.input.value.trim()||![amount,count,score].every(f=>f.input.reportValidity()))return;
   const m={id:crypto.randomUUID(),title:goal.input.value.trim(),scope:scope.input.value,unit:unit.input.selectedIndex-1,days:+days.input.value,target:+count.input.value,score:+score.input.value,amount:+amount.input.value,start:Date.now(),end:datePlus(+days.input.value-1),dates:[],supporters:[]};
   state.missions.push(m);save();go('용돈미션');
 },'primary'));
}
function missionProgress(m){
 const unique=new Map();
 for(const a of state.attempts)if(a.q.mission===m.id&&a.at>=m.start&&a.date<=m.end)unique.set(a.q.id,a.ok);
 const correct=[...unique.values()].filter(Boolean).length;
 return {n:unique.size,rate:unique.size?Math.floor(100*correct/unique.size):0};
}
function missionsView(){
 if(connected)main.append(button("공동 수강과 응원 요청",openRooms));
 main.append(button('미션 만들기',()=>mission(),'primary'));
 for(const m of state.missions){
   if(!m.id){main.append(block(m.title,el('p',m.dates.length+' / '+m.days+'일 · 이전 기록')));continue}
   const {n,rate}=missionProgress(m);
   const a=block(m.title,el('small',m.scope+' · '+(m.unit>=0?questionFor(m.unit).label:'전체')+' · '+m.end+'까지'),el('p','서로 다른 문항 '+n+' / '+m.target+'개 · 정답률 '+rate+'% / '+m.score+'%'),
   el('small','희망 '+won(m.amount)+' · 선결제 0원 · 지급 0원'),el('p',n>=m.target&&rate>=m.score?'학습 목표 충족 · 지급 확정 전':'남은 문항 '+Math.max(0,m.target-n)+'개 · 정답률 '+Math.max(0,m.score-rate)+'%p 부족'));
   if(dayKey()<=m.end)a.append(button('오늘 문제 풀기',()=>quizView({...questionFor(m.unit>=0?m.unit:n%4,2+(m.unit>=0?n:Math.floor(n/4))),mission:m.id}),'primary'));
   a.append(button('응원 요청 보기',()=>support(m)),button('미션 과외',()=>openLesson(m.scope+' · '+m.title)));
   main.append(a);
 }
}
function support(m){
 const text='서로 다른 수학 문제 '+m.target+'개, 정답률 '+m.score+'%에 도전합니다. '+m.end+'까지 · 희망 응원금 '+won(m.amount);
 const note=el('small','요청 문구만 공유합니다. 승인·선결제·지급은 연결되지 않았습니다.');
 const a=modal('응원 요청 미리보기',el('p',text),note);
 if(connected)a.append(button(m.remote?"등록된 요청 확인":"응원 요청 등록",m.remote?openRooms:()=>publishRoom(m,"mission")));
 a.append(button('문구 복사',async()=>{try{await navigator.clipboard.writeText(text);note.textContent='복사했습니다.'}catch{note.textContent='미리보기 문구를 직접 선택해 주세요.'}}));
 if(navigator.share)a.append(button('카카오톡·문자 공유',async()=>{try{await navigator.share({text})}catch{note.textContent='전송되지 않았습니다.'}}));
}
function vault(){
 modal('보관함',button('모집방 '+state.groups.length+'개',()=>go('함께')),button('학습 미션 '+state.missions.length+'개',()=>go('용돈미션')),button('내 수업 '+state.saved.length+'개',()=>go('내 수업')),button('대화와 오답',historyList));
}
