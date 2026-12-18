const categories=['추천','음식점','카페','숙박','교통','체험','쿠폰'];
const plans=[
 ['SEOUL TRIP','서울 여행의 시작\n공항에서 도심까지','이동 방법 비교하기','인천공항에서 서울역까지','#0c483e'],
 ['LOCAL FOOD','오늘 저녁은\n한옥에서 한 끼','전화 예약 문구 보기','북촌 한식당 전화 예약','#783c4e'],
 ['STAY','서울역 근처에서\n편안한 하룻밤','숙소 조건 살펴보기','서울역 근처 호텔','#283d75'],
 ['ACCESSIBLE SEOUL','계단 걱정 없이\n떠나는 나들이','접근성 확인하기','휠체어로 갈 수 있는 서울 전시관','#30586a'],
 ['LOCAL DEALS','카페에 가기 전\n쿠폰부터 확인','혜택 확인 방법 보기','서울 카페 쿠폰','#4c4382']
];
let region=localStorage.getItem('life.region')||'서울 전체';
$('profile').textContent=region+' ⌄';
const previous=()=>JSON.parse(localStorage.getItem('life.recent')||'[]');
function ask(q){
 if(!q)return $('q').focus();
 localStorage.setItem('life.recent',JSON.stringify([q,...previous().filter(t=>t!==q)].slice(0,10)));
 $('sheet').close();
 location.href='./agent/?ssam=1&ask='+encodeURIComponent(q);
}
function button(parent,t,fn,cls='line'){
 const b=document.createElement('button'); b.textContent=t;b.onclick=fn;b.className=cls;$(parent).append(b);return b
}
function show(title,options=[],note=''){
 $('title').textContent=title;$('content').replaceChildren();
 if(note){const p=document.createElement('p');p.textContent=note;$('content').append(p)}
 options.forEach(([t,f])=>button('content',t,f||(()=>ask(t))));
 $('sheet').showModal()
}
$('close').onclick=()=>$('sheet').close();
function category(t){
 if(t==='추천')return $('counter').click();
 const name=(region==='서울 전체'?'서울':region)+' '+t;
 show(name,[['비서에게 물어보기',()=>ask(name+' 추천해 주세요')],['네이버 지도에서 검색 ↗',()=>location.href='https://map.naver.com/p/search/'+encodeURIComponent(name)]])
}
categories.forEach(t=>button('subjects',t,()=>category(t),''));
plans.forEach(([label,title,cta,q,color])=>{
 const s=button('slides','',()=>ask(q),'slide');s.style.setProperty('--bg',color);
 s.innerHTML='<em>'+label+'</em><strong>'+title+'</strong><span>'+cta+'　›</span><img src="trip.svg" alt="">'
});
const rail=$('slides'),index=()=>Math.round(rail.scrollLeft/rail.clientWidth);
rail.onscroll=()=>$('counter').textContent=(index()+1)+'　/　5';
$('counter').onclick=()=>rail.scrollTo({left:rail.clientWidth*((index()+1)%plans.length),behavior:'smooth'});
for(const [t,q] of [['북촌 한옥마을 · 한식당','북촌 한식당 전화 예약'],['성수동 · 카페 거리','성수동 카페 쿠폰'],['광화문 · 전시 나들이','광화문 휠체어 이용 가능한 전시관']])button('list',t,()=>ask(q)).insertAdjacentHTML('beforeend','<b>›</b>');
const actions={
 home:()=>scrollTo(0,0),food:()=>category('음식점'),stay:()=>category('숙박'),
 transit:()=>show('교통',['공항에서 서울역까지','지하철 이동','시외버스 예약','택시 이동'].map(t=>[t])),
 bookings:()=>show('내 예약',[['전화 예약 문구 준비',()=>ask('식당 전화 예약')]],'연결된 예약 내역이 없습니다. 외부 예약은 이용하신 서비스에서 확인해 주세요.'),
 notifications:()=>show('알림',[],'새 알림이 없습니다.'),
 saved:()=>show('최근 검색',previous().map(t=>[t]).concat([['기록 삭제',()=>{localStorage.removeItem('life.recent');actions.saved()}]])),
 menu:()=>show('전체 메뉴',categories.slice(1).map(t=>[t,()=>{$('sheet').close();category(t)}])),
 region:()=>show('검색 지역',['서울 전체','종로구','중구','성동구','강남구','마포구'].map(t=>[t,()=>{region=t;localStorage.setItem('life.region',t);$('profile').textContent=t+' ⌄';$('sheet').close()}]))
};
document.querySelectorAll('[data-nav]').forEach(b=>b.onclick=actions[b.dataset.nav]);
document.querySelectorAll('[data-ask]').forEach(b=>b.onclick=()=>ask(b.dataset.ask));
$('search').onsubmit=e=>{e.preventDefault();ask($('q').value.trim())};
