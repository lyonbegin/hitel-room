package com.hitel.ssai

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken

/*
 * Learning an app: what its package declares, a map made by walking through its screens, and skills cut out of that map.
 * The map is built the way AutoDroid (arXiv 2308.15272) and AutoDroid-V2 (arXiv 2412.18116) describe: explore first,
 * write down what was seen, and let a small model work from the notes. None of their code is used.
 * No Android classes here, so it can be tested without a phone.
 */

/** What can be read from an installed app without opening it. */
data class AppShortcut(val id:String="",val label:String="")
data class AppFacts(val app:String="",val pkg:String="",val version:String="",
    /** Addresses the app opens itself, from the intent filters of its manifest. */
    val links:List<String> = emptyList(),
    /** Whether it accepts a search from other apps. */
    val search:Boolean=false,val shortcuts:List<AppShortcut> = emptyList(),
    /** Words on the buttons of its layout files, when it has any that can be read. */
    val words:List<String> = emptyList(),val layouts:Int=0)

data class MapPage(val id:Int,val title:String,val path:List<SkillStep>,val controls:List<String>,
    /** Controls that need the owner. Never pressed while learning. */
    val finals:List<Pair<String,SkillStep>> = emptyList(),val from:Int=-1,val samples:Map<String,String> = emptyMap())
data class AppMap(val facts:AppFacts,val pages:List<MapPage>,val taps:Int=0,val note:String="") {
    fun outline()=pages.joinToString("\n"){p->"화면 ${p.id} \"${p.title}\": "+p.controls.take(14).joinToString(", ")+(if(p.finals.isEmpty())"" else " / 물어보고 누를 것: "+p.finals.joinToString(", "){it.first})}
}

/** Walks through an app the way a careful person would: opens things, looks, goes back. Changes nothing. */
class Explorer(private val hands:Hands,private val facts:AppFacts,private val maxPages:Int=36,private val maxTaps:Int=100,private val limitMs:Long=900_000,private val maxDepth:Int=5) {
    class Stopped(val why:String):Exception(why)
    private class Page(val id:Int,val title:String,var screen:Screen,var parent:Page?,var own:List<SkillStep>,val samples:Map<String,String>){
        val heading=title(screen);val path:List<SkillStep> get()=parent?.path.orEmpty()+own
        val todo=ArrayDeque<SkillStep>();val seen=mutableListOf<String>();val finals=mutableListOf<Pair<String,SkillStep>>();val shapes=mutableListOf(shape(screen));var lost=0
    }
    private val pages=mutableListOf<Page>()
    private var taps=0;private var began=0L;private var note="";private var here:Page?=null

    suspend fun run():AppMap {
        began=hands.now()
        fun map()=AppMap(facts,pages.map{MapPage(it.id,it.title,it.path,it.seen.toList(),it.finals.toList(),it.parent?.id?:-1,it.samples)},taps,note)
        try{
            check()
            if(!home())return map().copy(note="앱을 열지 못했어요.")
            val first=settle(0)
            if(facts.pkg.isNotEmpty()&&first.app!=facts.pkg)note="앱을 열자 다른 화면이 나왔어요. 먼저 앱을 한 번 열어 허용과 로그인을 마쳐 주세요."
            here=add(first,null,listOf(SkillStep("open",text=facts.app)),emptyMap())
            while(pages.size<maxPages&&taps<maxTaps){
                check()
                val page=pages.filter{it.todo.isNotEmpty()}.minByOrNull{it.path.size*10+it.id}?:break
                val step=page.todo.removeFirst()
                if(reach(page))follow(page,step)
                else{
                    // Some apps open where they were left. If the same entry is here too, go on from here.
                    val now=here
                    if(now!=null&&step.mark!=null&&step.kind=="tap"&&Skills.find(hands.screen(),step.mark,now.samples)!=null)follow(now,step,page)
                    else if(++page.lost>=2)page.todo.clear()
                }
            }
        }catch(e:Stopped){note=e.why}
        return map()
    }
    private fun check(){hands.blocked().takeIf{it.isNotEmpty()}?.let{throw Stopped(it)};if(hands.now()-began>limitMs)throw Stopped("정한 시간이 다 되어 여기까지 살펴봤어요.")}
    private suspend fun home()=hands.open(facts.pkg.ifBlank{facts.app})!=null
    private suspend fun settle(before:Int,most:Long=2600):Screen {
        val start=hands.now();var last=hands.screen();var still=0
        while(hands.now()-start<most){
            hands.pause(180)
            val s=hands.screen()
            if(s.signature==last.signature&&s.signature!=before&&s.nodes.isNotEmpty()){if(++still>=2)return s}else still=0
            last=s
        }
        return last
    }
    private fun known(s:Screen):Page?{val f=shape(s);val t=title(s);return pages.filter{it.screen.app==s.app}.map{it to it.shapes.maxOf{x->alike(x,f)}}.filter{it.second>=(if(it.first.heading==t).7 else .92)}.maxByOrNull{it.second}?.first}

    private suspend fun add(s:Screen,parent:Page?,own:List<SkillStep>,samples:Map<String,String>):Page {
        // A menu or a list has no title of its own; the first entry is not its name, the button that opened it is.
        val head=title(s)
        val said=own.lastOrNull{it.kind=="tap"&&it.mark?.slot==false}?.note.orEmpty()
        val p=Page(pages.size+1,if(said.isNotEmpty()&&(head.isBlank()||Regex("\\d+:\\d\\d").containsMatchIn(head)||s.nodes.any{it.tap&&it.head==head}))said else head,s,parent,own,samples)
        val path=p.path
        pages.add(p)
        hands.progress("화면 ${pages.size}개 · "+p.title.ifBlank{"새 화면"},false)
        val signs=Regex("로그인|비밀번호 ?찾기|회원 ?가입|log ?in|sign ?in|sign ?up",RegexOption.IGNORE_CASE)
        val login=s.nodes.any{it.secret}&&s.nodes.any{signs.containsMatchIn(it.label)}||s.nodes.count{it.tap&&Regex("로그인|시작하기|log ?in|sign ?in",RegexOption.IGNORE_CASE).containsMatchIn(it.label)&&it.label.length<20}>=2
        if(login){note="로그인 화면이 나왔어요. 로그인한 뒤 다시 학습시키면 더 많이 배웁니다."}
        if(path.size>maxDepth+1)return p
        val mail=s.nodes.any{private.containsMatchIn(it.id.substringAfterLast('/'))}
        val done=HashSet<String>()
        val first=mutableListOf<SkillStep>();val menu=mutableListOf<SkillStep>();val rest=mutableListOf<SkillStep>()
        fun collect(s:Screen){for(v in s.nodes){
            if(v.secret||v.checked!=null)continue
            val label=v.head
            if(v.edit){
                p.seen.add("입력칸 "+label.ifBlank{v.id.substringAfterLast('/')})
                // A message field would leave a draft in front of a real person.
                if(login||!searchy.containsMatchIn(v.id.substringAfterLast('/')+" "+label)||composer.containsMatchIn(v.id+" "+label)||samples.size>=2)continue
                val name=slot(v,s).let{n->if(n in samples)n+" 2" else n}
                if(done.add("edit"+v.id+v.index))first.add(SkillStep("type",Skills.mark(s,v,emptyMap(),false),"{$name}",name))
                continue
            }
            if(!v.tap||label.isBlank()&&v.id.isBlank())continue
            val mark=Skills.mark(s,v,samples,false)
            val step=SkillStep("tap",mark,note=if(mark.slot)mark.label else label.ifBlank{v.id.substringAfterLast('/')}.take(40))
            // Menu entries have short names; content does not. Every entry is worth a look, content only once.
            val word=label.length in 1..(if(label.any{it in '가'..'힣'})12 else 26)&&label.none{it.isDigit()}&&label.count{it==' '}<=3
            if(!done.add(v.cls+v.anchor+(if(mark.row&&!word&&!mark.slot)"row" else v.id+label)))continue
            when(Caution.of(v,s)){
                Caution.Kind.FREE->Unit
                else->{p.seen.add(label);p.finals.add(label.ifBlank{step.note} to step);continue}
            }
            p.seen.add(step.note.replace(Regex("\\{(.+?)\\}"),"$1 결과"))
            if(leave.containsMatchIn(label)||leave.containsMatchIn(v.id.substringAfterLast('/')))continue
            when{
                // The row that shows what was typed: this is how a search goes on.
                mark.slot->first.add(step)
                mark.row&&!word->{if(!mail)rest.add(SkillStep("tap",Skills.mark(s,v,samples,true).let{m->if(m.nth>=0)m else mark},note="첫 항목"))}
                word->menu.add(step)
                else->rest.add(step)
            }
        }}
        collect(s)
        // A menu goes on below the edge of the screen. Results and messages are content and are left where they are.
        if(!login&&!mail&&samples.isEmpty()&&menu.size>=2)for(i in 0 until 5){
            check()
            if(!hands.roll("down"))break
            val more=hands.screen()
            if(facts.pkg.isNotEmpty()&&more.app!=facts.pkg)break
            val had=menu.size+p.finals.size;p.shapes.add(shape(more));collect(more)
            if(menu.size+p.finals.size==had)break
        }
        p.todo.addAll(first.take(3)+menu.take(24)+rest.take(5))
        return p
    }
    /** Goes to a page that was seen before: back if that is enough, otherwise from the start. */
    private suspend fun reach(page:Page):Boolean {
        if(here===page&&known(hands.screen())===page)return true
        repeat(2){
            if(here!=null&&page.path.size<=here!!.path.size){
                hands.back();val s=settle(-1,1200);here=if(s.app==facts.pkg||facts.pkg.isEmpty())known(s) else null
                if(here===page)return true
            }
        }
        if(!home())return false
        settle(0,1500)
        for(step in page.path.drop(1)){check();if(!perform(step,page.samples))return false;settle(-1,900)}
        here=known(hands.screen())
        return here===page
    }
    private suspend fun perform(step:SkillStep,samples:Map<String,String>):Boolean {
        if(step.kind=="enter")return hands.enter()
        val mark=step.mark?:return false
        val until=hands.now()+5000;val look=hands.now()+1200;var looked=false
        while(hands.now()<until){
            val s=hands.screen()
            val v=Skills.find(s,mark,samples)
            if(v!=null){
                if(v.secret||step.kind=="tap"&&Caution.of(v,s)!=Caution.Kind.FREE)return false
                return if(step.kind=="type")hands.type(v,AppTalk.fill(step.text,samples)) else hands.tap(v)
            }
            if(!looked&&step.kind=="tap"&&hands.now()>=look){looked=true;hands.seek(mark,samples);continue}
            hands.pause(150)
        }
        return false
    }
    /** [entry] is the page that this step belongs to, when the same button was used on another one. */
    private suspend fun follow(page:Page,step:SkillStep,entry:Page=page) {
        taps++
        val before=hands.screen()
        val samples=if(step.kind=="type")page.samples+(step.note to sample(step.note)) else page.samples
        hands.progress("화면 ${pages.size}개 · "+AppRunner.label(step,samples),false)
        if(!perform(step,samples))return
        var after=settle(before.signature)
        var own=listOf(step)
        if(step.kind=="type"){
            val value=AppTalk.squash(samples.getValue(step.note))
            val offered=after.nodes.any{!it.edit&&it.tap&&AppTalk.squash(it.label).contains(value)}
            // Nothing is offered while typing: press the keyboard's search key, where it only searches.
            if(!offered&&Caution.enter(after.nodes.find{it.edit&&it.focused}?:after.nodes.find{it.edit})==Caution.Kind.FREE&&hands.enter()){after=settle(after.signature,4000);own=own+SkillStep("enter")}
        }
        if(facts.pkg.isNotEmpty()&&after.app!=facts.pkg){
            // Another app or a permission question. Nothing is answered there.
            page.seen.add(step.note+" → 다른 앱")
            hands.back();val s=settle(-1,1200);here=if(s.app==facts.pkg)known(s) else null
            return
        }
        if(after.signature==before.signature){here=page;return}
        val old=if(step.kind=="type")null else known(after)
        // The same screen by a shorter way: keep the short one, also for everything behind it.
        if(old!=null&&old!==entry&&old.parent!=null&&old.samples==entry.samples&&entry.path.size+1<old.path.size){old.parent=entry;old.own=own}
        here=old?:if(pages.size<maxPages)add(after,entry,own,samples) else null
    }
    companion object {
        private val searchy=Regex("search|query|find|where|dest|origin|pickup|place|address|검색|찾기|주소|도착|출발|목적지|어디|장소",RegexOption.IGNORE_CASE)
        private val composer=Regex("message|comment|reply|compose|메시지|메세지|댓글|답장|내용을 입력|비밀번호|password|전화번호|phone|card|카드|이름|email|메일",RegexOption.IGNORE_CASE)
        private val private=Regex("chat|message|msg|mail|inbox|conversation",RegexOption.IGNORE_CASE)
        /** Things that change something or lead away. */
        private val leave=Regex("^(뒤로|위로|뒤로 ?가기|위로 이동|이전|ok|확인|완료|적용|설정 완료|예|네|계속|다음|건너뛰기|done|apply|set|yes|continue|next|skip|navigate up|back|go back)$|일시 ?(정지|중지)|멈춤|중지|정지|재생(?! ?목록)|광고|sponsored|다운로드|받기|저장(?! ?(공간|소|된|용량))|담기|추가(?! ?(설정|정보|기능))|좋아요|싫어요|구독|팔로|공유|녹음|녹화|촬영|카메라|끄기|켜기|편집|수정|변경|재설정|동기화|업데이트|닫기|취소|로그인|인증|선택 ?해제|연결 ?하기|연결 ?해제|페어링|마이크|음성|캡처|(^|[^a-z])(pause|resume|stop|play|ad|download|save|add|like|subscribe|follow|share|record|camera|edit|reset|update|close|cancel|log ?in|sign ?in|mic|voice|turn (on|off)|connect|disconnect|pair)($|[^a-z])",RegexOption.IGNORE_CASE)
        fun slot(v:UiNode,s:Screen):String {
            val t=v.label+" "+v.id.substringAfterLast('/')+" "+s.nodes.filter{!it.tap&&it.anchor==v.anchor}.joinToString(" "){it.label.take(20)}
            return when{Regex("도착|목적지|어디로|dest|arriv|where to",RegexOption.IGNORE_CASE).containsMatchIn(t)->"도착지";Regex("출발|어디서|origin|depart|pickup",RegexOption.IGNORE_CASE).containsMatchIn(t)->"출발지"
                Regex("장소|주소|place|address|지하철|버스",RegexOption.IGNORE_CASE).containsMatchIn(t)->"장소";else->"검색어"}
        }
        fun sample(slot:String)=when(slot.substringBefore(' ')){"도착지","장소"->"서울역";"출발지"->"광화문";else->"음악"}
        fun title(s:Screen)=(s.nodes.firstOrNull{it.label.length in 1..30&&!it.edit&&Regex("title|toolbar|header",RegexOption.IGNORE_CASE).containsMatchIn(it.id)}
            ?:s.nodes.firstOrNull{it.label.length in 2..24&&!it.tap&&!it.edit&&it.own})?.label.orEmpty().replace('\n',' ')
        /** What a screen is made of, without the content that changes. */
        fun shape(s:Screen)=s.nodes.filter{it.own&&(it.tap||it.edit||it.id.isNotEmpty())}.map{v->v.cls+"|"+v.id.ifEmpty{if(v.label.length<=10)v.label else v.anchor}}.toSet()
        fun alike(a:Set<String>,b:Set<String>)=if(a.isEmpty()&&b.isEmpty())1.0 else a.intersect(b).size.toDouble()/a.union(b).size
    }
}

/** One thing the map shows can be done, before it has a name. */
data class Candidate(val n:Int,val steps:List<SkillStep>,val values:Map<String,String>,val where:String,val ends:String,val kind:String)
object Candidates {
    fun from(map:AppMap,limit:Int=36):List<Candidate> {
        val out=mutableListOf<Candidate>()
        fun trail(p:MapPage)=p.path.drop(1).joinToString(" → "){AppRunner.label(it,p.samples.mapValues{e->"{"+e.key+"}"})}
        fun put(steps:List<SkillStep>,values:Map<String,String>,where:String,ends:String,kind:String){
            val used=steps.flatMap{AppTalk.slots(it.text)+AppTalk.slots(it.mark?.label.orEmpty())}.toSet()
            // One skill for one thing: the shortest way there wins.
            val twin=out.indexOfFirst{it.kind==kind&&it.ends==ends&&it.values.keys==values.filterKeys{k->k in used}.keys}
            if(twin>=0){if(out[twin].steps.size>steps.size)out[twin]=out[twin].copy(steps=steps,where=where);return}
            if(out.none{it.steps==steps})out.add(Candidate(out.size+1,steps,values.filterKeys{it in used},where,ends,kind))
        }
        if(map.facts.search)put(listOf(SkillStep("search",text="{검색어}")),mapOf("검색어" to "음악"),"앱이 제공하는 검색","검색 결과","search")
        map.facts.shortcuts.forEach{put(listOf(SkillStep("shortcut",text=it.id,note=it.label)),emptyMap(),"앱 아이콘의 바로가기",it.label,"shortcut")}
        // What the owner would really ask for comes first: buttons at the end of a path, then searches, then plain pages.
        map.pages.filter{it.id>1||it.finals.isNotEmpty()}.sortedByDescending{it.samples.size}.forEach{p->if(p.path.none{s->s.mark?.let{m->m.nth>=0}==true}||p.samples.isNotEmpty())p.finals.filter{f->ends.none{it.containsMatchIn(f.first)}}.take(3).forEach{f->put(p.path+f.second,p.samples,trail(p),"‘"+f.first+"’ 누르기 (누르기 전에 물어봄)","final")}}
        map.pages.filter{it.id>1&&it.samples.isNotEmpty()}.forEach{p->put(p.path,p.samples,trail(p),p.title.ifBlank{"결과 화면"},"input")}
        map.pages.filter{it.id>1&&it.samples.isEmpty()&&it.path.none{s->s.mark?.let{m->m.nth>=0}==true}}.forEach{p->if(worth(p))put(p.path,emptyMap(),trail(p),p.title.ifBlank{p.path.last().note},"page")}
        return out.take(limit).mapIndexed{i,c->c.copy(n=i+1)}
    }
    /** Menus, dialogs and entries that are content (a time, a date) are ways to somewhere, not something to ask for. */
    private val passing=Regex("^(more|more options|더보기|옵션 ?더보기|메뉴|menu|navigate up|뒤로|닫기|취소)$|expand|collapse|switch to|펼치기|접기",RegexOption.IGNORE_CASE)
    private fun worth(p:MapPage)=p.path.drop(1).let{all->all.none{s->s.note.any{it.isDigit()}}&&!passing.containsMatchIn(all.lastOrNull()?.note.orEmpty())&&!passing.containsMatchIn(p.title)&&!Regex("^select |^선택").containsMatchIn(p.title.lowercase())}
    private val ends=listOf(Regex("허용|동의|설치|탈퇴|로그아웃|초기화|삭제|지우기|제거|강제|신고|차단|allow|agree|install|log ?out|delete|remove|force|erase|clear|report|block|disable|사용 ?(중지|안 ?함)|해제",RegexOption.IGNORE_CASE))

    data class Named(val goal:String,val phrases:List<String>)
    /** Used when the model says nothing usable: plain, but correct. */
    fun plain(app:String,c:Candidate):Named {
        val slots=c.values.keys.toList();val with=slots.joinToString(" "){"{$it}"}
        val goal=when(c.kind){"search"->"{검색어} 검색";"final"->(if(with.isEmpty())"" else "$with 넣고 ")+c.ends.substringAfter('‘').substringBefore('’')+" 누르기";"input"->"$with 찾기";else->c.ends.trim('‘','’').take(24)+" 열기"}
        val say=when(c.kind){"search"->"{검색어} 검색해 줘";"input"->"$with 찾아 줘";"final"->if(with.isEmpty())c.ends.substringAfter('‘').substringBefore('’')+" 해 줘" else "$with "+c.ends.substringAfter('‘').substringBefore('’')+" 해 줘";else->goal.removeSuffix("열기").trim()+" 열어 줘"}
        return Named(goal,listOf("${app}에서 $say"))
    }
    /** The name of the screen or button this ends at. */
    fun core(c:Candidate)=if(c.kind=="final")c.ends.substringAfter('‘').substringBefore('’') else c.ends.trim('‘','’').take(24)
    private fun korean(t:String)=t.any{it in '가'..'힣'}
    /** Foreign names of screens and buttons: these only need a Korean word. */
    fun foreign(c:Candidate)=c.values.isEmpty()&&!korean(core(c))&&core(c).any{it.isLetter()}
    /** Jobs with values need a sentence; a plain search already has one. */
    fun sentence(c:Candidate)=c.values.isNotEmpty()&&c.kind!="search"
    const val wordRules="안드로이드 앱의 화면과 버튼 이름을 한국어로 옮깁니다. 이름마다 JSON 한 줄씩, 받은 이름을 모두 답하세요. 설명하지 마세요.\n예:\n{\"name\":\"Notifications\",\"ko\":\"알림\"}\n{\"name\":\"Privacy\",\"ko\":\"개인정보 보호\"}"
    fun askWords(app:String,some:List<Candidate>)="앱: $app\n이름:\n"+some.map{core(it)}.distinct().joinToString("\n")
    /** The answer carries the name itself, so a skipped or added line cannot give one screen the name of another. */
    fun words(raw:String,app:String,some:List<Candidate>):Map<Int,Named> {
        val said=Regex("\\{[^{}]*\\}").findAll(raw).mapNotNull{m->runCatching{val o=JsonParser.parseString(m.value).asJsonObject;AppTalk.squash(o.get("name").asString) to o.get("ko").asString.trim()}.getOrNull()}
            .filter{(_,k)->k.length in 1..20&&korean(k)&&k.none{it in "{}\"\n"}}.distinctBy{it.first}.distinctBy{AppTalk.squash(it.second)}.toMap()
        return some.mapNotNull{c->said[AppTalk.squash(core(c))]?.let{k->
            val own=plain(app,c);val named=plain(app,c.copy(ends=if(c.kind=="final")"‘$k’" else k))
            c.n to Named(named.goal,(named.phrases+own.phrases).distinct())
        }}.toMap()
    }
    private val empty=Regex("검색어|검색|찾기|찾아|열기|열어|보기|보여|하기|해|줘|주세요|눌러|누르기|실행|켜|틀어|설정|홈|메뉴|내정보|프로필|결과|[을를에서로까지의]")
    /** Without the app's name a sentence must still say what it is about; "찾아 줘" alone could mean any app. */
    fun clear(say:String)=AppTalk.squash(say.replace(Regex("\\{[^\\}]*\\}"),"")).replace(empty,"").length>=2
    const val rules="당신은 안드로이드 앱의 사용법을 정리하는 비서입니다. 앱에서 실제로 확인한 길마다, 주인이 시킬 만한 일을 짧은 한국어로 이름 붙입니다. 확인한 것만 쓰고 지어내지 마세요.\n"+
        "길마다 JSON 한 줄씩만 답하세요. 예:\n{\"n\":1,\"goal\":\"알림 설정 열기\",\"say\":\"알림 설정 열어 줘\"}\n{\"n\":2,\"goal\":\"{검색어} 검색\",\"say\":\"{검색어} 찾아 줘\"}\n"+
        "끝이 화면 이름이면 그 화면을 여는 일이고, 끝이 버튼 누르기면 그 버튼이 하는 일입니다. 영어 이름은 뜻이 통하는 한국어로 바꾸세요.\n"+
        "goal은 할 일, say는 주인이 말할 법한 부탁입니다. 바뀌는 값은 주어진 {이름} 그대로 넣고, 없는 이름을 만들지 마세요. 시킬 일이 아니면 {\"n\":1,\"skip\":true}라고 쓰세요."
    fun ask(facts:AppFacts,some:List<Candidate>)="앱: ${facts.app}\n"+some.mapIndexed{i,c->i+1 to c}.joinToString("\n"){(i,c)->"$i. 길: "+c.where.ifBlank{"첫 화면"}+" / 끝: "+c.ends+(if(c.values.isEmpty())"" else " / 바뀌는 값: "+c.values.keys.joinToString(", "){"{$it}"})}
    /** Takes only names that hold exactly the values the steps need. Null means the model would leave it out. */
    fun read(raw:String,app:String,some:List<Candidate>):Map<Int,Named?> = Regex("\\{[^\\n]*\\}").findAll(raw.replace("}, {","}\n{").replace("},{","}\n{")).mapNotNull{m->runCatching{
        val o=JsonParser.parseString(m.value).asJsonObject
        val c=some.getOrNull(o.get("n").asInt-1)?:return@runCatching null
        if(o.get("skip")?.asBoolean==true)return@runCatching c.n to null
        fun text(k:String)=o.get(k)?.takeIf{it.isJsonPrimitive}?.asString?.trim().orEmpty().take(80)
        val goal=text("goal");val say=text("say")
        fun fits(t:String)=t.isNotBlank()&&AppTalk.slots(t).let{it.size==it.toSet().size&&it.toSet()==c.values.keys}&&!(t.replace(Regex("\\{[^\\}]*\\}"),"").contains('{'))
        if(!fits(goal))null else c.n to Named(goal,listOfNotNull(say.takeIf{fits(it)&&AppTalk.squash(it.replace(Regex("\\{[^\\}]*\\}"),"")).length>=3}).flatMap{s->listOf(if(AppTalk.squash(s).startsWith(AppTalk.squash(app)))s else "${app}에서 $s",s.takeIf{clear(it)})}.filterNotNull().distinct().ifEmpty{plain(app,c).phrases})
    }.getOrNull()}.toMap()
    fun skill(facts:AppFacts,c:Candidate,name:Named)=Skill(app=facts.app,pkg=facts.pkg,goal=name.goal,phrases=name.phrases,slots=c.values.keys.toList(),steps=c.steps)
}

/**
 * A skill as a file in the format of Google AI Edge Gallery: a folder with a SKILL.md, front matter, then instructions.
 * The steps stand in a block of their own, which SSAI's `run_app_steps` tool carries out through the accessibility service.
 */
object SkillFile {
    const val tool="run_app_steps"
    private const val fence="```ssai-steps"
    fun folder(s:Skill)=(s.pkg.substringAfterLast('.').ifBlank{"app"}.lowercase().replace(Regex("[^a-z0-9]+"),"-").trim('-').ifBlank{"app"}+"-"+s.id.replace("-","").take(8))
    private fun line(t:String)=t.replace(Regex("[\\r\\n]+")," ").trim()
    fun write(s:Skill):String {
        val example=s.phrases.lastOrNull()?:s.goal
        val meta=linkedMapOf("app" to s.app,"goal" to s.goal,"phrases" to s.phrases,"slots" to s.slots,"answer" to s.answer,"handover" to s.handover,"steps" to s.steps)
        return "---\nname: "+folder(s)+"\ndescription: "+line(s.app+"에서 "+s.goal+". 이렇게 말하면 씁니다, "+example).replace(": "," - ").replace(" #"," ")+"\nmetadata:\n  tool: $tool\n  package: "+s.pkg+"\n  id: "+s.id+"\n  version: "+s.version+"\n---\n\n"+
            "# "+line(s.goal)+"\n\n## Instructions\n\n주인이 이 일을 시키면 `$tool` 도구를 아래 값으로 부르세요. 화면을 다시 살펴볼 필요가 없습니다.\n\n- skill: "+folder(s)+"\n"+s.slots.joinToString(""){"- $it: 주인이 말한 $it\n"}+
            "\n## Steps\n\n"+s.steps.mapIndexed{i,x->"${i+1}. "+line(AppRunner.label(x,emptyMap()))+(if(x.mark!=null&&Caution.of(UiNode(0,x.mark.label,x.mark.id),Screen("",emptyList()))!=Caution.Kind.FREE)" (누르기 전에 주인에게 묻기)" else "")}.joinToString("\n")+
            "\n\n$fence\n"+com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(meta)+"\n```\n"
    }
    /** Reads a skill written above. A Gallery skill without app steps gives null: it has nothing for this tool to do. */
    fun read(text:String):Skill? = runCatching{
        val head=text.trimStart().removePrefix("---").substringBefore("\n---")
        fun field(k:String)=Regex("(?m)^\\s*"+k+":\\s*(.*)$").find(head)?.groupValues?.get(1)?.trim()?.trim('"').orEmpty()
        if(!text.contains(fence))return@runCatching null
        val o=JsonParser.parseString(text.substringAfter(fence).substringBefore("\n```")).asJsonObject
        val steps:List<SkillStep> = Gson().fromJson(o.get("steps"),object:TypeToken<List<SkillStep>>(){}.type)
        val list=object:TypeToken<List<String>>(){}.type
        Skill(id=field("id").takeIf{Regex("[0-9a-fA-F-]{8,40}").matches(it)}?:uid(),app=o.get("app").asString,pkg=field("package"),goal=o.get("goal").asString,phrases=Gson().fromJson(o.get("phrases"),list),
            slots=Gson().fromJson(o.get("slots"),list),steps=steps,answer=o.get("answer")?.asBoolean==true,handover=o.get("handover")?.asString.orEmpty(),version=field("version").toIntOrNull()?:1)
            .takeIf{s->s.steps.isNotEmpty()&&s.steps.first().kind in Skills.starts&&s.steps.all{it.kind in kinds&&(it.kind !in listOf("tap","hold","type")||it.mark!=null)}&&s.steps.size<=40}
    }.getOrNull()
    private val kinds=setOf("open","link","search","shortcut","tap","hold","type","enter","scroll","back","home")
}
