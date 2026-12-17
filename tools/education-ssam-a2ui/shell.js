(()=>{if(typeof makeBody!=="function"||typeof topBar!=="function"||typeof bottomFor!=="function"||typeof render!=="function")return;
const oldBody=makeBody,oldTop=topBar,oldBottom=bottomFor;
makeBody=function(id){return id==="groups"?'<iframe id="hitel-ssam-a2ui" title="쌤 추천" src="/hitel-room/education/ssam/" style="width:100%;height:calc(100dvh - 114px);min-height:440px;border:0;display:block"></iframe>':oldBody(id)};
topBar=function(id){return id==="groups"?'<header class="appbar hs-shell-header"><h2>쌤</h2></header>':oldTop(id)};
bottomFor=function(id){const html=oldBottom(id);return typeof html==="string"?html.replace(/(<span[^>]*>)학습반(<\/span>)/g,"$1쌤$2"):html};
render();
})();