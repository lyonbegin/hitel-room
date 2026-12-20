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
 const topics=SSAIExamples
 const features=[
  [0,'오전 세 시간,\n나에게 맞는 일자리','구직 앱 6곳 비교'],
  [3,'같은 헤드폰,\n어디가 제일 쌀까?','배송비까지 비교'],
  [4,'마곡역 근처,\n한 달에 얼마 들까?','관리비까지 비교'],
  [2,'치킨 한 마리,\n배달비까지 얼마지?','배달 앱 비교'],
  [1,'마곡역에서\n김포공항까지','택시 요금 비교'],
  [5,'병원 예약,\n어디로 전화하지?','예약 문의'],
  [6,'주말에 제주로\n떠나 볼까?','항공권 알아보기'],
  [10,'이사 가기 전,\n청소부터 알아볼까?','견적 비교'],
  [8,'우리 동네 영어 학원,\n수강료가 궁금해','수업 알아보기'],
  [11,'목적지 근처,\n주차는 어디에?','주차 요금 비교'],
  [15,'단체석이 있는지\n대신 물어봐 줘','전화 문의'],
  [16,'새 일자리가 뜨면\n다시 확인해 줘','관심 조건 저장']
 ]
 let category=-1
 const more=(label,act)=>B(E(label)+icon('next'),'h:'+act,'ev-more')
 const heading=(name,link='')=>'<div class="ev-heading"><h2>'+E(name)+'</h2>'+link+'</div>'
 const pick=(i,j,html,cls='ev-row')=>B(html,'h:sample:'+i+'-'+j,cls,topics[i][3][j])
 const request=(i,j)=>pick(i,j,'<span>'+E(topics[i][3][j])+'</span>'+icon('next'))
 const rail=(body,cls='')=>'<div class="ev-rail '+cls+'">'+body+'</div>'
 function runExample(code){
  const [i,j]=code.split('-').map(Number),text=topics[i][3][j]
  if(i===13)return openTutor('','photo',false,text)
  if(i===14||i===7&&[0,3].includes(j)||i===5&&!j||i===9&&!j)return start(text)
  if(i===15)return start(text,{key:'call',first:['식당','병원','매장','고객센터','부동산','호텔'][j],second:text.split('전화해서 ')[1]})
  if(i===16&&j>=3)return start(text,{key:'general',track:true,question:'확인할 조건을 저장했어요. 이 체험판에서는 실시간 알림을 보내지 않아요. 아래에서 직접 확인할 수 있어요.'})
  const key=i===0&&j<3||i===16?'work':i===1&&!j?'taxi':i===2&&j<2?'meal':i===10&&j===3?'table':i===3&&!j?'shop':i===4&&!j?'rent':'general'
  const follow=['희망하는 직무나 현재 상황을 알려 주세요.','출발지와 목적지를 알려 주세요.','어느 동네로 배달할까요?','찾으시는 상품 이름이나 모델이 있나요?','어느 동네에서 찾을까요?','어느 지역에서 찾을까요?','여행 날짜와 출발지를 알려 주세요.','어느 금융기관을 이용하세요?','어느 지역에서 수업을 찾을까요?','어느 지역을 기준으로 확인할까요?','지역과 희망 날짜를 알려 주세요.','어느 지역에서 찾을까요?','지금 계신 곳이나 필요한 상황을 조금 더 알려 주세요.']
  start(text,{key,...(key==='general'?{question:follow[i]}:{}),...(i===16?{watch:true}:{})})
 }
 function tabs(){
  return rail(['추천',...topics.map(t=>t[0])].map((v,i)=>B(v,'h:group:'+(i-1),category===i-1?'chosen':'')).join(''),'ev-tabs')
 }
 function showcase(){
  const deck=features.map(([i,title,action],n)=>pick(i,0,img(topics[i][1])+'<small>'+topics[i][0]+'</small><b>'+E(title)+'</b><span>'+action+icon('next')+'</span><em>'+(n+1)+' / 12</em>','ev-banner')).join('')
  const quick=[['phone','대신 전화','browseCall'],['star','AI 상담','browse:ai'],['train','택시','sample:1-0'],['food','배달','sample:2-0'],['grid','전체','allTopics']].map(([ic,name,k])=>B('<span>'+icon(ic)+'</span>'+name,'h:'+k)).join('')
  return '<div class="ev-deck">'+rail(deck,'ev-slides')+'<div>'+B(icon('back'),'h:prev','','이전 추천')+B(icon('next'),'h:next','','다음 추천')+'</div></div><div class="ev-shortcuts">'+quick+'</div>'
 }
 function topicView(){
  if(category<0)return showcase()
  const [name,photo,ic,items]=topics[category]
  return '<section class="ev-topic">'+pick(category,0,img(photo)+'<small>'+name+'</small><b>'+E(items[0])+'</b><span>SSAI로 시작'+icon('next')+'</span>','ev-banner')+
    items.slice(1).map((_,j)=>request(category,j+1)).join('')+'</section>'
 }
 function recent(){
  const rows=recentRows().slice(0,5)
  return rows.length?heading('이어서 대화하기',more('전체 보기','go:jobs'))+rail(rows.map(row=>'<button class="ev-recent" data-chat="'+E(row.id)+'"><small>'+E(row.status)+'</small><b>'+E(row.title||row.text)+'</b><time>'+minute(row.updated)+'</time></button>').join('')):''
 }
 function daily(){
  const hour=Number(M.koreaNow().slice(11,13))
  const items=hour<6||hour>=18?[[1,0,'집에 가는 택시'],[2,1,'오늘의 야식'],[5,1,'문 연 약국'],[10,3,'모임 예약','cafe']]:
   [[0,0,'동네 일자리'],[5,0,'병원 예약'],[3,0,'최저가 비교'],[1,0,'택시 부르기']]
  return heading(hour>=18||hour<6?'이 시간에 필요할 때':'오늘, 이런 일은 어때요?')+'<div class="ev-grid">'+items.map(([i,j,label,photo])=>pick(i,j,img(photo||topics[i][1])+'<b>'+label+'</b>','ev-mini')).join('')+'</div>'
 }
 function compare(){
  return heading('여러 앱을 한 번에','<small>비교 예시</small>')+rail([[3,'무선 헤드폰 최저가','shop'],[4,'마곡역 원룸 월세','rent'],[0,'오전 세 시간 일자리','work'],[2,'배달비 포함 주문 금액','meal']].map(([i,label,k])=>pick(i,0,'<b>'+label+'</b><span>'+R[k].sources.slice(0,3).map(x=>'<i>'+x+'</i>').join('')+(R[k].sources.length>3?' +3':'')+'</span><small>비교해 줘 '+icon('next')+'</small>','ev-compare')).join(''))
 }
 function people(){
  const list=entries().filter(e=>e.type==='ai')
  const people=list.map((e,i)=>B('<i>'+E(e.name.slice(0,1))+'</i><b>'+E(e.name)+'</b><small>'+E(e.offline?'오프라인':e.detail)+'</small>','h:open:'+e.id,'ev-person')).join('')
  return heading('AI 상담사 만나기',more('전체 보기','browse:ai'))+(people?rail(people):'<p>공개된 상담사가 없어요.</p>')+
   '<div class="ev-pair">'+B('보이는 ARS','h:browse:ars')+B('저장한 연락처','h:browse:saved')+'</div>'
 }
 function nearby(){
  const area=hub().area||'강서구'
  const local=entries().filter(e=>e.type==='phone'&&!e.local&&D.score(e.name+' '+e.detail+' '+e.keywords,area))
  return heading('주변 업체와 기관',more(area,'area'))+
   B('<span>'+glyph('map-pin',25)+E(area)+' 지도에서 찾기</span>','h:near:주변','ev-map')+
   rail(['병원','약국','맛집','관공서','수리점'].map(x=>B(x,'h:near:'+x)).join(''),'ev-tabs')+
   local.map(e=>B('<span>'+E(e.name)+'<small>'+E(e.phone)+'</small></span>'+icon('phone'),'h:open:'+e.id,'ev-row')).join('')
 }
 function snapshots(){
  return heading('사진 한 장으로 물어보세요')+rail(['메뉴판 번역','같은 상품 찾기','수리점 찾기','고지서 읽기','표지판 읽기','영수증 정리'].map((label,j)=>pick(13,j,img(['market','product','repair','papers','seoul','cafe'][j])+'<b>'+label+'</b>','ev-mini')).join(''))
 }
 function watches(){
  const rows=hub().tickets.filter(r=>(r.watch||r.track)&&!r.stopped)
  return heading('계속 확인할 조건',more('조건 추가','group:16'))+
   rows.slice(0,4).map(r=>'<button data-chat="'+E(r.id)+'" class="ev-row"><span>'+E(r.text)+'<small>'+E(r.watch?r.summary||r.status:'저장한 조건')+'</small></span>'+icon('next')+'</button>').join('')+
   (rows.length?'':[0,3,4].map(j=>request(16,j)).join(''))+
   '<p class="ev-hint">홈을 열면 예시 공고를 다시 확인해요. 다른 조건은 대화에 저장해요.</p>'+
   heading('나를 대신하는 AI')+'<div class="ev-pair">'+B(icon('phone')+'나의 ARS','go:ars')+B(icon('chat')+'나의 AI 상담','go:consult')+'</div>'
 }
 function directory(){
  return heading('전체 분야','<small>17개 분야 · 102가지 요청</small>')+'<div id="ev-directory">'+topics.map(([name,,k],i)=>B(icon(k)+name,'h:group:'+i)).join('')+'</div>'
 }
 function feed(){
  return tabs()+'<div id="ev-content">'+topicView()+'</div>'+recent()+daily()+compare()+
   heading('대신 전화로 물어볼게요')
 }

 function home(){
  if(document.documentElement)document.documentElement.lang=codes[lang]
  const last=recentRows()[0]
  const html='<div class="mock-home">'+header()+composer()+'<div class="gallery">'+(lang===0?feed():last?'<button class="resume" data-chat="'+E(last.id)+'">'+glyph('history',19)+'<span>'+t('이어서','Resume','Tiếp tục')+'</span><span>'+E(last.title||last.text)+'</span></button>':'')+
  hero('language','translate','phone',t('전화 통역','Phone calls','Gọi điện'),'languages',t('말이 잘<br>안 통할 때','Across<br>languages','Bất đồng<br>ngôn ngữ'),sceneAction('translate','languages',t('통역해 줘','Interpret','Phiên dịch'))+sceneAction('proxy','phone',t('대신 걸어줘','Call for me','Gọi giúp tôi'),true))+
  (lang===0?'<div class="ev-links">'+[0,1,2,3,4].map(j=>request(15,j)).join('')+'</div>'+people()+nearby()+snapshots():'')+
  (lang===0?heading('여행과 한국 생활'):'')+
  hero('air','route','man',t('인천공항','Incheon Airport','Sân bay Incheon'),'plane-landing',t('숙소까지<br>어떻게 가지?','How to get<br>to my hotel?','Đường về<br>khách sạn'),sceneAction('route','map',t('길 찾아줘','Directions','Chỉ đường'))+sceneAction('ride','car-front',t('택시 불러줘','Get a taxi','Gọi taxi'),true))+
  '<div class="tileGrid">'+tile('home','home',t('집에 가는 길','Take me<br>home','Đường về nhà'),'house')+tile('night','night',t('숙소에서 야식','Late-night<br>delivery','Ăn khuya ở<br>khách sạn'),'utensils')+'</div>'+
  '<div class="tileGrid">'+tile('market','market',t('낯선 메뉴판','Read the<br>menu','Đọc giúp tôi<br>thực đơn'),'scan-line','63% 45%')+tile('bus','bus',t('막차가 끊겼나?','Last bus<br>home?','Còn chuyến<br>cuối không?'),'bus-front','75% center')+'</div>'+
  hero('korea','apps','seoul',t('한국 생활','Life in Korea','Sống ở Hàn Quốc'),'map-pin',t('한국이<br>처음이라면','New to<br>Korea?','Mới đến<br>Hàn Quốc?'),sceneAction('apps','smartphone',t('앱 준비해 줘','Set up apps','Ứng dụng'))+sceneAction('trip','footprints',t('동네 둘러보기','Explore','Đi dạo'),true))+
  (lang===0?watches()+directory():'')+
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
  const rows=recentRows().filter(item=>only?item.status==='승인 대기':jobFilter==='전체'||(jobFilter==='계속 확인'?(item.watch||item.track):item.status===jobFilter))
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
   case 'sample':return runExample(x)
   case 'browseCall':return openScene('proxy')
   case 'near':return start((h.area||'강서구')+' '+x+' 위치와 연락처를 지도에서 찾아줘',{key:'general',question:'지도에서 위치를 확인하거나 찾는 업체 이름을 알려 주세요.'})
   case 'group':{
    category=Number(x)
    const bar=document.querySelector('.ev-tabs'),section=$('ev-content')
    if(bar&&section){
     bar.querySelectorAll('button').forEach((btn,i)=>{
      btn.classList.toggle('chosen',i===category+1)
      btn.setAttribute('aria-pressed',String(i===category+1))
     })
     section.innerHTML=topicView()
     const cur=bar.children[category+1]
     bar.scrollLeft=cur.offsetLeft-bar.offsetLeft-12
     if(bar.getBoundingClientRect().top<70||bar.getBoundingClientRect().top>180)bar.scrollIntoView({block:'start'})
    }
    return
   }
   case 'next':case 'prev':{
    const rail=document.querySelector('.ev-slides')
    const stride=rail.children[1].offsetLeft-rail.children[0].offsetLeft
    const n=features.length
    rail.scrollTo({left:((Math.round(rail.scrollLeft/stride)+(k==='next'?1:-1)+n)%n)*stride,behavior:window.matchMedia('(prefers-reduced-motion: reduce)').matches?'instant':'smooth'})
    return
   }
   case 'allTopics':return $('ev-directory').scrollIntoView({block:'center'})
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
 function reset(){category=-1;lang=0;jobFilter='전체';if(speech){speech.abort();speech=null}}

 function readScreen(){
  const synth=window.speechSynthesis
  if(!synth)return say(t('이 브라우저에서는 읽어 주기를 지원하지 않아요.','Read aloud is unavailable.','Trình duyệt không hỗ trợ đọc.'))
  if(synth.speaking||synth.pending){synth.cancel();return}
  const what=route()==='home'&&lang===0?(category<0?'무엇을 해 드릴까요? '+topics.map(x=>x[0]).join(', '):topics[category][3].join('. ')):route()==='home'?t('무엇을 해 드릴까요?','How can I help?','Tôi có thể giúp gì?')+' '+Object.values(content()).map(a=>a[0]).join(' '):document.getElementById('screen').innerText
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
  if(action==='about')return show(t('SSAI 홈 시안','SSAI home preview','Bản xem thử SSAI'),'<p class="note">'+t('장면을 선택하면 해당 요청으로 대화가 시작돼요. 실제 AI나 외부 서비스와 연결되지 않은 체험 화면입니다.','Tap a scene to start a chat. This preview is not connected to live external services.','Chọn một tình huống để bắt đầu trò chuyện. Bản xem thử chưa kết nối dịch vụ bên ngoài.')+'</p><a href="media/photos.txt" target="_blank" rel="noopener">Unsplash · '+t('사진 출처','Photo credits','Nguồn ảnh')+'</a><a href="media/home-sources.txt" target="_blank" rel="noopener">Unsplash · 추가 사진</a><a href="media/Font-License.txt" target="_blank" rel="noopener">Pretendard</a><a href="media/Icon-License.txt" target="_blank" rel="noopener">Lucide</a>')
 })
 document.getElementById('sheet').addEventListener?.('click',e=>{if(e.target===e.currentTarget){const r=e.currentTarget.getBoundingClientRect();if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)close()}})
 return {draw,act,submit,task,inbox,reset,revisit,home,legacy,restore}
}
