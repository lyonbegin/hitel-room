import {sql} from "./kit"
import {SCHEMA} from "./schema"
import {village,allowance} from "./villages"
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
await sql.close()
