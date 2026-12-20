// Shared SSAM configuration stays read-only. An override lives in this document only.
let temporaryKey=""
let connectionStatus=0
function configuredKey(){
 if(temporaryKey)return temporaryKey
 try{return localStorage.getItem(keyName)?.trim()||""}catch{return ""}
}
function reportConnection(status:number){
 connectionStatus=status
 window.dispatchEvent(new Event("ssai:connection"))
}
export function setTemporaryKey(value:string){
 temporaryKey=value
 reportConnection(0)
}
window.addEventListener("pagehide",()=>setTemporaryKey(""))
window.addEventListener("storage",e=>{if(!e.key||e.key===keyName)reportConnection(0)})
export function connectionInfo(){
 const temporary=!!temporaryKey
 const missing=!configuredKey()
 const label=missing?"AI 연결 설정":connectionStatus===200?"AI 연결됨":connectionStatus>200?"연결 확인":"AI 설정"
 const detail=missing?"이 브라우저에 AI 연결 정보가 없어요. AI 연결 설정에서 개인 API 키를 적용한 뒤 다시 시도해 주세요.":
 connectionStatus===401?"인증이 거부됐어요. AI 연결 설정에서 API 키를 확인해 주세요.":
 connectionStatus===403?"API 사용 권한이 없어요. 프로젝트와 모델 접근 권한을 확인해 주세요.":
 connectionStatus===429?"API 요청 한도 또는 사용 한도를 확인해 주세요.":
 connectionStatus===404?"요청한 AI 모델을 사용할 수 없어요. 모델 설정을 확인해 주세요.":
 connectionStatus>=500?"AI 서버 또는 네트워크에 연결할 수 없어요. 잠시 후 다시 시도해 주세요.":
 connectionStatus>=400?"AI 요청을 처리할 수 없어요. 요청 내용을 확인해 주세요. ("+connectionStatus+")":
 connectionStatus===200?"최근 요청에서 AI 응답을 받았어요.":
 temporary?"이번 화면에 임시 키를 적용했어요. 질문을 전송하면 연결을 확인해요.":"기존 SSAM 연결 정보를 사용해요. 질문을 전송하면 연결을 확인해요."
 return {temporary,label,detail,problem:missing||connectionStatus>=400}
}
