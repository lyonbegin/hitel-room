/* Connect allowance missions to the learner's selected SSAM courses and daily plan. */
(() => {
  const catalog=()=>window.SSAMCourseCatalog;
  const store=()=>window.SSAMMissionStore;
  const ctxKey='ssam-mission-context-v1', draftsKey='ssam-mission-drafts-v1';
  const read=(key,fallback)=>{try{return JSON.parse(sessionStorage.getItem(key))??fallback}catch{return fallback}};
  const write=(key,value)=>{try{sessionStorage.setItem(key,JSON.stringify(value))}catch{}};
  const context=()=>read(ctxKey,{});
  const setContext=v=>write(ctxKey,v);
  const drafts=()=>read(draftsKey,{});
  const draft=id=>drafts()[id]||{};
  const saveDraft=(id,v)=>{const all=drafts();all[id]=v;write(draftsKey,all)};
  const clearDraft=id=>{const all=drafts();delete all[id];write(draftsKey,all)};
  const today=()=>{const d=new Date();return d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0')};
  const dateLabel=s=>{const d=new Date(s+'T12:00:00');return Number.isFinite(d.getTime())?
    (d.getMonth()+1)+'월 '+d.getDate()+'일 '+['일','월','화','수','목','금','토'][d.getDay()]+'요일':s};
  const B=(label,action,id='',primary=false)=>'<button type="button" class="mj-btn'+(primary?' mj-primary':'')+
    '" data-mj-action="'+action+'" data-mj-id="'+esc(id)+'">'+esc(label)+'</button>';
  const head=(title,back)=>'<div class="cat-head">'+B('‹ 뒤로','back',back)+'<h1>'+esc(title)+'</h1></div>';
  const steps=(active)=>'<section class="mj-flow" aria-label="미션 시작 단계"><h2>미션 시작 순서</h2>'+
    '<ol>'+['쌤 선택','매일 일정 확인','조건 설정'].map((s,i)=>'<li class="'+(i<active?'complete':i===active?'current':'')+'"'+
      (i===active?' aria-current="step"':'')+'><span>'+(i<active?'✓':i+1)+'</span><b>'+s+'</b></li>').join('')+'</ol></section>';
  const note=t=>'<p class="mj-note">'+esc(t)+'</p>';
  const box=(title,body)=>'<section class="mj-card"><h2>'+esc(title)+'</h2>'+body+'</section>';
  const actions=body=>'<div class="mj-actions">'+body+'</div>';
  const route=r=>{if(currentMobileRoute()===r){draw();window.scrollTo(0,0)}else goMobileRoute(r)};
  const days=id=>catalog()?.dailyPlan(id)||[];
  const currentCourse=()=>catalog()?.courseInfo(context().courseId);
  const guardians=['엄마','아빠'];
  function openCourse(id,origin='missions'){
    const c=catalog()?.courseInfo(id);
    if(!c?.enrolled)return false;
    catalog().clearPick();
    const plan=days(id),saved=draft(id);
    const chosen=plan.find(d=>d.date===saved.start)||plan.find(d=>d.date>=today())||plan[0];
    setContext({courseId:id,origin,dayIds:(saved.dayIds||[]).filter(id=>plan.some(d=>d.id===id)),page:Math.floor(Math.max(0,plan.findIndex(d=>d.id===chosen?.id))/7),editId:'',returnForm:false});
    route('mission-schedule');return true;
  }
  window.SSAMMissionJourney={openCourse,steps};
  const courseCard=c=>'<article class="mj-card mj-course"><div class="mj-course-mark" aria-hidden="true">'+esc(c.subject.slice(0,1))+'</div>'+
    '<div class="mj-course-body"><small>'+esc(c.subject)+' · 내 수업</small><h3>'+esc(c.title)+'</h3>'+
    note(c.book?'선택 교재 · '+c.book:'교재 미선택')+actions(B('이 쌤으로 미션 만들기','choose',c.id,true))+'</div></article>';
  function picker(back='home'){
    const cs=catalog()?.myCourses()||[], linked=store()?.linked()||[];
    return head('용돈미션',back)+
      '<h2 class="mj-section">내 용돈미션</h2>'+
      (linked.length?linked.map(m=>box(m.title,note(m.status+' · '+m.done+'/'+m.target+'개 학습 항목')+
        actions(B('미션 보기','open-mission',m.id)))).join(''):note('아직 만든 미션이 없어요.'))+
      '<h2 class="mj-section">새 미션 만들기</h2>'+steps(0)+
      (cs.length?'<h2 class="mj-section">내가 선택한 쌤</h2>'+note('미션에 연결할 쌤을 선택하면 해당 쌤의 매일 일정이 열려요.')+
        cs.map(courseCard).join('')+actions(B('다른 쌤 찾아보기','find')):
       '<section class="mj-empty"><div class="mj-empty-icon" aria-hidden="true"><svg viewBox="0 0 48 48"><path d="M6 11c7-2 13-1 18 3 5-4 11-5 18-3v24c-7-2-13-1-18 3-5-4-11-5-18-3zM24 14v24M11 17c4 0 7 1 10 3m-10 3c4 0 7 1 10 3m8-6c3-2 6-3 10-3m-10 9c3-2 6-3 10-3"/></svg></div><h2>아직 선택한 쌤이 없어요</h2>'+
        note('쌤 과정을 먼저 내 수업에 담아 주세요. 선택한 쌤의 일정으로 미션을 시작할 수 있어요.')+
        actions(B('쌤 찾아 선택하기','find','',true))+'</section>')+
      actions(B('이전 예시 미션 보기','legacy'));
  }
  function schedule(){
    const state=context(),c=currentCourse();
    if(!c?.enrolled)return picker();
    const plan=days(c.id),pages=Math.max(1,Math.ceil(plan.length/7));
    const page=Math.max(0,Math.min(state.page||0,pages-1)),visible=plan.slice(page*7,page*7+7);
    const isCourse=state.origin==='course';
    const back=state.returnForm?'form':state.origin==='course'?'course':state.origin==='mission-detail'?'detail':'missions';
    const row=d=>{
      const editing=state.editId===d.id;
      const checked=(state.dayIds||[]).includes(d.id);
      return '<article class="mj-day'+(checked?' selected':'')+'"><div class="mj-day-top"><b>'+esc(dateLabel(d.date))+
        '</b><span>'+(d.done?'완료':'예정')+'</span></div><p>'+esc(d.topic)+'</p>'+note('학습 항목 '+d.quantity+'개')+
        (editing?'<form id="mj-day-form" class="mj-form" data-day="'+esc(d.id)+'">'+
          '<label>날짜<input name="date" type="date" value="'+esc(d.date)+'" required></label>'+
          '<label>학습 내용<input name="topic" maxlength="120" value="'+esc(d.topic)+'" required></label>'+
          '<label>학습 항목 수<input name="quantity" type="number" min="1" max="1000" value="'+d.quantity+'" required></label>'+
          '<label class="mj-check"><input name="done" type="checkbox" '+(d.done?'checked':'')+'> 학습 완료</label>'+
          '<p class="mj-error" role="alert"></p>'+actions('<button class="mj-btn mj-primary">일정 저장</button>'+B('취소','cancel-edit'))+'</form>':
          actions('<label class="mj-select"><input type="checkbox" data-mj-day="'+esc(d.id)+'" '+(checked?'checked':'')+'> 미션에 선택</label>'+B('일정 수정','edit',d.id)))+'</article>';
    };
    return head(isCourse?'쌤 매일 일정':'미션에 연결할 매일 일정',back)+
      (isCourse?'':steps(1))+box(c.title,note(c.subject+' · '+(c.book||'교재 미선택'))+
        note('선택한 쌤의 4주 계획에서 만든 예시 일정이에요. 날짜와 학습량을 수정할 수 있어요.'))+
      '<h2 class="mj-section">매일 일정</h2><div class="mj-pagination">'+
      '<button class="mj-btn" data-mj-action="page" data-mj-id="'+(page-1)+'" '+(page===0?'disabled':'')+'>‹ 이전 7일</button>'+
      '<b>'+(page+1)+' / '+pages+'주</b>'+
      '<button class="mj-btn" data-mj-action="page" data-mj-id="'+(page+1)+'" '+(page===pages-1?'disabled':'')+'>다음 7일 ›</button></div>'+
      note('미션으로 묶을 날짜를 선택하세요. 여러 날을 선택할 수 있어요.')+
      (visible.map(row).join('')||note('일정이 없어요.'))+
      '<section class="mj-preview mj-selection" aria-live="polite"><b>선택한 일정</b><p class="mj-note" id="mj-selection-count">'+selectionLabel(c.id,state.dayIds||[])+'</p>'+
      '<button type="button" class="mj-btn mj-primary" data-mj-action="choose-days" '+((state.dayIds||[]).length?'':'disabled')+'>선택한 일정으로 조건 설정</button></section>';
  }
  function selectionLabel(courseId,ids){
    const selected=days(courseId).filter(d=>ids.includes(d.id));
    return selected.length+'일 · 학습 항목 '+selected.reduce((n,d)=>n+d.quantity,0)+'개';
  }
  function range(c,d){
    return days(c.id).filter(v=>Array.isArray(d.dayIds)?d.dayIds.includes(v.id):v.date>=d.start&&v.date<=d.end);
  }
  function preview(c,d){
    const selected=range(c,d),total=selected.reduce((n,v)=>n+v.quantity,0);
    return '<b>연결할 일정</b>'+note(selected.length+'일 · 학습 항목 '+total+'개')+
      note('희망 용돈 '+(Number(d.amount)||0).toLocaleString('ko-KR')+'원 · 선택 일정 모두 완료');
  }
  function form(){
    const c=currentCourse();if(!c?.enrolled)return picker();
    const plan=days(c.id),d=draft(c.id);
    if(!plan.length)return schedule();
    const selected=plan.filter(v=>(d.dayIds||[]).includes(v.id));
    if(!selected.length)return schedule();
    const start=selected[0].date,end=selected[selected.length-1].date;
    const v={title:d.title||c.title+' 완주',start,end,dayIds:selected.map(v=>v.id),amount:d.amount??30000,
      guardian:d.guardian||'',message:d.message||'',score:0};
    saveDraft(c.id,v);
    return head('미션 조건 설정','schedule')+steps(2)+box(c.title,note(c.subject+' · 선택한 쌤 일정 연결')+
      actions(B('매일 일정 수정·확인','edit-schedule')))+
      '<form id="mj-mission-form" class="mj-form">'+
      '<label>미션 이름<input name="title" maxlength="60" value="'+esc(v.title)+'" required></label>'+
      '<input type="hidden" name="start" value="'+esc(start)+'"><input type="hidden" name="end" value="'+esc(end)+'">'+
      '<details class="mj-selected-list"><summary>선택한 일정 '+selected.length+'일 · '+esc(dateLabel(start))+(start===end?'':' ~ '+esc(dateLabel(end)))+'</summary>'+
      selected.map(v=>note(dateLabel(v.date)+' · '+v.topic)).join('')+'</details>'+
      '<label>희망 용돈(원)<input name="amount" type="number" min="1000" max="1000000" step="1000" value="'+v.amount+'" required></label>'+
      '<label>요청할 보호자<select name="guardian" required><option value="">보호자 선택</option>'+
      guardians.map(g=>'<option value="'+esc(g)+'" '+(v.guardian===g?'selected':'')+'>'+esc(g)+'</option>').join('')+'</select></label>'+
      '<label>보호자에게 전할 말 (선택)<textarea name="message" maxlength="200" rows="3" placeholder="미션을 하고 싶은 이유를 적어 주세요.">'+esc(v.message)+'</textarea></label>'+
      note('보호자 이름은 화면 확인용 예시입니다. 실제 알림은 전송되지 않아요.')+
      '<section class="mj-preview" id="mj-preview" aria-live="polite">'+preview(c,v)+'</section>'+
      '<p class="mj-error" id="mj-form-error" role="alert"></p>'+
      '<button class="mj-btn mj-primary">미션 제안하기</button></form>';
  }
  function draw(){
    const r=currentMobileRoute();
    if(!['missions','mission-schedule','mission-new'].includes(r))return false;
    const el=$('section-view');document.body.classList.remove('myview','down','nav-away');document.body.classList.add('sectionview');
    el.hidden=false;$('myclass').hidden=true;document.querySelector('nav').inert=false;
    document.querySelectorAll('nav [data-nav]').forEach(b=>{if(b.dataset.nav==='missions')b.setAttribute('aria-current','page');else b.removeAttribute('aria-current')});
    el.innerHTML=r==='missions'?picker():r==='mission-schedule'?schedule():form();
    return true;
  }
  addEventListener('hashchange',()=>{
    if(!['mission-schedule','mission-new'].includes(currentMobileRoute()))setContext({});
  });
  const legacyDraw=window.drawMissionRoute;
  window.drawMissionRoute=()=>draw()||legacyDraw();
  function formValues(f){
    return {title:String(f.get('title')||'').trim(),start:String(f.get('start')||''),end:String(f.get('end')||''),
      amount:Number(f.get('amount')),guardian:String(f.get('guardian')||''),message:String(f.get('message')||'').trim(),score:0};
  }
  document.addEventListener('click',e=>{
    const b=e.target.closest('[data-mj-action]');if(!b)return;
    const a=b.dataset.mjAction,id=b.dataset.mjId,s=context();
    if(a==='back'){
      if(id==='schedule'){setContext({...s,returnForm:false});route('mission-schedule')}
      else if(id==='course'){catalog().openById(s.courseId)}
      else if(id==='detail'){route('mission-detail')}
      else if(id==='form'){setContext({...s,returnForm:false});route('mission-new')}
      else route(id);
    }else if(a==='find'){catalog().startMissionPick()}
    else if(a==='choose'){openCourse(id,'missions')}
    else if(a==='legacy'){route('legacy-missions')}
    else if(a==='open-mission'){store().open(id)}
    else if(a==='page'){setContext({...s,page:Number(id),editId:''});draw();window.scrollTo(0,0)}
    else if(a==='edit'){setContext({...s,editId:id});draw();$('mj-day-form')?.querySelector('input')?.focus()}
    else if(a==='cancel-edit'){setContext({...s,editId:''});draw()}
    else if(a==='choose-days'){
      const c=currentCourse();if(!c)return;
      const selected=days(c.id).filter(d=>(s.dayIds||[]).includes(d.id));if(!selected.length)return;
      saveDraft(c.id,{...draft(c.id),dayIds:selected.map(d=>d.id),start:selected[0].date,end:selected[selected.length-1].date});
      setContext({...s,editId:'',returnForm:false});route('mission-new');
    }else if(a==='edit-schedule'){
      const c=currentCourse();if(!c)return;
      const d=draft(c.id),plan=days(c.id),i=Math.max(0,plan.findIndex(v=>v.date===d.start));
      setContext({...s,dayIds:d.dayIds||[],page:Math.floor(i/7),editId:'',returnForm:true});route('mission-schedule');
    }
  });
  document.addEventListener('input',e=>{
    const f=e.target.closest('#mj-mission-form');if(!f)return;
    const c=currentCourse();if(!c)return;
    const v={...draft(c.id),...formValues(new FormData(f))};saveDraft(c.id,v);
    const p=$('mj-preview');if(p)p.innerHTML=preview(c,v);
  });
  document.addEventListener('change',e=>{
    const toggle=e.target.closest('[data-mj-day]');
    if(toggle){
      const s=context(),ids=new Set(s.dayIds||[]);
      if(toggle.checked)ids.add(toggle.dataset.mjDay);else ids.delete(toggle.dataset.mjDay);
      const dayIds=[...ids];setContext({...s,dayIds});
      toggle.closest('.mj-day')?.classList.toggle('selected',toggle.checked);
      const count=$('mj-selection-count');if(count)count.textContent=selectionLabel(s.courseId,dayIds);
      const next=document.querySelector('[data-mj-action="choose-days"]');if(next)next.disabled=!dayIds.length;
      return;
    }
    const f=e.target.closest('#mj-mission-form');if(!f)return;
    f.dispatchEvent(new Event('input',{bubbles:true}));
  });
  document.addEventListener('submit',e=>{
    const f=e.target;
    if(f.id==='mj-day-form'){
      e.preventDefault();const c=currentCourse(),v=new FormData(f),s=context();
      if(!c||!catalog().updateDay(c.id,f.dataset.day,{date:v.get('date'),topic:v.get('topic'),quantity:v.get('quantity'),done:v.has('done')})){
        f.querySelector('.mj-error').textContent='날짜 중복과 학습 내용을 확인해 주세요.';return;
      }
      setContext({...s,editId:''});draw();
    }
    if(f.id==='mj-mission-form'){
      e.preventDefault();const c=currentCourse(),v=formValues(new FormData(f)),error=$('mj-form-error');
      if(!c?.enrolled||!v.title||!v.start||v.end<v.start||!guardians.includes(v.guardian)||v.message.length>200||!Number.isInteger(v.amount)||v.amount<1000||v.amount>1000000||
        !Number.isInteger(v.score)||v.score<0||v.score>100){error.textContent='미션 조건을 확인해 주세요.';return}
      const selected=range(c,{...v,dayIds:draft(c.id).dayIds});if(!selected.length){error.textContent='연결할 일정이 없어요.';return}
      const result=store().createLinked({...v,catalogId:c.id,days:selected,amountGoal:v.amount,minScore:v.score});
      if(result.error){error.textContent=result.error;return}
      clearDraft(c.id);setContext({});store().open(result.id);
    }
  });
})();
