// 앱 소스에 적힌 요구 글을 그대로 가져온다. 도구와 앱의 글이 어긋나지 않게 손으로 옮겨 적지 않는다
import {readFileSync as r,writeFileSync as w} from "node:fs";
const A=new URL("../../android/ssam/app/src/main/",import.meta.url).pathname,K=A+"kotlin/com/hitel/ssam/";
const raw=(f,name)=>{const m=r(K+f,"utf8").match(new RegExp(`const val ${name}="""([\\s\\S]*?)"""`));if(!m)throw Error(name+"를 찾지 못했어요");return m[1]};
const str=(t)=>JSON.parse('"'+t+'"');
const rm=r(K+"ReaderModel.kt","utf8"),tm=r(K+"TutorModel.kt","utf8"),lp=r(K+"LessonPlay.kt","utf8");
const pick=(s,re,n)=>{const m=s.match(re);if(!m)throw Error(n+"를 찾지 못했어요");return m[1]};
const trim=t=>{const L=t.split("\n");if(!L[0].trim())L.shift();if(!L.at(-1).trim())L.pop();const n=Math.min(...L.filter(x=>x.trim()).map(x=>x.match(/^ */)[0].length));return L.map(x=>x.slice(n)).join("\n")};
const intro=tm.match(/val intro=prompt\+"((?:[^"\\]|\\.)*)"\+\(if\(asking\)"" else "(?:[^"\\]|\\.)*"\)\+"((?:[^"\\]|\\.)*)"/);if(!intro)throw Error("intro");
const body=pick(lp,/fun solve\(problem:String,answer:String\)=HEAD\+"""([\s\S]*?)""".trimIndent/,"채점");
const coaches=[...r(K+"Coach.kt","utf8").matchAll(/Coach\("(\w+)","([^"]+)","[^"]*","([^"]*)","([^"]*)",(\d+),\w+,"([^"]*)"/g)].map(m=>({id:m[1],name:m[2],style:m[3],load:m[4],rule:m[6]}));
w(new URL("prompts.json",import.meta.url),JSON.stringify({
  ui:r(A+"assets/openui-prompt.txt","utf8"),intro:str(intro[1])+str(intro[2]),
  result:trim(pick(tm,/오늘의 학습 "\+json\.toJson\(d\)\+"""([\s\S]*?)""".trimIndent\(\)/,"결과")),
  answer:str(pick(tm,/if\(row\.bookId!=null\)"((?:[^"\\]|\\.)*)" else ""\)/,"답")),
  find:raw("Sheet.kt","FIND"),paint:raw("Sheet.kt","PAINT"),plan:raw("Sheet.kt","PLAN"),socrates:raw("ReaderModel.kt","SOCRATES"),
  planHead:str(pick(rm,/if\(plan\.isEmpty\(\)\)"" else "((?:[^"\\]|\\.)*)"\+plan/,"계획 머리")),
  lead:str(pick(rm,/const val LEAD="((?:[^"\\]|\\.)*)"/,"LEAD")),leadMore:str(pick(rm,/ask\(LEAD,"((?:[^"\\]|\\.)*)"\+PROBLEM/,"첫 질문")),
  grade:str(pick(lp,/HEAD="((?:[^"\\]|\\.)*)"/,"채점 머리"))+trim(body).replace(/^/,"\n\n"),coaches},null,1));
console.log("요구 글을 가져왔어요. 쌤",coaches.length+"명");
