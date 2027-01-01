// 몬의 물음을 앱에 건넨다. 앱은 폰 안의 Gemma에게 묻고, 고른 번호를 window.G9answer로 돌려준다
const S=globalThis.Ssam,say=(f,...a)=>{try{return S?.[f]?.(...a)}catch(e){console.error(f,e)}};
export const brain={on:0,n:0,ms:0,last:0,thread:1,gpu:'폰 안의 Gemma',wait:new Map(),id:0,
 pick(q){const t=performance.now(),id=++this.id;return new Promise((y,n)=>{this.wait.set(id,[y,n,t,q.o.length]);q.plan?say('write',id,q.state,q.q):say('ask',id,q.state,q.q,JSON.stringify(q.o))})}};
globalThis.G9answer=(id,i,ms,err)=>{const h=brain.wait.get(id);if(!h)return;brain.wait.delete(id);if(err||!(i>=0&&i<h[3]))return h[1](Error(err||'고르지 못함'));brain.last=ms;brain.n++;brain.ms+=ms;h[0]({i,p:Array.from({length:h[3]},(_,k)=>k==i?1:0)})};
// 계획과 흥정은 번호가 아니라 글로 답한다
globalThis.G9said=(id,text,ms,err)=>{const h=brain.wait.get(id);if(!h)return;brain.wait.delete(id);if(err)return h[1](Error(err));brain.last=ms;brain.n++;brain.ms+=ms;h[0]({i:0,text,p:[1]})};
export const app={load:()=>say('load')||'',save:t=>say('save',t),lost:t=>say('lost',t),ready:()=>say('ready'),halt:t=>say('halt',t),hearts:()=>say('hearts'),open:()=>say('open'),pick:v=>say('pick',v),spend:(n,w)=>!!say('spend',n,w),heart:(v,n,id)=>say('heart',v,n,id),share:(n,t)=>say('share',n,t),meet:k=>say('meet',k),cur:v=>say('cur',v)};
