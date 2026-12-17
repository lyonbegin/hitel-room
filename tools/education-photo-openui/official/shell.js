(()=>{const route="groupPhotoSolve";function install(){
 if(typeof window.YPT_GRAPH!=="object"||typeof renderPhone!=="function"||typeof bottomFor!=="function"||typeof makeBody!=="function")return false;
 window.YPT_GRAPH[route]={title:"문제 풀이",evidence:[],actions:[{text:"학습반",go:"groups"}]};
 if(typeof GROUPS==="object")GROUPS["AI 문제 풀이"]=[route];
 const priorBody=makeBody,priorBottom=bottomFor,priorTop=topBar,priorInspect=window.HITEL_SHELL_INSPECT;
 makeBody=function(id){return id===route?'<iframe id="hitel-official-openui" title="Open Intelligent UI" src="/hitel-room/education/intelligent-ui/" style="width:100%;height:calc(100dvh - 114px);min-height:440px;border:0;display:block" allow="clipboard-write"></iframe>':priorBody(id);};
 topBar=function(id){return id===route?'<header class="appbar hs-shell-header"><h2>Open Intelligent UI</h2></header>':priorTop(id);};
 bottomFor=function(id){let nav=priorBottom(id);if(!nav||!nav.includes("hxs-nav"))return nav;if(id===route)nav=nav.replace(/class="selected"/g,'class=""');return nav.replace("</nav>",'<button type="button" data-go="'+route+'" class="'+(id===route?"selected":"")+'" aria-label="문제 풀이"'+(id===route?' aria-current="page"':"")+'><span class="hxs-navicon" aria-hidden="true">▣</span><span>문제 풀이</span></button></nav>');};
 window.HITEL_SHELL_INSPECT=()=>{const old=typeof priorInspect==="function"?priorInspect():{};return {...old,bottomMenu:[...(old.bottomMenu||["학습반","학습","AI 과외","족보"]),"문제 풀이"],hasQuestionTab:true};};
 render();return true;
}if(!install())console.warn("HITEL official OpenUI shell not found");})();
