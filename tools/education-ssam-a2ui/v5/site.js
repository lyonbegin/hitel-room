'use strict';
const $ = s=>document.querySelector(s);
const {courses}=window.SSAM_DEMO_DATA;
const main=$('main'), sheet=$('#sheet'), lesson=$('#lesson'), nav=$('nav');
const mascot=ssamCharacter($('#ask canvas'),'../ssam-assets/');
const key='ssam-v5:study';
let state={school:'',grade:'고2',saved:[],missions:[],groups:[]};
try {Object.assign(state,JSON.parse(localStorage.getItem(key)||'{}'))} catch {}
function save(){
  try {localStorage.setItem(key,JSON.stringify(state))}
  catch {alert('이 브라우저에 저장할 수 없습니다. 창을 닫으면 변경 사항이 사라질 수 있어요.')}
}
let view='홈', subject='전체',filter='전체',limit=18;
function el(tag,text='',cls=''){
  const node=document.createElement(tag);
  node.textContent=text;node.className=cls;
  return node;
}
function button(text,fn,cls=''){
  const b=el('button',text,cls);b.type='button';b.onclick=fn;return b;
}
function modal(title,...items){
  const actions=el('div','','actions');
  actions.append(button('닫기',()=>sheet.close()));
  sheet.replaceChildren(el('h2',title),...items,actions);
  if(!sheet.open)sheet.showModal();
  sheet.scrollTop=0;
  return actions;
}
function field(title,values,value=''){
  const label=el('label',title), input=el(values?'select':'input');
  if(values)values.forEach(v=>input.add(new Option(v,v)));
  else input.maxLength=70;
  input.value=value;label.append(input);return {label,input};
}
function cover(c,b){
  const fallback=el('span',c.subject,'cover');
  if(!b?.cover)return fallback;
  const img=el('img','','cover');img.alt=b.title;img.loading='lazy';img.onerror=()=>img.replaceWith(fallback);img.src=b.cover;
  return img;
}
function card(c,b,fn,label,detail){
  const item=button('',fn,'book'),copy=el('div');copy.append(el('strong',label));
  copy.append(el('small',detail));item.append(cover(c,b),copy);return item;
}
function go(next){
  sheet.close();view=next;subject='전체';filter='전체';limit=18;$('#search').value='';render();scrollTo(0,0);
}
let frame,previousFocus;
function ask(context='',resume=false,options={}){
  sheet.close(); previousFocus=document.activeElement;
  const url=new URL('../../intelligent-ui/?ssam=5',location.href);
  // No question, book title or school name in URLs or tracking logs.
  const viewport=window.visualViewport;
  const resize=()=>lesson.style.height=(viewport?.height||innerHeight)+'px';
  resize();viewport?.addEventListener('resize',resize);
  lesson.addEventListener('close',()=>viewport?.removeEventListener('resize',resize),{once:true});
  frame=el('iframe');frame.title='1:1 쌤';frame.allow='microphone; camera';
  frame.dataset.context=context;frame.dataset.resume=String(resume);
  frame.dataset.draft=options.draft||'';
  frame.dataset.thread=options.thread||'';
  frame.ssamPhoto=options.photo;
  frame.ssamQuiz=options.quiz;
  frame.dataset.autoCamera=options.camera?'1':'';
  if(!context&&!resume&&!options.camera)lesson.classList.add('entering');
  frame.src=url.href;lesson.replaceChildren(frame);lesson.showModal();
  nav.hidden=true;nav.style.display='none';
}
lesson.onclose=()=>{
  lesson.classList.remove('entering');
  frame?.remove();frame=null;nav.hidden=false;nav.style.display='';
  if(location.search.includes('course='))history.replaceState(null,'',location.pathname);
  const y=scrollY;
  render();scrollTo(0,y);
  previousFocus?.focus({preventScroll:true});mascot.react(1);
};
window.addEventListener('message',e=>{
  if(!frame||e.origin!==location.origin||e.source!==frame.contentWindow)return;
  if(e.data==='ssam-close')lesson.close();
  else if(e.data?.type==='ssam-thread'&&typeof e.data.id==='string'){
    const t=e.data;
    if(state.last&&state.last.label===frame.dataset.context)state.last.thread=t.id;
    state.history=[{id:t.id,context:t.context||'자유 질문',at:Date.now()},...state.history.filter(x=>x.id!==t.id)].slice(0,60);
    save();
  }else if(e.data?.type==='ssam-grade'&&frame.ssamQuiz?.id===e.data.id){
    const q=frame.ssamQuiz;
    record(q,e.data.answer);
  }
});
$('#ask').onclick=()=>ask();
$('#search').oninput=()=>{limit=18;render();scrollTo(0,0)};
document.querySelectorAll('[data-view]').forEach(b=>b.onclick=()=>go(b.dataset.view));
$('#more').onclick=menu;
$('#camera').onclick=()=>ask('',false,{camera:true});
$('#find').onclick=()=>{$('#search').focus();render()};
function scrollState(){
  const reading=scrollY>120&&['홈','문제집','학교족보'].includes(view);
  document.body.classList.toggle('reading',reading);
  nav.classList.toggle('away',reading&&!nav.matches(':focus-visible')&&!nav.querySelector(':focus-visible'));
}
window.addEventListener('scroll',scrollState,{passive:true});
nav.onfocusin=()=>nav.classList.remove('away');
for(const k of ['history','attempts','coursesStarted','papers','saved','groups','missions','lessons','drafts','shared','schedule'])if(!Array.isArray(state[k]))state[k]=[];
render();
const savedIndex=Number(new URLSearchParams(location.search).get('course')??-1);
if(courses[savedIndex]){
  const c=courses[savedIndex];
  let book;
  try{book=JSON.parse(localStorage.getItem('ssam-a2ui-demo-saved-v1')||'[]').find(s=>s.index===savedIndex)?.books[0]}catch{}
  ask(c.books.find(b=>b.title===book)?.title||c.title,true);
}else if(state.last)resumeOffer();else if(!state.school)profile();
connect();
