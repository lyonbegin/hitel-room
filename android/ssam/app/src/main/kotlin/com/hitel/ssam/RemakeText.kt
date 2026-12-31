package com.hitel.ssam

// Gemma와 주고받는 글의 규칙: 문제 나누기, 답 읽기, 출발점 카드 찾기, 확인되지 않은 말 지우기
data class MadePart(val title:String="",val text:String="",val fig:Fig?=null)
data class Made(val page:Int=0,val at:Int=-1,val core:Int=0,val kind:String="",val topic:String="",val principle:String="",val answer:String="",
    val proof:String="",val source:String="",val doubt:List<String> = emptyList(),val parts:List<MadePart> = emptyList(),val model:String="",val level:String="",val seconds:Int=0){
    val blank get()=kind=="skip"
    val name get()=principle.ifEmpty{topic}
}
data class OriginCard(val name:String="",val keys:List<String> = emptyList(),val origin:String="",val figure:String="")

object RemakeText {
    val titles=listOf("왜 중요할까","무엇 때문에 시작됐을까","바탕이 되는 원리","아주 쉽게 풀어 보기","처음으로 돌아오면","멈추고 생각하기","스스로 해 보기")
    private val clues=listOf("왜중요","시작됐","바탕이","풀어보기","돌아오면","생각하기","스스로")
    private val item=Regex("""^\s*(?:문제\s*)?(\d{1,3})\s*[.)]\s*\S""")
    private val asks=Regex("""구하|구해|\?|？|고르|고른|하시오|하여라|하세요|쓰시오|써라|옳은|알맞은|인가|일까|얼마|몇|_{2,}|①|풀어라|푸시오|푸세요|풀이하|증명|나타내|그리시오""")
    fun asking(rows:List<String>)=rows.any{asks.containsMatchIn(it)}
    fun starts(t:String)=item.containsMatchIn(t)
    /** 문제집 쪽이면 문제마다 [처음 문장, 끝 문장]을 돌려준다. 설명만 있는 쪽이면 비어 있다 */
    fun problems(rows:List<String>):List<IntRange>{
        val starts=rows.indices.filter{item.containsMatchIn(rows[it])}
        if(starts.isEmpty())return emptyList()
        val spans=starts.mapIndexed{n,s->s..((starts.getOrNull(n+1)?:rows.size)-1)}
        val real=spans.filter{r->r.any{asks.containsMatchIn(rows[it])}}
        // 번호 붙은 설명 목록은 문제가 아니다
        return if(real.size*2>spans.size)real.take(20) else emptyList()
    }
    /** 고른 문장이 든 문제, 또는 그 문장과 바로 뒤의 짧은 이어짐 */
    fun around(rows:List<String>,at:Int):IntRange{
        problems(rows).find{at in it}?.let{return it}
        var end=at;var size=rows.getOrNull(at)?.length?:0
        while(end+1<rows.size&&end<at+2&&size+rows[end+1].length<260&&!item.containsMatchIn(rows[end+1])){end++;size+=rows[end].length}
        return at..end
    }
    /** 모델이 '기타'라고 해도 표지, 목차, 판권처럼 보일 때만 건너뛴다 */
    fun frontMatter(s:String)=s.length<80||Regex("차\\s*례|목\\s*차|ISBN|펴낸|발행|판권|저작권|(?i)contents|copyright").containsMatchIn(s)
    /** 영어 지문처럼 한글이 거의 없는 쪽 */
    fun foreign(s:String)=s.count{it in 'a'..'z'||it in 'A'..'Z'}.let{n->n>40&&n>s.count{it in '가'..'힣'}*3}
    fun numbered(rows:List<String>,limit:Int=3200):String{
        val b=StringBuilder()
        for((i,r) in rows.withIndex()){if(b.length+r.length>limit)break;b.append("[${i+1}] $r\n")}
        return b.toString()
    }
    fun field(text:String,key:String)=Regex("""(?m)^[\s*\-#]*"""+Regex.escape(key)+"""[\s*]*[:：]\s*(.+)$""").find(text)?.groupValues?.get(1)?.replace("**","")?.trim()?.takeUnless{it in listOf("없음","없다","없음.","-")}.orEmpty()
    fun sections(text:String):Map<Int,String>{
        val out=sortedMapOf<Int,StringBuilder>();var now=-1
        for(line in text.lines()){
            val head=line.trim().trim('#','*',':',' ').replace(Regex("^\\d+[.)]\\s*"),"")
            val flat=head.filterNot{it.isWhitespace()}
            val k=if(line.trimStart().startsWith("#")||flat.length<16&&(line.trimStart().startsWith("**")||titles.any{it.filterNot(Char::isWhitespace)==flat}))clues.indexOfFirst{it in flat} else -1
            if(k>=0){now=k;out.getOrPut(k){StringBuilder()};continue}
            if(line.trimStart().startsWith("#"))continue
            if(now>=0)out[now]!!.append(line).append('\n')
        }
        return out.mapValues{clean(it.key,it.value.toString())}.filterValues{it.length>8}
    }
    private val echo=Regex("""(?m)^\s*(\d+[.)]\s*)?(?:비슷한 것을 스스로 해 볼 과제|거꾸로 문제나 예를 직접 만들어 볼 과제|숫자나 상황을 바꾼 새 과제(?: 하나)?|문제나 예를 거꾸로 직접 만들어 보는 과제(?: 하나)?)\s*(?:[:：,]\s*|\n\s*)""")
    private fun clean(k:Int,text:String):String{
        var s=text.replace("**","")
        if(k==6)s=echo.replace(s){it.groupValues[1]}.replace(Regex("(?m)^(\\s*\\d+[.)]\\s*)[-:]\\s*"),"$1").lines().filterNot{"과제를 만들어" in it||"과제를 내" in it||"직접 만들어 보는 과제" in it}.joinToString("\n")
        // 지시문의 괄호 설명을 그대로 옮겨 적은 줄은 버린다
        s=s.lines().filterNot{Regex("^\\s*\\(.*(?:문장|걸음|하나)\\)\\s*$").matches(it)}.joinToString("\n")
        return s.replace(Regex("[ \\t]+\n"),"\n").replace(Regex("\n{3,}"),"\n\n").trim()
    }
    /** 따로 부탁한 과제에서 인사말을 걷고 두 과제만 남긴다 */
    fun tasks(out:String):String?{
        val t=Regex("(?:연습\\s*)?과제\\s*([12])\\s*[:.]?\\s*").replace(out.replace("**",""),"$1. ")
        val at=Regex("(?m)^\\s*1[.)]").find(t)?.range?.first?:return null
        return sections("## 스스로 해 보기\n"+t.substring(at))[6]
    }
    /** 원리, 주제, 본문 순서로 찾고 같은 순서 안에서는 가장 긴 낱말이 맞은 카드를 고른다 */
    fun card(cards:List<OriginCard>,principle:String,topic:String,body:String):OriginCard?{
        fun flat(s:String)=s.filterNot{it.isWhitespace()}
        for((n,scope) in listOf(principle,topic,body).withIndex()){
            val t=flat(scope);if(t.isEmpty())continue
            val best=cards.mapNotNull{c->c.keys.filter{flat(it) in t}.maxOfOrNull{flat(it).length}?.let{c to it}}.maxByOrNull{it.second}
            // 본문에 짧은 낱말이 스쳐 지나간 것만으로는 고르지 않는다
            if(best!=null&&(n<2||best.second>=4))return best.first
        }
        return null
    }
    fun origin(c:OriginCard?)=if(c!=null)"'무엇 때문에 시작됐을까'에는 앱이 먼저 이 글을 보여 준다: 「${c.origin}」 너는 되풀이하지 말고, 그 고민이 지금 이 내용과 어떻게 이어지는지만 쓴다. 다른 연도나 사람 이름은 쓰지 않는다."
        else "연도, 세기, 역사 속 사람 이름, 나라 이름은 쓰지 않는다. '이런 일이 생길 때'처럼 누구나 겪을 고민으로 시작한다."
    /** 원본에서 '접선의 기울기'를 물으면 식과 x값을 직접 읽는다 */
    fun tangent(source:String):Fig?{
        if("접선" !in source&&"미분계수" !in source&&"변화율" !in source)return null
        val f=Regex("""(?:f\s*\(\s*x\s*\)|y)\s*=\s*([-0-9x²³^+−–*/().\s]+)""").find(source)?.groupValues?.get(1)?.trim()?.trimEnd('(','.',' ')?:return null
        val x=Regex("""x\s*=\s*([-−]?\d+(?:\.\d+)?)""").findAll(source).lastOrNull()?.groupValues?.get(1)?:return null
        return Figures.check(Fig("접선",listOf(f,x)))
    }
    /** 단계만 뽑아 흐름 그림으로 쓴다 */
    fun steps(text:String)=text.lines().mapNotNull{Regex("""^\s*\d+[.)]\s*(.+)$""").find(it)?.groupValues?.get(1)}.map{s->
        val t=s.substringBefore(":").trim().takeIf{it.length in 3..22&&s.contains(":")}?:Regex("[,.]").split(s)[0].trim()
        if(t.length>24)t.take(23)+"…" else t
    }.filter{it.length>2}
}
