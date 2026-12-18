'use strict';
// A static Pages build keeps the private planner. A same-origin service enables group membership.
const endpoint=new URL('community',location.href);
let connected=false;
async function requestRoom(op,room,extra={}){
 const key='ssam-v5:device';let device=localStorage.getItem(key);
 if(!device){device=crypto.randomUUID();localStorage.setItem(key,device)}
 const response=await fetch(endpoint,{method:'POST',headers:{'Content-Type':'application/json','X-SSAM-Device':device},body:JSON.stringify({op,id:room?.id,revision:room?.revision,...extra})});
 const data=await response.json();
 if(!response.ok)throw Error(data.error||'처리하지 못했습니다.');
 return data;
}
function connect(){
 fetch(endpoint,{cache:'no-store'}).then(r=>r.ok?r.json():{}).then(info=>{
  if(info.service!=='ssam-v5')return;
  connected=true;
  const params=new URLSearchParams(location.hash.slice(1));
  const id=params.get('room'),invite=params.get('invite');
  if(id&&invite){
    history.replaceState(null,'',location.pathname);
    requestRoom('view',{id},{invite}).then(r=>detailRoom(r,invite)).catch(showError);
  }
 }).catch(()=>{});
}
function showError(e){modal('연결을 확인하세요',el('p',e.message)).append(button('새로 고침',openRooms))}
async function openRooms(){
 try{
  const rooms=await requestRoom('list'),body=el('div');
  const query=field('학년, 교재, 시작일로 모집방 검색',null,''),list=el('div');
  const only=field('빈자리만 보기',null,'');only.input.type='checkbox';
  function draw(){
    list.replaceChildren();
    for(const r of rooms){
      if(only.input.checked&&(r.phase!=='open'||r.count>=r.capacity||r.expired||r.kind!=='class'))continue;
      if(!clean(r.grade+r.title+r.deadline).includes(clean(query.input.value)))continue;
      list.append(block(r.title,el('small',r.grade+' · '+r.deadline+' · '+r.count+' / '+r.capacity),button('조건 확인',()=>detailRoom(r))));
    }
    if(rooms.length&&!list.children.length)list.append(el('p','조건에 맞는 모집방이 없습니다.'));
  }
  query.input.oninput=only.input.onchange=draw;draw();body.append(query.label,only.label,list);
  if(!rooms.length)body.append(el('p','등록한 모집방이나 응원 요청이 없습니다.'));
  modal('공동 수강과 응원 요청',body);
 }catch(e){showError(e)}
}
function publishRoom(item,kind){
 const mission=kind==='mission';
 const title=mission?'수학 '+item.target+'문항 · 정답률 '+item.score+'%':item.title;
 const body={title,kind,grade:state.grade,amount:mission?item.amount:item.total,capacity:mission?20:item.capacity,deadline:mission?item.end:item.start,public:!mission&&item.mode==='공개 모집'};
 if(mission)Object.assign(body,{target:item.target,score:item.score});
 const send=button('등록 확인',async()=>{
   send.disabled=true;
   try{const r=await requestRoom('create',null,body);item.remote=r.id;save();detailRoom(r)}
   catch(e){showError(e)}
 });
 modal('공유할 조건 확인',el('p',title),el('p',body.grade+' · '+body.deadline+' · '+won(body.amount)),
 el('small',(body.public?'공개 모집':'링크를 받은 사람만 참여')+' · 실제 참여자는 새로 모집합니다. 기기의 연습 기록은 공유하지 않습니다. 기기 저장소를 지우면 관리 권한을 잃습니다.' )).append(send);
}
function detailRoom(r,invite){
 const box=el('div');
 box.append(el('p',r.grade+' · '+r.deadline+'까지'),el('p',r.count+'명 / 정원 '+r.capacity),el('small','승인과 선결제는 구분됩니다. 결제 서비스 연결 전에는 청구·지급할 수 없습니다.'));
 const act=modal(r.title,box);
 function action(label,op,extra=()=>({})){
   return button(label,async ev=>{
     ev.currentTarget.disabled=true;
     try{detailRoom(await requestRoom(op,r,{invite,...extra()}),invite)}catch(e){showError(e)}
   });
 }
 act.append(action('새로 고침','view'));
 const open=r.phase==='open'&&!r.expired;
 if(r.phase==='cancelled'){box.append(el('p','취소된 요청입니다.'));return}
 if(r.kind==='class'){
   box.append(el('p','총 수강료 '+won(r.amount)),el('p','현재 '+r.current.map(won).join(' · ')));
   if(open&&r.count<r.capacity&&!r.member){box.append(el('p','참여 후 내 예상액 '+won(r.after)));act.append(action('참여 신청','join'))}
   if(open&&r.count===r.capacity)box.append(el('p','정원이 찼습니다. 다른 반을 확인하세요.'),button('모집 목록',openRooms));
   if(r.owner&&r.phase==='open')act.append(action('모집 마감','close'));
   if(r.member&&r.phase==='confirm'&&!r.agreed)act.append(action(won(r.mine)+' 부담 동의','confirm'));
   if(r.phase==='confirm')box.append(el('p',r.agreedCount+'명 동의 · 인원 변경 시 재확인'));
   if(r.phase==='awaiting_payment')box.append(el('p','전원 동의 · 결제 대기'));
   if(r.phase==='registered'&&r.member)act.append(button('내 수업에 등록',()=>{
     let local=state.groups.find(g=>g.remote===r.id);
     if(!local){local={remote:r.id,title:r.title,description:'무료 수강'};state.groups.push(local)}
     Object.assign(local,{enrolled:true,closed:true,start:r.deadline,count:r.count,step:local.step||0});
     save();go('내 수업');
   }));
 }else{
   box.append(el('p','희망 '+won(r.amount)+' · 제안 '+won(r.proposed)+' · 동의 '+won(r.accepted)),el('p','선결제 '+won(r.prepaid)+' · 지급 '+won(r.paid)));
   if(r.review){
     box.append(el('p','검토 요청 · '+r.review.date+' · '+r.review.count+'문항 · 정답률 '+r.review.rate+'%'),el('small','기기 집계로 제출한 기록입니다. 지급이 확정되지 않았습니다.'));
   }else if(r.owner&&r.accepted){
     const m=state.missions.find(x=>x.remote===r.id);
     if(m){
       const stats=missionProgress(m);
       box.append(el('small','검토를 요청하면 응원자에게 문항 수와 정답률만 공유합니다. 대화와 답안은 전송하지 않습니다.'));
       act.append(action('학습 결과 검토 요청','review',()=>({count:stats.n,rate:stats.rate})));
     }
   }
   if(open&&!r.owner&&!r.member){
     const amount=field('응원 제안액',null,String(r.amount));amount.input.type='number';box.append(amount.label);
     act.append(action('응원 제안','offer',()=>({amount:+amount.input.value})));
   }
   for(const o of r.offers||[])box.append(o.accepted?el('p',won(o.amount)+' 동의 완료'):action(won(o.amount)+' 제안 수락','approve',()=>({offer:o.id})));
 }
 if(r.owner&&open){
   const link=new URL(location.pathname,location.origin);link.hash=new URLSearchParams({room:r.id,invite:r.invite});
   act.append(button('초대 링크 복사',async()=>{try{await navigator.clipboard.writeText(link.href);box.append(el('p','복사했습니다.'))}catch{box.append(el('p',link.href))}}));
   if(navigator.share)act.append(button('카카오톡·문자 공유',()=>navigator.share({text:r.title,url:link.href}).catch(()=>{})));
 }
 if(r.phase!=='registered'&&(r.member||r.owner))act.append(action(r.owner?'모집 취소':'참여 철회',r.owner?'cancel':'leave'));
}
