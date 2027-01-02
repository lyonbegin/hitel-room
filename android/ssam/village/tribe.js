// 몬 24마리의 종족과 능력. 엔진(eco.js), 게임 화면(screen.js), 앱(Tribes.kt)이 모두 이 표 하나를 쓴다. 고치면 npm run build가 Tribes.kt도 다시 쓴다
// t: 종족, s: 힘·빠르기·꾀(1~5, 합은 9), k: 특기의 이름, say: 카드에 쓰는 특기, en: Gemma에게 알려 주는 특기, lean: 다 하는 몬이 그나마 잘하는 일, p: 성격
(r=>{const w=(n,t,s,k,say,en,p,lean=-1)=>({n,t,s,k,say,en,p,lean});
r.TRIBE={
 tribes:[
  {n:'캐는 몬',i:'M4 10C8 5 16 5 20 10M12 7V21',c:'#3f9d5f',can:['돌, 흙, 나무, 철 캐기','밭과 숲 가꾸기'],no:['공장 돌리기','짓기','시장에서 사고팔기'],en:'DIGGER'},
  {n:'만드는 몬',i:'M4 21V11L9 14V11L14 14V11L20 14V21Z',c:'#d0533f',can:['벽돌, 널빤지, 철, 유리 만들기','빵과 간식 만들기'],no:['캐기','짓기','시장에서 사고팔기'],en:'MAKER'},
  {n:'짓는 몬',i:'M4 21V10L12 4L20 10V21M9 21V14H15V21',c:'#3a78c9',can:['시설과 땅 짓기, 고치기','물과 전기 대기'],no:['캐기','공장 돌리기','시장에서 사고팔기'],en:'BUILDER'},
  {n:'파는 몬',i:'M3 5H6L8 15H18L20 8H7M8 19H10M16 19H18',c:'#d79a1e',can:['중앙 시장에서 사고팔기','이웃의 짐 나르기'],no:['캐기','공장 돌리기','짓기'],en:'TRADER'},
  {n:'다 하는 몬',i:'M12 3L14.5 9.5L21 12L14.5 14.5L12 21L9.5 14.5L3 12L9.5 9.5Z',c:'#7d8794',can:['캐기, 만들기, 짓기, 팔기를 모두'],no:['전문 몬만큼 하기 (20~30%만 해요)'],en:'ALL-ROUNDER'}],
 jobs:['캐기','만들기','짓기','팔기'],stats:['힘','빠르기','꾀'],
 // 종족마다 힘, 빠르기, 꾀가 하는 일
 what:[['하루에 나오는 양','걷고 캐는 속도','비료와 씨앗을 아낌'],['하루에 만드는 양','걷고 일하는 속도','재료를 아낌'],['지은 것이 오래감','걷고 짓는 속도','남은 재료를 돌려줌'],['한 번에 지는 짐','걷는 속도','값을 더 받음'],['하는 일의 양','걷는 속도','재료와 값을 아낌']],
 moods:['성격이 급해요. 재료를 조금만 쌓고 크게 빌려요','꼼꼼해요. 재료를 넉넉히 쌓고 덜 빌려요','욕심이 많아요. 삯을 많이 받고 크게 빌려요','다정해요. 삯을 적게 받아요','느긋해요. 저녁에 일찍 쉬어요'],
 moodEn:['impatient: you keep little stock and borrow boldly','careful: you keep a lot of stock and borrow little','greedy: you ask high fees and borrow boldly','kind: you ask low fees','easygoing: you stop work early in the evening'],
 who:[
  w('토리봉',4,[3,3,3],'help','캐기를 그나마 잘해요. 캐는 몬을 도와요','best at digging among all-rounders',0,0),
  w('퐁이',2,[3,3,3],'well','우물에서 물이 절반 더 나와요','your well gives 50% more water',3),
  w('별콩',3,[1,4,4],'star','값이 떨어진 날에도 제값을 받아요','you get the usual price even when the market price is low',1),
  w('막둥이',4,[4,2,3],'help','만들기를 그나마 잘해요. 만드는 몬을 도와요','best at making among all-rounders',0,1),
  w('갯돌',3,[2,2,5],'flat','많이 팔아도 값이 덜 떨어져요','selling much at once lowers your price only half as much',2),
  w('뿌리사슴',0,[3,4,2],'grove','숲에서 나무가 40% 더 나와요','your tree grove gives 40% more',3),
  w('솜구름',2,[2,5,2],'vane','풍차가 전기를 절반 더 내요','your windmill gives 50% more power',4),
  w('딸랑이',3,[2,4,3],'inn','이웃을 재워 줘요. 이웃은 다섯 시간만 자도 되고 하루 1원을 내요','you run an inn: neighbours sleep less and pay you 1 won a day',4),
  w('이끼북',0,[4,1,4],'moss','밭과 숲에 비료가 절반만 들어요','your fields and grove need half the compost',3),
  w('몽글이',0,[2,2,5],'seed','씨앗이 안 들어요','you never need seeds',1),
  w('붕붕콩',0,[1,5,3],'farm','밭과 온실에서 40% 더 거둬요','your fields and greenhouse give 40% more',0),
  w('두더기',0,[5,2,2],'mole','돌과 철이 30% 더 나와요','your stone quarry and iron mine give 30% more',1),
  w('흙뭉이',1,[4,2,3],'clay','찰흙이 절반만 들어요','you need half the clay',1),
  w('가마동',1,[3,2,4],'fire','불을 쓰는 곳에 나무가 안 들어요','your kiln, smithy, glass workshop and bakery need no wood',0),
  w('대장쿵',1,[5,1,3],'iron','철과 부품을 40% 더 만들어요','your smithy and part workshop give 40% more',2),
  w('갉작이',1,[2,4,3],'wood','나무와 널빤지가 절반만 들어요','you need half the wood and planks',1),
  w('찌릿콩',2,[2,4,3],'line','수로와 전기선을 재료 없이 이어요','you lay pipes and power lines without materials',0),
  w('딸깍이',1,[2,5,2],'twice','공장이 저녁에 한 번 더 만들어요','your places make half as much again every evening',1),
  w('다리몽',2,[4,3,2],'land','땅과 계단을 재료 없이 놓아요','you lay land and stairs without materials',3),
  w('뚝딱콩',2,[4,4,1],'quick','집을 짓는 시간이 절반이에요','you build places in half the time',0),
  w('책갈피',4,[2,3,4],'help','짓기를 그나마 잘해요. 짓는 몬을 도와요','best at building among all-rounders',1,2),
  w('수레몽',3,[5,2,2],'cart','짐을 절반 더 실어요','you carry 50% more',0),
  w('흥정게',3,[2,3,4],'deal','시장에서 20% 싸게 사 와요','you buy 20% cheaper at the central market',2),
  w('둥둥이',4,[2,5,2],'help','팔기를 그나마 잘해요. 파는 몬을 도와요','best at trading among all-rounders',3,3)]};
for(const q of r.TRIBE.who)if(q.s.reduce((a,b)=>a+b)!=9)throw Error('점수 합이 9가 아님 '+q.n)})(globalThis);
