const $=s=>document.querySelector(s), screenEl=$('main'), dlg=$('dialog')
const paths={
 home:'M3 10 12 2l9 8v11h-6v-8H9v8H3Z',
 book:'M2 4Q7 2 12 5Q17 2 22 4V20Q17 18 12 21Q7 18 2 20ZM12 5v16',
 people:'M12 13a5 5 0 1 0-5 0M2 21a7.5 7.5 0 0 1 15 0M16 3q7 4 2 10q4 2 4 8',
 wallet:'M20 8V4H5a2 2 0 0 0 0 4h16v13H5a2 2 0 0 1-2-2V6m19 7h-6v4h6z',
 help:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M9 9a3 3 0 1 1 4 3q-1 .5-1 2M12 17v.3',
 search:'M18 10.5a7.5 7.5 0 1 1-15 0 7.5 7.5 0 1 1 15 0M16 16l5 5',
 close:'M6 6l12 12M6 18 18 6',plus:'M5 12h14M12 5v14',chev:'M9 6l6 6-6 6',ok:'M5 12l5 5 9-10',
 key:'M14 11h.1M10 14a6 6 0 1 1 4 2l-2 2H9v3H3v-3l6-6',
 chart:'M3 11l6-5 5 2 7-6m-5 0h5v5M4 19v2m7-6v6m8-10v10',history:'M3 5v5h5M3 10a9 9 0 1 1 .8 6M12 7v6l3 2'
}
const face=`<path fill="#5749ab" d="M9 35Q5 9 27 13Q38 17 46 12Q70 1 71 29Q71 38 78 45Q89 66 63 69Q55 69 49 80Q40 92 29 78Q24 69 14 69Q-6 65 4 48Z"/><circle cx="68" cy="17" r="7.5" fill="#b9e962"/><g fill="#e1f8c4"><rect x="27" y="37" width="5" height="10" rx="3"/><rect x="49" y="37" width="5" height="10" rx="3"/></g><path d="M35 52q5 6 11 0" stroke="#e1f8c4" stroke-width="2.8" fill="none" stroke-linecap="round"/>`
function icon(n){return n==='face'?`<svg aria-hidden="true" class="face" viewBox="0 4 82 84">${face}</svg>`:`<svg aria-hidden="true" class="${n}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${n==='ok'?3:1.8}" stroke-linecap="round" stroke-linejoin="round"><path d="${paths[n]}"/></svg>`}
function art(mission){return `<svg aria-hidden="true" class="art" viewBox="0 0 164 127">
<path opacity="${mission?0:1}" fill="${mission?'#ddd7ff':'#d1f0ba'}" d="M22 127Q-14 65 30 28T164 6V127Z"/>
<g transform="translate(${mission?'42 12':'20 13'}) rotate(-7 40 40)">${face}</g>
<path fill="none" stroke="#fbd046" stroke-width="5" d="M52 17l-5-8m15 4L61 2m10 13 5-9"/>
${mission?`<g transform="rotate(7 90 89)"><rect x="40" y="73" width="92" height="48" rx="10" fill="#8472ec"/><path d="M44 83h83" stroke="#c6bfff" stroke-width="3"/><rect x="105" y="89" width="31" height="20" rx="6" fill="#4839a9"/><circle cx="115" cy="99" r="3" fill="#ffe678"/></g>
<g fill="#ffcd4b" stroke="#fff0a9" stroke-width="3"><circle cx="37" cy="93" r="19"/><circle cx="137" cy="42" r="14"/></g>
<path d="M26 88l6 13 5-14 5 14 5-13m-22 5h24m81-55 4 9 3-10 3 10 4-9m-15 4h16" stroke="#ad6100" stroke-width="2.5" stroke-linejoin="round" fill="none"/>
<path d="M24 38l3 9 9 3-9 3-3 10-3-10-9-3 9-3Z" fill="#fff"/>`:
`<g transform="translate(93 34) scale(.79)">${face}</g><path d="M119 34Q96 9 117 14Q129 10 127 22Z" fill="#df7364"/><path fill="#64a2ba" d="M47 85q-2-8 7-8h70q8 0 6 8l-6 38H54Z"/><circle cx="89" cy="100" r="6" fill="#d1f5b1"/>`}
<g fill="#7261bf"><ellipse cx="${mission?58:49}" cy="93" rx="10" ry="7" transform="rotate(35 ${mission?58:49} 93)"/><ellipse cx="127" cy="86" rx="10" ry="7" transform="rotate(-35 127 86)"/></g></svg>`}
const courses=SSAMLearning.courses()
const days=[...'월화수목금토일'], won=n=>n.toLocaleString('ko-KR')+'원'
const capacity=r=>Math.max(2,Math.min(5,r?.capacity||5))
const split=(total,count,index=0)=>Math.floor(total/count)+(index<total%count?1:0)
const legacySchoolIds={'등촌고':'s01'}
let state={rooms:[]}
try{state=JSON.parse(localStorage.getItem('ssam-week-2'))||state}catch{}
function save(){try{localStorage.setItem('ssam-week-2',JSON.stringify(state))}catch{}}
let mission=location.hash!=='#together',tab=0,filter='전체',sort=0,query='',timer,draft
function toast(msg){clearTimeout(timer);$('#toast').textContent=msg;timer=setTimeout(()=>$('#toast').textContent='',2600)}
const esc=v=>String(v).replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';')
const button=(label,act,cl='btn')=>`<button class="${cl}" data-a="${act}">${label}</button>`
const ib=(a,label)=>`<button class="icon" aria-label="${label}" data-a="${a}">${icon(a)}</button>`
const line=(k,v)=>`<div class="detail"><span>${k}</span><strong>${v}</strong></div>`
const title=(k,v='')=>`<div class="title"><h2>${k}</h2>${v}</div>`
const seg=(items,val,a)=>'<div class="seg">'+items.map((s,i)=>button(s,a+':'+i,val===i?'active':'')).join('')+'</div>'
function sheet(head,body,label='',action='close'){
 dlg.innerHTML=`<div class="row dhead"><h2 id="dlgtitle">${head}</h2>${ib('close','닫기')}</div><div class="body">${body}</div>${label?'<div class="bottom">'+button(label,action)+'</div>':''}`
 if(!dlg.open)dlg.showModal();dlg.scrollTop=0
}
function thumb(i){return i===1?'<span class="thumb english">Aa</span>':`<span class="thumb ${i===2?'book':''}">${icon(i===2?'book':i===5?'face':'chart')}</span>`}
function course(i,label=courses[i][2],sub='',after=''){
 const c=courses[i];return `<div class="start">${thumb(i)}<div class="grow"><small>${sub||c[0]+' · '+c[1]+' 쌤 · '+c[5]}</small><h3>${label}</h3></div>${after}</div>`
}
// Use the same icon geometry and mascot as the SSAM main bottom bar.
const mainNavPaths={home:'M2 11 12 2l10 9M5 10v11h14V10',bag:'M3 7h18v14H3zM8 7V3h8v4',group:'M2 6a4 4 0 1 0 8 0 4 4 0 0 0-8 0M14 6a4 4 0 1 0 8 0 4 4 0 0 0-8 0M2 18a4 4 0 1 0 8 0 4 4 0 0 0-8 0M14 18a4 4 0 1 0 8 0 4 4 0 0 0-8 0',coin:'M2 12a10 10 0 1 0 20 0 10 10 0 0 0-20 0M6 8l3 9 3-8 3 8 3-9M6 12h12'}
const mainNavFace=`<svg aria-hidden="true" class="fallback" viewBox="0 0 60 60" style="stroke:none"><path fill="#5049a6" d="M9 21Q5 1 24 8Q49 -1 49 17Q67 37 46 42Q29 65 19 45Q-5 42 9 21"/><circle fill="#b6e95e" cx="46" cy="10" r="5"/><path stroke="white" stroke-width="3" d="M22 23v5m14-5v5m-11 6q4 5 9 0"/></svg><canvas aria-hidden="true" width="300" height="200"></canvas>`
let navMascot
function mainNavIcon(n){
 return n==='tutor'?mainNavFace:`<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="${mainNavPaths[n]}"/></svg>`
}
function animateNavMascot(){
 if(!window.rive||!window.matchMedia||matchMedia('(prefers-reduced-motion: reduce)').matches)return
 const canvas=$('#nav canvas'), fallback=$('#nav .fallback')
 if(!canvas||!fallback)return
 try{
  rive.RuntimeLoader.setWasmUrl('../../ssam-assets/rive.wasm')
  navMascot=new rive.Rive({src:'../../ssam-assets/ssam-v5.riv',canvas,autoplay:true,stateMachines:'SSAM Reaction',onLoad:()=>{fallback.style.display='none'}})
 }catch{} // Main fallback remains visible when animation cannot load.
}
function drawNav(m){
 mission=m
 if(navMascot){navMascot.cleanup();navMascot=null}
 $('#nav').hidden=false;$('#nav').innerHTML=['홈','나의 수업','1:1 쌤','함께','용돈미션'].map((s,i)=>button(mainNavIcon(['home','bag','tutor','group','coin'][i])+s,'nav:'+i,i===(mission?4:3)?'active':'')).join('')
 const routes=['home','my-class','tutor','together','missions']
 $('#nav').querySelectorAll('button').forEach((el,i)=>{el.dataset.nav=routes[i]})
 $('#nav .active').setAttribute('aria-current','page')
 animateNavMascot()
}
const actions=()=>'<div class="pair mt">'+button(icon('plus')+'공부방 만들기','create')+button(icon('key')+'초대 코드 입력','code','btn light')+'</div>'
function room(i,r=null){
 let c=courses[i], n=r?r.n:c[3], amount=r?.total??c[4],cap=capacity(r)
 return button(course(i,c[2],'',icon('chev'))+
 '<div class="row"><div class="start"><span class="bars">'+Array.from({length:cap},(_,j)=>'<i class="'+(j<n?'on':'')+'"></i>').join('')+'</span><small>'+n+'/'+cap+'명</small></div><div><small>'+cap+'명일 때　</small><span class="price">'+(amount?won(split(amount,cap)):'확인 전')+'</span></div></div>'+
 '<div class="row"><small><span class="badge '+(n===cap-1?'warm':'')+'">'+(n===cap?'모집 완료':(cap-n)+'자리 남음')+'</span>　'+(r?r.mode:i===0?'내일 마감':(i+1)+'일 뒤 마감')+'</small><small>혼자 '+(amount?won(amount):'수강료 미정')+'</small></div>',r?'inside:'+i:'join:'+i,'course')
}
function together(){
 if(tab)return (!state.rooms.length?'<div class="empty"><span class="thumb">'+icon('people')+'</span><h2>아직 참여한 공부방이 없어요</h2><p class="sub">듣고 싶은 강좌를 골라 친구와 수강료를 나눠 보세요.</p>'+button('모집 중인 공부방 찾기','tab:0')+'</div>':title('내 공부방')+state.rooms.map(r=>room(r.i,r)).join(''))+actions()
 const list=courses.slice(0,6).map((_,i)=>i).filter(i=>!state.rooms.some(r=>r.i===i)&&(!query||courses[i].join(' ').includes(query))&&(filter==='전체'||filter==='한 자리 남음'&&courses[i][3]===4||filter==='우리 학교'&&!!schoolProfile&&legacySchoolIds[courses[i][5]]===schoolProfile.schoolId||filter===courses[i][6]))
 if(sort)list.sort((a,b)=>sort===1?courses[a][4]-courses[b][4]:courses[b][3]-courses[a][3])
 return button(art(false)+'<h2>수강료는 <span class="green">함께</span> 나누고<br>AI 과외는 <span class="green">1:1로</span></h2><small>5명 모이면 수강료가 1/5</small>','help','banner')+actions()+
 title('모집 중인 공부방','<select aria-label="공부방 정렬" id="sort">'+['마감순','낮은 가격순','참여 많은 순'].map((v,i)=>'<option '+(i===sort?'selected':'')+'>'+v+'</option>').join('')+'</select>')+
 '<div class="pills">'+['전체','한 자리 남음','우리 학교','교재별'].map((t,i)=>button(i===3?(['전체','한 자리 남음','우리 학교'].includes(filter)?'교재별':filter)+' ﹀':t,'filter:'+i,filter===t||i===3&&!['전체','한 자리 남음','우리 학교'].includes(filter)?'active':'')).join('')+'</div>'+
 (query?button(esc(query)+' 검색 해제','clear','link mt'):'')+(list.map(i=>room(i)).join('')||'<p class="empty sub">조건에 맞는 모집 중인 공부방이 없어요.</p>')
}
const schoolProfile=SSAMLearning.read('ssam-home-profile-v2',null)
let requestedRoom=new URLSearchParams(location.search).get('join')
function showTogether(reset=true){
 drawNav(false);dlg.close();save()
 screenEl.innerHTML='<header><h1>함께</h1><small>'+esc(schoolProfile?schoolProfile.school+' '+schoolProfile.grade+'학년':'공동 수강')+'</small><div class="right"></div>'+ib('search','공부방 검색')+ib('help','공동 수강 안내')+'</header><div class="tabs">'+['방 찾기','내 공부방'].map((s,i)=>button(s,'tab:'+i,i===tab?'active':'')).join('')+'</div><div class="content">'+together()+'<footer>이 기기에서만 저장돼요. 실제 결제는 없어요. '+button('공부방 초기화','reset','muted')+'</footer></div>'
 if(reset)screenEl.scrollTop=0
 if(requestedRoom!==null){
  const i=Number(requestedRoom)
  requestedRoom=null
  history.replaceState(null,'',location.pathname+'#together')
  if(!Number.isInteger(i)||!courses[i])return
  if(state.rooms.some(r=>r.i===i))return inside(i)
  draft={i,n:1,private:0,length:1}
  setup()
 }
}
function setup(){
 draft.total=Number.isInteger(draft.total)?draft.total:courses[draft.i][4];draft.capacity=capacity(draft)
 sheet('모집 방식 정하기',course(draft.i)+'<label>총 수강료<input id="room-total" type="number" min="0" max="10000000" step="1" value="'+draft.total+'"></label><label>모집 정원<select id="room-capacity">'+[2,3,4,5].map(n=>'<option value="'+n+'" '+(draft.capacity===n?'selected':'')+'>'+n+'명</option>').join('')+'</select></label><h3 class="space">참여 방법</h3>'+seg(['공개 모집','초대 전용'],draft.private,'mode')+'<p class="sub">'+(draft.private?'초대 코드로만 참여할 수 있어요.':'방 찾기에 표시돼요. 초대 코드로도 참여할 수 있어요.')+'</p><h3 class="space">모집 기간</h3>'+seg(['1일','3일','7일'],draft.length,'period')+line('방장인 나 포함',draft.n+'/'+draft.capacity+'명'),'내 수강료 확인','preview')
}
function preview(){
 const amt=draft.total??courses[draft.i][4],cap=capacity(draft),now=split(amt,draft.n),full=split(amt,cap)
 if(!amt)return sheet('공부방 만들기',course(draft.i)+'<p class="sub mt">수강료가 등록되지 않은 수업이에요. 결제 없이 공부방만 만들어요.</p>','공부방 만들기','joinok')
 sheet('내 수강료 확인',course(draft.i)+'<div class="task space">'+line('전체 수강료',won(amt))+line('나를 포함한 인원',draft.n+'/'+cap+'명')+line('현재 인원으로 마감하면',won(now))+line(cap+'명이 모이면',won(full))+line('최대 추가 부담',won(now-full))+'</div><p class="sub mt">1원 단위 차이는 신청 순서대로 배분해 합계를 보존해요. 모집 마감 후 최종 금액에 다시 동의해야 하며 실제 결제는 없어요.</p>',draft.n===1?'공부방 만들기':'참여하기','joinok')
}
function inside(i){
 let r=state.rooms.find(r=>r.i===i)
 if(!r)return
 sheet('내 공부방',course(i)+line('참여 인원',r.n+'/'+capacity(r)+'명')+line('전체 수강료',won(r.total??courses[i][4]))+line('모집 방식',r.mode)+line('공동 목표','오늘의 과목별 학습 마치기')+(r.n===capacity(r)?line('최종 개인 부담액',won(split(r.total??courses[i][4],r.n)))+(r.finalConsent?'<p class="sub mt">최종 금액에 동의했어요. 결제 서비스는 연결되지 않아 결제 대기 상태입니다.</p>':button('최종 금액에 동의','consent:'+i,'btn light')):'')+button('친구 초대','invite:'+i,'btn light')+'<h3 class="space">공부방 대화</h3><p class="hint">오늘은 개념부터 같이 정리해요.</p>'+r.msg.map(s=>'<p class="mt message">나 · '+esc(s)+'</p>').join('')+'<input id="msg" maxlength="150" placeholder="연습 메시지 입력" aria-label="연습 메시지">'+button('대화 남기기','chat:'+i,'btn gray')+'<p class="sub mt">대화는 이 기기에만 남아요.</p>','나의 수업에서 이어가기','private:'+i)
}
document.addEventListener('change',e=>{
 if(e.target.id==='sort'){sort=e.target.selectedIndex;showTogether(false)}
 if(e.target.id==='room-capacity'&&draft){const n=+e.target.value;draft.capacity=n>=Math.max(2,draft.n)&&n<=5?n:capacity(draft);setup()}
})
document.addEventListener('input',e=>{if(e.target.id==='room-total'&&draft){const n=Number(e.target.value);if(Number.isInteger(n)&&n>=0&&n<=10000000)draft.total=n}})
document.addEventListener('click',e=>{
 let el=e.target.closest('[data-a]');if(!el)return
 const [a,x]=el.dataset.a.split(':'),n=+x
 switch(a){
 case 'nav':
  // Only the bottom bar leaves the weekly app. Lesson actions keep their task context.
  if(n<3)return location.assign(['../?browse=1#home','../?browse=1#learning','../../../intelligent-ui/?ssam=1'][n])
  return weeklyApp.navigate(n)
 case 'help':return mission?weeklyApp.help():sheet('공동 수강 안내',artBanner()+'<p class="space">강좌 수강료를 마감 인원으로 나눠요. 수업은 AI 쌤과 각자 진행하고, 일정과 대화는 공부방에서 공유해요.</p>','확인')
 case 'close':return dlg.close()
 case 'tab':tab=n;return showTogether()
 case 'filter':if(n===3)return sheet('교재별 보기',['기출문제집','수능특강','교과서'].map((v,i)=>button(v,'book:'+i,'choice')).join(''))
 filter=['전체','한 자리 남음','우리 학교'][n];return showTogether(false)
 case 'book':filter=['기출문제집','수능특강','교과서'][n];return showTogether(false)
 case 'search':return sheet('공부방 검색','<input id="query" placeholder="과목, 쌤, 강좌명" aria-label="검색어" value="'+esc(query)+'">','검색','searchok')
 case 'searchok':query=$('#query').value.trim();tab=0;filter='전체';return showTogether()
 case 'clear':query='';return showTogether(false)
 case 'code':return sheet('초대 코드 입력','<label>친구가 보낸 코드를 입력해 주세요<input id="entry" placeholder="초대 코드"></label><div class="task mt">체험용 초대장 · SSAM25<br>'+button('예시 코드 넣기','fill','link')+'<p class="sub">바다님의 삼각함수 스터디</p></div><p class="error mt" id="err" role="alert"></p>','초대장 확인','redeem')
 case 'fill':$('#entry').value='SSAM25';return
 case 'redeem':{
 let code=$('#entry').value.trim().toUpperCase(),r=state.rooms.find(r=>r.code===code)
 if(r)return inside(r.i)
 if(code!=='SSAM25'){$('#err').textContent='초대 코드를 확인해 주세요.';return}
 if(state.rooms.some(r=>r.i===3))return inside(3)
 draft={i:3,n:4,mode:'초대 전용',code};return preview()}
 case 'create':return sheet('공부방 만들기','<h3>어떤 강좌를 함께 들을까요?</h3>'+courses.map((c,i)=>i<6||SSAMLearning.linked()[i-6]?.enrolled?button(course(i),'choose:'+i,'choice'):'').join(''))
 case 'choose':if(state.rooms.some(r=>r.i===n))return inside(n)
 draft={i:n,n:1,private:0,length:1};return setup()
 case 'period':draft.length=n;return setup()
 case 'mode':draft.private=n;return setup()
 case 'preview':draft.mode=(draft.private?'초대 전용':'공개 모집')+' · '+[1,3,7][draft.length]+'일';return preview()
 case 'join':draft={i:n,n:courses[n][3]+1,mode:'공개 모집'};return preview()
 case 'joinok':if(state.rooms.some(r=>r.i===draft.i))return inside(draft.i);state.rooms.push({code:'SSAM'+(31+draft.i),...draft,finalConsent:false,paymentStatus:'not_connected',schoolId:schoolProfile?.schoolId||'',msg:[]});tab=1;showTogether();return inside(draft.i)
 case 'consent':{const room=state.rooms.find(r=>r.i===n);if(room&&room.n===capacity(room)){room.finalConsent=true;room.paymentStatus='payment_pending';save()}return inside(n)}
 case 'inside':return inside(n)
 case 'chat':{let v=$('#msg').value.trim();if(v)state.rooms.find(r=>r.i===n).msg.push(v);save();return inside(n)}
 case 'invite':return sheet('친구 초대','<p>체험용 코드</p><h2 class="task mt">'+state.rooms.find(r=>r.i===n).code+'</h2><p class="sub mt">이 기기에서만 사용할 수 있어요.</p>','공부방으로','inside:'+n)
 case 'private':dlg.close();return weeklyApp.course(n)
 case 'reset':return sheet('공부방 초기화','이 기기에서 만든 공부방과 대화만 초기화해요.','초기화','resetok')
 case 'resetok':state.rooms=[];tab=sort=0;query='';filter='전체';return showTogether()
 }
})
function artBanner(){return '<div class="banner">'+art(false)+'<h2>수강료는 함께 나누고<br>AI 과외는 1:1로</h2></div>'}

