// Weekly workload only. The assigned teacher conducts the lesson.
const lessons=(()=>{
const times=[[15,30,45,60],[12,25,30,40],[13,20,25,30]], sizes=[[10,20,30,40],[14,30,40,50],[1,3,4,5]]
const modes=['기본','시험 대비','방학']
const topics=[['개념 확인','기본 연습','유형 익히기','응용하기','종합 복습','오답 점검','주간 확인'],['범위 진단','빈출 유형','실전 연습','서술형 대비','모의시험','취약 유형','재시험'],['선행 개념','예습','기초 다지기','확장 연습','자율 탐구','복습','주간 점검']]
function spec(plan,id,day){
 // Existing examples retain their original commitments. New agreements track one teacher goal per course and day.
 if(plan.source==='learning')return {id,day,key:id+'-'+day,qty:1,unit:'개 목표',min:1,name:'하루 목표'}
 const g=SSAMLearning.kind(id),level=plan.level-1,qty=Math.ceil(sizes[g][level]/(day===5?3:day===6?2:1))
 return {id,day,key:id+'-'+day,qty,unit:['문제','단어','지문'][g],min:Math.max(5,Math.round(times[g][level]*(day===5?.8:day===6?.7:1))),name:topics[plan.mode||0][day]}
}
return {spec,modes}
})()
