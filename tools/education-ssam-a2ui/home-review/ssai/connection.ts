// Reuse the existing SSAM transport configuration. SSAI has no credential UI.
function configuredKey(){
 try{return localStorage.getItem(keyName)?.trim()||""}catch{return ""}
}
export function canSend(){return !!configuredKey()}
