package com.hitel.ssam

// 폰의 화면 부품은 TeX 수식을 그리지 못한다. 그리기 직전에 읽을 수 있는 글자로 바꾼다. 저장한 대화는 그대로 둔다
private fun table(from:String,to:String)=from.toList().zip(to.toList()).toMap()
private val lower=table("0123456789+-=()aehijklmnoprstuvx","₀₁₂₃₄₅₆₇₈₉₊₋₌₍₎ₐₑₕᵢⱼₖₗₘₙₒₚᵣₛₜᵤᵥₓ")
private val upper=table("0123456789+-=()nixk","⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁼⁽⁾ⁿⁱˣᵏ")
private val signs=mapOf("times" to "×","div" to "÷","cdot" to "·","pm" to "±","mp" to "∓","leq" to "≤","le" to "≤","geq" to "≥","ge" to "≥",
    "neq" to "≠","ne" to "≠","approx" to "≈","equiv" to "≡","to" to "→","rightarrow" to "→","Rightarrow" to "⇒","leftarrow" to "←","Leftrightarrow" to "⇔",
    "infty" to "∞","pi" to "π","theta" to "θ","alpha" to "α","beta" to "β","gamma" to "γ","delta" to "δ","Delta" to "Δ","lambda" to "λ","mu" to "μ",
    "sigma" to "σ","Sigma" to "Σ","omega" to "ω","phi" to "φ","sum" to "Σ","int" to "∫","angle" to "∠","triangle" to "△","circ" to "°",
    "cdots" to "⋯","ldots" to "…","dots" to "…","in" to "∈","subset" to "⊂","cup" to "∪","cap" to "∩","perp" to "⊥","parallel" to "∥",
    "therefore" to "∴","because" to "∵","quad" to " ","qquad" to " ","left" to "","right" to "","displaystyle" to "","limits" to "",
    "lim" to "lim","log" to "log","ln" to "ln","sin" to "sin","cos" to "cos","tan" to "tan","max" to "max","min" to "min")
private val wrapped=Regex("""\\(?:text|mathrm|mathbf|mathit|operatorname|overline|vec|boxed)\s*\{([^{}]*)\}""")
private val fraction=Regex("""\\[dt]?frac\s*(\{(?:[^{}]|\{[^{}]*\})*\}|\w)\s*(\{(?:[^{}]|\{[^{}]*\})*\}|\w)""")
private val root=Regex("""\\sqrt\s*(\{[^{}]*\}|\w)""")
private val command=Regex("""\\([A-Za-z]+)""")
private val script=Regex("""([_^])(\{[^{}]*\}|\\[A-Za-z]+|-?\d+|[A-Za-z])""")

private fun bare(s:String)=if(s.startsWith("{")&&s.endsWith("}"))s.substring(1,s.length-1) else s
private fun group(s:String)=if(s.length<=1||s.all{it.isLetterOrDigit()||it in "₀₁₂₃₄₅₆₇₈₉ₙ⁰¹²³⁴⁵⁶⁷⁸⁹ⁿ√π"})s else "($s)"

/** 수식 표시 안의 글을 바꾼다 */
private fun formula(source:String):String{
    var s=source
    repeat(3){s=wrapped.replace(s){it.groupValues[1]}}
    s=script.replace(s){m->
        val body=command.replace(bare(m.groupValues[2])){signs[it.groupValues[1]]?:it.value}
        val map=if(m.groupValues[1]=="_")lower else upper
        if(body=="°")"°" else if(body.isNotEmpty()&&body.all{it in map})body.map{map.getValue(it)}.joinToString("")
        else (if(m.groupValues[1]=="^")"^" else "")+"($body)"
    }
    repeat(3){
        s=root.replace(s){"√"+group(bare(it.groupValues[1]))}
        s=fraction.replace(s){group(bare(it.groupValues[1]))+"/"+group(bare(it.groupValues[2]))}
    }
    s=command.replace(s){signs[it.groupValues[1]]?:it.groupValues[1]}
    return s.replace("\\{","{").replace("\\}","}").replace(Regex("""\\[,;:! ]"""),"").replace("\\%","%").replace(Regex("(?<=\\S)\\s?\\*\\s?(?=\\S)"),"×")
}
private val spans=Regex("""\\\((.+?)\\\)|\\\[(.+?)\\\]|\$\$(.+?)\$\$|\$([^$\n]+?)\$""",RegexOption.DOT_MATCHES_ALL)
private val loose=Regex("""\\(?:[dt]?frac|sqrt|times|div|cdot|leq|geq|neq|pm|pi|rightarrow|Rightarrow|infty)(?![A-Za-z])""")

/** 사람이 읽는 글 */
fun plainMath(text:String):String{
    if('\\' !in text&&'$' !in text)return text
    val done=spans.replace(text){m->
        val tex=m.groupValues[1]+m.groupValues[2]+m.groupValues[3]
        if(tex.isNotEmpty())formula(tex) else m.groupValues[4].let{inner->
            // "$5와 $10" 같은 돈 표시는 건드리지 않는다
            if(inner.any{it in "\\^_="}||inner.length<=2&&inner.all{it.isLetter()})formula(inner) else m.value
        }
    }
    return if(loose.containsMatchIn(done))formula(done) else done
}

private val literal=Regex("\"((?:[^\"\\\\]|\\\\.)*)(\"|$)")
private fun decode(s:String):String{
    val out=StringBuilder();var i=0
    while(i<s.length){
        val c=s[i]
        if(c!='\\'||i+1>=s.length){out.append(c);i++;continue}
        val n=s[i+1];val word=s.substring(i+1).takeWhile{it.isLetter()}
        when{
            n=='\\'->out.append('\\')
            n=='"'->out.append('"')
            // "\times"처럼 역슬래시를 하나만 쓴 수식 명령은 그대로 살린다
            word.length>1&&word in signs.keys+listOf("frac","dfrac","tfrac","sqrt","text","mathrm")->out.append('\\').append(n)
            n=='n'->out.append('\n')
            n=='t'->out.append('\t')
            else->out.append('\\').append(n)
        }
        i+=2
    }
    return out.toString()
}
private fun encode(s:String)=buildString{for(c in s)when(c){'\\'->append("\\\\");'"'->append("\\\"");'\n'->append("\\n");'\t'->append("\\t");'\r'->{};else->append(c)}}

/** 화면에 그릴 원문. openui-lang이면 따옴표 안의 글만 바꾼다 */
fun mathView(source:String):String{
    if('\\' !in source&&'$' !in source)return source
    if(!Regex("^\\s*root\\s*=").containsMatchIn(source))return plainMath(source)
    return literal.replace(source){m->
        val raw=decode(m.groupValues[1]);val shown=plainMath(raw)
        if(shown==raw)m.value else "\""+encode(shown)+m.groupValues[2]
    }
}
