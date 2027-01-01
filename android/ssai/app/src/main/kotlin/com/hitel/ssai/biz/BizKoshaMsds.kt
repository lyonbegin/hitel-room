package com.hitel.ssai.biz

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import java.io.StringReader

internal data class BizMsdsEntry(val chemId:String,val name:String,val cas:String,val updated:String)
internal data class BizMsdsResult(val total:Int,val entries:List<BizMsdsEntry>)
internal object BizKoshaMsds {
    const val endpoint="https://apis.data.go.kr/B552468/msdschem1/getChemList001"
    fun validCas(cas:String):Boolean{
        if(!cas.matches(Regex("[0-9]{2,7}-[0-9]{2}-[0-9]")))return false
        val digits=cas.replace("-","")
        return digits.dropLast(1).reversed().mapIndexed{i,c->(i+1)*c.digitToInt()}.sum()%10==digits.last().digitToInt()
    }
    fun request(cas:String,key:String):Request{
        require(validCas(cas)&&key.length in 1..512&&key.all{it.code in 33..126})
        val url=endpoint.toHttpUrl().newBuilder().addQueryParameter("serviceKey",key)
            .addQueryParameter("searchWrd",cas).addQueryParameter("searchCnd","1")
            .addQueryParameter("numOfRows","10").addQueryParameter("pageNo","1").build()
        return Request.Builder().url(url).header("Accept","application/xml,text/xml").get().build()
    }
    private fun children(node:Element,tag:String)=(0 until node.childNodes.length).mapNotNull{(node.childNodes.item(it) as? Element)?.takeIf{e->e.tagName==tag}}
    private fun field(node:Element,tag:String):String{
        val values=children(node,tag);require(values.size<=1);return values.firstOrNull()?.textContent?.trim().orEmpty()
    }
    fun parse(raw:String,cas:String):BizMsdsResult{
        require(validCas(cas)&&raw.length<=2*1024*1024&&!raw.contains("<!DOCTYPE")&&!raw.contains("<!ENTITY"))
        val builder=DocumentBuilderFactory.newInstance().apply{isExpandEntityReferences=false;isNamespaceAware=false}.newDocumentBuilder()
        builder.setEntityResolver{_,_->throw SAXException("외부 엔티티 금지")}
        val root=builder.parse(InputSource(StringReader(raw))).documentElement
        require(root.tagName=="response")
        val header=children(root,"header").single()
        require(field(header,"resultCode") in listOf("00","0"))
        val body=children(root,"body").single()
        require(field(body,"pageNo")=="1")
        val total=field(body,"totalCount").toInt();require(total>=0)
        val sets=children(body,"items");require(sets.size<=1)
        val rows=sets.firstOrNull()?.let{children(it,"item")}.orEmpty()
        require(rows.size<=10&&rows.size<=total)
        val entries=rows.filter{field(it,"casNo")==cas}.map{
            val id=field(it,"chemId");val name=field(it,"chemNameKor")
            require(id.matches(Regex("[A-Za-z0-9_-]{1,40}"))&&name.isNotBlank())
            BizMsdsEntry(id,name.take(200),cas,field(it,"lastDate").take(40))
        }
        require(entries.distinctBy{it.chemId}.size==entries.size)
        return BizMsdsResult(total,entries)
    }
    suspend fun search(cas:String,key:String):BizMsdsResult=withContext(Dispatchers.IO){
        val client=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        client.newCall(request(cas,key)).execute().use{r->
            check(r.isSuccessful);val source=r.body?.source()?:error("응답 없음")
            check(!source.request(2L*1024*1024+1));parse(source.readUtf8(),cas)
        }
    }
}
