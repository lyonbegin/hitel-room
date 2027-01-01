const {test}=require('node:test'),assert=require('node:assert/strict'),fs=require('node:fs'),vm=require('node:vm'),path=require('node:path');
const dir=path.join(__dirname,'..'),C=require('../core.js').SSAMCore,api=require('../api-client.js').SSAMApi;
const read=n=>JSON.parse(fs.readFileSync(path.join(dir,'examples',n+'.json'),'utf8'));
const circle=read('circle40'),quad=read('quadrilateral4'),near=(a,b)=>assert.ok(Math.abs(a-b)<1e-8,a+' != '+b);
test('contract and source geometry',()=>{
 for(let l of [circle,quad])C.validate(l);
 const c=C.makeContext(circle,C.initial(circle));near(c.num('AB'),6);near(c.num('AC'),4);near(c.num('central'),120);near(c.num('inscribed'),60);near(c.num('AD'),12*Math.sqrt(3)/5);near(c.num('left'),30);near(c.num('right'),30);near(c.num('hB'),3);near(c.num('hC'),2);near(c.num('areaABC'),6*Math.sqrt(3));
});
test('circle drag preserves angle across full allowed range',()=>{
 let v=C.initial(circle),a=circle.vars.a;for(let n=a.min;n<=a.max;n+=.5){let c=C.makeContext(circle,{...v,a:n});near(c.num('inscribed'),60);near(c.num('central'),120)}
});
test('D moves, two heights change, total area is preserved',()=>{
 let v=C.initial(circle);for(let t=.12;t<=.88;t+=.01){let c=C.makeContext(circle,{...v,t});near(c.num('areaSum'),c.num('areaABC'));near(c.num('AD')*(c.num('hB')+c.num('hC'))/2,c.num('areaABC'))}
});
test('similarity transfer and returning to an earlier stage',()=>{
 let st=C.store(circle);st.enter(0,true);st.enter(4);st.apply(circle.steps[4].actions[0],1);st.enter(5);st.apply(circle.steps[5].actions[0],.5);near(st.ctx().num('AD'),6*Math.sqrt(3)/5);near(st.ctx().num('areaABC'),1.5*Math.sqrt(3));st.enter(4);near(st.ctx().num('AD'),12*Math.sqrt(3)/5);
});
test('quadrilateral: angle and independently varied diagonal intersection',()=>{
 let v=C.initial(quad);for(let t of [.15,.3,.5,.7,.85])for(let phi of [30,60,90,120,150]){let c=C.makeContext(quad,{...v,t,phi});near(c.num('AC'),8);near(c.num('BD'),6);near(c.num('total'),24*Math.sin(C.rad(phi)));near(c.num('sum'),c.num('total'))}
});
test('actions and answers are computed, gated and snapped',()=>{
 let st=C.store(circle);st.enter(0,true);assert.equal(st.ready(),false);st.apply(circle.steps[0].actions[0],C.initial(circle).a+20);assert.equal(st.ready(),true);st.enter(1);assert.equal(st.ready(),false);st.apply(circle.steps[1].actions[0],.59);assert.equal(st.ready(),true);near(st.values.t,.6);st.enter(2);st.apply(circle.steps[2].actions[0],2);assert.equal(st.ready(),true);st.enter(3);st.apply(circle.steps[3].actions[0],.6);assert.equal(st.ready(),true);assert.ok(C.correct(circle.steps[3].answer,'5',st.ctx()));assert.ok(!C.correct(circle.steps[3].answer,'7',st.ctx()));
});
test('bad references, unsupported op, cycles, ranges, action IDs and review rejected',()=>{
 let mutate=fn=>{let l=structuredClone(circle);fn(l);assert.throws(()=>C.validate(l))};
 mutate(l=>l.points.A=['unknown','O']);mutate(l=>l.points.A='A');mutate(l=>l.steps[0].show=['missing']);mutate(l=>l.steps[0].gate=['acted','missing']);mutate(l=>l.steps[0].set={a:999});mutate(l=>l.view=[1,2,0,0]);mutate(l=>l.steps[0].read=[{label:'bad',value:'missing'}]);assert.throws(()=>C.validate({v:2,kind:'review',reason:'그림 불확실'}),/그림 불확실/);
});
class E{
 constructor(tag){this.tag=tag;this.children=[];this.attrs={};this.style={};this.dataset={};this.events={};this.textContent="";this.classList={toggle(){}}}
 append(...nodes){this.children.push(...nodes)}replaceChildren(...nodes){this.children=[...nodes]}
 setAttribute(k,v){assert.ok(!String(v).match(/NaN|Infinity/),k+'='+v);this.attrs[k]=String(v)}
 querySelectorAll(q){let out=[];const visit=n=>{for(let c of n.children){if(c instanceof E){if(q==='button,input'&&['input','button'].includes(c.tag)||q==='input[data-var]'&&c.tag==='input'&&c.dataset.var||q==='button[data-var]'&&c.tag==='button'&&c.dataset.var)out.push(c);visit(c)}}};visit(this);return out}
}
const document={createElementNS:(_,tag)=>new E(tag),createElement:tag=>new E(tag)};
const context=vm.createContext({document,SSAMCore:C,console});vm.runInContext(fs.readFileSync(path.join(dir,'renderer.js'),'utf8'),context);const R=context.SSAMRenderer;
test('same renderer mounts all stages from JSON, both rectangle states, no invalid SVG',()=>{
 for(let L of [circle,quad]){
  const ids=new Map(),root={querySelector(q){let id=q.match(/"([^"]+)"/)[1];if(!ids.has(id))ids.set(id,new E(id));return ids.get(id)}};
  let r=R.mount(root,L);
  assert.ok(ids.get('originalDiagram').children.length>0);
  for(let [i,s] of L.steps.entries()){
   r.enter(i);assert.ok(ids.get('diagram').children.length>0);
   for(let a of s.actions){let v=L.vars[a.var];if(a.options){for(let o of a.options){r.state.apply(a,o.value);r.update()}}else for(let val of [v.min,(v.min+v.max)/2,v.max]){r.state.apply(a,val);r.update()}}
   assert.equal(ids.get('heading').textContent,s.title);
  }
 }
});
test('renaming all geometry points and objects does not alter renderer logic',()=>{
 let l=structuredClone(quad),rename={A:'P',B:'Q',C:'R',D:'S',O:'T'};
 const walk=x=>typeof x==='string'&&rename[x]?rename[x]:Array.isArray(x)?x.map(walk):x&&typeof x==='object'?Object.fromEntries(Object.entries(x).map(([k,v])=>[rename[k]||k,walk(v)])):x;
 l=walk(l);C.validate(l);let c=C.makeContext(l,C.initial(l));near(c.num('total'),12*Math.sqrt(3));let svg=new E('svg');R.draw(svg,l,c,l.original.show);assert.ok(svg.children.length>0);
});
test('API parses actual SSE shape across chunks, usage and error',async()=>{
 const raw=JSON.stringify(circle);let recs=['data: '+JSON.stringify({choices:[{delta:{content:raw.slice(0,50)}}]})+'\n\n','data: '+JSON.stringify({choices:[{delta:{content:raw.slice(50)},finish_reason:"stop"}],usage:{completion_tokens:123}})+'\n\n','data: [DONE]\n\n'].join('');
 const enc=new TextEncoder(),bytes=enc.encode(recs);let received;
 let result=await api.generate({prompt:'contract',question:'test',fetchImpl:async(url,opts)=>{received=JSON.parse(opts.body);return new Response(new ReadableStream({start(c){for(let i=0;i<bytes.length;i+=19)c.enqueue(bytes.slice(i,i+19));c.close()}}),{headers:{'content-type':'text/event-stream'}})}});
 assert.equal(received.messages[0].content,'contract');assert.equal(result.usage.completion_tokens,123);assert.equal(result.lesson.title,circle.title);assert.equal(result.bytes,new TextEncoder().encode(raw).length);
 await assert.rejects(api.generate({prompt:'x',question:'q',fetchImpl:async()=>new Response('bad',{status:500})}),/500/);
});

test('exact school mathematics answers including radical and units',()=>{
 near(C.mathNumber('6√3'),6*Math.sqrt(3));near(C.mathNumber('12√3/5'),12*Math.sqrt(3)/5);near(C.mathNumber('6sqrt(3) cm²'),6*Math.sqrt(3));near(C.mathNumber('1/2'),.5);assert.ok(Number.isNaN(C.mathNumber('1/0')));assert.ok(!Number.isFinite(C.mathNumber('0x10')));assert.ok(C.correct({type:'number',value:'areaABC'},'6√3',C.makeContext(circle,C.initial(circle))));
});

test('angle follows textbook vertex-in-middle notation (BAC = 60°) in expression and diagram',()=>{
 const l=structuredClone(quad);l.points={A:['xy',0,0],B:['xy',6,0],C:['polar','A',4,'phi']};l.vars={phi:{initial:60,min:30,max:90}};l.metrics={angleBAC:['angle','B','A','C']};l.objects={angleA:{type:'angle',p:['B','A','C'],measure:true}};l.original={show:['angleA'],set:{phi:60}};
 const ctx=C.makeContext(l,{phi:60});near(ctx.num('angleBAC'),60);
 const svg=new E('svg');R.draw(svg,l,ctx,l.original.show);let walk=n=>[n.textContent,...n.children.flatMap(c=>c instanceof E?walk(c):[])];assert.ok(walk(svg).includes('60°'));near(C.makeContext(l,{phi:90}).num('angleBAC'),90);
});
