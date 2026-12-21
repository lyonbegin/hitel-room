(()=>{
// 과목, 학년, 분류, 상황, 커리큘럼, 시간표, 수업 시간, 차시별 활동
const courses=[
['수학','예비 고1','선행 방학 진학','겨울방학 8주,\n고등 수학 미리보기','공통수학1 첫걸음','8주',40,
'다항식 정리|같은 차수끼리 모아 덧셈과 곱셈을 계산해요./나머지정리|직접 나눈 나머지와 대입해서 구한 값을 비교해요./인수분해|공통인수와 곱셈공식을 구별해 식 6개를 분해해요./복소수|허수 단위를 사용해 음수의 제곱근을 나타내요./이차방정식|판별식으로 서로 다른 실근의 개수를 판단해요./이차함수와 부등식|그래프가 가로축 위에 있는 구간을 표시해요./순열과 조합|대표를 뽑는 경우와 줄을 세우는 경우를 비교해요./행렬|행과 열에 맞춰 두 행렬의 곱을 구하고 처음 틀린 식을 다시 풀어요.'],
['수학','고2','내신 시험 기출','시험까지 딱 2주','지수와 로그 내신 집중','2주',35,
'시험 범위 점검|교과서 범위에서 지수법칙과 로그 계산을 각각 3문제씩 풀어요./빈출 계산|밑을 통일하고 로그의 진수 조건을 표시해요./서술형 연습|지수방정식의 양변을 같은 밑으로 바꾸는 이유를 한 줄씩 적어요./실전 모의시험|25분 동안 10문제를 풀고 남은 10분에 틀린 조건을 찾아요.'],
['수학','중2','기초 복습 학습 결손','수학이 막히는 순간','일차함수 기초 다시 잡기','3주',25,
'좌표 읽기|학교에서 집까지의 시간과 거리를 순서쌍으로 적어요./변화율 구하기|두 점 사이의 가로 변화량과 세로 변화량을 비교해요./기울기와 절편|그래프 세 개에서 기울기와 세로축 절편을 표시해요./직선의 식|두 점을 지나는 직선의 식을 구해 그래프에 대입해요./교점 이해|두 요금제의 가격이 같아지는 순간을 찾아요./기초 확인|표와 그래프를 식으로 바꾸는 문제를 다시 풀어요.'],
['국어','중2','학교 내신 기출','우리 학교 시험 준비','교과서 문학과 서술형','2주',30,
'교과서 작품 고르기|시험 범위에 든 시와 소설을 한 편씩 골라요./시의 표현 읽기|말하는 이의 감정과 그 근거가 되는 시어를 연결해요./소설 속 갈등|인물의 행동과 갈등의 원인을 사건 순서로 정리해요./서술형 답안|수업 필기에서 핵심어를 찾아 근거가 포함된 두 문장으로 답해요.'],
['수학','중3','오답 복습 기초','자꾸 틀리는 문제','이차방정식 오답 클리닉','1주',20,
'오답 분류|최근 오답 5개를 전개 실수, 부호 실수, 공식 선택으로 나눠요./풀이 교정|같은 식을 인수분해와 근의 공식으로 각각 풀어요./변형 문제|상수항만 바꿔 새 문제를 만들고 두 근을 검산해요./다시 풀기|이전 풀이를 가리고 처음 고른 5문제를 다시 풀어요.'],
['영어','고1','기초 습관 듣기 방학','하루 20분 영어 듣기','짧은 대화에서 정답 찾기','4주',20,
'한 문장 받아쓰기|듣기 자료에서 놓친 단어를 소리와 철자로 구분해요./연결 발음|약하게 들리는 전치사와 관사를 표시하고 따라 읽어요./대화의 목적|첫 문장과 마지막 문장으로 요청과 제안을 구분해요./실전 청취|대화를 한 번만 듣고 시간, 장소, 이유를 적어 답과 대조해요.'],
['수학','중1','문제집 교재 기초','내 문제집으로 시작','문자와 식 한 권 완주','4주',30,
'진도표 만들기|가지고 있는 문제집의 문자와 식 단원을 네 구간으로 나눠요./문자로 나타내기|거리와 가격을 다룬 대표 예제의 수를 문자로 바꿔요./식의 값|음수를 대입할 때 괄호를 쓰고 계산 순서를 확인해요./일차식 계산|남은 문제에서 동류항을 묶고 표시해 둔 오답을 다시 풀어요.'],
['영어','중3','습관 시간 부족 기초','딱 15분만 공부할 때','하루 다섯 문장 독해','7일',15,
'주어와 동사|짧은 문장 다섯 개에서 주어와 본동사에 밑줄을 그어요./수식어 구분|전치사구를 괄호로 묶어 문장 뼈대만 읽어요./접속사|두 절의 관계를 원인과 대조로 나눠요./대명사|앞 문장에서 대명사가 가리키는 말을 찾아요./관계절|명사를 꾸미는 부분을 묶어 두 문장으로 풀어 써요./긴 문장 끊기|호흡 단위로 나눠 읽고 한 문장으로 요약해요./마무리 독해|새 지문 다섯 문장을 시간 안에 읽고 핵심을 적어요.'],
['국어','예비 중1','선행 진학 문법','중학교 입학 전 한 달','중학 국어 품사 입문','4주',25,
'단어의 갈래|동화 한 문단을 골라 사물과 동작을 나타내는 단어를 찾아요./체언과 조사|명사 뒤 조사를 바꾸고 문장의 의미가 어떻게 달라지는지 봐요./용언|동사와 형용사의 어간에 다른 어미를 붙여 봐요./품사 지도|짧은 글을 아홉 품사로 분류하고 헷갈린 두 단어를 비교해요.'],
['국어','고3','수능 모의고사 심화','모의고사 시간이 부족해요','비문학 독해 시간 단축','4주',35,
'읽기 속도 진단|한 지문을 읽는 시간과 문제를 푸는 시간을 따로 재요./구조 파악|비교, 인과, 문제 해결 구조를 문단별로 구분해요./선지 검증|선지의 한정 표현을 지문 속 문장과 일대일로 대조해요./실전 두 지문|두 지문을 연속으로 풀고 첫 주보다 오래 걸린 단계를 보완해요.'],
['수학','고2','공동 함께 비용 친구','친구와 같이 시작해요','수열의 규칙과 합','4주',30,
'규칙 찾아보기|각자 수열을 하나 만든 뒤 다음 항을 서로 예측해요./등차수열|첫째항과 공차를 바꿔 일반항 문제를 교환해요./등비수열|같은 비율로 늘어나는 두 사례의 공비를 비교해요./합 공식 설명|등차수열의 합을 짝짓기로 설명하고 각자 한 문제씩 검산해요.'],
['과학','고1','실험 내신 탐구 보고서','과학 보고서가 막힐 때','실험 설계와 자료 해석','3주',35,
'탐구 질문 만들기|빛의 세기와 태양전지 출력의 관계를 질문으로 적어요./변인 구분|바꿀 조건, 측정할 값, 일정하게 둘 조건을 표에 넣어요./그래프 읽기|관측값에 단위를 붙이고 두 축의 범위를 정해 그래프를 그려요./결론과 한계|결과가 가설을 지지하는지 판단하고 오차 원인을 하나 적어요.'],
['국어','초6','기초 독서 논술','읽어도 기억이 안 날 때','한 문단 한 문장 독서','3주',20,
'중심 낱말|설명문에서 두 번 이상 등장하는 주요 낱말을 표시해요./문장 고르기|예시 문장을 빼고 문단을 대표하는 한 문장을 찾아요./내 말로 쓰기|중심 문장을 가리고 같은 뜻을 다른 표현으로 적어요./한 편 요약|문단별 요약 세 개를 이어 글의 내용을 설명해요.'],
['영어','예비 고1','진학 선행 방학','고등 영어가 걱정될 때','고등 영어 구문 첫걸음','4주',30,
'문장 성분|주어, 동사, 목적어와 보어를 문장별로 구분해요./준동사|동명사와 부정사가 문장에서 하는 일을 표시해요./분사구문|축약된 구문을 접속사가 포함된 절로 바꿔요./고등 지문|긴 문장 두 개를 구문별로 끊고 글의 주제를 한 줄로 적어요.'],
['수학','고2','기초 개념 대수','지수와 로그가 처음이라면','지수와 로그 개념 입문','4주',25,
'거듭제곱|같은 수를 반복해서 곱한 식을 지수로 나타내요./지수의 확장|지수가 0, 음수, 분수일 때의 값을 표로 비교해요./로그의 뜻|2의 세제곱이 8이라는 식을 로그식으로 바꿔요./계산 법칙|곱과 몫의 로그를 풀어 쓰고 원래 지수식으로 검산해요.'],
['수학','고2','심화 상위권 1등급 대수','한 문제 더 맞히고 싶다면','지수와 로그 고난도 변형','3주',45,
'조건 추론|밑의 범위와 진수 조건으로 가능한 해를 먼저 좁혀요./치환 전략|같은 거듭제곱을 한 문자로 바꾸고 치환한 값의 범위를 적어요./그래프의 교점|매개변수에 따른 두 그래프의 교점 개수를 나눠 봐요./고난도 변형|원래 문제의 조건 하나를 변경해 답이 달라지는 이유를 설명해요.'],
['사회','고1','내신 지도 자료','지도로 읽는 통합사회','기후와 생활권 한눈에','3주',25,
'기후 그래프|두 도시의 월평균 기온과 강수량을 비교해요./생활 모습|기후와 주거 형태가 연결되는 사례를 지도에 표시해요./도시의 변화|교통망 자료를 읽고 통근 범위가 바뀐 이유를 적어요./자료형 문제|지도와 통계 표에서 같은 지역을 찾아 근거 두 개를 써요.'],
['영어','초6','용돈 미션 습관 단어','매일 조금씩 쌓는 습관','일주일 영어 단어 미션','7일',15,
'학교|교실에서 찾을 수 있는 물건 5개를 영어로 적어요./생활|일어날 때부터 등교까지의 동작 5개를 적어요./시간|요일과 시간을 넣어 내 일과를 말해요./음식|좋아하는 음식 다섯 가지로 짧은 문장을 만들어요./장소|집 근처 장소 이름을 적고 위치를 설명해요./복습|뜻을 가리고 이번 주 단어 중 헷갈린 10개를 다시 써요./주간 확인|가장 어려웠던 단어 다섯 개를 새 문장에 넣어요.'],
['사회','중3','내신 시험 벼락치기','내일이 시험이라면','사회 시험 전날 핵심 정리','하루',20,
'경제 용어|기회비용과 희소성을 짧은 사례에 연결해요./시장 그래프|수요가 늘거나 공급이 줄어든 상황을 따로 그려요./최종 확인|가격과 거래량의 변화를 설명하고 헷갈린 개념 세 개를 정리해요.'],
['영어','고2','학원 보충 복습 내신','학원 수업이 너무 빨라요','영어 본문 당일 복습','2주',20,
'필기 복원|오늘 이해가 안 된 문장 세 개를 수업 노트에서 골라요./해석 점검|주절과 종속절을 표시하고 해석을 필기와 대조해요./변형 대비|핵심 어휘를 유의어로 바꾸고 문장의 뜻을 비교해요./목표 점검|선택한 문장을 보지 않고 주요 표현을 말해요.'],
['사회','중2','역사 논술 기초','흐름으로 외우는 역사','중세 교역로와 문화 교류','3주',30,
'교역로 지도|육상과 해상 교역로의 주요 도시를 찾아요./사료 읽기|여행 기록에서 이동한 물품과 지역을 정리해요./교류의 영향|기술과 종교가 이동한 사례를 각각 하나씩 설명해요./역사 논술|교역이 지역 문화에 미친 영향을 두 가지 근거와 함께 써요.'],
['수학','고3','수능 입시 장기 계획 독학','수능까지 나만의 진도표','수능 수학 6주 독학 코스','6주',45,
'영역별 진단|기출 한 회의 오답을 대수, 미적분, 선택 과목별로 분류해요./지수와 로그|밑의 범위와 그래프를 이용해 부등식을 풀어요./수열|일반항과 부분합을 구분해 빈칸 추론 문제를 풀어요./미분|도함수의 부호를 표에 적고 극값의 위치를 확인해요./적분|두 곡선의 교점을 찾고 구간별 넓이를 계산해요./모의고사 재점검|새 기출을 풀고 처음 진단과 비교해 다음 달 계획을 세워요.'],
['과학','중2','기초 복습 생물','그림으로 배우는 과학','광합성과 식물의 호흡','2주',25,
'잎의 구조|잎 단면에서 기공과 엽록체의 위치를 그려요./광합성|빛이 있을 때 필요한 물질과 만들어지는 물질을 표시해요./식물의 호흡|낮과 밤에 기체가 이동하는 방향을 그림으로 비교해요./자료 해석|빛의 세기와 기포 수 그래프에서 증가가 멈추는 구간을 찾아요.'],
['수학','초6','복습 선행 학습 결손 진학','중학 수학 가기 전','분수부터 비례식까지','4주',25,
'분수의 나눗셈|막대 그림으로 나누는 수의 역수를 곱하는 이유를 알아봐요./소수의 나눗셈|나누는 수를 자연수로 바꾸고 몫을 어림해 봐요./비와 비율|지도 축척과 할인율을 분수와 백분율로 표현해요./비례식|같은 비율로 재료의 양을 바꾸는 문제를 풀어요.']
].map(([sub,grade,tags,need,title,term,min,raw],id)=>({id,sub,grade,tags,need,title,term,min,units:raw.split('/').map(t=>t.split('|'))}));

const paths={
home:'M3 10 12 3l9 7v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1Z',
book:'M12 6Q8 3 2 5v14q6-2 10 1 4-3 10-1V5q-6-2-10 1v14',
saved:'M6 3h12q1 0 1 1v17l-7-4-7 4V4q0-1 1-1Z',
search:'M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0Zm-2 5 6 6',
tune:'M3 7h4m4 0h10M3 17h10m4 0h4M11 7a2 2 0 1 1-4 0 2 2 0 1 1 4 0Zm6 10a2 2 0 1 1-4 0 2 2 0 1 1 4 0Z',
grid:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
down:'m6 9 6 6 6-6',prev:'m15 5-7 7 7 7',next:'m9 5 7 7-7 7',close:'M5 5l14 14M5 19 19 5',
bag:'M4 8h16l1 12H3ZM8 8V6a4 4 0 0 1 8 0v2',
exam:'M8 4H5a1 1 0 0 0-1 1v15a1 1 0 0 0 1 1h14V5q0-1-1-1h-2M9 2h6v4H9zM8 12l2 2 5-5M8 17h7',
spark:'m11 3 2.5 6.5L20 12l-6.5 2.5L11 21l-2.5-6.5L2 12l6.5-2.5ZM19 2v5m-2.5-2.5h5',
clock:'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0ZM12 6v6l4 3',
grad:'m2 8 10-5 10 5-10 5ZM6 10v6q6 5 12 0v-6m4-2v8',
group:'M13 9a5 5 0 1 0 0 6m-2 0a5 5 0 1 0 0-6M8 12h8',
coin:'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0ZM7 9l2.4 6 2.6-6 2.6 6L17 9M6 12h12',
compare:'M3 5h7v14H3zM14 5h7v14h-7ZM5.5 9h2m9 0h2m-13 4h2m9 0h2',menu:'M3 5h18M3 12h18M3 19h18',
check:'m4 12 5 5L20 6',remove:'M5 7h14M9 7V4h6v3M7 7l1 14h8l1-14M12 11v6'
};
const ic=(name,fill=false)=>`<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${paths[name]}" ${fill?'fill="currentColor"':''}/></svg>`;
const b=(act,str,cls='',label='')=>`<button type="button" class="${cls}" data-a="${act}" ${label?`aria-label="${label}"`:''}>${str}</button>`,icon=(a,i,label,f)=>b(a,ic(i,f),'icon',label),photo=id=>`<img src="./study-photos/${id}.webp" alt="">`,heading=(name,a='',lbl='전체보기')=>`<div class="title"><h2>${name}</h2>${a?b(a,lbl,'link'):''}</div>`;

const subjectArt={'수학':[2,15,4],'국어':[12,20,9],'영어':[5,7,12],'과학':[11,22],'사회':[16,8],'역사':[20,16],'도덕':[12,10],'체육':[13,21],'음악':[5,12],'미술':[20,2],'정보':[19,9],'기술·가정':[2,22],'실과':[22,10],'전문·진로':[11,19,22],'제2외국어':[5,16],'논술':[20,9],'일본어':[12,5],'중국어':[20,16],'융합':[11,19],'진로':[8,23],'공통 시험':[18]};


const known=[...new Set(window.SSAMLibrary.c.map(c=>c[5]))];
const subjects=['추천',...Object.keys(subjectArt).filter(s=>known.includes(s)),...known.filter(s=>!subjectArt[s])];
function finishChoice(){
 const token=new URLSearchParams(location.search).get('plan');
 if(!token||!/^[-a-f0-9]{36}$/.test(token))return;
 const entry='ssam:enroll:'+token;
 try{
  const id=sessionStorage.getItem(entry),plan=JSON.parse(localStorage.getItem('ssam:plan:'+token)||'null');
  if(!id||!plan||plan.choice!==id||plan.stage!=='confirmed')return;
  const cat=window.SSAMCourseCatalog,info=cat.courseInfo(id);
  if(!info||!cat.ensureMine(id))throw Error();
  if(!info.enrolled){
   const days=cat.dailyPlan(id);
   for(const d of days){
    const focus=plan.units?.[Math.min(plan.units.length-1,Math.floor(days.indexOf(d)*plan.units.length/days.length))]||plan.title;
    cat.updateDay(id,d.id,{...d,topic:(focus+' · '+plan.minutes+'분 · '+d.topic).slice(0,120),quantity:plan.quantity||d.quantity});
   }
  }
  if(!JSON.parse(localStorage.getItem('ssam-curriculum-shelf-v2')||'{}')[id])throw Error();
  sessionStorage.removeItem(entry);
  history.replaceState(null,'','?browse=1#learning/0/teachers');
  window.SSAMHub?.sync();drawMobileRoute();
 }catch{show('수업을 저장하지 못했어요','<p>저장 공간을 확인한 뒤 대화에서 다시 선택해 주세요.</p>')}
}
finishChoice();
const container=document.createElement('div');container.id='picture-home';
const strip=document.getElementById('subjects');
strip.after(container);
const mount=el=>{const shadow=el.attachShadow({mode:'open'});shadow.innerHTML='<link rel="stylesheet" href="./study.css?v=3"><div></div>';return shadow.querySelector('div')};
const body=mount(container),selector=mount(strip);
body.className='front';selector.className='selector';
let active='추천',slide=0,slides=[],goal='',cards=[];
const subPhoto=(s,n=0)=>{let pool=subjectArt[s]||[6];return pool[n%pool.length]};
const examples={
 '수학':['식은 아는데 응용이 어려워요','계산 실수가 자꾸 반복돼요','서술형 풀이 순서가 헷갈려요'],
 '국어':['비문학을 읽는 데 오래 걸려요','시에서 표현법을 찾고 싶어요','문법 문제만 자꾸 틀려요'],
 '영어':['긴 문장을 어디서 끊어 읽을까요?','듣기에서 숫자를 자꾸 놓쳐요','외운 단어를 문장에 써 보고 싶어요'],
 '과학':['실험 그래프를 읽기 어려워요','공식이 왜 그런지 알고 싶어요','탐구 보고서를 처음 써 봐요'],
 '역사':['사건의 순서가 헷갈려요','사료에서 시대 단서를 찾고 싶어요','지도와 함께 한국사를 정리할래요'],
 '사회':['그래프와 지도를 같이 읽고 싶어요','경제 용어를 사례로 배우고 싶어요','사회 이슈로 토론을 준비할래요'],
 '도덕':['딜레마에서 내 의견을 말하고 싶어요','사상가별 입장이 헷갈려요','생활 속 윤리 사례를 찾아볼래요'],
 '체육':['경기 규칙을 쉽게 익히고 싶어요','운동 원리를 이해하고 싶어요','수행평가 준비 순서를 짜고 싶어요'],
 '음악':['악보의 리듬을 읽고 싶어요','음악을 듣고 악기를 구별할래요','감상문에 쓸 표현이 부족해요'],
 '미술':['원근법을 그림으로 익힐래요','색 조합이 어려워요','작품 설명을 자연스럽게 쓰고 싶어요'],
 '정보':['반복문과 조건문이 헷갈려요','코드에서 오류를 찾고 싶어요','알고리즘 대회를 준비할래요'],
 '기술·가정':['설계도를 읽는 연습을 하고 싶어요','영양소를 고려해 식단을 짤래요','생활 속 발명 주제를 찾고 싶어요'],
 '실과':['간단한 바느질 순서를 배울래요','식물 관찰 기록을 쓰고 싶어요','블록 코딩을 처음 시작해요'],
 '전문·진로':['회로이론의 기초를 배우고 싶어요','건설관리 분야가 궁금해요','전공 용어를 사례로 익힐래요'],
 '제2외국어':['발음부터 따라 하고 싶어요','단어로 짧은 대화를 만들래요','교과서 본문을 읽고 싶어요'],
 '논술':['제시문 두 개를 비교하고 싶어요','주장에 맞는 근거를 찾고 싶어요','시간 안에 한 편을 완성할래요'],
 '일본어':['히라가나부터 읽고 싶어요','일상 회화를 연습할래요','JLPT 독해가 어려워요'],
 '중국어':['성조 구분이 어려워요','중국어로 자기소개를 할래요','HSK 듣기와 독해를 준비할래요'],
 '융합':['과학과 예술을 연결해 볼래요','데이터로 환경 문제를 알아볼래요','탐구 주제를 보고서로 발전시킬래요'],
 '진로':['관심 직업을 탐구 보고서로 쓸래요','면접에서 강점을 말하고 싶어요','내 관심사에 맞는 전공을 찾을래요'],
 '공통 시험':['모의고사 시간 배분이 어려워요','시험 직전 오답을 정리할래요','과목별 약점을 먼저 찾고 싶어요']
};
const goals={
 '내신':['중간고사까지 딱 2주 남았어요','교과서와 프린트를 함께 볼래요','서술형에서 깎이는 점수를 줄일래요'],
 '수능':['모의고사 시간이 부족해요','기출에서 틀린 유형만 다시 풀래요','목표 등급에 맞춰 6주 계획을 짜 주세요'],
 '문제집':['풀다 만 문제집을 끝내고 싶어요','틀린 문제만 골라 복습할래요','지금 쓰는 교재로 매일 두 쪽씩 풀래요'],
 '짧은 수업':['등교 전 10분, 개념 하나만 볼래요','15분 동안 세 문제만 풀래요','잠들기 전 20분, 오늘 배운 걸 복습할래요'],
 '전체 강좌':['내 수준부터 확인하고 싶어요','이번 학기 취약 단원을 채워 주세요','다음 학기를 미리 준비하고 싶어요'],
 '선행':['방학 동안 다음 학기를 준비할래요','선행 전에 놓친 기초부터 채울래요','다음 단원 핵심만 먼저 볼래요'],
 '복습':['어제 배운 내용을 확인할래요','자주 틀리는 유형만 풀래요','한 단원을 짧게 정리하고 싶어요'],
 '심화':['기본 문제는 쉬운데 응용이 어려워요','풀이를 두 가지 방법으로 배울래요','고난도 기출에 도전할래요']
};
const aim=['개념','복습','심화'];
const quick=[['exam','내신','#3868ea','#edf2ff'],['grad','수능','#8451d8','#f4efff'],['book','문제집','#ac6911','#fff5de'],['clock','짧은 수업','#d95639','#fff0ea'],['grid','전체 강좌','#047f88','#e6f6f5']];
const skills=()=>'<div class="quick">'+quick.map(([i,s,c,bg])=>b('goal:'+s,'<i style="--t:'+bg+';--c:'+c+'">'+ic(i)+'</i>'+s,goal===s?'on':'')).join('')+'</div>';
const label=()=>active==='추천'?'':active;
const grade=()=>profile?.level&&profile.grade?profile.level+profile.grade:'';
const presets=[['내신','수학',1],['복습','국어',12],['개념','영어',5],['선행','과학',22]];
function promptFor(s,g,need,img,extra={}){
 const subject=s||'',lev=grade()||extra.grade||'';
 const title=need.replace(/\n/g,' ');
 const target=[lev,subject,g].filter(x=>x&&x!=='전체 강좌').join(' · ');
 const request=(target?target+' 공부를 도와줘. ':'')+title+(/[.?!요]$/.test(title)?' ':'. ')+(extra.topic?extra.topic+' 중심으로 ':'')+'내 수준과 일정에 맞는 수업을 추천해 줘.';
 return {subject,goal:g,title,request,img,caption:target||'1:1 쌤',minutes:Number(title.match(/(\d+)분/)?.[1]||extra.minutes||20),...extra,grade:lev}
}
function topic(i){
 const c=courses[i];
 return promptFor(c.sub,({0:'선행',1:'내신',3:'내신',4:'복습',6:'문제집',8:'선행',9:'수능',13:'선행',15:'심화',18:'내신',21:'수능',23:'선행'})[i]||'개념',c.need,i,{grade:c.grade,topic:c.title,minutes:c.min,units:c.units.map(u=>u[0]),period:c.term})
}
function choices(){
 const sub=label(),lines=goal?goals[goal]:(examples[sub]||goals['전체 강좌']);
 const art={'내신':[1,3,18],'수능':[9,4,21],'문제집':[6,19,2],'짧은 수업':[5,7,17],'전체 강좌':[2,12,0],'선행':[8,23,13],'복습':[12,4,19],'심화':[15,11,9]};
 return lines.map((t,n)=>promptFor(sub,goal||aim[n],t,goal?art[goal][n]:subPhoto(sub,n)))
}

const register=x=>'ask:'+(cards.push(x)-1);
const scene=x=>b(register(x),photo(x.img)+'<small>'+esc(x.caption)+'</small><b>'+esc(x.title)+'</b>','scene');
const row=x=>b(register(x),photo(x.img)+'<span><small>'+esc(x.caption)+'</small><b>'+esc(x.title)+'</b><small>'+esc(x.topic||'1:1 쌤과 수업 정하기')+'</small></span>','line');
function setTabs(){
 selector.innerHTML=`<div class="rail tabs">${subjects.map(s=>b('tab:'+s,s,s===active?'active':'')).join('')}</div>${icon('subjects','down','과목 전체 펼치기')}`;
 const a=selector.querySelector('.active'),p=a.parentElement;a.setAttribute('aria-current','true');
 requestAnimationFrame(()=>{if(a.isConnected)p.scrollLeft=Math.max(0,a.offsetLeft-p.offsetLeft-p.clientWidth/2+a.offsetWidth/2)});
}
function draw(){
 const slot=body.querySelector('.slides');if(!slot||!slides.length)return;
 slide=(slide+slides.length)%slides.length;
 const c=slides[slide];
 slot.innerHTML=b(c.key,`${photo(c.img)}<small>${esc(c.caption)}</small><strong>${esc(c.title)}</strong><b>1:1 쌤과 시작하기</b>`,'hero'+(c.title.length>22?' long':''))+(slides.length>1?`<span class="count">${slide+1} / ${slides.length}</span><div class="dots">${icon('prev','prev','이전 추천')}${icon('next','next','다음 추천')}</div>`:'');
}

function begin(x){
 const id=crypto.randomUUID(),listKey='oiu:v2:threads';
 const thread={id,title:x.title,createdAt:new Date().toISOString()};
 try{
  const rows=JSON.parse(localStorage.getItem(listKey)||'[]');
  const item={...x,id,stage:'explore',page:0};
  delete item.key;
  localStorage.setItem('ssam:plan:'+id,JSON.stringify(item));
  localStorage.setItem(listKey,JSON.stringify([thread,...rows].slice(0,50)));
  sessionStorage.setItem('ssam:start:'+id,'1');
  sessionStorage.setItem('ssam:home:last',JSON.stringify({active,goal,slide,y:scrollY}));
 }catch{show('대화를 열 수 없어요','<p>브라우저 저장 공간을 확인한 뒤 다시 시도해 주세요.</p>');return}
 location.assign('../../intelligent-ui/?ssam=1&thread='+encodeURIComponent(id));
}
function resume(){
 try{
 const t=JSON.parse(localStorage.getItem('oiu:v2:threads')||'[]').filter(t=>localStorage.getItem('ssam:plan:'+t.id)&&/^[a-z0-9-]+$/i.test(t.id)).slice(0,2);
 return t.length?heading('이어서 수업 정하기')+'<div class="resumes">'+t.map(r=>b('resume:'+r.id,ic('spark')+'<span>'+esc(r.title)+'</span>','resumePlan')).join('')+'</div>':'';
 }catch{return ''}
}
const chips=()=>heading('전체 과목')+'<div class="wrap">'+subjects.slice(1).map(t=>b('tab:'+t,t,'chip')).join('')+'</div>';
function render(){
 const home=currentMobileRoute()==='home'&&!exampleMode();
 document.body.classList.toggle('ss-front',home);
 if(!home){container.hidden=true;if(exampleMode())selector.innerHTML='<slot></slot>';return}
 container.hidden=false;setTabs();cards=[];
 const front=!label()&&!goal;
 let html='';
 if(front){
  const personalized=grade()?courses.filter(x=>x.grade===grade()).map(c=>topic(c.id)):[];
  const pref=profile?.books?.length?data[profile.books[0]]?.[0]:window.SSAMCourseCatalog.profileSubject(profile?.academy)?.subject;
  const mixed=presets.map(([g,s,i],n)=>promptFor(s,g,examples[s][n%3],i));
  if(examples[pref])mixed.unshift(promptFor(pref,'복습',examples[pref][1],subPhoto(pref)));
  slides=(grade()?[...personalized,...mixed]:[0,5,8,11,16].map(topic)).slice(0,5);
  slides.forEach(c=>c.key=register(c));
  html='<div class="slides"></div>'+skills()+resume();
  const needed=grade()?[promptFor('','내신','시험까지 딱 2주',1),promptFor('','짧은 수업','딱 15분만 공부할 때',7),promptFor('국어','내신','우리 학교 시험 준비',3),promptFor('','복습','자꾸 틀리는 문제',4)]:[1,7,3,4].map(topic);
  html+=heading('지금 내게 필요한 공부')+'<div class="grid">'+needed.map(scene).join('')+'</div>';
  if(profile?.school)html+=heading('우리 학교 시험 준비','route:school','학교정보')+row(promptFor('','내신','우리 학교 시험 범위에 맞춰 준비할래요',3));
  html+=heading('내 문제집 그대로','goal:문제집','예시 보기');
  const books=(profile?.books||[]).slice(0,2).map(i=>data[i]).filter(Boolean);
  html+=books.length?books.map(d=>row(promptFor(d[0],'문제집',(catalogue[d[0]]?.[0]?.title||d[0]+' 교재')+'로 진도를 짜 주세요',6))).join(''):row(grade()?promptFor('','문제집','한 권을 끝까지 풀고 싶어요',6):topic(6));
  html+=heading('새 학기를 한발 먼저','goal:선행','예시 보기')+'<div class="grid">'+(grade()?[promptFor('수학','선행','다음 학기 수학 미리보기',0),promptFor('영어','선행','새 교과서 영어 구문 익히기',13)]:[13,23].map(topic)).map(scene).join('')+'</div>';
  html+=heading('친구와 함께 수강하기','route:together','공부방 보기')+b('route:together',photo(10)+'<small>5명이 한 강좌를 나눠서</small><b>수강료는 함께, 진도는 각자</b>','banner');
  if(!profile||profile.level==='고')html+=heading('수능까지 한 걸음씩','goal:수능','예시 보기')+[9,21].map(i=>row(topic(i))).join('');
  html+=heading('이번 주 용돈미션','route:missions','약속 보기')+b('route:missions',photo(17)+'<small>공부한 날을 기록해요</small><b>이번 주 공부 약속</b>','banner');
  html+=heading('공부 목적별로 찾기')+'<div class="wrap">'+Object.keys(goals).map(t=>b('goal:'+t,t,'chip')).join('')+'</div>'+chips();
  html+='<div class="foot">'+b('route:school','학교정보')+b('route:books','자료탐색')+b('example','체험 예시 불러오기')+'</div>';
 }else{
  const picked=choices(),name=[label(),goal].filter(Boolean).join(' · ');
  slides=[picked[0]];slides[0].key=register(slides[0]);
  html='<div class="slides"></div>'+skills()+heading(name+' 수업 예시','tab:추천','추천 홈')+
   '<div class="grid">'+picked.slice(1).map(scene).join('')+'</div>'+
   b(register(promptFor(label(),goal,'내게 맞는 '+name+' 수업을 같이 정하고 싶어요',0)),ic('spark')+'다른 수업을 1:1 쌤과 찾기','personal')+
   '<div class="wrap">'+['선행','복습','심화'].map(t=>b('goal:'+t,t,'chip'+(goal===t?' active':''))).join('')+b('subjects','전체 과목','chip')+'</div>'+resume();
 }
 body.innerHTML=html;draw();scrollState()
}
function act(key){
 const [a,x]=key.split(':');
 if(a==='tab'||a==='goal'){
  if($('sheet').open)$('sheet').close();
  if(a==='tab'){active=x;goal=''}else{goal=goal===x?'':x}
  slide=0;render();window.scrollTo({top:0,behavior:'instant'});scrollState();return
 }
 if(a==='ask')return begin(cards[+x]);
 if(a==='resume')return location.assign('../../intelligent-ui/?ssam=1&thread='+encodeURIComponent(x));
 if(a==='route')return goMobileRoute(x);
 if(a==='example')return document.querySelector('[data-home-action="load-samples"]')?.click();
 if(a==='subjects'){show('전체 과목',`<div class="allsubs">${subjects.map(s=>`<button data-ss="tab:${s}" aria-pressed="${s===active}">${s}</button>`).join('')}</div>`);return}
 if(a==='next'||a==='prev'){slide+=a==='next'?1:-1;draw();return}
}
for(const root of [body,selector])root.addEventListener('click',e=>{const target=e.target.closest('[data-a]');if(target){e.stopPropagation();act(target.dataset.a)}});
$('sheet').addEventListener('click',e=>{const b=e.target.closest('[data-ss]');if(b)act(b.dataset.ss)});
let start=null;
body.addEventListener('touchstart',e=>{start=e.target.closest('.slides')?e.touches[0]:null},{passive:true});
body.addEventListener('touchend',e=>{if(!start)return;let t=e.changedTouches[0],dx=t.clientX-start.clientX;if(Math.abs(dx)>55&&Math.abs(dx)>Math.abs(t.clientY-start.clientY))act(dx>0?'prev':'next');start=null},{passive:true});
window.addEventListener('hashchange',render);
window.addEventListener('pageshow',()=>{
 let y=0;try{
 const last=JSON.parse(sessionStorage.getItem('ssam:home:last')||'null');
 sessionStorage.removeItem('ssam:home:last');
 if(last&&currentMobileRoute()==='home'&&subjects.includes(last.active)&&(!last.goal||Object.hasOwn(goals,last.goal))){
  active=last.active;goal=last.goal;slide=last.slide;y=last.y;
 }
 }catch{}
 render();if(y)requestAnimationFrame(()=>scrollTo(0,y))
});
window.addEventListener('ssam:profile',()=>{active='추천';slide=0;goal="";queueMicrotask(render)});
document.addEventListener('DOMContentLoaded',render);
render();
})();
