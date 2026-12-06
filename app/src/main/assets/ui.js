'use strict';
const APPS=[
 {id:'math',name:'Math Solver',theme:'#3076d2',glyph:'∑',tag:'수학 풀이',screens:['홈','문제 촬영','수식 입력','풀이 결과','단계별 풀이','풀이 검토','유사 문제 연습','그래프','학습 기록']},
 {id:'notebook',name:'NotebookLM',theme:'#3659ab',glyph:'N',tag:'자료 기반 학습',screens:['노트북 목록','새 노트북','노트북 상세','소스 추가','자료 요약','소스 기반 채팅','스튜디오','음성 요약','플래시카드','퀴즈','마인드맵']},
 {id:'pulda',name:'풀다',theme:'#3158cc',glyph:'풀',tag:'학습 로드맵',screens:['홈','문제 풀이','문제 촬영','풀이 결과','오답 노트','학습 로드맵','개념 학습','질문방','학습 기록','마이페이지']},
 {id:'qanda',name:'콴다',theme:'#ed7a24',glyph:'Q',tag:'사진 질문',screens:['홈','문제 카메라','사진 자르기','문제 결과','풀이 단계','선생님 질문','대화 목록','채팅','코인 상점','프로필']},
 {id:'speak',name:'Speak',theme:'#914fdd',glyph:'S',tag:'영어 말하기',screens:['홈','학습 과정','레슨 상세','표현 학습','말하기 연습','AI 대화','발음 피드백','복습','학습 진도']},
 {id:'classting',name:'클래스팅',theme:'#159b8e',glyph:'C',tag:'수업·과제',screens:['홈','클래스 목록','클래스 상세','공지','게시물','과제 목록','과제 상세','학습 자료','알림','프로필']},
 {id:'gauth',name:'Gauth',theme:'#6359d8',glyph:'G',tag:'AI 문제 풀이',screens:['홈','사진 촬영','이미지 자르기','풀이 결과','풀이 단계','튜터 채팅','자료 검색','번역','연습 문제','학습 기록']},
 {id:'geogebra',name:'GeoGebra',theme:'#0785ae',glyph:'G',tag:'수학 시각화',screens:['도구 홈','그래프 계산기','수식 입력','기하','대수','3D 그래프','자료 열기','저장한 작업']},
 {id:'vocab',name:'말해보카',theme:'#ea776d',glyph:'말',tag:'영어 단어',screens:['홈','오늘의 학습','단어 학습','뜻 퀴즈','듣기 연습','말하기 연습','복습','성취 기록','학습 설정']}
];
APPS.forEach(a=>a.icon=Boolean((window.SOURCE_CATALOG||{})[a.id]?.icon));
let appId=null,screen=null,historyStack=[],showResources=false;
const root=document.querySelector('#app');
const E=(value)=>String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
function card(title,description){return `<div class="card"><strong>${E(title)}</strong><p>${E(description)}</p></div>`}
function row(title,desc,action,icon='↗'){return `<button class="row" onclick="${action}"><span class="bubble">${E(icon)}</span><span><strong>${E(title)}</strong><small>${E(desc)}</small></span><span class="arrow">›</span></button>`}
function next(app,position) {return app.screens[(position+1)%app.screens.length]}
function route(toApp,toScreen,push=true) {if(push)historyStack.push([appId,screen,showResources]);appId=toApp;screen=toScreen;showResources=false;render()}
window.routeBack=function(){if(showResources){showResources=false;render();return}if(historyStack.length){let prior=historyStack.pop();appId=prior[0];screen=prior[1];showResources=prior[2];render()}else if(appId){appId=null;screen=null;render()}else if(screen){screen=null;render()}};
function setResources(){historyStack.push([appId,screen,showResources]);showResources=true;render()}
function head(title){return `<header class="top">${appId||screen?'<button onclick="routeBack()" aria-label="뒤로 가기">‹</button>':''}<h1>${E(title)}</h1>${appId&&!showResources?'<button class="small" onclick="setResources()">화면 목록</button>':''}</header>`}
function nav(app){return `<div class="foot">${[['⌂','홈',app.screens[0]],['◇','학습',app.screens[1]],['▤','기록',app.screens[Math.max(1,app.screens.length-2)]],['☰','전체',null]].map(([ico,t,s])=>`<button class="${s===screen?'active':''}" onclick="${s===null?'setResources()':`route('${app.id}','${s}')`}"><b>${ico}</b>${t}</button>`).join('')}</div>`}
function resourceScreen(app){let catalog=(window.SOURCE_CATALOG||{})[app.id]||{};let source=catalog.screenCandidates||[];let pages=(window.EXTRA_PAGES||{})[app.id]||[];return `${head(app.name+' · 화면 목록')}<div class="pad"><div class="eyebrow">${E(app.name)}</div><h2 class="headline">화면 이동</h2><p class="sub">이 앱에서 연결된 학습 화면을 선택하세요.</p><div class="section">학습 화면 <small>${app.screens.length}개</small></div><div class="rows">${app.screens.map((s,i)=>row(s,'화면 '+String(i+1).padStart(2,'0'),`route('${app.id}','${s}')`,'↗')).join('')}</div><div class="section">상세 화면 <small>${pages.length}개</small></div><div class="rows">${pages.map(p=>row(p.title,p.sub,`route('${app.id}','${p.id}')`,'↗')).join('')}</div>${source.length?`<div class="section">추출한 XML 이름 <small>${source.length}개</small></div><input class="search" placeholder="XML 이름 검색" oninput="filterSource(this.value)"/><div class="rows" id="sourceRows">${source.map((s,i)=>card(s,'원본 화면 관련 XML · '+String(i+1))).join('')}</div>`:''}</div>${nav(app)}`}
window.filterSource=function(value){let q=value.toLowerCase();document.querySelectorAll('#sourceRows .card').forEach(node=>node.style.display=node.textContent.toLowerCase().includes(q)?'block':'none')};
function extraContent(app,page){let pages=(window.EXTRA_PAGES||{})[app.id]||[];let index=pages.indexOf(page),content=`<div class="eyebrow">${E(app.name)} · ${String(index+1).padStart(2,'0')}</div><h2 class="headline">${E(page.title)}</h2><p class="sub">${E(page.sub)}</p>`;
 if(page.kind==='camera')content+='<div class="camera"><b>⌗</b></div>';
 if(['graph','geometry','calculator','board'].includes(page.kind))content+='<div class="graph">y = x² − 2x + 1</div>';
 if(page.kind==='audio')content+=card('음성 학습','음성 재생과 응답 화면');
 if(page.kind==='form'||page.kind==='search')content+='<input class="search" placeholder="내용을 입력해 보세요">';
 if(page.kind==='chat')content+='<textarea class="editor" placeholder="메시지를 입력해 보세요"></textarea>';
 for(let i=0;i<page.rows.length;i++){let [title,detail]=page.rows[i];if(page.kind==='form')content+=`<div class="section">${E(title)}</div><input class="search" placeholder="${E(detail||title)}">`;
 else if(page.kind==='choice'||page.kind==='problem')content+=`<button class="row" onclick="this.classList.toggle('selected');this.style.borderColor=this.classList.contains('selected')?'var(--accent)':''"><span class="bubble">${i+1}</span><strong>${E(title)}</strong></button>`;
 else content+=card((page.kind==='steps'?String(i+1)+'. ':'')+title,detail||'');}
 if(index+1<pages.length)content+=`<div class="actions"><button class="primary" onclick="route('${app.id}','${pages[index+1].id}')">다음 화면 · ${E(pages[index+1].title)} →</button></div>`;
 content+=`<div class="actions"><button class="secondary" onclick="setResources()">${E(app.name)} 화면 전체 보기</button></div>`;return content;
}
function viewContent(app,s,index){let extra=((window.EXTRA_PAGES||{})[app.id]||[]).find(x=>x.id===s);if(extra)return extraContent(app,extra);let lower=s.toLowerCase();let capture=/촬영|카메라|자르기|사진/.test(s);let input=/입력|질문|채팅|대화|편집/.test(s);let graph=/그래프|기하|대수|3d/i.test(s);let score=/진도|기록|결과|리포트|성취|피드백|풀이 단계/.test(s);let moduleText={math:'수학 문제를 차근차근 풀어보세요.',notebook:'자료를 모아 이해하고 질문해 보세요.',pulda:'학습 흐름에 따라 문제를 풀어보세요.',qanda:'문제를 찍고 풀이를 확인하세요.',speak:'소리 내어 말하면서 연습해 보세요.',classting:'수업과 과제를 한 곳에서 확인하세요.',gauth:'문제를 입력하고 풀이를 확인하세요.',geogebra:'수학 개념을 시각적으로 탐색하세요.',vocab:'오늘 배울 단어를 반복해 보세요.'}[app.id];
 let result=`<div class="eyebrow">${E(app.name)} · ${String(index+1).padStart(2,'0')}</div><h2 class="headline">${E(s)}</h2><p class="sub">${E(moduleText)}</p>`;
 if(capture) result+='<div class="camera"><b>⌗</b></div>'+card('문제 영역','화면 중앙에 문제나 자료가 들어오도록 맞춰 보세요.');
 else if(graph)result+='<div class="graph">y = x² − 2x + 1</div>'+card('함수와 그래프','수식과 그래프를 함께 살펴보세요.');
 else if(input)result+=`<textarea class="editor" placeholder="여기에 내용을 입력해 보세요"></textarea>${card('이어서 학습하기','자료를 확인하고 학습을 이어가세요.')}`;
 else if(score)result+=`<div class="hero" style="min-height:130px"><div><div>학습 진행</div><h2>차근차근, 한 단계씩</h2></div><div class="mark">◕</div></div><div class="bars">${[35,62,48,78,53,86,70,96].map(h=>`<i style="height:${h}%"></i>`).join('')}</div>`;
 else result+=`<div class="hero"><div><div class="eyebrow" style="color:#ffffffaa">LEARN TODAY</div><h2>${E(s)}</h2><div class="sub">${E(moduleText)}</div></div><div class="mark">${E(app.glyph)}</div></div>`;
 result+=`<div class="section">바로가기</div><div class="rows">${app.screens.filter(x=>x!==s).slice(0,4).map((x,i)=>row(x,'다음 화면으로 이동',`route('${app.id}','${x}')`,['①','②','③','④'][i])).join('')}</div>`;
 result+=`<div class="actions"><button class="primary" onclick="route('${app.id}','${E(next(app,index))}')">${index===app.screens.length-1?'처음 화면으로':'다음 단계로'} →</button><button class="secondary" onclick="setResources()">${E(app.name)} 화면 전체 보기</button></div>`;
 return result;
}
function render(){let app=APPS.find(a=>a.id===appId);if(app){document.documentElement.style.setProperty('--accent',app.theme);document.documentElement.style.setProperty('--soft',app.theme+'18')}else{document.documentElement.style.setProperty('--accent','#4c60d5');document.documentElement.style.setProperty('--soft','#ecedff')}
 if(!app){root.innerHTML=`${head('과외 UI')}<div class="pad"><div class="eyebrow">ONE LEARNING SPACE</div><h2 class="headline">배움을 한곳에서<br>이어가세요.</h2><p class="sub">수학 풀이부터 어학 연습, 수업 자료까지 9가지 학습 화면을 둘러보세요.</p><div class="section">학습 앱 <small>9개 영역</small></div><div class="grid">${APPS.map(a=>`<button class="tile" style="--c:${a.theme}" onclick="route('${a.id}','${a.screens[0]}')"><span class="symbol">${a.icon?`<img src="icons/${a.id}.png" alt="">`:E(a.glyph)}</span><strong>${E(a.name)}</strong><span>${E(a.tag)} · ${a.screens.length}개 화면</span></button>`).join('')}</div></div><div class="foot"><button class="active" onclick="render()"><b>⌂</b>전체</button><button onclick="document.querySelector('.grid').scrollIntoView({behavior:'smooth'})"><b>◇</b>학습 앱</button></div>`;return}
 if(showResources){root.innerHTML=resourceScreen(app);return}
 let index=app.screens.indexOf(screen);if(index<0)index=0;
 let page=((window.EXTRA_PAGES||{})[app.id]||[]).find(x=>x.id===screen);
 root.innerHTML=`${head(page?.title||screen)}<main class="pad">${viewContent(app,screen,index)}</main>${nav(app)}`;
}
render();
