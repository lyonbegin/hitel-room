package com.hitel.ssai.biz

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.w3c.dom.Element
import java.io.StringReader

internal data class BizWork24Posting(val authNo:String,val company:String,val title:String,val salary:String,val region:String,val registered:String,val closes:String)
internal data class BizWork24Result(val total:Int,val rows:List<BizWork24Posting>,val page:Int,val retrievedAt:Long=System.currentTimeMillis())
internal object BizWork24 {
    const val endpoint="https://www.work24.go.kr/cm/openApi/call/wk/callOpenApiSvcInfo210L01.do"
    fun request(number:String,key:String,page:Int):Request{
        val n=BizNtsStatus.normalize(number)
        require(key.length in 1..512&&key.all{it.code in 33..126}&&page in 1..1000)
        val url=endpoint.toHttpUrl().newBuilder()
            .addQueryParameter("authKey",key).addQueryParameter("callTp","L").addQueryParameter("returnType","XML")
            .addQueryParameter("startPage",page.toString()).addQueryParameter("display","20").addQueryParameter("busino",n).build()
        return Request.Builder().url(url).get().header("Accept","application/xml,text/xml").build()
    }
    private fun children(e:Element,name:String):List<Element> = (0 until e.childNodes.length).mapNotNull{i->
        (e.childNodes.item(i) as? Element)?.takeIf{it.tagName==name}
    }
    private fun field(e:Element,name:String):String{
        val matches=children(e,name);require(matches.size<=1)
        return matches.firstOrNull()?.textContent?.trim().orEmpty()
    }
    fun parse(raw:String,number:String,page:Int):BizWork24Result{
        val n=BizNtsStatus.normalize(number)
        require(raw.length<=2*1024*1024&&!raw.contains("<!DOCTYPE")&&!raw.contains("<!ENTITY"))
        val builder=DocumentBuilderFactory.newInstance().apply{isExpandEntityReferences=false;isNamespaceAware=false}.newDocumentBuilder()
        builder.setEntityResolver{_,_->throw SAXException("외부 엔티티 금지")}
        val root=builder.parse(InputSource(StringReader(raw))).documentElement
        require(root.tagName=="wantedRoot")
        val total=field(root,"total").toInt();require(total>=0&&field(root,"startPage").toInt()==page)
        val entries=children(root,"wanted");require(entries.size<=20&&entries.size<=total)
        val rows=entries.mapNotNull{e->
            // A search result alone is not proof of association: require returned business number.
            if(field(e,"busino").replace("-","")!=n)return@mapNotNull null
            val id=field(e,"wantedAuthNo");require(id.matches(Regex("[A-Za-z0-9-]{1,80}")))
            val title=field(e,"title");require(title.isNotBlank())
            BizWork24Posting(id,field(e,"company").take(200),title.take(300),field(e,"sal").take(100),field(e,"region").take(100),field(e,"regDt").take(30),field(e,"closeDt").take(30))
        }
        require(rows.map{it.authNo}.distinct().size==rows.size)
        return BizWork24Result(total,rows,page)
    }
    suspend fun get(number:String,key:String,page:Int):BizWork24Result=withContext(Dispatchers.IO){
        val http=OkHttpClient.Builder().connectTimeout(10,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).callTimeout(30,TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        http.newCall(request(number,key,page)).execute().use{r->
            if(!r.isSuccessful)error("고용24 조회 실패 (HTTP "+r.code+")")
            val s=r.body?.source()?:error("응답 없음")
            if(s.request(2L*1024*1024+1))error("응답 크기 초과")
            parse(s.readUtf8(),number,page)
        }
    }
}
