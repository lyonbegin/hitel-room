// A single lesson bank is shared by the class, tutor, study room and mission.
const lessons=(()=>{
const pairs=`postpone|연기하다
achieve|달성하다
evidence|증거
contrast|대조
maintain|유지하다
consequence|결과
accurate|정확한
approach|접근법
submit|제출하다
improve|개선하다
prevent|예방하다
influence|영향
similar|비슷한
unique|독특한
gradually|점차
predict|예측하다
consider|고려하다
emphasize|강조하다
assume|가정하다
compare|비교하다
conclude|결론짓다
support|뒷받침하다
decline|감소하다
complex|복잡한
require|요구하다
develop|발전시키다
recognize|알아보다
significant|중요한
efficient|효율적인
essential|필수적인
purpose|목적
available|이용 가능한
specific|구체적인
frequent|빈번한
benefit|이익
solution|해결책
reduce|줄이다
increase|증가하다
instead|대신에
despite|~에도 불구하고
include|포함하다
describe|묘사하다
notice|알아차리다
opportunity|기회
interpret|해석하다
determine|결정하다
indicate|나타내다
occur|발생하다
contain|담고 있다
depend|의존하다
however|그러나
therefore|그러므로
moreover|게다가
otherwise|그렇지 않으면
meanwhile|그동안에
finally|마침내
especially|특히
although|비록 ~이지만
because|왜냐하면
rather|오히려`.split('\n').map(x=>x.split('|'))
const poem=[
 ['달빛이 내 창문을 두드렸다.','의인법','달빛이 사람처럼 행동해요.'],
 ['하얀 나비처럼 눈송이가 날린다.','직유법','‘처럼’으로 두 대상을 연결했어요.'],
 ['내 마음은 고요한 우물이다.','은유법','마음을 곧바로 우물에 빗댔어요.'],
 ['천 번을 불러도 대답이 없다.','과장법','부른 횟수를 크게 부풀려 표현했어요.'],
 ['기다린다. 해 질 때도, 날 밝을 때도 기다린다.','반복법','같은 서술어가 되풀이돼요.'],
 ['풀잎은 수줍게 고개를 숙였다.','의인법','풀잎에 사람의 감정을 주었어요.'],
 ['골목은 길고 가느다란 강이다.','은유법','골목과 강을 같은 대상으로 표현했어요.'],
 ['바람이 비단결같이 부드럽다.','직유법','‘같이’라는 말이 단서예요.'],
 ['빗소리가 온 세상을 삼킬 만큼 크다.','과장법','소리의 크기를 실제보다 과장했어요.'],
 ['걷자, 골목을 걷자, 집까지 걷자.','반복법','같은 말의 반복이 운율을 만들어요.']
]
const times=[[15,30,45,60],[12,25,30,40],[13,20,25,30]], sizes=[[10,20,30,40],[14,30,40,50],[1,3,4,5]]
const modes=['기본','시험 대비','방학']
const topics=[['개념 확인','기본 연습','유형 익히기','응용하기','종합 복습','오답 점검','주간 확인'],['범위 진단','빈출 유형','실전 연습','서술형 대비','모의시험','취약 유형','재시험'],['선행 개념','예습','기초 다지기','확장 연습','자율 탐구','복습','주간 점검']]
function spec(plan,id,day){
 const g=[1,2].includes(id)?id:0,level=plan.level-1,qty=Math.ceil(sizes[g][level]/(day===5?3:day===6?2:1))
 return {id,day,key:id+'-'+day,qty,unit:['문제','단어','지문'][g],min:Math.max(5,Math.round(times[g][level]*(day===5?.8:day===6?.7:1))),name:topics[plan.mode||0][day]}
}
function quiz(task,index,level,part=0){
 const {id,day}=task, i=index+day*13+part*7+(level-1)*3
 let q,a,other,hint,lead=''
 if(id===1){
  const t=i%pairs.length,c=(day+level)%3===0?1:0
  lead=c?'뜻에 맞는 영어 단어를 고르세요.':'단어의 뜻을 고르세요.'
  q=pairs[t][c];a=pairs[t][1-c];other=[pairs[(t+7)%pairs.length][1-c],pairs[(t+19)%pairs.length][1-c]]
  hint='짝이 되는 표현은 ‘'+a.slice(0,Math.ceil(a.length/2))+'…’로 시작해요.'
 }else if(id===2){
  lead='가장 두드러지는 표현법은 무엇인가요?'
  const v=poem[(i+day)%poem.length];q='“'+v[0]+'”';a=v[1];hint=v[2]
  other=['직유법','은유법','반복법','과장법','의인법'].filter(x=>x!==a)
  other=[other[i%4],other[(i+1)%4]]
 }else if(id===3){
  const k=1+i%9,fn=['sin','cos','tan'][Math.floor(i/9)%3],u=fn==='tan'?1:2
  q='y = '+fn+'('+(k===1?'':k)+'x)의 기본 주기는?'
  const angle=x=>(x===1?'':x)+'π'+(k===1?'':' / '+k)
  a=angle(u);other=[angle(u===2?1:2),angle(4)];hint=fn+'의 기본 주기는 '+(u===1?'π':'2π')+'예요. x의 계수로 나눠 보세요.'
 }else if(id===4){
  const k=2+i%12, reverse=i%2
  lead='같은 별 주위를 도는 두 행성의 운동'
  q=reverse?'궤도 긴반지름의 비가 1 대 '+k*k+'일 때 공전 주기의 비는?':'공전 주기의 비가 1 대 '+k**3+'일 때 궤도 긴반지름의 비는?'
  a='1 대 '+(reverse?k**3:k*k);other=['1 대 '+k,'1 대 '+(reverse?k*k:k**3)]
  hint='케플러 제3법칙에 따라 공전 주기의 제곱은 긴반지름의 세제곱에 비례해요.'
 }else if(id===5){
  const k=2+i%13,z=2+i%5
  lead='파이썬 코드의 실행 결과를 고르세요.'
  q='sum(range('+z+', '+(k+z)+'))';a=k*(2*z+k-1)/2;other=[a+k+z,a-z];hint='처음 값은 포함하고 마지막 값은 제외해요. 총 '+k+'개를 더해 보세요.'
 }else{
  const start=2+i%17,step=2+Math.floor(i/3)%7+(level-1),nth=4+i%6
  lead='등차수열의 규칙을 찾아보세요.'
  if((level>1||day>=3)&&i%2){q='첫째항이 '+start+'이고 공차가 '+step+'인 수열의 제'+nth+'항은?';a=start+(nth-1)*step;hint='첫째항에서 시작해 공차를 '+(nth-1)+'번 더해요.'}
  else{q=[start,start+step,start+step*2,start+step*3,'?'].join(', ');a=start+step*4;hint='이웃한 두 수의 차가 '+step+'로 일정해요.'}
  other=[a+step,a-step]
 }
 const right=(i*7+Math.floor(i/3)+id)%3
 other.splice(right,0,a)
 return {lead,q,answers:other.map(String),right,hint}
}
return {spec,quiz,modes}
})()
