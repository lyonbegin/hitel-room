// Public contacts use first-party links. All quotes and vacancies are offline samples.
const Discovery=(()=>{
'use strict'
const M=Switchboard
const contacts=[
 {id:'gangseo',name:'서울 강서구청',detail:'대표전화 · 120 다산콜센터 연결',phone:'02-2600-6114',url:'https://www.gangseo.seoul.kr/index',keywords:'구청 민원 행정 기관 공공 대표전화 번호 강서구청',icon:'office'},
 {id:'ewha',name:'이대서울병원',detail:'강서구 · 진료 예약 해피콜센터',phone:'1522-7000',url:'https://seoul.eumc.ac.kr/guide/reservationInfo.do',keywords:'병원 이화여대 의료 건강 예약 전화 강서구',icon:'plus'}
]
const recipes={
 shop:{name:'헤드폰 비교',icon:'bag',match:/무선 헤드폰.*최저가/,sources:['쿠팡','네이버쇼핑','11번가'],action:'구매 검토',value:'무선 헤드폰',number:'배송비 포함'},
 rent:{name:'원룸 비교',icon:'home',match:/마곡역 원룸.*관리비/,sources:['직방','다방','네이버 부동산'],action:'매물 문의',value:'마곡역 원룸',number:'관리비 포함 월세'},
 work:{name:'일자리 비교',icon:'bag',prompt:'강서구에서 오전에 3시간 일할 곳을 찾아줘',hint:'시급과 거리 비교',match:/일할|구직|일자리|알바|채용|잡코리아|사람인|근무|취업|아르바이트|공고/,sources:['잡코리아','사람인','알바몬','알바천국','당근','고용24'],action:'채용 문의',field:'지역',label:'최저 시급',value:'강서구',number:'12000',app:2},
 meal:{name:'배달 주문',icon:'food',prompt:'치킨 한 마리 배달비까지 비교해서 주문해 줘',hint:'할인과 배달비 포함',match:/배달|배민|주문|치킨|피자|요기요|쿠팡이츠/,sources:['배달의민족','요기요','쿠팡이츠'],action:'주문',field:'배달 지역',label:'메뉴',value:'강서구',number:'치킨 한 마리'},
 taxi:{name:'택시 호출',icon:'car',prompt:'마곡역에서 김포공항까지 택시 잡아줘',hint:'도착 시간과 요금',match:/택시|카카오\s*티|카카오\s*t|배차|공항까지/i,sources:['카카오 T','일반 콜택시','택시 승강장'],action:'호출',field:'출발지',label:'도착지',value:'마곡역',number:'김포공항',app:0},
 table:{name:'식당 예약',icon:'seat',prompt:'금요일 저녁 6명 단체석이 있는 식당을 알아봐 줘',hint:'자리 확인과 문의',match:/식당|단체석|맛집|회식|저녁 예약|식사|레스토랑/,sources:['강남점 예약 AI','매장 ARS','전화 문의'],action:'예약 요청',field:'희망 일시',label:'인원',value:'금요일 18시',number:'6',app:0},
 call:{name:'대신 전화',icon:'phone',prompt:'상담 가능한 시간을 전화로 확인해 줘',hint:'문의할 내용 정리',match:/전화|연락|문의|통화|상담원/,sources:['전화'],action:'전화 문의',field:'연락할 곳',label:'확인할 내용',value:'',number:''},
 general:{name:'요청 정리',icon:'spark',prompt:'',match:/$^/,sources:['공개 정보','상대방 AI·ARS'],action:'요청서 저장',field:'대상 또는 지역',label:'추가 조건',value:'',number:''}
}
const vacancies=[
 // source, business, district, shift, wage, km, closed
 [0,'마곡 문구점','강서구',9,12,14500,1.2],
 [1,'마곡 문구점','강서구',9,12,14500,1.2],
 [2,'발산 베이커리','강서구',8,11,13500,0.6],
 [3,'가양 물류센터','강서구',9,12,15500,2.8],
 [4,'화곡 꽃집','강서구',8,11,12000,0.4],
 [5,'등촌 자료실','강서구',9,12,14000,1.7],
 [0,'공항동 마트','강서구',14,17,14200,1.1],
 [2,'발산 사무실','강서구',9,12,16000,1.4,true],
 [5,'상암 스튜디오','마포구',9,12,16000,3.2],
 [1,'마곡 카페','강서구',7,11,13000,1.8]
]
const pathFor=text=>Object.keys(recipes).find(k=>recipes[k].match.test(text))||'general'
const money=n=>n.toLocaleString('ko-KR')+'원'
const clean=s=>M.normalize(String(s||''))
function defaults(key,q){
 const r=recipes[key],p=Academy.parse(q)
 let first=r.value,second=r.number,period='오전',duration='3'
 if(key==='work'){
  first=q.replace(/^서울\s*/, '').match(/[가-힣]+구(?=에서|에|의|\s|$)/)?.[0]||first
  const wage=q.match(/(?:시급\s*)?([\d,]+)\s*원/)
  if(wage)second=wage[1].replaceAll(',','')
  period=q.includes('오후')?'오후':q.includes('오전')?'오전':'전체'
  duration=q.match(/(\d+)\s*시간/)?.[1]||''
 }
 if(key==='taxi'){
  const journey=q.match(/(.+?)에서\s*(.+?)까지/)
  first=journey?.[1]||'';second=journey?.[2]||''
 }
 if(key==='meal')second=q.includes('치킨')?second:q.includes('피자')?'피자 한 판':''
 if(key==='table'){
  first=[p.day&&p.day+'요일',p.at||(/저녁/.test(q)?'저녁':'')].filter(Boolean).join(' ')
  second=p.count||''
 }
 return {first,second,period,duration}
}
function results(t){
 const sources=recipes[t.key].sources
 const selected=i=>t.sources.includes(sources[i])
 const item=(name,desc,price,other,from)=>({name,desc,price,other,from})
 let rows=[],removed=0,closed=0
 if(t.key==='work'){
  for(const [i,n,area,start,end,wage,km,expired] of vacancies){
   if(!selected(i))continue
   if(expired){closed++;continue}
   if(!clean(area+' '+n).includes(clean(t.first).replace(/^서울(특별시)?/,''))||wage<Number(t.second)||t.duration&&end-start!==+t.duration||
    t.period==='오전'&&end>12||t.period==='오후'&&start<12)continue
   const old=rows.find(x=>x.name===n&&x.price===wage&&x.shift===start)
   if(old){old.from.push(sources[i]);removed++;continue}
   rows.push({...item(n,area+' · '+start+'~'+end+'시 · '+km+'km',wage,km,[sources[i]]),shift:start})
  }
 }else if(t.key==='shop'){
  rows=[[92000,0,1],[87000,3000,3],[89500,0,2]].map(([price,fee,days],i)=>item(sources[i],money(price)+' + 배송비 '+money(fee)+' · '+days+'일 후 도착',price+fee,days,[sources[i]]))
 }else if(t.key==='rent'){
  rows=[[620000,80000,5],[580000,90000,8],[700000,50000,3]].map(([rent,fee,walk],i)=>item(sources[i],'보증금 1천만 원 · 도보 '+walk+'분 · 월세 '+money(rent)+' + 관리비 '+money(fee),rent+fee,walk,[sources[i]]))
 }else if(t.key==='meal'){
  rows=[[18500,2000,1500,30],[18900,0,1000,42],[17700,2500,0,26]].map(([cost,fee,off,min],i)=>
    item(sources[i],money(cost)+' + 배달비 '+money(fee)+' − 할인 '+money(off)+' · '+min+'분',cost+fee-off,min,[sources[i]])).filter((_,i)=>selected(i))
 }else if(t.key==='taxi'){
  rows=[[17300,4],[16500,8],[17000,6]].map(([price,min],i)=>item(sources[i],min+'분 후 탑승 예상',price,min,[sources[i]])).filter((_,i)=>selected(i))
 }else if(t.key==='table'){
  rows=['강남점 · 한식','푸른정원 · 양식','가온채 · 한정식'].map((n,i)=>item(n,[8,4,12][i]+'인석 · '+['룸','일반석','단체석'][i],[24000,19000,28000][i],i,[sources[i]])).filter((_,i)=>selected(i)&&+t.second<=[8,4,12][i])
 }
 rows.sort((a,b)=>t.sort==='other'?a.other-b.other:t.key==='work'?b.price-a.price:a.price-b.price)
 return {rows,removed,closed}
}
function listed(obj,kind){
 if(kind==='ai')return !!obj?.active&&!!Academy.version(obj)&&(obj.listed??Academy.sample(obj))
 return !!obj?.on&&(obj.listed??['store','finance'].includes(obj.id))
}
function index(s){
 const all=[...Switchboard.directoryAgents(s).filter(a=>listed(a,'ai')).map(a=>({id:'ai-'+a.id,type:'ai',name:a.name,detail:[a.owner||a.kind,a.work].join(' · '),keywords:a.keywords+' 상담사 AI '+a.kind,icon:'spark',sample:Academy.sample(a),offline:a.offline})),
 ...Switchboard.phoneLines(s).filter(l=>listed(l,'ars')).map(l=>({id:'ars-'+l.id,type:'ars',name:l.visualName||l.name,detail:l.type+' · 보이는 ARS',keywords:'ARS 메뉴 '+l.items.map(m=>m.title).join(' '),icon:'dial',sample:['store','finance'].includes(l.id)})),
 ...contacts.map(c=>({...c,type:'phone'})),...(s.hub?.contacts||[]).map(c=>({...c,type:'phone',icon:'phone',detail:'저장한 연락처',local:true}))]
 return all
}
function score(text,q){
 const target=clean(text),key=clean(q)
 if(!key)return 1
 if(target.includes(key))return 100
 const words=q.split(/\s+/).map(clean).filter(Boolean)
 return words.reduce((n,k)=>n+(target.includes(k)?k.length:0),0)
}
return {recipes,results,pathFor,defaults,index,score,money,listed}
})()

