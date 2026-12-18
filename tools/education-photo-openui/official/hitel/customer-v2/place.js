const $=id=>document.getElementById(id);
const places=[
{id:1,n:'경복궁',en:'Gyeongbokgung Palace',cat:'관광',lat:37.5796,lon:126.977,icon:'🏯',t:'#f1e4d2',area:'종로구',desc:'궁궐 관람과 역사 산책'},
{id:2,n:'국립중앙박물관',en:'National Museum of Korea',cat:'관광',lat:37.5239,lon:126.9804,icon:'🏛️',t:'#e2e8ed',area:'용산구',desc:'전시 관람과 문화 체험'},
{id:3,n:'서울역',en:'Seoul Station',cat:'교통',lat:37.5547,lon:126.9707,icon:'🚆',t:'#dce9f5',area:'중구',desc:'철도와 공항철도 이동'},
{id:4,n:'북촌 한옥 식당 예시',en:'Bukchon Restaurant (Demo)',cat:'음식점',lat:37.582,lon:126.984,icon:'🍚',t:'#f6e4ce',area:'종로구',desc:'식사와 전화 예약 체험'},
{id:5,n:'명동 호텔 예시',en:'Myeongdong Hotel (Demo)',cat:'숙박',lat:37.563,lon:126.984,icon:'🏨',t:'#e4dff5',area:'중구',desc:'숙박 조건 비교 체험'},
{id:6,n:'성수 카페 예시',en:'Seongsu Café (Demo)',cat:'카페',lat:37.5445,lon:127.0557,icon:'☕',t:'#ede2d7',area:'성동구',desc:'카페 방문과 쿠폰 확인 체험'}
];
const cats=['전체','음식점','카페','숙박','교통','관광','쿠폰'];
const enCats=['All','Food','Cafés','Hotels','Transport','Sightseeing','Coupons'];
let lang=localStorage.getItem('place.lang')||'ko',cat='전체',query='',mode='all',selected=null,zoom=13,center=[37.560,126.994],tripMode=false;
const tr=(ko,en)=>lang==='en'?en:ko;
const name=p=>lang==='en'?p.en:p.n;
const category=c=>lang==='en'?enCats[cats.indexOf(c)]:c;
const saved=key=>{try{return JSON.parse(localStorage.getItem('place.'+key)||'[]')}catch{return []}};
const write=(key,v)=>localStorage.setItem('place.'+key,JSON.stringify(v));
function toggle(key,id){let a=saved(key);write(key,a.includes(id)?a.filter(x=>x!==id):[...a,id]);}
function el(tag,txt,cls){let e=document.createElement(tag);if(txt!==undefined)e.textContent=txt;if(cls)e.className=cls;return e}
function btn(txt,fn,cls){let b=el('button',txt,cls);b.type='button';b.onclick=fn;return b}
function visible(){
 return places.filter(p=>(mode!=='saved'||saved('saved').includes(p.id))&&(cat==='전체'||cat==='쿠폰'||p.cat===cat)&&(!query||[p.n,p.en,p.area,p.cat,p.desc].join(' ').toLowerCase().includes(query.toLowerCase())));
}
function render(){
 $('cats').replaceChildren();
 cats.forEach(c=>$('cats').append(btn(category(c),()=>{cat=c;mode='all';query='';$('query').value='';selected=null;render()},c===cat?'active':'')));
 $('headline').textContent=tr('어디를 찾고 계세요?','Where would you like to go?');
 $('subtitle').textContent=tr('장소를 찾고, 여행을 계획하고, AI에게 물어보세요.','Discover places, plan a trip and ask your assistant.');
 $('query').placeholder=tr('장소, 음식점, 호텔 검색','Search places, restaurants or hotels');
 $('lang').textContent=tr('한국어 ▾','English ▾');
 $('resultTitle').textContent=mode==='saved'?tr('저장한 장소','Saved places'):query?tr('검색 결과','Search results'):cat==='전체'?tr('서울의 추천 장소','Explore Seoul'):category(cat);
 let list=visible();$('cards').replaceChildren();
 if(!list.length){$('cards').append(el('p',tr('해당 장소가 없습니다. 다른 검색어를 입력해 주세요.','No places found. Try another search.'),'empty'))}
 if(cat==='쿠폰')$('cards').append(el('p',tr('현재 제공되는 체험 쿠폰은 없습니다. 장소 상세에서 혜택 여부를 확인하세요.','No demo coupons are available. Check each place for offers.'),'empty'));
 list.forEach(p=>{
 let card=el('article',undefined,'card');let art=el('div',p.icon,'thumb');art.style.setProperty('--tint',p.t);card.append(art);
 let info=el('div');info.append(el('h3',name(p)),el('p',p.area+' · '+category(p.cat),'muted'),el('span',tr('장소 상세','Place details'),'tag'));card.append(info,el('span','›'));
 card.tabIndex=0;card.setAttribute('role','button');card.onclick=()=>detail(p);card.onkeydown=e=>{if(e.key==='Enter')detail(p)};$('cards').append(card);
 });
 drawMap();
}
function detail(p){
 selected=p.id;center=[p.lat,p.lon];drawMap();
 let d=$('detailBody');d.replaceChildren();let art=el('div',p.icon,'detail-art');art.style.setProperty('--tint',p.t);d.append(art,el('small',category(p.cat)),el('h2',name(p)),el('p',p.area+' · '+(lang==='en'?p.en:p.desc),'muted'));
 d.append(el('p',tr('장소 정보와 예약 가능 여부는 연결된 서비스에서 확인해 주세요.','Check current details and availability with the linked service.'),'detail-text'));
 let a=el('div',undefined,'actions');
 a.append(btn(tr('✦ 이 장소에 질문','✦ Ask about this place'),()=>assistant(p),'primary'));
 a.append(btn(saved('saved').includes(p.id)?tr('♥ 저장됨','♥ Saved'):tr('♡ 저장','♡ Save'),()=>{toggle('saved',p.id);detail(p)}));
 a.append(btn(tr('여행 계획 추가','Add to itinerary'),()=>{if(!saved('trip').includes(p.id))toggle('trip',p.id);$('detail').close();trip()}));
 let link=el('a',tr('네이버 지도 검색 ↗','Search Naver Map ↗'));link.href='https://map.naver.com/p/search/'+encodeURIComponent(p.n);link.target='_blank';link.rel='noreferrer';a.append(link);d.append(a);$('detail').showModal();
}
function assistant(p){
 if($('detail').open)$('detail').close();
 let d=$('assistantDialog');$('assistantTitle').textContent=p?name(p):tr('플레이스 에이전트','Place Agent');
 $('chatLog').replaceChildren();$('chatInput').value='';
 $('chatLog').append(el('p',p?tr(name(p)+'에 대해 무엇이 궁금하세요?', 'What would you like to know about '+name(p)+'?'):tr('장소나 여행 계획을 말씀해 주세요.','Tell me about a place or a trip.'),'bubble'));
 d.showModal();d.dataset.place=p?.id||'';
 $('openAI').href='./agent/?ssam=1'+(p?'&ask='+encodeURIComponent(p.n+'에 대해 알려주세요'):'');
 $('suggestions').replaceChildren();
 [tr('방문 정보','Visit information'),tr('예약 방법','How to book'),tr('여행 계획에 추가','Add to trip')].forEach(q=>$('suggestions').append(btn(q,()=>reply(q))));
}
function reply(q){
 let p=places.find(x=>x.id===Number($('assistantDialog').dataset.place));
 $('openAI').href='./agent/?ssam=1&ask='+encodeURIComponent((p?p.n+' · ':'')+q);
 $('chatLog').append(el('p',q,'bubble user'));
 let r=el('div',undefined,'bubble');
 let list=p?[p]:places.filter(x=>[x.n,x.en,x.cat,x.desc].join(' ').toLowerCase().includes(q.toLowerCase()));
 if(!p&&/호텔|숙박|hotel/i.test(q))list=places.filter(x=>x.cat==='숙박');
 if(!p&&/음식|식당|restaurant/i.test(q))list=places.filter(x=>x.cat==='음식점');
 if(!p&&/교통|공항|train|transport/i.test(q))list=places.filter(x=>x.cat==='교통');
 r.append(el('p',p?tr('방문 전 영업시간과 예약 조건을 확인해 주세요. 아래에서 장소 정보를 검색하거나 여행 계획에 추가하실 수 있습니다.','Check opening hours and booking conditions before visiting. Search the place or add it to your itinerary.'):tr('체험 목록에서 관련 장소를 찾아보았습니다.','Here are matching demo places.')));
 list.forEach(x=>r.append(btn(name(x)+' ›',()=>{$('assistantDialog').close();detail(x)},'chat-link')));
 if(!list.length)r.append(el('p',tr('일치하는 체험 장소가 없습니다. 장소명이나 호텔·식당·교통으로 검색해 주세요.','No matching demo places. Try hotel, restaurant or transport.')));
 if(p)r.append(btn(tr('여행 계획에 추가','Add to trip'),()=>{if(!saved('trip').includes(p.id))toggle('trip',p.id);$('assistantDialog').close();trip()},'chat-link'));
 $('chatLog').append(r);$('chatLog').scrollTop=$('chatLog').scrollHeight;$('chatInput').value='';
}
function trip(){
 let d=$('tripBody');d.replaceChildren();let arr=saved('trip');
 if(!arr.length)d.append(el('p',tr('아직 추가한 장소가 없습니다.','No places added yet.'),'empty'));
 arr.forEach(id=>{let p=places.find(x=>x.id===id);if(p){let row=el('div',name(p),'trip-row');row.append(btn(tr('삭제','Remove'),()=>{toggle('trip',id);trip()}));d.append(row)}});
 if(!$('trip').open)$('trip').showModal();
}
function project(lat,lon,z){let n=256*2**z;return [(lon+180)/360*n,(1-Math.asinh(Math.tan(lat*Math.PI/180))/Math.PI)/2*n]}
function unproject(x,y,z){let n=256*2**z;return [Math.atan(Math.sinh(Math.PI*(1-2*y/n)))*180/Math.PI,x/n*360-180]}
function drawMap(){
 let m=$('map'),w=m.clientWidth,h=m.clientHeight;if(!w||!h)return;
 let [cx,cy]=project(...center,zoom),left=cx-w/2,top=cy-h/2;
 $('tiles').replaceChildren();$('pins').replaceChildren();
 for(let x=Math.floor(left/256);x<=Math.floor((left+w)/256);x++)for(let y=Math.floor(top/256);y<=Math.floor((top+h)/256);y++){
 let img=el('img');img.alt='';img.draggable=false;img.style.left=(x*256-left)+'px';img.style.top=(y*256-top)+'px';img.src='https://tile.openstreetmap.org/'+zoom+'/'+x+'/'+y+'.png';img.onerror=()=>img.remove();$('tiles').append(img)
 }
 visible().forEach(p=>{let [x,y]=project(p.lat,p.lon,zoom);let b=btn(p.icon+' '+name(p),()=>detail(p));b.style.left=x-left+'px';b.style.top=y-top+'px';$('pins').append(b)});
}
let drag=null;
$('map').addEventListener('pointerdown',e=>{if(e.target.closest('button,a'))return;drag={x:e.clientX,y:e.clientY,c:project(...center,zoom)};$('map').setPointerCapture(e.pointerId)});
$('map').addEventListener('pointermove',e=>{if(!drag)return;center=unproject(drag.c[0]+drag.x-e.clientX,drag.c[1]+drag.y-e.clientY,zoom);drawMap()});
['pointerup','pointercancel'].forEach(t=>$('map').addEventListener(t,()=>drag=null));
$('plus').onclick=()=>{zoom=Math.min(17,zoom+1);drawMap()};$('minus').onclick=()=>{zoom=Math.max(10,zoom-1);drawMap()};$('reset').onclick=()=>{center=[37.560,126.994];zoom=13;drawMap()};
$('search').onsubmit=e=>{e.preventDefault();query=$('query').value.trim();cat='전체';mode='all';render()};
$('home').onclick=()=>{mode='all';cat='전체';query='';$('query').value='';render();scrollTo(0,0)};
function showSaved(){mode='saved';cat='전체';query='';$('query').value='';render()}
$('saved').onclick=$('navSaved').onclick=showSaved;
$('navTrip').onclick=trip;$('agent').onclick=()=>assistant(null);
$('lang').onclick=()=>{lang=lang==='ko'?'en':'ko';localStorage.setItem('place.lang',lang);render()};
$('chatForm').onsubmit=e=>{e.preventDefault();let q=$('chatInput').value.trim();if(q)reply(q)};
document.querySelectorAll('dialog .close').forEach(b=>b.onclick=()=>b.closest('dialog').close());
new ResizeObserver(drawMap).observe($('map'));render();
