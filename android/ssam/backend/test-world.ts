import {sql,seal,token,env} from "./kit"
import {SCHEMA} from "./schema"
import {village,allowance,lessonAI,distribute} from "./villages"
import assert from "node:assert/strict"
assert.equal(Bun.env.ISOLATED_VILLAGE_TEST,"1")
await sql.unsafe(SCHEMA)
const {tables}=await import("./villages")
await sql.unsafe(tables)
async function student(name:string){
 return (await sql`insert into ssam.accounts(login,name,pass) values(${name},${name},'offline') returning id`)[0].id
}
const a=await student("test1"),b=await student("test2"),c=await student("test3")
const course="math-powers"
const go=(id:string,action:string,p={})=>village(id,{course,device:id,action,...p})
const first=await go(a,"invite")
assert.equal(first.hearts,3)
assert.equal((await go(b,"join",{code:first.code})).count,2)
assert.equal((await go(c,"join",{code:first.code})).count,3)
const test={qid:"math-powers:0",index:1}
await assert.rejects(go(b,"grade",{...test,index:0}))
assert.equal((await go(b,"grade",test)).count,4)
await assert.rejects(go(b,"grade",test))
const poll={canRun:true}
const host=await go(a,"poll",poll)
assert(host.host)
assert(!(await go(b,"poll",poll)).host)
const sim=(globalThis as any).startSsam({count:4,land:0,rate:500})
for(let i=0;i<100;i++){if(sim.nextAsk())sim.play(0);else sim.step()}
const fake={...poll,saved:{...sim.inspect(),issued:100},revision:host.revision}
const saved=await go(a,"poll",fake)
assert.equal(saved.hearts,3)
assert.equal(saved.saved.issued,0)
await assert.rejects(go(a,"poll",fake))
await assert.rejects(go(c,"poll",{...fake,revision:saved.revision}))
const {code}=await allowance(b,{action:"code"})
await assert.rejects(allowance(b,{action:"accept",code}))
await allowance(a,{action:"accept",code})
const {list}=await allowance(b,{action:"request",course,days:3,amount:3000})
const confirm={action:"confirm",course,starts:list[0].starts,child:b}
assert.equal((await allowance(c,confirm)).list.length,0)
assert.equal((await allowance(a,confirm)).list[0].confirmed,true)
console.log("PASS: enroll, join, grade, duplicate, lease, replay, forged hearts, parent confirmation")
const people=[a,b,c].map(student=>({student}))
assert.deepEqual(distribute(people,0,3),[a,b,c])
assert.deepEqual(distribute(people,1,5),[b,c,a,b,c])
assert.deepEqual(distribute(people.slice(0,2),0,3),[a,b,a])
let fail=true
const mock=Bun.serve({hostname:"127.0.0.1",port:0,async fetch(req){
  if(fail)return new Response("",{status:502})
  const q=await req.json() as any
  const content=q.max_completion_tokens===128?"PASS":'수업 답변\nSSAM_RESULT {"status":"met","required":true,"progress":1,"understood":true,"feedback":"test"}'
  return Response.json({choices:[{finish_reason:"stop",message:{content}}]})
}})
env.OPENAI_BASE="http://127.0.0.1:"+mock.port
env.SSAM_SECRET=token()
await sql`insert into ssam.ai_default_keys(provider,sealed,hint) values('openai',${seal(token())},'test')`
const lesson={course,payload:{messages:[{role:"user",content:"테스트"}]}}
await assert.rejects(lessonAI(b,lesson,100))
assert.equal((await go(b,"info")).hearts,3)
fail=false
const charged=await lessonAI(b,lesson,100)
assert.equal(charged.hearts,2)
assert.equal(charged.done,true)
assert.equal((await lessonAI(b,lesson,100)).hearts,2)
assert.equal((await allowance(a,{action:"list"})).list[0].completed,1)
for(let i=0;i<11;i++)assert.equal((await lessonAI(b,{...lesson,course:""},100)).hearts,i<10?1:0)
await assert.rejects(lessonAI(b,{...lesson,course:"not-a-member"},100))
mock.stop()
console.log("PASS: fair distribution, free failed response, daily charge, ten free-chat turns, completion to allowance")
await sql.close()
