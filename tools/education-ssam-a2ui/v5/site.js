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
let view='홈', subject='전체', lastY=0;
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
function profile(){
  const school=field('학교 이름',null,state.school);
  const grade=field('학년',['초','중','고'].flatMap((s,i)=>Array.from({length:i?3:6},(_,n)=>s+(n+1))),state.grade);
  modal('어디에서 공부하고 계세요?',school.label,grade.label,el('small','학교와 학년은 이 기기에 저장됩니다. 현재 추천 강좌는 고2 예시입니다.'))
    .append(button('저장하기',()=>{
      if(!school.input.value.trim())return school.input.focus();
      state.school=school.input.value.trim();state.grade=grade.input.value;save();sheet.close();render();
    },'primary'));
}
function cover(c,b){
  const fallback=el('span',c.subject,'cover');
  if(!b?.cover)return fallback;
  const img=el('img','','cover');img.alt=b.title;img.loading='lazy';img.onerror=()=>img.replaceWith(fallback);img.src=b.cover;
  return img;
}
function card(c,b,fn,label,detail){
  const item=button('',fn,'book'),copy=el('div',label);
  copy.append(el('small',detail));item.append(cover(c,b),copy);return item;
}
function study(c,b){
  const old=state.saved.find(x=>x.book===b.title);
  if(old)return old;
  const item={course:c.title,book:b.title,step:0};
  state.saved.unshift(item);save();return item;
}
function preview(c,b){
  const plan=el('article');
  plan.append(el('strong',b.title),el('p',c.pitch),el('small',c.daily+' · '+c.duration));
  c.plan.forEach(p=>plan.append(el('h3',p.period+' · '+p.title),el('p',p.content)));
  const actions=modal(c.title,plan);
  actions.append(button('내 수업에 담기',()=>{study(c,b);go('내 수업')}),
    button('이 교재로 질문',()=>ask(b.title+' · '+c.plan[0].title),'primary'),
    button('함께 수강',()=>group(b.title)));
}
function group(title){
  const fee=field('한 반 수강료 예시 (원)',null,'50000'), count=field('함께하는 인원',['2','3','4','5','6','7','8','9','10'],'4');
  fee.input.type='number';fee.input.min='1';fee.input.max='100000000';
  const total=el('h3');
  function calculate(){
    const valid=fee.input.value && fee.input.checkValidity();
    total.textContent=valid?'1인당 약 '+Math.ceil(+fee.input.value/+count.input.value).toLocaleString('ko-KR')+'원':'수강료를 확인해 주세요.';
    return valid;
  }
  fee.input.oninput=count.input.onchange=calculate;calculate();
  const mode=field('모집 방식',['공개 모집','초대 전용'],'공개 모집');
  modal('함께 수강하기',el('p',title),fee.label,count.label,total,mode.label,el('small','기기 내 계획입니다. 모집·초대·결제는 연결 전입니다.'))
    .append(button('계획 저장',()=>{
      if(!calculate())return;
      state.groups.push({title,description:mode.input.value+' · '+count.input.value+'명 · '+total.textContent});save();go('함께');
    },'primary'));
}
function mission(){
  const goal=field('학습 목표',null,'수학 문제 풀이'),days=field('목표 일수',['3','5','7','14','28'],'7');
  modal('용돈미션 만들기',goal.label,days.label,el('small','자기 기록용입니다. 응원 요청·선결제·실제 지급은 연결 전입니다.'))
    .append(button('미션 시작',()=>{
      const title=goal.input.value.trim();if(!title)return goal.input.focus();
      state.missions.push({title,days:+days.input.value,dates:[]});save();go('용돈미션');
    },'primary'));
}
function personal(){
  if(view==='함께'){
    main.append(button('함께 수강 계획 만들기',()=>group(courses[0].title),'primary'));
    state.groups.forEach(g=>{
      const a=el('article',g.title);a.append(el('small',g.description+' · 계획'),button('개인 과외',()=>ask(g.title)));main.append(a);
    });
  }else if(view==='용돈미션'){
    main.append(button('미션 만들기',mission,'primary'));
    const today=new Date().toLocaleDateString('sv-SE');
    state.missions.forEach(m=>{
      const a=el('article',m.title),done=m.dates.length>=m.days;
      const mark=button(done?'목표 달성':m.dates.includes(today)?'오늘 기록 완료':'오늘 공부 기록',()=>{
        if(!m.dates.includes(today)&&!done){m.dates.push(today);save();render()}
      });
      mark.disabled=done||m.dates.includes(today);
      a.append(el('small',m.dates.length+' / '+m.days+'일 · 직접 기록'),mark,button('과외 열기',()=>ask(m.title)));main.append(a);
    });
  }else{
    if(!state.saved.length)main.append(button('교재를 골라 수업을 담아보세요',()=>go('문제집')));
    for(const item of state.saved){
      const c=courses.find(c=>c.title===item.course);if(!c)continue;
      const a=el('article'),p=c.plan[item.step],bar=el('progress');
      bar.max=c.plan.length;bar.value=item.step;
      a.append(el('strong',item.book),el('small',p?.title||'전 단계 학습 완료'),bar,
        button(p?'이어하기':'복습',()=>ask(item.book+' · '+(p?.title||c.title),true)),
        button(p?'이 단계 완료':'처음부터',()=>{item.step=p?item.step+1:0;save();render()}),
        button('삭제',()=>{state.saved=state.saved.filter(x=>x!==item);save();render()}));
      main.append(a);
    }
  }
}
function go(next){
  sheet.close();view=next;subject='전체';$('#search').value='';render();scrollTo(0,0);
}
function render(){
  const query=$('#search').value.trim().toLowerCase(),catalog=['홈','문제집','학교족보'].includes(view);
  document.querySelectorAll('[data-view]').forEach(b=>b.setAttribute('aria-current',String(view===b.dataset.view)));
  $('#subjects').style.display=catalog?'flex':'none';
  $('#search').hidden=!catalog;
  $('#subjects').replaceChildren(...['전체',...new Set(courses.map(c=>c.subject))].map(s=>{
    const b=button(s,()=>{subject=s;render();scrollTo(0,0)});
    b.setAttribute('aria-current',String(s===subject));return b;
  }));
  main.replaceChildren();
  if(!catalog){main.append(el('h2',view));personal();return}
  const matches=courses.filter(c=>subject==='전체'||c.subject===subject).flatMap(c=>
    c.books.filter(b=>[state.school,c.subject,c.title,b.title,...c.plan.map(p=>p.title)].join(' ').toLowerCase().includes(query)).map(b=>({c,b})));
  if(view==='학교족보'){
    main.append(el('h2',state.school||'학교를 선택해 주세요'),button('학교·학년 변경',profile),
      el('p','학교별 시험지 원문은 아직 연결되지 않았습니다. 아래 교재로 시험 범위를 복습하거나 가지고 있는 문항 사진을 첨부하세요.'),
      button('시험 문제 질문하기',()=>ask(state.grade+' · 시험 대비'),'primary'));
  }
  if(view==='홈'&&!query&&matches.length){
    const {c,b}=matches[0],hero=el('section','','hero'),copy=el('div');
    copy.append(el('small','WINTER CLASS   /   '+c.subject),el('h1',c.title),button('수업 미리보기  ›',()=>preview(c,b)));
    hero.append(copy,cover(c,b));main.append(hero);
    if(state.saved.length)main.append(button('이어서 공부하기  ·  '+state.saved[0].book,()=>go('내 수업')));
  }
  main.append(el('h2',query?'검색 결과 '+matches.length:view==='홈'?'오늘의 쌤':'과목별 교재'));
  const grid=el('div','','grid'),seen=new Set();
  for(const {c,b} of matches){
    if(view==='홈'&&!query&&subject==='전체'&&seen.has(c))continue;
    seen.add(c);grid.append(card(c,b,()=>preview(c,b),b.title,c.subject+' · '+(b.role||c.daily)));
  }
  if(!matches.length)grid.append(el('p','검색 결과가 없습니다. 과목이나 검색어를 바꿔 보세요.'));
  main.append(grid,el('small','고2 예시 강좌 · 교재명과 단원만 과외에 연결됩니다. 원문은 사진으로 첨부해 주세요.'));
}
let frame,previousFocus;
function ask(context='',resume=false){
  sheet.close(); previousFocus=document.activeElement;
  const url=new URL('../../intelligent-ui/?ssam=5',location.href);
  // No question, book title or school name in URLs or tracking logs.
  const viewport=window.visualViewport;
  const resize=()=>lesson.style.height=(viewport?.height||innerHeight)+'px';
  resize();viewport?.addEventListener('resize',resize);
  lesson.addEventListener('close',()=>viewport?.removeEventListener('resize',resize),{once:true});
  frame=el('iframe');frame.title='1:1 쌤';frame.allow='microphone; camera';
  frame.dataset.context=context;frame.dataset.resume=String(resume);
  frame.src=url.href;lesson.replaceChildren(frame);lesson.showModal();
  nav.hidden=true;nav.style.display='none';
}
lesson.onclose=()=>{
  frame?.remove();frame=null;nav.hidden=false;nav.style.display='';
  if(location.search.includes('course='))history.replaceState(null,'',location.pathname);
  previousFocus?.focus({preventScroll:true});mascot.react(1);
};
window.addEventListener('message',e=>{
  if(frame&&e.origin===location.origin&&e.source===frame.contentWindow&&e.data==='ssam-close')lesson.close();
});
$('#ask').onclick=()=>ask();
$('#search').oninput=render;
document.querySelectorAll('[data-view]').forEach(b=>b.onclick=()=>go(b.dataset.view));
$('#more').onclick=()=>modal('전체 메뉴',button('학교·학년 변경',profile),...['홈','문제집','학교족보','내 수업','함께','용돈미션'].map(s=>button(s,()=>go(s))),button('기존 강좌 목록',()=>location.href='../'));
window.addEventListener('scroll',()=>{
  if(Math.abs(scrollY-lastY)<8)return;
  nav.classList.toggle('away',scrollY>90&&scrollY>lastY&&!nav.matches(':focus-within'));
  lastY=scrollY;
},{passive:true});
nav.onfocusin=()=>nav.classList.remove('away');
render();
const savedIndex=Number(new URLSearchParams(location.search).get('course')??-1);
if(courses[savedIndex]){
  const c=courses[savedIndex];
  let book;
  try{book=JSON.parse(localStorage.getItem('ssam-a2ui-demo-saved-v1')||'[]').find(s=>s.index===savedIndex)?.books[0]}catch{}
  ask(c.books.find(b=>b.title===book)?.title||c.title,true);
}else if(!state.school)profile();
