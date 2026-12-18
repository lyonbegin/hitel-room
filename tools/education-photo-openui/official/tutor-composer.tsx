import React, {useEffect, useLayoutEffect, useRef, useState} from "react";
import {useThread, useThreadList, IconButton, GenUIUserMessage, type Message} from "@openuidev/react-ui";
import {ArrowUp, Camera, ImagePlus, Plus, Square, X} from "lucide-react";
import {EFFORTS, getEffort, setEffort} from "./pages-transport";
import "./tutor-composer.css";
import {v5,useVoice,TutorReaction,lessonContext} from "./tutor-v5";
// The pinned SDK has its own safe multimodal user-message renderer.
// Its auto-GenUI user-message override handles only strings, so use the
// official multimodal renderer for array content and keep GenUI for text.
import {UserMessageContent} from "../node_modules/@openuidev/react-ui/dist/components/AgentInterface/UserMessageContent.js";
export function TutorUserMessage({message}:{message:Message}){
  if(message.role!=="user"||typeof message.content==="string")return <GenUIUserMessage message={message}/>;
  return <div className="openui-agent-thread-message-user"><div className="openui-agent-thread-message-user__content" data-multiline><UserMessageContent message={message}/></div></div>;
}

type Photo = {name:string; url:string};
const MAX_PHOTOS=3;
async function preparePhoto(file:File):Promise<Photo>{
  if(!file.type.startsWith("image/")&&!/\.(heic|heif|jpg|jpeg|png|webp|gif)$/i.test(file.name))
    throw Error("이미지 파일을 선택해 주세요.");
  const src=URL.createObjectURL(file);
  try{
    const img=new Image(); img.src=src;
    await img.decode();
    const canvas=document.createElement("canvas");
    const ratio=Math.min(1,1920/Math.max(img.naturalWidth,img.naturalHeight));
    canvas.width=Math.max(1,Math.round(img.naturalWidth*ratio));
    canvas.height=Math.max(1,Math.round(img.naturalHeight*ratio));
    const ctx=canvas.getContext("2d");
    if(!ctx)throw Error("사진을 처리할 수 없습니다.");
    ctx.fillStyle="#fff";ctx.fillRect(0,0,canvas.width,canvas.height);
    ctx.drawImage(img,0,0,canvas.width,canvas.height);
    let quality=.86,url=canvas.toDataURL("image/jpeg",quality);
    while(url.length>480000&&quality>.45){quality-=.09;url=canvas.toDataURL("image/jpeg",quality);}
    while(url.length>480000&&Math.max(canvas.width,canvas.height)>800){
      const next=document.createElement("canvas");next.width=Math.round(canvas.width*.82);next.height=Math.round(canvas.height*.82);
      next.getContext("2d")!.drawImage(canvas,0,0,next.width,next.height);
      canvas.width=next.width;canvas.height=next.height;ctx.drawImage(next,0,0);
      url=canvas.toDataURL("image/jpeg",quality);
    }
    if(!url.startsWith("data:image/jpeg;base64,")||url.length>480000)throw Error("사진 크기가 너무 큽니다.");
    return {name:file.name||"문제 사진",url};
  }finally{URL.revokeObjectURL(src);}
}

export function TutorComposer(){
  const processMessage=useThread(s=>s.processMessage);
  const cancelMessage=useThread(s=>s.cancelMessage);
  const running=useThread(s=>s.isRunning);
  const loading=useThread(s=>s.isLoadingMessages);
  const threadId=useThreadList(s=>s.selectedThreadId);
  const [text,setText]=useState("");
  const [photos,setPhotos]=useState<Photo[]>([]);
  const [effort,setLevel]=useState(getEffort);
  const [menu,setMenu]=useState(false);
  const [pending,setPending]=useState(false);
  const [error,setError]=useState("");
  const textarea=useRef<HTMLTextAreaElement>(null);
  const camera=useRef<HTMLInputElement>(null),album=useRef<HTMLInputElement>(null),menuRef=useRef<HTMLDivElement>(null);
  const voice=useVoice(text,setText,setError);
  const messages=useThread(s=>s.messages);
  const [focused,focus]=useState(false);
  const [draft,setDraft]=useState(effort);
  const panel=useRef<HTMLDialogElement>(null);
  const generation=useRef(0);
  useEffect(()=>{
    function reset(){
      generation.current++;setText("");setPhotos([]);setMenu(false);setError("");setPending(false);
      panel.current?.close();
    }
    reset();
    window.addEventListener("ssam-clear",reset);
    return ()=>{generation.current++;window.removeEventListener("ssam-clear",reset)};
  },[threadId]);
  const injected=useRef(false);
  useEffect(()=>{
    if(!v5||loading||injected.current||!window.frameElement)return;
    const host=window.frameElement as HTMLIFrameElement & {ssamPhoto?:string};
    injected.current=true;
    if(host.dataset.autoCamera==="1")setMenu(true);
    const img=host.ssamPhoto;
    if(!messages.length&&host.dataset.draft)setText(host.dataset.draft);
    if(img?.startsWith("data:image/jpeg;base64,")){
      const gen=generation.current;setPending(true);
      const bytes=Uint8Array.from(atob(img.split(",")[1]),c=>c.charCodeAt(0));
      preparePhoto(new File([bytes],"학습 자료.jpg",{type:"image/jpeg"}))
        .then(p=>{if(gen===generation.current)setPhotos([p])})
        .catch(()=>{if(gen===generation.current)setError("이미지를 다시 첨부해 주세요.")})
        .finally(()=>{if(gen===generation.current)setPending(false)});
    }
  },[loading,threadId,messages.length]);
  useEffect(()=>{
    if(!menu)return;
    const close=(e:PointerEvent)=>{if(!menuRef.current?.contains(e.target as Node))setMenu(false);};
    const escape=(e:KeyboardEvent)=>{if(e.key==="Escape")setMenu(false);};
    document.addEventListener("pointerdown",close);document.addEventListener("keydown",escape);
    return ()=>{document.removeEventListener("pointerdown",close);document.removeEventListener("keydown",escape);};
  },[menu]);
  useLayoutEffect(()=>{if(textarea.current){textarea.current.style.height="0px";textarea.current.style.height=Math.max(32,textarea.current.scrollHeight)+"px";}},[text]);
  async function choose(e:React.ChangeEvent<HTMLInputElement>){
    const files=Array.from(e.target.files||[]);e.target.value="";setMenu(false);
    if(!files.length||running||loading||pending)return;
    const available=MAX_PHOTOS-photos.length;
    if(available<=0){setError("사진은 한 번에 3장까지 첨부할 수 있습니다.");return;}
    const gen=generation.current;
    setPending(true);setError(files.length>available?"사진은 한 번에 3장까지 첨부할 수 있습니다.":"");
    try{
      const result=await Promise.allSettled(files.slice(0,available).map(preparePhoto));
      if(gen!==generation.current)return;
      const ready=result.flatMap(r=>r.status==="fulfilled"?[r.value]:[]);
      setPhotos(old=>[...old,...ready].slice(0,MAX_PHOTOS));
      if(result.some(r=>r.status==="rejected"))setError("읽을 수 없는 사진이 있습니다. JPG 또는 PNG로 다시 선택해 주세요.");
    }finally{if(gen===generation.current)setPending(false);}
  }
  function submit(){
    if(running||loading||pending||(!text.trim()&&!photos.length))return;
    if(voice.mode==="listening")return;
    if(v5)voice.stop();
    const context=v5&&!messages.length?lessonContext():"";
    const prompt=(context?"[학습 범위: "+context+"]\n":"")+(text.trim()||(photos.length?"사진 속 문제를 함께 풀어 주세요.":""));
    const content=photos.length
      ? [{type:"text" as const,text:prompt||"사진 속 문제를 함께 풀어 주세요."},...photos.map(p=>({type:"binary" as const,mimeType:"image/jpeg",url:p.url,filename:p.name}))]
      : prompt;
    void processMessage({role:"user",content});
    setText("");setPhotos([]);setError("");setMenu(false);
  }
  const level=v5?draft:effort;
  function update(value:typeof effort){
    if(v5)setDraft(value);
    else {setEffort(value);setLevel(value)}
  }
  const picker=<div className="hitel-effort">
        <label htmlFor="hitel-reasoning-effort">추론 수준 <strong>{level.toUpperCase()}</strong></label>
        <input id="hitel-reasoning-effort" aria-label="추론 수준" aria-valuetext={level} type="range" min="0" max={EFFORTS.length-1} step="1" value={EFFORTS.indexOf(level)}
          onChange={e=>{const level=EFFORTS[Number(e.target.value)];update(level);}}/>
        <div className="hitel-effort-labels">{EFFORTS.map(l=><button key={l} type="button" className={l===level?"active":""} onClick={()=>{update(l);}}>{l.toUpperCase()}</button>)}</div>
      </div>;
  return <div className="openui-agent-thread-composer hitel-tutor-composer">
    {v5&&<TutorReaction text={text} photos={photos.length} mode={voice.mode} focused={focused} menu={menu} pending={pending}/>}
    <div className="hitel-tutor-input-frame">
      {v5?<dialog ref={panel} className="v5-effort" aria-label="루나 추론 수준">
        <h3>루나 / 추론 수준</h3>
      {picker}
        <button onClick={()=>panel.current?.close()}>취소</button>
        <button onClick={()=>{setEffort(draft);setLevel(draft);panel.current?.close()}}>적용</button>
      </dialog>:
      picker
      }
      {photos.length>0&&<div className="hitel-photo-previews">{photos.map((p,i)=><div className="hitel-photo-preview" key={p.name+i}><img src={p.url} alt={p.name}/><button type="button" aria-label={p.name+" 삭제"} onClick={()=>setPhotos(old=>old.filter((_,k)=>k!==i))}><X size={15}/></button></div>)}</div>}
      {error&&<p role="alert" className="hitel-attachment-status">{error}</p>}
      {pending&&<p role="status" className="hitel-attachment-status">사진 준비 중…</p>}
      <div className="openui-agent-thread-composer__input-wrapper">
        <textarea ref={textarea} value={text} rows={1} className="openui-agent-thread-composer__input" aria-label="쌤에게 질문" placeholder="쌤에게 질문하세요…"
          onFocus={()=>{focus(true);setMenu(false)}} onBlur={()=>focus(false)}
          onChange={e=>{setMenu(false);if(voice.mode)voice.stop();setText(e.target.value)}} onKeyDown={e=>{if(e.key==="Enter"&&!e.shiftKey&&!e.nativeEvent.isComposing&&e.nativeEvent.keyCode!==229){e.preventDefault();submit();}}}/>
        <div className="openui-agent-thread-composer__action-bar">
          {v5&&<>
            <button className="v5-level" onClick={()=>{setDraft(effort);panel.current?.showModal()}}>추론 {effort.toUpperCase()}</button>
            {messages.at(-1)?.role==="assistant"&&!running&&voice.mode!=="listening"&&<button onClick={voice.speak}>{voice.mode==="reading"?"읽기 중지":"읽기"}</button>}
            <button disabled={running||loading} onClick={voice.listen}>{voice.mode==="listening"?"녹음 종료":"마이크"}</button>
            {voice.mode==="listening"&&<button onClick={voice.cancel}>취소</button>}
          </>}
          <div className="hitel-plus-anchor" ref={menuRef}>
            <IconButton size="small" variant="secondary" icon={<Plus size="1.15em"/>} aria-label="사진 첨부" aria-expanded={menu} disabled={running||loading||pending} onClick={()=>setMenu(v=>!v)}/>
            {menu&&<div className="hitel-attachment-menu" role="group" aria-label="사진 첨부 선택">
              <button type="button" onClick={()=>{camera.current?.click();setMenu(false);}}><Camera size={19}/>카메라 촬영</button>
              <button type="button" onClick={()=>{album.current?.click();setMenu(false);}}><ImagePlus size={19}/>사진 앨범</button>
            </div>}
            <input ref={camera} type="file" accept="image/*" capture="environment" data-testid="camera-input" hidden onChange={choose}/>
            <input ref={album} type="file" accept="image/*" multiple data-testid="album-input" hidden onChange={choose}/>
          </div>
          <IconButton onClick={running?cancelMessage:submit} icon={running?<Square size="1em" fill="currentColor"/>:<ArrowUp size="1em"/>} size="small" variant="primary"
            disabled={!running&&(voice.mode==="listening"||loading||pending||(!text.trim()&&!photos.length))} aria-label={running?"응답 중지":"보내기"} className="openui-agent-thread-composer__submit-button"/>
        </div>
      </div>
    </div>
  </div>;
}

