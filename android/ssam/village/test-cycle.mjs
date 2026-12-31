import assert from 'node:assert/strict'
const calls=[]
globalThis.Ssam={ask:(...a)=>calls.push(a)}
const {brain,nextTestChoice}=await import('./brain.js')
const cursors=new Map()
function choose(o,ch=0,qk='일'){
 const {i,p}=nextTestChoice({a:{ch},qk,o},cursors)
 assert.equal(p.reduce((a,b)=>a+b),1)
 assert.equal(p[i],1)
 return o[i]
}
const all=['pick','shovel','dig','chop','saw','hammer','lay','post','hang','mix','fire','sow','sprinkle','reap']
assert.deepEqual(all.map(()=>choose(all)),all)
assert.equal(choose(all),all[0])
assert.equal(choose(all,1),all[0])
assert.equal(choose(['첫번째','두번째'],0,'구매'),'첫번째')
assert.equal(choose(['두번째','첫번째'],0,'구매'),'두번째')
brain.testing=true
await brain.pick({a:{ch:3},qk:'거래',o:['A','B']})
assert.equal(calls.length,0)
brain.testing=false
const result=brain.pick({state:'s',q:'q',o:['A','B']})
assert.equal(calls.length,1)
globalThis.G9answer(calls[0][0],1,10,'')
assert.equal((await result).i,1)
console.log('PASS cycle, changed menus, per actor, original Gemma bridge')
