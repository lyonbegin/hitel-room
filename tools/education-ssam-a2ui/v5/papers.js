'use strict';
function fileStore(id,file){
 return new Promise((resolve,reject)=>{
   const request=indexedDB.open('ssam-documents',1);
   request.onupgradeneeded=()=>request.result.createObjectStore('papers');
   request.onerror=()=>reject(request.error);
   request.onsuccess=()=>{
     const db=request.result,tx=db.transaction('papers',file===undefined?'readonly':'readwrite'),store=tx.objectStore('papers');
     const op=file===undefined?store.get(id):file===null?store.delete(id):store.put(file,id);
     tx.oncomplete=()=>{db.close();resolve(op.result)};
     tx.onabort=()=>{db.close();reject(tx.error)};
   };
 });
}
async function readPDF(file){
 const pdf=await import('./pdf.min.mjs');
 pdf.GlobalWorkerOptions.workerSrc=new URL('./pdf.worker.min.mjs',location.href).href;
 return pdf.getDocument({data:await file.arrayBuffer(),isEvalSupported:false}).promise;
}
function addPaper(edition){
 if(!edition?.book)edition=null;
 if(!edition&&!state.schoolId)return profile();
 const year=field('학년도',null,String(new Date().getFullYear())),sem=field('학기',['1학기','2학기'],'1학기'),exam=field('시험',['중간고사','기말고사','직접 등록 자료'],'중간고사');
 const sub=field('과목',courses.map(c=>c.subject),subject==='전체'?'수학':subject);
 const unit=field('관련 수업 단원 · 선택',null,'');
 const choices=el('datalist');choices.id='planUnits';unit.input.setAttribute('list',choices.id);
 function refreshUnits(){
   choices.replaceChildren(...courses.find(c=>c.subject===sub.input.value).plan.map(p=>new Option(p.title,p.title)));
 }
 sub.input.onchange=()=>{unit.input.value='';refreshUnits()};refreshUnits();
 if(edition){sub.input.value=edition.subject;refreshUnits();unit.input.value=edition.unit}
 const file=el('input');file.type='file';file.accept='application/pdf';file.setAttribute('aria-label',edition?'내 교재 PDF':'내 시험지 PDF');
 const questions=field('문항 번호와 쪽 · 선택',null,'');questions.input.placeholder='예: 1=1, 2=1, 3=2';
 const note=el('p','본인이 사용할 수 있는 자료를 등록하세요. PDF는 이 브라우저에만 저장합니다.');
 const add=button(edition?'교재 문항 등록':'시험지 등록',async()=>{
  const f=file.files[0];if(!f||!/^\d{4}$/.test(year.input.value)){note.textContent='학년도와 PDF를 확인하세요.';return}
  add.disabled=true;
  try{
   const doc=await readPDF(f),pages=doc.numPages;
   const first=await doc.getPage(1),v=first.getViewport({scale:1}),vp=first.getViewport({scale:Math.min(140/v.width,190/v.height)});
   const thumb=el('canvas');thumb.width=vp.width;thumb.height=vp.height;
   await first.render({canvasContext:thumb.getContext('2d'),viewport:vp}).promise;
   const coverData=thumb.toDataURL('image/jpeg',0.65);await doc.destroy();
   const map={};
   for(const pair of questions.input.value.split(',').map(s=>s.trim()).filter(Boolean)){
     const m=/^([1-9]\d*)\s*=\s*([1-9]\d*)$/.exec(pair);
     if(!m||+m[2]>pages||map[m[1]]){note.textContent='중복 문항과 쪽 번호를 확인하세요. 전체 '+pages+'쪽';return}
     map[m[1]]=+m[2];
   }
   if(edition&&!Object.keys(map).length){note.textContent='교재 문항과 쪽을 입력하세요.';return}
   const hash=Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',await f.arrayBuffer())),b=>b.toString(16).padStart(2,'0')).join('');
   const id=crypto.randomUUID();
   const title=edition?edition.book+' · '+edition.unit:[state.school,state.grade,year.input.value,sem.input.value,exam.input.value,sub.input.value].join(' · ');
   await fileStore(id,f);
   state.papers.push({id,title,pages,hash,edition:edition?{book:edition.book,key:edition.key,unit:edition.unit}:null,coverData,map,schoolId:state.schoolId,grade:state.grade,subject:sub.input.value,unit:unit.input.value,year:year.input.value});
   save();if(edition)return bookScope(edition.c,edition.b,edition.index);go('학교족보');
  }catch{note.textContent='PDF를 읽거나 저장할 수 없습니다. 암호와 저장 공간을 확인하고 다시 시도하세요.'}
  finally{add.disabled=false}
 });
 if(edition){modal('단원에 내 교재 연결',el('p',edition.book+' · '+edition.unit),file,questions.label,note).append(add);return}
 modal('내 시험지 추가',el('p',state.school+' · '+state.grade),year.label,sem.label,exam.label,sub.label,unit.label,choices,file,questions.label,note).append(add);
}
function matchesSchool(){
 return state.papers.filter(p=>!p.edition&&p.schoolId===state.schoolId&&p.grade===state.grade&&(subject==='전체'||subject===p.subject)).sort((a,b)=>b.year-a.year);
}
function paperResults(query){
 const list=matchesSchool().filter(p=>clean(p.title+' '+(p.unit||'')).includes(query));
 main.append(el('h3','내 시험지 · '+list.length+'건'));
 list.forEach(p=>{
   const item=button(p.title+' · '+p.pages+'쪽',()=>showPaper(p.id));
   if(p.coverData){const thumb=el('img');thumb.alt='';thumb.width=64;thumb.src=p.coverData;item.prepend(thumb)}
   main.append(item);
 });
}
function paperShelf(){
 main.append(el('h2',(state.school||'학교를 선택해 주세요')+' · '+state.grade),strip(button('학교·학년 변경',profile),button('시험지 추가',addPaper),button('교재와 조합',()=>compose())));
 paperResults('');
 if(!matchesSchool().length)main.append(el('p','일치하는 등록 시험지가 없습니다. 아래 자료는 일반 연습입니다.'),button('일반 연습 · 일차함수',()=>quizView(questionFor())),button('문제 사진으로 질문',()=>ask('',false,{camera:true}),'primary'));
 else main.append(el('small','직접 등록한 자료입니다. 학교에서 검증한 원문과 구분합니다.'));
}
async function showPaper(id,at=1,selectedNumber='',crop=[0,100]){
 const p=state.papers.find(x=>x.id===id);if(!p)return paperShelf();
 const status=el('p','자료 여는 중…'),canvas=el('canvas','','paper'),controls=el('div'),box=el('div');
 const a=modal(p.title,status,controls,canvas,box);
 let doc,seq=0,number=at,question=selectedNumber,start=crop[0],finish=crop[1];
 sheet.addEventListener('close',()=>{seq++;doc?.destroy()},{once:true});
 async function draw(n){
   const ticket=++seq;canvas.width=0;send.disabled=true;
   try{
     const page=await doc.getPage(n),v=page.getViewport({scale:1}),view=page.getViewport({scale:Math.min(2,1500/Math.max(v.width,v.height))});
     const tmp=document.createElement('canvas');tmp.width=view.width;tmp.height=view.height;
     await page.render({canvas:tmp,canvasContext:tmp.getContext('2d'),viewport:view}).promise;
     if(ticket!==seq)return;
     canvas.width=tmp.width;canvas.height=tmp.height;canvas.getContext('2d').drawImage(tmp,0,0);
     number=n;status.textContent=(question?question+'번 · ':'')+n+' / '+p.pages+'쪽';
     send.disabled=start===finish;status.classList.remove('problem');
   }catch{if(ticket===seq){status.classList.add('problem');status.textContent='페이지를 다시 열어 주세요.';send.disabled=true}}
 }
 const send=button('선택 영역으로 질문',()=>{
   const selected=document.createElement('canvas');selected.width=canvas.width;selected.height=Math.max(1,canvas.height*(finish-start)/100);
   selected.getContext('2d').drawImage(canvas,0,-canvas.height*start/100);
   openLesson((p.edition?p.title:p.subject+' · '+p.year)+' · '+number+'쪽 '+(question?question+'번':''),{photo:selected.toDataURL('image/jpeg',.83),paper:id,page:number,question,crop:[start,finish]});
 },'primary');send.disabled=true;
 try{
   doc=await readPDF(await fileStore(id));
   if(!status.isConnected){await doc.destroy();return}
   const pn=field('쪽 번호',null,String(number));pn.input.type='number';pn.input.min=1;pn.input.max=p.pages;
   pn.input.onchange=()=>{if(pn.input.value&&pn.input.checkValidity()){send.disabled=true;question='';draw(+pn.input.value)}};
   controls.append(pn.label,strip(...Object.keys(p.map).map(k=>button(k+'번',()=>{send.disabled=true;question=k;pn.input.value=p.map[k];draw(p.map[k])}))));
   const top=field('영역 위쪽 (%)',null,String(start)),bottom=field('영역 아래쪽 (%)',null,String(finish));
   for(const f of [top,bottom]){
    f.input.type='range';f.input.oninput=()=>{
      start=Math.min(+top.input.value,+bottom.input.value);finish=Math.max(+top.input.value,+bottom.input.value);
      canvas.style.clipPath='inset('+start+'% 0 '+(100-finish)+'% 0)';send.disabled=start===finish||!canvas.width;
    };
   }
   top.input.oninput();
   box.append(top.label,bottom.label,el('small','선택 영역만 초안에 첨부합니다. 이름 등 개인정보를 제외하세요.'));
   a.append(send,button('등록 삭제',async()=>{if(!confirm('이 기기의 시험지와 등록 정보를 삭제할까요?'))return;await fileStore(id,null);if(state.last?.paper===id)delete state.last;state.papers=state.papers.filter(x=>x.id!==id);save();sheet.close();render()}));
   await draw(number);
 }catch{status.classList.add('problem');status.textContent='등록 파일을 열지 못했습니다.';a.append(button('다시 열기',()=>showPaper(id,at)),button('새 파일 등록',addPaper),button('일반 연습',()=>quizView(questionFor())))}
}
function compose(title){
 const books=[...new Set([title,...state.saved.map(x=>x.book)].filter(Boolean))];
 const originals=state.papers.filter(x=>x.edition&&books.includes(x.edition.book));
 const items=[...books.filter(t=>!originals.some(x=>x.edition.book===t)).map(t=>({title:t})),...originals,...matchesSchool()];
 function total(rows){
   const unique=new Set();
   for(const x of rows)for(const [n,page] of Object.entries(x.map||{}))unique.add([x.hash||x.id,n,page].join('/'));
   return unique.size;
 }
 const selected=new Set(),body=el('div'),note=el('p','자료를 선택하세요.');
 if(!items.length)body.append(el('p','내 수업에 교재를 담거나 시험지를 먼저 추가하세요.'));
 items.forEach(x=>{
  const f=field(x.title,null,'');f.input.type='checkbox';f.input.onchange=()=>{
   if(f.input.checked)selected.add(x);else selected.delete(x);
   note.textContent=selected.size+'개 자료 · 등록 문항 '+total(selected)+'개';
  };body.append(f.label);
 });
 modal('교재와 기출 조합',body,note).append(button('범위 확정',async()=>{
   const valid=[];
   for(const x of selected){
     if(x.id){try{const doc=await readPDF(await fileStore(x.id));await doc.destroy()}catch{continue}}
     valid.push(x);
   }
   if(!valid.length){note.textContent='열 수 있는 자료를 선택하세요.';return}
   const list=valid.map(x=>button(x.title,()=>x.id?showPaper(x.id):openLesson(x.title)));
   modal('선택한 학습 자료',el('p',valid.length+'개 사용 가능 · '+(selected.size-valid.length)+'개 제외 · 중복 제외 '+total(valid)+'문항'),...list);
 }));
}
