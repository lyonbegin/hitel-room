package com.hitel.ssai

import com.google.gson.Gson

/**
 * The words a person sees in an OpenUI program, in source order, for read-aloud: every visible string,
 * including table cells and list items, and numbers that sit inside arrays. Action payloads, links,
 * style tokens and field names are left out.
 */
internal fun readableProgram(source:String):String {
    val gson=Gson()
    val words=mutableListOf<String>()
    val open=ArrayDeque<Char>()
    var actionDepth=-1
    var i=0
    fun visible(value:String):Boolean {
        val v=value.trim()
        if(v.isEmpty()||v.startsWith("http://")||v.startsWith("https://")||v.startsWith("data:")||v.startsWith("#"))return false
        return v.any{it.isLetter()&&it.code>127}||v.contains(' ')||Regex("[0-9][0-9,.:~%+\\- ]*").matches(v)
    }
    while(i<source.length){
        val c=source[i]
        when{
            c=='"'->{
                var end=i+1
                while(end<source.length&&source[end]!='"'){if(source[end]=='\\')end++;end++}
                if(end>=source.length)break
                if(actionDepth<0){
                    val text=runCatching{gson.fromJson(source.substring(i,end+1),String::class.java)}.getOrNull()
                    if(text!=null&&visible(text))words+=text.trim()
                }
                i=end
            }
            c=='@'->if(actionDepth<0)actionDepth=open.size
            c=='('||c=='['||c=='{'->open.addLast(c)
            c==')'||c==']'||c=='}'->{
                open.removeLastOrNull()
                if(actionDepth>=0&&open.size<=actionDepth)actionDepth=-1
            }
            c.isDigit()&&actionDepth<0&&open.lastOrNull()=='['->{
                var end=i
                while(end<source.length&&(source[end].isDigit()||source[end]=='.'))end++
                val before=source.substring(0,i).trimEnd().lastOrNull()
                if(before=='['||before==',')words+=source.substring(i,end)
                i=end-1
            }
        }
        i++
    }
    return words.joinToString(". ")
}
