'use strict'
function SSAIHome({state,go,save,render,route,show,close,toast,E,B,icon,buddy,desk,openTutor,$}){
 const D=Discovery,M=Switchboard,R=D.recipes,C=SSAIChat
 const hub=()=>state().hub??={tickets:[],recent:[],pinned:[],contacts:[]}
 const entries=()=>D.index(state()),entry=id=>entries().find(x=>x.id===id)
 const ticket=id=>hub().tickets.find(t=>t.id===id)
 const names=['한국어','English','Tiếng Việt'],codes=['ko','en','vi'],locales=['ko-KR','en-US','vi-VN']
 let lang=0,jobFilter='전체',speech=null
 const t=(...v)=>v[lang]||v[0]
 const glyph=(id,n=22)=>'<i aria-hidden="true" data-lucide="'+id+'" width="'+n+'" height="'+n+'"></i>'
 const paint=()=>{if(window.lucide?.createIcons)window.lucide.createIcons({attrs:{'aria-hidden':'true'}})}
 const mark='<span class="glyph" aria-hidden="true"><i></i><i></i><i></i><i></i></span>',brand='<span class="brand">'+mark+'SSAI</span>'
 const say=v=>toast(v),closeText=()=>t('닫기','Close','Đóng')
 const tiny=(action,ico,label,extra='',k='')=>'<button class="tiny '+k+'" type="button" data-action="'+action+'" aria-label="'+E(label)+'">'+glyph(ico,22)+extra+'</button>'
 const historyText=()=>t('이전 대화','Recent chats','Trò chuyện gần đây')
 function content(){return {
 route:[t('인천공항에서 숙소까지 가는 길 알려줘.','Show me how to get from Incheon Airport to my hotel.','Chỉ đường từ sân bay Incheon về chỗ ở cho tôi.'),t('숙소 이름이나 주소를 알려주세요. 예약 화면을 사진으로 보여 주셔도 돼요.','What’s your hotel’s name or address? You can also send a picture of the booking.','Bạn cho tôi biết tên hoặc địa chỉ chỗ ở nhé. Bạn cũng có thể gửi ảnh đặt phòng.'),['photo','place']],
 ride:[t('인천공항에서 숙소까지 택시 불러줘.','Get me a taxi from Incheon Airport to my hotel.','Gọi taxi từ sân bay Incheon về chỗ ở cho tôi.'),t('어느 숙소로 갈까요? 숙소 이름이나 예약 화면을 보여 주세요. 택시를 부르기 전에 승차 위치와 요금을 함께 확인할게요.','Which hotel are you going to? Share its name or your booking. We’ll check the pickup spot and fare before booking.','Bạn đến khách sạn nào? Hãy cho tôi biết tên hoặc gửi ảnh đặt phòng. Chúng ta sẽ kiểm tra điểm đón và giá trước khi gọi xe.'),['photo','place']],
 home:[t('집에 가고 싶어.','I want to go home.','Tôi muốn về nhà.'),t('지금 어디에 계세요? 가까운 역이나 정류장 이름만 알려주셔도 돼요.','Where are you now? A nearby building or bus stop is enough.','Bạn đang ở đâu? Bạn chỉ cần nói tên tòa nhà hoặc trạm xe gần nhất.'),['station','speak']],
 night:[t('숙소에서 먹을 야식 배달 알아봐 줘.','Help me find a late-night meal for delivery to my hotel.','Tìm món ăn khuya giao đến chỗ tôi ở.'),t('어떤 음식이 드시고 싶으세요? 다른 메뉴를 직접 말씀하셔도 돼요.','What would you like to eat? You can also name another dish.','Bạn muốn ăn gì? Bạn cũng có thể nói tên món khác.'),['fried','pizza','rice']],
 translate:[t('내가 직접 통화할게. 서로 말하는 내용을 통역해 줘.','I’ll do the talking. Interpret both sides of the call.','Tôi sẽ nói trực tiếp. Hãy phiên dịch hai chiều giúp tôi.'),t('어떤 언어와 한국어 사이에서 통역할까요?','Which language should I interpret to and from Korean?','Bạn muốn phiên dịch giữa tiếng Hàn và ngôn ngữ nào?'),['en','vi','zh']],
 proxy:[t('나 대신 전화해서 물어봐 줘.','Make a call and ask for me.','Gọi điện hỏi giúp tôi.'),t('어디에 어떤 내용을 물어볼까요? 발신 전에 통화할 곳과 내용을 보여드릴게요.','Who should I call, and what would you like to ask? I’ll show the details before dialing.','Bạn muốn gọi cho ai và hỏi gì? Tôi sẽ hiển thị thông tin trước khi gọi.'),['room','hospital']],
 market:[t('이 메뉴판을 내 언어로 읽어줘.','Read this menu in my language.','Đọc thực đơn này bằng ngôn ngữ của tôi.'),t('메뉴판 사진을 보여 주세요. 메뉴와 가격을 같이 읽을 수 있게 정리할게요.','Send a photo of the menu. I’ll pair each dish with its price.','Hãy gửi ảnh thực đơn. Tôi sẽ ghép từng món với giá tiền.'),['photo']],
 bus:[t('집 가는 막차가 남았는지 알아봐 줘.','Check if I can still catch the last bus home.','Kiểm tra xem tôi còn kịp chuyến xe cuối về nhà không.'),t('지금 계신 곳과 집 근처 정류장은 어디인가요?','Where are you now and which stop is near home?','Bạn đang ở đâu và trạm nào gần nhà bạn?'),['station','speak']],
 trip:[t('오늘 저녁에 산책할 곳 찾아줘.','Find a place for an evening walk.','Tìm chỗ đi dạo tối nay.'),t('어느 동네에서 출발할까요?','Which neighborhood are you starting from?','Bạn sẽ xuất phát từ khu nào?'),['place']],
 apps:[t('한국 생활에 필요한 앱을 준비해 줘.','Help me set up the apps I need in Korea.','Giúp tôi chuẩn bị ứng dụng cần thiết ở Hàn Quốc.'),t('어떤 일부터 할까요? 필요한 앱만 골라서 준비해 볼게요.','What would you like to do first? We’ll start with just the apps you need.','Bạn muốn làm gì trước? Tôi sẽ chọn các ứng dụng cần thiết.'),['moves','language','orders']]
 }}
 function options(){return {
 photo:t('사진 첨부','Add photo','Gửi ảnh'),place:t('명동역 근처','Near Myeongdong Station','Gần ga Myeongdong'),station:t('서울역 앞','Seoul Station','Ga Seoul'),speak:t('말로 알려주기','Speak','Nói'),fried:t('치킨','Fried chicken','Gà rán'),pizza:t('피자','Pizza','Pizza'),rice:t('김밥','Gimbap','Kimbap'),en:'English',vi:'Tiếng Việt',zh:'中文',room:t('숙소에 체크인 문의','Ask about check-in','Hỏi giờ nhận phòng'),hospital:t('병원 예약 문의','Ask about an appointment','Hỏi lịch khám'),
 moves:t('대중교통','Transit','Đi lại'),language:t('번역과 통역','Translation','Dịch thuật'),orders:t('배달 주문','Delivery','Giao hàng'),one:t('제1터미널','Terminal 1','Nhà ga 1'),two:t('제2터미널','Terminal 2','Nhà ga 2'),more:t('다른 일 시작','New request','Yêu cầu khác')
 }}
 function header(){return '<header>'+brand+'<div class="right">'+tiny('lang','globe-2',names[lang],names[lang])+tiny('hear','volume-2',t('화면 읽어 주기','Read aloud','Đọc màn hình'))+tiny('history','history',historyText())+'</div></header>'}
 function composer(){let p=t('무엇을 해 드릴까요?','How can I help?','Tôi có thể giúp gì?');return '<div class="query"><form class="compose" id="find">'+tiny('photo','camera',options().photo,'','photoBtn')+'<input id="direct" name="q" maxlength="300" autocomplete="off" enterkeyhint="send" aria-label="'+p+'" placeholder="'+p+'"><button type="submit" class="orb" aria-label="'+options().speak+'">'+glyph('audio-lines',25)+'</button></form></div>'}
 const img=(id,pos)=>'<img draggable="false" alt="" class="cover" src="media/'+id+'.jpg" '+(pos?'style="object-position:'+pos+'"':'')+'>'
 function tile(id,photo,txt,ico,pos){return '<button class="tile '+id+'" data-go="'+id+'" aria-label="'+content()[id][0]+'">'+img(photo,pos)+'<span class="bubbleMark">'+glyph(ico,19)+'</span><b>'+txt+'</b></button>'}
 const sceneAction=(id,i,label,second=false)=>'<button class="action '+(second?'secondary':'')+'" data-go="'+id+'" aria-label="'+content()[id][0]+'">'+glyph(i,20)+label+'</button>'
 function hero(id,src,photo,eyebrow,ico,title,actions){return '<article class="hero '+id+'">'+img(photo)+'<button class="head" data-go="'+src+'" aria-label="'+E(eyebrow+' · '+title.replace('<br>',' ')+' · '+content()[src][0])+'"><span class="source">'+glyph(ico,17)+eyebrow+'</span><b>'+title+'</b></button><div class="choices">'+actions+'</div></article>'}
 function home(){
  if(document.documentElement)document.documentElement.lang=codes[lang]
  const last=recentRows()[0]
  const html='<div class="mock-home">'+header()+composer()+'<div class="gallery">'+(last?'<button class="resume" data-chat="'+E(last.id)+'">'+glyph('history',19)+'<span>'+t('이어서','Resume','Tiếp tục')+'</span><span>'+E(last.title||last.text)+'</span></button>':'')+
  hero('air','route','man',t('인천공항','Incheon Airport','Sân bay Incheon'),'plane-landing',t('숙소까지<br>어떻게 가지?','How to get<br>to my hotel?','Đường về<br>khách sạn'),sceneAction('route','map',t('길 찾아줘','Directions','Chỉ đường'))+sceneAction('ride','car-front',t('택시 불러줘','Get a taxi','Gọi taxi'),true))+
  '<div class="tileGrid">'+tile('home','home',t('집에 가는 길','Take me<br>home','Đường về nhà'),'house')+tile('night','night',t('숙소에서 야식','Late-night<br>delivery','Ăn khuya ở<br>khách sạn'),'utensils')+'</div>'+
  hero('language','translate','phone',t('전화 통역','Phone calls','Gọi điện'),'languages',t('말이 잘<br>안 통할 때','Across<br>languages','Bất đồng<br>ngôn ngữ'),sceneAction('translate','languages',t('통역해 줘','Interpret','Phiên dịch'))+sceneAction('proxy','phone',t('대신 걸어줘','Call for me','Gọi giúp tôi'),true))+
  '<div class="tileGrid">'+tile('market','market',t('낯선 메뉴판','Read the<br>menu','Đọc giúp tôi<br>thực đơn'),'scan-line','63% 45%')+tile('bus','bus',t('막차가 끊겼나?','Last bus<br>home?','Còn chuyến<br>cuối không?'),'bus-front','75% center')+'</div>'+
  hero('korea','apps','seoul',t('한국 생활','Life in Korea','Sống ở Hàn Quốc'),'map-pin',t('한국이<br>처음이라면','New to<br>Korea?','Mới đến<br>Hàn Quốc?'),sceneAction('apps','smartphone',t('앱 준비해 줘','Set up apps','Ứng dụng'))+sceneAction('trip','footprints',t('동네 둘러보기','Explore','Đi dạo'),true))+
  '<div class="flex"><button class="read flex" data-action="setup">'+glyph('settings-2',19)+t('기기 연결 상태','Device status','Thiết bị')+'</button><button class="tiny" data-action="about">'+glyph('info',18)+t('시안 정보','About','Giới thiệu')+'</button></div></div></div>'
  setTimeout(()=>{paint();renderOrb()},0)
  return html
 }
 function openScene(id){
  const msg=content()[id]?.[0]
  if(!msg)return
  if(id==='market')return openTutor('','photo',false,msg)
  const keys={ride:'taxi',night:'meal',translate:'call',proxy:'call'}
  start(msg,{key:keys[id]||'general'})
 }

 function start(text,opts={},replace=false){const item=C.create(state(),text,opts);if(save())openTutor(item.id,'',replace)}
 function resume(id,replace=false){if(ticket(id)||C.threads().some(x=>x.id===id))return openTutor(id,'',replace);return openTutor('','',replace)}
 function legacy(i,replace=false){
  const j=state().jobs[i]
  if(!j)return openTutor('','',replace)
  const old=hub().tickets.find(x=>x.oldIndex===i)
  if(old)return resume(old.id,replace)
  start(j.title,{key:'general',legacy:[j.state,...j.messages],oldIndex:i,status:j.state},replace)
 }
 function openEntry(id,replace=false,prompt=''){
  const e=entry(id)
  if(!e)return openTutor('','',replace)
  const previous=hub().tickets.find(t=>t.target===id&&!t.stopped)
  if(previous&&!prompt)return resume(previous.id,replace)
  start(prompt||e.name+(e.type==='ai'?'와 상담할래':e.type==='ars'?' ARS 열어줘':' 연락처를 알려줘'),{target:id},replace)
 }
 function restore(r,id){if(r==='place')return openEntry(id,true);if(r==='request')return resume(id,true);return openTutor('','',true)}
 function recentRows(){
  const list=hub().tickets.slice()
  for(const row of C.threads()){
   if(!C.valid(row.id))continue
   const item=ticket(row.id),updated=Date.parse(row.createdAt)||0
   if(!item)list.push({id:row.id,key:'general',text:row.title||'사진 질문',updated,status:'SSAI 대화'})
  }
  return list.sort((a,b)=>b.updated-a.updated)
 }
 const I=k=>icon(k)
 const b=(txt,a,c='',label)=>B(txt,'h:'+a,c,label)
 const to=(txt,p,c='',label)=>B(txt,'go:'+p,c,label)
 const small=txt=>'<p class="x-note">'+E(txt)+'</p>'
 const badge=(txt,c='')=>'<span class="x-tag '+c+'">'+E(txt)+'</span>'
 const line=(title,desc,action,ic,tail=I('next'))=>b('<span class="x-glyph">'+I(ic)+'</span><span class="x-text"><b>'+E(title)+'</b><small>'+E(desc)+'</small></span>'+tail,action,'x-line')
 const section=(name,right='')=>'<div class="x-section"><h2>'+E(name)+'</h2>'+right+'</div>'
 const block=html=>'<div class="x-block">'+html+'</div>'
 const shell=html=>'<div class="explore">'+html+'</div>'
 const page=(name,html,back='home',right='')=>shell('<header>'+to(I('back'),back,'x-icon','돌아가기')+'<h1>'+E(name)+'</h1>'+(right||to(I('home'),'home','x-icon','홈으로'))+'</header><div class="x-body">'+html+'</div>')
 const form=(id,html,title,ref='')=>'<form id="x-'+id+'" data-ref="'+E(ref)+'">'+html+'<p class="x-error" role="alert"></p><button class="x-primary">'+E(title)+'</button></form>'
 const field=(label,name,value='',ph='',type='text',required=true)=>'<label class="x-field">'+E(label)+'<input name="'+name+'" type="'+type+'" '+(type==='number'?'min="0" max="9999999"':'maxlength="100"')+' value="'+E(value)+'" placeholder="'+E(ph)+'" '+(required?'required':'')+'></label>'
 const label={all:'전체',ai:'AI 상담사',ars:'보이는 ARS',phone:'전화·연락처',jobs:'할 일',saved:'즐겨찾기'}
 const mapping={0:'table',2:'work',12:'table',14:'call'}
 const minute=n=>new Date(n).toLocaleString('ko-KR',{month:'numeric',day:'numeric',hour:'2-digit',minute:'2-digit',timeZone:'Asia/Seoul'})
 function directoryRow(e){const sub=e.local?'내 연락처':e.sample?'체험':e.type==='phone'?'공식 안내':'이 기기';return line(e.name,[label[e.type],e.phone||e.detail].join(' · '),'open:'+e.id,e.icon,badge(e.offline?'오프라인':sub)+I('next'))}
 function ticketRow(item){return line(item.title||item.text,(item.watch?'계속 확인 · ':'')+item.status+' · '+minute(item.updated),'resume:'+item.id,R[item.key]?.icon||'chat')}
 function inbox(only,legacy){
  const rows=recentRows().filter(item=>only?item.status==='승인 대기':jobFilter==='전체'||(jobFilter==='계속 확인'?item.watch:item.status===jobFilter))
  const tabs=only?'':'<div class="x-tabs">'+['전체','계속 확인','승인 대기','체험 완료','중단'].map(s=>b(s,'filter:'+s,s===jobFilter?'on':'')).join('')+'</div>'
  return page(only?'알림과 승인':'맡긴 일과 대화',tabs+(rows.length?block(rows.map(ticketRow).join('')):small(only?'승인을 기다리는 요청이 없습니다.':'아직 대화가 없어요.'))+legacy+to('새 대화','chat','x-primary'))
 }
 function searchBar(value=''){return '<form id="find" class="x-search"><label>'+I('search')+'<input type="search" aria-label="통합 검색" name="q" autocomplete="off" placeholder="찾거나 부탁할 일을 말씀하세요" maxlength="300" value="'+E(value)+'"></label>'+B(I('camera'),'photo','x-icon','사진으로 질문')+b(I('mic'),'voice','x-icon','음성 입력')+'<button aria-label="SSAI에 전송" class="x-send">'+I('next')+'</button></form>'}
 function savedList(){
  const h=hub(),seen=[...new Set([...h.pinned,...h.recent,...h.contacts.map(e=>e.id)])].map(entry).filter(Boolean)
  return page('즐겨찾기와 최근 연결',searchBar()+(seen.length?block(seen.map(e=>directoryRow(e)+(e.local?b('연락처 삭제','remove:'+e.id,'x-link x-red'):'')).join('')):small('연락처나 즐겨찾기를 추가해 보세요.'))+b('연락처 추가','contact','x-secondary'))
 }
 function revisit(){const watching=hub().tickets.filter(item=>item.watch&&!item.stopped);if(!watching.length)return;watching.forEach(C.refresh);save()}
 function submit(f,data,val){
  const h=hub()
  if(f.id==='find')return val('q')?start(val('q')):openTutor('','voice')
  if(f.id==='x-area'){h.area=val('area');if(save())go('home')}
  if(f.id==='x-contact'){
   const number=C.phone(val('number'))
   if(!number||!val('name')){f.querySelector('.x-error').textContent='이름과 전화번호를 확인하세요.';return}
   h.contacts.push({id:'local-'+M.uid(),name:val('name'),phone:number})
   if(save())go('discover')
  }
 }
 function act(k,x){
  const h=hub()
  switch(k){
   case 'go':return go(x)
   case 'topic':{
    const names=[null,'주변','맛집','쇼핑','교통','여행','구직','부동산','의료','금융','교육','생활','공공기관'],area=h.area||'강서구'
    const prompt=[null,area+' 주변 업체와 기관을 찾아줘',area+' 맛집을 찾아줘','쇼핑할 상품의 가격을 비교해 줘','교통편을 알아봐 줘','여행 일정을 같이 짜줘',area+' 일자리를 찾아줘','부동산 매물을 찾아줘','가까운 병원을 찾아줘','금융 상담사를 찾아줘','근처 교육 서비스를 찾아줘','동네 생활 서비스를 찾아줘',area+' 공공기관을 찾아줘'][x]
    const extra={1:{directory:'phone'},8:{directory:'phone'},10:{question:TASKS[9][4]},12:{directory:'phone'}}
    return start(prompt||names[x],extra[x]||{})
   }
   case 'area':return show('주변 지역 설정',form('area',field('시·구 또는 동','area',h.area||'강서구')+small('현재 위치를 자동으로 수집하지 않습니다.'),'저장'))
   case 'voice':return openTutor('','voice')
   case 'photo':return openTutor('','photo',false,'사진 속 내용을 보고 무엇인지 알려줘')
   case 'browse':return x==='saved'?go('discover'):start(label[x]+' 목록을 보여줘',{directory:x})
   case 'open':return openEntry(x)
   case 'hospital':return openEntry('ewha',false,'이대서울병원에 예약 문의하고 싶어')
   case 'advisor':return entry('ai-gang')?openEntry('ai-gang',false,'강남점 예약 AI와 바로 얘기하고 싶어'):start('AI 상담사를 찾아줘',{directory:'ai'})
   case 'business':return start('마곡역 근처 꽃집 전화번호 좀 찾아줘',{key:'general'})
   case 'dial':return start('전화 걸고 싶어',{key:'call'})
   case 'contact':return show('연락처 추가',form('contact',field('이름 또는 업체 이름','name')+field('전화번호','number','','','tel')+small('이 브라우저에만 저장합니다.'),'내 연락처에 저장'))
   case 'remove':return show('연락처 삭제',small('이 기기에 저장한 연락처를 지웁니다.')+b('삭제','delete:'+x,'x-primary'))
   case 'delete':h.contacts=h.contacts.filter(o=>o.id!==x);h.recent=h.recent.filter(i=>i!==x);h.pinned=h.pinned.filter(i=>i!==x);if(save())go('discover');return
   case 'example':return start(R[x].prompt,{key:x})
   case 'monitor':return start(R.work.prompt+' · 새 공고도 계속 확인해 줘',{key:'work',watch:true})
   case 'filter':jobFilter=x;return render()
   case 'resume':return resume(x)
  }
 }
 function task(i){const item=TASKS[i];if(item)start(item[3],{key:mapping[i]||'general',question:item[4],task:i,...(i===1?{directory:'phone'}:{})})}
 function draw(r){if(r==='home')return home();if(r==='discover')return savedList()}
 function reset(){lang=0;jobFilter='전체';if(speech){speech.abort();speech=null}}

 function readScreen(){
  const synth=window.speechSynthesis
  if(!synth)return say(t('이 브라우저에서는 읽어 주기를 지원하지 않아요.','Read aloud is unavailable.','Trình duyệt không hỗ trợ đọc.'))
  if(synth.speaking||synth.pending){synth.cancel();return}
  const what=route()==='home'?t('무엇을 해 드릴까요?','How can I help?','Tôi có thể giúp gì?')+' '+Object.values(content()).map(a=>a[0]).join(' '):document.getElementById('screen').innerText
  const u=new SpeechSynthesisUtterance(what)
  u.lang=locales[lang];u.rate=.92;u.onerror=e=>{if(!['interrupted','canceled'].includes(e.error))say(t('음성을 재생할 수 없어요.','Audio unavailable.','Không thể phát âm thanh.'))}
  synth.speak(u)
 }
 function renderOrb(){
  const el=document.querySelector('.orb');if(!el)return
  const input=document.getElementById('direct'),typed=input?.value.trim().length
  el.innerHTML=glyph(typed?'send':'audio-lines',typed?21:25)
  el.setAttribute('aria-label',typed?t('전송','Send','Gửi'):options().speak)
  paint()
 }
 document.addEventListener('input',e=>{if(e.target.id==='direct')renderOrb()})
 document.addEventListener('click',e=>{
  const el=e.target.closest('[data-go],[data-chat],[data-lang],[data-action]')
  if(!el)return
  const {go:scene,chat:id,lang:language,action}=el.dataset
  if(scene){e.preventDefault();window.speechSynthesis?.cancel();openScene(scene);return}
  if(id){e.preventDefault();close();resume(id);return}
  if(language!==undefined){e.preventDefault();lang=Number(language);close();render();return}
  if(!action)return
  e.preventDefault()
  if(action!=='hear')window.speechSynthesis?.cancel()
  if(action==='photo')return openTutor('','photo',false,document.getElementById('direct')?.value||t('사진을 첨부했어요.','Photo attached.','Đã đính kèm ảnh.'))
  if(action==='hear')return readScreen()
  if(action==='lang')return show(t('언어','Language','Ngôn ngữ'),names.map((name,i)=>'<button data-lang="'+i+'" class="choice '+(lang===i?'chosen':'')+'">'+name+(lang===i?glyph('check'):'')+'</button>').join(''))
  if(action==='history'){
   const rows=recentRows()
   return show(historyText(),(rows.length?rows.map(item=>'<button class="choice" data-chat="'+E(item.id)+'">'+E(item.title||item.text)+glyph('message-circle',20)+'</button>').join(''):'<p class="note">'+t('아직 대화가 없어요. 사진을 누르거나 직접 말해 보세요.','No chats yet. Pick a scene or ask a question.','Chưa có trò chuyện. Chọn tình huống hoặc đặt câu hỏi.')+'</p>')+B(t('즐겨찾기와 연락처','Saved contacts','Liên hệ'),'h:browse:saved','read flex'))
  }
  if(action==='setup')return show(t('기기 연결 상태','Device status','Thiết bị'),'<p class="note">'+t('사진 첨부는 이 창에서만 작동해요. 음성 입력과 읽어 주기는 브라우저 지원과 권한이 필요해요.','Attachments stay in this tab. Speech features depend on browser support and permissions.','Ảnh chỉ ở trong thẻ này. Âm thanh cần quyền và hỗ trợ của trình duyệt.')+'</p><p class="note">'+t('앱 설치, 계정, 결제, 통화는 연결되지 않았어요.','App installation, accounts, payments and calling are disconnected.','Chưa kết nối cài đặt ứng dụng, tài khoản, thanh toán hoặc gọi điện.')+'</p>'+B(t('전체 업무','All tasks','Tất cả'),'go:tasks','read flex')+B(t('설정 열기','Settings','Cài đặt'),'go:settings','read flex'))
  if(action==='about')return show(t('SSAI 홈 시안','SSAI home preview','Bản xem thử SSAI'),'<p class="note">'+t('장면을 선택하면 해당 요청으로 대화가 시작돼요. 실제 AI나 외부 서비스와 연결되지 않은 체험 화면입니다.','Tap a scene to start a chat. This preview is not connected to live external services.','Chọn một tình huống để bắt đầu trò chuyện. Bản xem thử chưa kết nối dịch vụ bên ngoài.')+'</p><a href="media/photos.txt" target="_blank" rel="noopener">Unsplash · '+t('사진 출처','Photo credits','Nguồn ảnh')+'</a><a href="media/Font-License.txt" target="_blank" rel="noopener">Pretendard</a><a href="media/Icon-License.txt" target="_blank" rel="noopener">Lucide</a>')
 })
 document.getElementById('sheet').addEventListener?.('click',e=>{if(e.target===e.currentTarget){const r=e.currentTarget.getBoundingClientRect();if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)close()}})
 return {draw,act,submit,task,inbox,reset,revisit,home,legacy,restore}
}
