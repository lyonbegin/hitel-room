package com.hitel.ssam

// 해설 속 식을 읽어 그래프를 그리고, 계산과 답이 맞는지 기기 안에서 다시 확인한다
import kotlin.math.*

class Expr private constructor(private val run:(Map<String,Double>)->Double,val names:Set<String>){
    fun at(x:Double,extra:Map<String,Double> = emptyMap())=runCatching{run(extra+("x" to x))}.getOrDefault(Double.NaN)
    fun value()=runCatching{run(emptyMap())}.getOrDefault(Double.NaN)
    companion object{
        private val calls=mapOf<String,(Double)->Double>("sqrt" to ::sqrt,"sin" to ::sin,"cos" to ::cos,"tan" to ::tan,"abs" to {abs(it)},"ln" to {ln(it)},"log" to {log10(it)},"exp" to {exp(it)})
        fun tidy(s:String)=s.replace('−','-').replace('–','-').replace('×','*').replace('·','*').replace('⋅','*').replace('÷','/').replace("²","^2").replace("³","^3").replace("√","sqrt")
            .replace("\\sqrt","sqrt").replace('{','(').replace('}',')').replace("**","^").replace("π","pi").replace(Regex("(?<=\\d),(?=\\d{3}(?!\\d))"),"")
        /** 읽을 수 없으면 null */
        fun of(source:String):Expr?{
            var s=tidy(source).filterNot{it.isWhitespace()}
            s=s.replace(Regex("^(?:y|f\\(x\\))="),"")
            if(s.isEmpty()||s.length>120)return null
            var i=0;var deep=0
            val names=mutableSetOf<String>()
            fun sum():((Map<String,Double>)->Double){
                if(++deep>60)error("deep")
                fun word():String{val from=i;while(i<s.length&&s[i] in 'a'..'z')i++;return s.substring(from,i)}
                fun power():(Map<String,Double>)->Double{
                    fun atom():(Map<String,Double>)->Double{
                        val c=s.getOrNull(i)?:error("end")
                        if(c=='('){i++;val v=sum();if(s.getOrNull(i)!=')')error(")");i++;return v}
                        if(c.isDigit()||c=='.'){val from=i;while(i<s.length&&(s[i].isDigit()||s[i]=='.'))i++;val n=s.substring(from,i).toDouble();return{n}}
                        if(c in 'a'..'z'){
                            val from=i;val w=word()
                            calls[w]?.let{f->
                                if(s.getOrNull(i)=='('){i++;val v=sum();if(s.getOrNull(i)!=')')error(")");i++;return{m->f(v(m))}}
                                val v=atom();return{m->f(v(m))}
                            }
                            if(w=="pi")return{PI}
                            i=from+1;val n=c.toString()
                            if(n=="e"&&w.length==1)return{E}
                            if(n !in setOf("x","a","b","c","t"))error(n)
                            names.add(n);return{m->m[n]?:error(n)}
                        }
                        error("$c")
                    }
                    val b=atom()
                    if(s.getOrNull(i)=='^'){
                        i++;val minus=s.getOrNull(i)=='-';if(minus)i++
                        val p=power();return{m->b(m).pow(if(minus)-p(m) else p(m))}
                    }
                    return b
                }
                fun signed():(Map<String,Double>)->Double{
                    if(s.getOrNull(i)=='-'){i++;val v=signed();return{m->-v(m)}}
                    if(s.getOrNull(i)=='+')i++
                    return power()
                }
                fun product():(Map<String,Double>)->Double{
                    var v=signed()
                    while(i<s.length){
                        val c=s[i];val old=v
                        when{
                            c=='*'->{i++;val n=signed();v={m->old(m)*n(m)}}
                            c=='/'->{i++;val n=signed();v={m->old(m)/n(m)}}
                            c=='('||c in 'a'..'z'->{val n=power();v={m->old(m)*n(m)}}
                            else->return v
                        }
                    }
                    return v
                }
                var v=product()
                while(i<s.length&&(s[i]=='+'||s[i]=='-')){val minus=s[i++]=='-';val old=v;val n=product();v=if(minus){m->old(m)-n(m)} else {m->old(m)+n(m)}}
                deep--;return v
            }
            return runCatching{val v=sum();if(i!=s.length)null else Expr(v,names)}.getOrNull()
        }
    }
}

object Proof {
    private fun near(a:Double,b:Double,slack:Double=0.0)=abs(a-b)<=maxOf(1e-6,abs(a)*1e-6,slack)
    private val run=Regex("""[0-9(√−-][0-9.,()√²³+\-−–×*·÷/^ ]*(?:=[0-9.,()√²³+\-−–×*·÷/^ ]+)+""")
    /** 숫자만으로 된 등식 가운데 틀린 것 */
    fun wrongSums(text:String):List<String>{
        val out=mutableListOf<String>()
        for(whole in text.lines().map{Regex("^\\s*\\d+[.)]\\s+").replace(it,"")})for(m in run.findAll(whole)){
            val before=whole.take(m.range.first).trimEnd().lastOrNull()
            if(before!=null&&(before in 'a'..'z'||before in 'A'..'Z'||before in "+-*/^×÷·−)√²³="))continue
            val rest=whole.drop(m.range.last+1).trimStart().firstOrNull()
            val parts=m.value.trim().trimEnd('.',',',' ','(').split('=').map{it.trim().trimEnd('.',',')}
            // 뒤에 글자 x나 연산이 이어지면 식의 일부일 뿐이다
            if(rest!=null&&(rest in 'a'..'z'||rest in 'A'..'Z'||rest=='%'||rest=='…'||rest=='√'))continue
            if(parts.size<2||parts.any{it.isEmpty()||it.none(Char::isDigit)}||parts.none{p->p.drop(1).any{it in "+-−–×*·÷/^√²³"}})continue
            val values=parts.map{Expr.of(it)?.value()}
            if(values.any{it==null||it.isNaN()})continue
            val bad=(1 until values.size).any{i->
                val digits=parts[i].substringAfter('.',"").takeWhile(Char::isDigit).length
                !near(values[i-1]!!,values[i]!!,if('.' in parts[i])Math.pow(10.0,-digits.toDouble())/2*1.001 else 0.0)
            }
            if(bad)out.add(m.value.trim().trimEnd('.',',',' '))
        }
        return out.distinct()
    }
    /** 답을 식에 넣어 본다. 확인할 수 없으면 null */
    fun solves(equation:String,answer:String):Boolean?{
        val sides=Expr.tidy(equation).split('=')
        if(sides.size!=2)return null
        val l=Expr.of(sides[0])?:return null;val r=Expr.of(sides[1])?:return null
        if((l.names+r.names)!=setOf("x"))return null
        // 고르기 번호와 단위는 빼고 수만 본다
        val clean=Expr.tidy(answer).replace(Regex("[①-⑳]"),"").replace(Regex("(?i)x\\s*="),";").replace(Regex("또는|혹은|그리고|이거나|와|과|,(?=\\s)"),";")
        val roots=clean.split(';').mapNotNull{p->Regex("[-+0-9.(s][0-9.()+\\-*/^sqrt ]*").find(p.trim())?.value?.trim()?.trimEnd('.','(')?.takeIf{it.any(Char::isDigit)}?.let(Expr::of)?.value()?.takeUnless(Double::isNaN)}
        if(roots.isEmpty())return null
        return roots.all{val a=l.at(it);val b=r.at(it);!a.isNaN()&&!b.isNaN()&&near(a,b,1e-4)}
    }
    private val people=listOf("뉴턴","라이프니츠","가우스","유클리드","피타고라스","아르키메데스","데카르트","오일러","갈릴레이","갈릴레오","아인슈타인","파스칼","페르마","아리스토텔레스","플라톤","다빈치","케플러","탈레스","알콰리즈미","다윈","멘델","코시","칸토어","네이피어","피보나치","디오판토스","히포크라테스","패러데이","맥스웰","파스퇴르","코페르니쿠스","소크라테스","공자","세종")
    private val dated=Regex("""(?:기원전\s*)?\d{1,2}\s*세기|기원전|(?<!\d)[1-9]\d{2,3}\s*년(?!\s*(?:동안|간|에 한))|수(?:천|백)\s*년\s*전|고대\s*(?:이집트|그리스|중국|인도|로마|바빌로니아)|바빌로니아""")
    /** 확인된 자료에 없는 연도나 인물이 든 문장은 지운다 */
    fun keepKnown(text:String,known:String):String{
        val base=known.filterNot{it.isWhitespace()}
        return text.lines().joinToString("\n"){line->
            Regex("(?<=[.!?])\\s+").split(line).filter{s->
                dated.findAll(s).all{it.value.filterNot(Char::isWhitespace) in base}&&people.none{it in s&&it !in base}
            }.joinToString(" ")
        }.replace(Regex("\n{3,}"),"\n\n").trim()
    }
    /** 화면에 보일 글: 군더더기 표시를 걷고 수식을 읽기 좋게 바꾼다 */
    fun pretty(text:String):String{
        val up=mapOf('0' to '⁰','1' to '¹','2' to '²','3' to '³','4' to '⁴','5' to '⁵','6' to '⁶','7' to '⁷','8' to '⁸','9' to '⁹','n' to 'ⁿ','-' to '⁻','x' to 'ˣ')
        return text.replace("**","").replace("$","").replace("`","").replace("\\times","×").replace("\\rightarrow","→").replace("\\Rightarrow","→").replace("\\to ","→ ").replace("\\div","÷").replace("\\cdot","·").replace(Regex("\\\\frac\\{([^{}]+)\\}\\{([^{}]+)\\}"),"$1/$2")
            .replace(Regex("\\\\?sqrt\\s*[({]([^(){}]+)[)}]")){m->"√"+m.groupValues[1].let{if(it.all(Char::isDigit)||it.length==1)it else "($it)"}}
            .replace(Regex("\\^\\{?(-?[0-9nx]{1,3})\\}?(?![0-9a-z(])")){m->m.groupValues[1].map{up[it]?:it}.joinToString("")}
            .replace(Regex("(?<=[0-9a-z)²³])\\s?\\*\\s?(?=[0-9(])"),"×").replace(Regex("(?<=[0-9)])\\s?\\*\\s?(?=[a-z])"),"").replace(Regex("(?m)^\\s*[*•]\\s+"),"- ").trim()
    }
}
