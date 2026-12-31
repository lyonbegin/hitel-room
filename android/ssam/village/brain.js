// 몬의 물음을 앱에 건넨다. 앱은 폰 안의 Gemma에게 묻고, 고른 번호를 window.G9answer로 돌려준다
const S=globalThis.Ssam,say=(f,...a)=>{try{return S?.[f]?.(...a)}catch(e){console.error(f,e)}};
// A cursor per actor and question keeps nested work menus independent.
export function nextTestChoice(q, cursors) {
 const key=JSON.stringify([q.a?.ch??q.a?.i??0,q.qk||q.q])
 if(!q.o.length)throw Error('빈 행동 목록')
 const order=cursors.get(key)||new Map()
 cursors.set(key,order)
 // Prices, quantities and grouped examples may change between turns.
 const seen=new Map()
 const names=(q.ok_||q.o).map(s=>{
  const name=String(s).split(/\s*\(\d+가지\):/)[0].replace(/[0-9]+(?:[.,][0-9]+)*/g,'#')
  const rank=seen.get(name)||0
  seen.set(name,rank+1)
  return name+'|'+rank
 })
 let i=0
 for(let j=1;j<names.length;j++)if((order.get(names[j])||0)<(order.get(names[i])||0))i=j
 const name=names[i]
 order.delete(name)
 order.set(name,(order.tick=(order.tick||0)+1))
 if(order.size>256)order.delete(order.keys().next().value)
 return {i,p:q.o.map((_,j)=>Number(i===j))}
}
const cursors=new Map()
export const brain={on:0,n:0,ms:0,last:0,thread:1,gpu:'폰 안의 Gemma',wait:new Map(),id:0,
 pick(q){if(this.testing){this.n++;this.last=0;return Promise.resolve(nextTestChoice(q,cursors))}
 const t=performance.now(),id=++this.id;return new Promise((y,n)=>{this.wait.set(id,[y,n,t,q.o.length]);say('ask',id,q.state,q.q,JSON.stringify(q.o))})}};
globalThis.G9answer=(id,i,ms,err)=>{const h=brain.wait.get(id);if(!h)return;brain.wait.delete(id);if(err||!(i>=0&&i<h[3]))return h[1](Error(err||'고르지 못함'));brain.last=ms;brain.n++;brain.ms+=ms;h[0]({i,p:Array.from({length:h[3]},(_,k)=>k==i?1:0)})};
export const app={load:()=>say('load')||'',save:t=>say('save',t),lost:t=>say('lost',t),ready:()=>say('ready'),halt:t=>say('halt',t),hearts:()=>say('hearts'),open:()=>say('open'),pick:v=>say('pick',v),spend:(n,w)=>!!say('spend',n,w),heart:(v,n,id)=>say('heart',v,n,id),share:(n,t)=>say('share',n,t),meet:k=>say('meet',k),cur:v=>say('cur',v)};
