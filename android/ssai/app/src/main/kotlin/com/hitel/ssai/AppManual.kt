package com.hitel.ssai

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName

/*
 * Manuals of other apps, and plans made from them.
 * A manual says which screens an app has, how to get to each one at once, and what can be entered, pressed and read there.
 * The chat AI is given the manual of one app and answers with a plan in JSON that names only screens, fields and buttons.
 * The plan is checked against the manual and turned into steps here; the phone carries them out without asking an AI.
 * No Android classes here, so it can be tested without a phone.
 */

/** One place on a screen. [labels] are other words for the same button, for example in another language. */
data class ManualSpot(val id:String="",val labels:List<String> = emptyList(),val nth:Int=-1,val ask:Boolean=false,val wait:Long=0,
    /** For reading: the part in brackets of every line that looks like this. */
    val like:String="",
    /** For a field: press the keyboard's search key afterwards. */
    val enter:Boolean=false)
/** One move on the way to a screen. */
data class ManualGo(val link:String="",val open:Boolean=false,val tap:ManualSpot?=null,val check:ManualSpot?=null,val input:ManualSpot?=null,val text:String="",
    /** The screen that leads to the same place when this one is not in the list. */
    val otherwise:String="")
data class ManualScreen(val about:String="",val needs:List<String> = emptyList(),val go:List<ManualGo> = emptyList(),
    val inputs:Map<String,ManualSpot> = emptyMap(),val actions:Map<String,ManualSpot> = emptyMap(),val reads:Map<String,ManualSpot> = emptyMap())
data class Manual(val app:String="",@SerializedName("package") val pkg:String="",val version:String="",val can:String="",val screens:Map<String,ManualScreen> = emptyMap()) {
    /** What the AI reads: names only. Addresses and ids stay here, so it cannot make any up. */
    fun outline()=Gson().toJson(mapOf("app" to app,"screens" to screens.mapValues{(_,s)->
        mapOf("about" to s.about,"values" to s.needs,"input" to s.inputs.keys,"do" to s.actions.keys,"read" to s.reads.keys).filterValues{it !is Collection<*>||it.isNotEmpty()}}))
}

object AppManuals {
    @Volatile var all:List<Manual> = emptyList();private set
    fun load(files:List<String>){all=files.mapNotNull{read(it)}}
    fun read(json:String):Manual? = runCatching{Gson().fromJson(json,Manual::class.java)}.getOrNull()?.takeIf{it.pkg.isNotBlank()&&it.screens.isNotEmpty()}
    fun of(pkg:String)=all.find{it.pkg==pkg}
    fun has(pkg:String)=of(pkg)!=null
    /** The short list that goes with every conversation. The manual itself is sent only for the app that is needed. */
    fun index()=if(all.isEmpty())"" else "\n\n사용명세서가 있는 앱입니다. 부탁이 아래 앱으로 할 수 있는 일이면 //APP 줄로 app, package, goal만 정하세요. goal에는 받는 사람, 보낼 글, 도착지, 검색어처럼 주인이 말한 것을 빠짐없이 적습니다. 화면을 여는 순서는 명세서를 보고 따로 정합니다.\n"+
        all.joinToString("\n"){"- "+it.app+" ("+it.pkg+"): "+it.can}
}

/** [error] is for the AI, which may try once more. [ask] is for the owner. */
data class ManualPlan(val steps:List<SkillStep> = emptyList(),val values:Map<String,String> = emptyMap(),val done:String="",val ask:String="",val no:Boolean=false,val error:String="") {
    companion object {
        const val rules="당신은 휴대폰 앱의 사용명세서를 보고 할 일의 순서를 정하는 비서입니다. JSON 하나로만 답하세요. 설명을 붙이지 마세요.\n"+
            "형식: {\"steps\":[...],\"done\":\"끝난 뒤 주인에게 할 말 한 문장\"}\n"+
            "steps에는 아래만 씁니다.\n"+
            "{\"go\":\"화면 이름\",\"values\":{\"값 이름\":\"값\"}} 그 화면으로 바로 갑니다. 첫 단계는 항상 이것입니다. 화면의 values에 적힌 값을 모두 채웁니다.\n"+
            "{\"input\":\"입력칸 이름\",\"text\":\"넣을 글\"} 지금 화면의 입력칸에 글을 넣습니다.\n"+
            "{\"do\":\"버튼 이름\"} 지금 화면의 버튼을 누릅니다.\n"+
            "{\"read\":\"읽을 것 이름\"} 화면에서 알아낸 내용을 주인에게 들려줍니다.\n"+
            "규칙:\n- 명세서에 있는 이름만 그대로 씁니다. 없는 화면이나 버튼을 만들지 마세요.\n- 사람 이름, 글, 숫자는 주인이 말한 그대로 씁니다. 보낼 글을 맡겼으면 짧고 공손하게 씁니다.\n"+
            "- 꼭 필요한 값을 주인이 말하지 않았으면 {\"ask\":\"물어볼 말\"}로만 답하세요. 지어내지 마세요.\n- 명세서로 할 수 없는 일이면 {\"no\":true}로만 답하세요.\n"+
            "- done에는 화면에서 확인해야 아는 시간, 요금, 가격을 적지 마세요.\n"+
            "예: {\"steps\":[{\"go\":\"대화방\",\"values\":{\"받는 사람\":\"엄마\"}},{\"input\":\"메시지\",\"text\":\"지금 출발해\"},{\"do\":\"전송\"}],\"done\":\"엄마에게 보냈어요.\"}"
        fun question(m:Manual,said:List<String>,goal:String,error:String="")="명세서:\n"+m.outline()+"\n\n주인이 한 말:\n"+said.joinToString("\n"){"- "+it.take(500)}+"\n\n할 일: "+goal+(if(error.isEmpty())"" else "\n\n방금 답은 쓸 수 없습니다: "+error+" 고쳐서 다시 답하세요.")

        private fun bad(why:String)=ManualPlan(error=why)
        fun read(raw:String,m:Manual):ManualPlan {
            val o=runCatching{JsonParser.parseString(raw.substring(raw.indexOf('{'),raw.lastIndexOf('}')+1)).asJsonObject}.getOrNull()?:return bad("JSON이 아닙니다.")
            fun JsonObject.word(k:String,max:Int=500)=get(k)?.takeIf{it.isJsonPrimitive}?.asString?.trim()?.take(max).orEmpty()
            o.word("ask").takeIf{it.isNotEmpty()}?.let{return ManualPlan(ask=it)}
            if(o.word("no")=="true")return ManualPlan(no=true)
            val list=o.get("steps")?.takeIf{it.isJsonArray}?.asJsonArray?:return bad("steps가 없습니다.")
            if(list.size() !in 1..20)return bad("steps는 1개부터 20개까지입니다.")
            val steps=mutableListOf<SkillStep>();val values=LinkedHashMap<String,String>()
            /** The same name with another value becomes a name of its own, so two messages do not overwrite each other. */
            fun keep(name:String,v:String):String {
                if(values[name]==null||values[name]==v){values[name]=v;return name}
                var i=2;while(values["$name $i"].let{it!=null&&it!=v})i++
                values["$name $i"]=v;return "$name $i"
            }
            fun full(id:String)=if(id.isEmpty()||':' in id)id else m.pkg+":id/"+id
            fun mark(s:ManualSpot,names:Map<String,String>,edit:Boolean=false):Mark {
                fun word(t:String)=names.entries.fold(t){x,(a,b)->x.replace("{$a}","{$b}")}
                val first=word(s.labels.firstOrNull().orEmpty())
                return Mark(id=full(s.id),label=first,cls="",index=0,edit=edit,slot=AppTalk.slots(first).isNotEmpty(),row=!edit&&s.id.isNotEmpty()&&first.isNotEmpty(),nth=if(edit)s.nth else -1,also=s.labels.drop(1).map(::word).ifEmpty{null})
            }
            var here:ManualScreen?=null;var typed=false
            for(e in list){
                val x=e.takeIf{it.isJsonObject}?.asJsonObject?:return bad("단계는 {}로 적습니다.")
                val go=x.word("go",60);val input=x.word("input",60);val press=x.word("do",60);val look=x.word("read",60)
                if(go.isNotEmpty()){
                    val s=m.screens[go]?:return bad("‘$go’ 화면은 명세서에 없습니다. 있는 화면: "+m.screens.keys.joinToString(", ")+".")
                    val given=x.get("values")?.takeIf{it.isJsonObject}?.asJsonObject
                    val names=HashMap<String,String>()
                    for(n in s.needs){
                        val v=given?.word(n,200).orEmpty()
                        if(v.isEmpty())return bad("‘$go’ 화면에는 ‘$n’ 값이 필요합니다. 주인이 말하지 않았으면 ask로 물어보세요.")
                        names[n]=keep(n,v)
                    }
                    fun word(t:String)=names.entries.fold(t){y,(a,b)->y.replace("{$a}","{$b}")}
                    fun way(all:List<ManualGo>,more:Boolean):List<SkillStep>?{return all.map{g->when{
                        g.link.isNotEmpty()->SkillStep("link",text=word(g.link),note=go)
                        g.open->SkillStep("open",text=m.app)
                        g.tap!=null->mark(g.tap,names).let{k->SkillStep("tap",k,note=k.label,ask=g.tap.ask.takeIf{it},wait=g.tap.wait.takeIf{it>0},instead=if(more&&g.otherwise.isNotEmpty())m.screens[g.otherwise]?.let{way(it.go,false)} else null)}
                        g.input!=null->SkillStep("type",mark(g.input,names,true),text=word(g.text),note="찾기")
                        g.check!=null->SkillStep("check",Mark(id=full(g.check.id)),text=word(g.check.labels.firstOrNull().orEmpty()),wait=g.check.wait.takeIf{it>0})
                        else->return null
                    }}}
                    steps.addAll(way(s.go,true)?:return bad("명세서의 ‘$go’ 화면에 잘못된 단계가 있습니다."))
                    here=s;typed=false
                    continue
                }
                val s=here?:return bad("첫 단계는 go여야 합니다.")
                when{
                    input.isNotEmpty()->{
                        val spot=s.inputs[input]?:return bad("지금 화면에는 ‘$input’ 입력칸이 없습니다. 있는 입력칸: "+s.inputs.keys.joinToString(", ").ifEmpty{"없음"}+".")
                        val t=x.word("text",2000)
                        if(t.isEmpty())return bad("‘$input’에 넣을 글이 없습니다.")
                        steps.add(SkillStep("type",mark(spot,emptyMap(),true),text="{"+keep(input,t)+"}",note=input));if(spot.enter)steps.add(SkillStep("enter"));typed=true
                    }
                    press.isNotEmpty()->{
                        val spot=s.actions[press]?:return bad("지금 화면에는 ‘$press’ 버튼이 없습니다. 있는 버튼: "+s.actions.keys.joinToString(", ").ifEmpty{"없음"}+".")
                        if(s.inputs.isNotEmpty()&&!typed)return bad("‘$press’ 전에 입력칸을 채워야 합니다.")
                        steps.add(SkillStep("tap",mark(spot,emptyMap()),note=press,ask=spot.ask.takeIf{it},wait=spot.wait.takeIf{it>0}));typed=false
                    }
                    look.isNotEmpty()->{
                        val spot=s.reads[look]?:return bad("지금 화면에서 ‘$look’은(는) 읽을 수 없습니다. 읽을 수 있는 것: "+s.reads.keys.joinToString(", ").ifEmpty{"없음"}+".")
                        if(spot.like.isNotEmpty()){steps.add(SkillStep("read",Mark(label=spot.like),note=look,wait=spot.wait.takeIf{it>0}));continue}
                        val ids=spot.id.split(',').map{full(it.trim())}
                        steps.add(SkillStep("read",Mark(id=ids[0]),text=ids.joinToString(","),note=look,wait=spot.wait.takeIf{it>0}))
                    }
                    else->return bad("단계에는 go, input, do, read 중 하나가 있어야 합니다.")
                }
            }
            return ManualPlan(steps,values,o.word("done",200))
        }
    }
}
