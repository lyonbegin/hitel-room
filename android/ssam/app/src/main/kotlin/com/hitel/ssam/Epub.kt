package com.hitel.ssam

// EPUB을 휴대폰 크기 쪽으로 조판해 PDF 리더와 같은 화면에서 읽는다
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.text.*
import android.text.style.*
import org.jsoup.Jsoup
import org.jsoup.nodes.*
import org.jsoup.parser.Parser
import java.io.File
import java.net.URLDecoder
import java.util.zip.ZipFile

data class TocItem(val title:String="",val page:Int=0,val depth:Int=0)
class ProtectedBook:Exception()
data class EpubPages(val title:String,val texts:List<List<Phrase>>,val toc:List<TocItem>)

fun joinPath(base:String,href:String):String{
    val out=ArrayDeque<String>()
    val clean=runCatching{URLDecoder.decode(href.substringBefore('#').replace("+","%2B"),"UTF-8")}.getOrDefault(href.substringBefore('#'))
    for(p in ((if(clean.startsWith("/"))"" else base.substringBeforeLast('/',""))+"/"+clean).split('/'))when(p){""," ","."->{};".."->out.removeLastOrNull();else->out.addLast(p)}
    return out.joinToString("/")
}
// 글꼴 난독화만 있으면 읽을 수 있고, 본문 암호화가 있으면 보호된 책이다
fun protectedEpub(encryption:String):Boolean{
    val doc=Jsoup.parse(encryption,"",Parser.xmlParser())
    val data=doc.getAllElements().filter{it.normalName().substringAfter(':')=="encrypteddata"}
    return data.any{d->
        val method=d.getAllElements().firstOrNull{it.normalName().substringAfter(':')=="encryptionmethod"}?.attr("Algorithm").orEmpty()
        method !in listOf("http://www.idpf.org/2008/embedding","http://ns.adobe.com/pdf/enc#RC")
    }
}

object Epub {
    private const val W=360
    private const val H=600
    private const val M=26f
    private val blocks=setOf("p","div","section","article","header","footer","aside","main","h1","h2","h3","h4","h5","h6","li","ul","ol","dl","dt","dd","blockquote","pre","table","tr","td","th","figure","figcaption","hr","body","nav","address")
    private val skipped=setOf("script","style","head","title","rt","rp","audio","video","iframe","object","noscript")
    fun isEpub(f:File)=runCatching{ZipFile(f).use{it.getEntry("META-INF/container.xml")!=null}}.getOrDefault(false)

    fun build(src:File,dest:File):EpubPages=ZipFile(src).use{zip->
        fun raw(path:String,limit:Long=30_000_000)=zip.getEntry(path)?.takeIf{it.size<=limit}?.let{e->zip.getInputStream(e).use{it.readBytes()}}
        fun text(path:String)=raw(path)?.toString(Charsets.UTF_8)?.removePrefix("\uFEFF")
        text("META-INF/encryption.xml")?.let{if(protectedEpub(it))throw ProtectedBook()}
        fun xml(path:String)=Jsoup.parse(text(path)?:error("missing $path"),"",Parser.xmlParser())
        fun Element.all(name:String)=getAllElements().filter{it.normalName().substringAfter(':')==name}
        val opfPath=xml("META-INF/container.xml").all("rootfile").first().attr("full-path")
        val opf=xml(opfPath)
        val items=opf.all("item").associateBy{it.attr("id")}
        val spine=opf.all("itemref").filter{it.attr("linear")!="no"}.mapNotNull{items[it.attr("idref")]}.map{joinPath(opfPath,it.attr("href"))}
        require(spine.isNotEmpty())
        val title=opf.all("title").firstOrNull()?.text().orEmpty()
        val setter=Setter()
        val anchors=mutableMapOf<String,Int>()
        for(path in spine){
            val body=text(path)?.let{Jsoup.parse(it).body()}?:continue
            setter.chapter();anchors[path]=setter.page
            Walker(setter,{id->anchors["$path#$id"]=setter.page}){href->raw(joinPath(path,href))}.run(body)
        }
        val texts=setter.finish(dest)
        require(texts.isNotEmpty())
        EpubPages(title,texts,contents(opf,items,opfPath,::text,anchors))
    }
    private fun contents(opf:Document,items:Map<String,Element>,opfPath:String,text:(String)->String?,anchors:Map<String,Int>):List<TocItem>{
        fun find(base:String,href:String):Int?{
            val path=joinPath(base,href)
            return anchors[path+"#"+href.substringAfter('#',"")]?:anchors[path]
        }
        val nav=items.values.find{"nav" in it.attr("properties").split(' ')}?.let{joinPath(opfPath,it.attr("href"))}
        val fromNav=nav?.let{p->text(p)?.let{Jsoup.parse(it)}?.let{d->
            (d.select("nav").find{it.attr("epub:type").contains("toc")}?:d.selectFirst("nav"))?.select("a[href]")?.mapNotNull{a->
                find(p,a.attr("href"))?.let{TocItem(a.text(),it,(a.parents().count{x->x.normalName()=="ol"}-1).coerceIn(0,3))}}
        }}.orEmpty()
        if(fromNav.isNotEmpty())return fromNav
        val ncx=items.values.find{it.attr("media-type")=="application/x-dtbncx+xml"}?.let{joinPath(opfPath,it.attr("href"))}?:return emptyList()
        return text(ncx)?.let{Jsoup.parse(it,"",Parser.xmlParser())}?.getAllElements()?.filter{it.normalName()=="navpoint"}?.mapNotNull{n->
            val href=n.children().find{it.normalName()=="content"}?.attr("src")?:return@mapNotNull null
            find(ncx,href)?.let{TocItem(n.children().find{it.normalName()=="navlabel"}?.text().orEmpty(),it,(n.parents().count{x->x.normalName()=="navpoint"}).coerceIn(0,3))}
        }.orEmpty()
    }

    private class Walker(private val out:Setter,private val anchor:(String)->Unit,private val image:(String)->ByteArray?){
        private val line=SpannableStringBuilder()
        private var bold=0
        private var italic=0
        private var level=0
        private var indent=0
        private var bullet=""
        private var plain=false
        private fun flush(){
            while(line.isNotEmpty()&&line.last().isWhitespace())line.delete(line.length-1,line.length)
            if(line.isNotEmpty()){
                if(bullet.isNotEmpty()){line.insert(0,bullet);bullet=""}
                out.block(SpannableStringBuilder(line),level,indent)
            }
            line.clear();line.clearSpans()
        }
        fun run(e:Element){visit(e);flush()}
        private fun visit(node:Node){
            if(node is TextNode){
                var t=if(plain)node.wholeText else node.wholeText.replace(Regex("[ \\t\\r\\n]+")," ")
                if(!plain&&(line.isEmpty()||line.last().isWhitespace()))t=t.trimStart(' ')
                if(t.isEmpty())return
                val at=line.length
                line.append(t)
                val style=when{bold>0&&italic>0->Typeface.BOLD_ITALIC;bold>0->Typeface.BOLD;italic>0->Typeface.ITALIC;else->0}
                if(style!=0)line.setSpan(StyleSpan(style),at,line.length,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                return
            }
            val e=node as? Element?:return
            val name=e.normalName().substringAfter(':')
            if(name in skipped)return
            if(e.id().isNotEmpty())anchor(e.id())
            when(name){
                "br"->{line.append("\n");return}
                "hr"->{flush();out.space(14f);return}
                "img","image"->{
                    val href=e.attr("src").ifEmpty{e.attr("xlink:href")}.ifEmpty{e.attr("href")}
                    if(href.isNotEmpty()&&!href.startsWith("http")){flush();image(href)?.let(out::image)}
                    return
                }
            }
            val block=name in blocks
            if(block)flush()
            val oldLevel=level;val oldBullet=bullet
            if(name.length==2&&name[0]=='h'&&name[1].isDigit())level=name[1]-'0'
            val b=if(name in listOf("b","strong","th"))1 else 0
            val i=if(name in listOf("i","em","cite"))1 else 0
            val deep=if(name in listOf("blockquote","ul","ol","dd"))1 else 0
            if(name=="li")bullet=if(e.parent()?.normalName()=="ol")"${e.elementSiblingIndex()+1}. " else "• "
            if(name=="pre")plain=true
            bold+=b;italic+=i;indent+=deep
            e.childNodes().forEach(::visit)
            if(block)flush()
            bold-=b;italic-=i;indent-=deep
            if(name=="pre")plain=false
            if(name=="li")bullet=oldBullet
            level=oldLevel
        }
    }
    private class Setter{
        private val doc=PdfDocument()
        private var sheet:PdfDocument.Page?=null
        private var y=M
        private var used=false
        private val texts=mutableListOf<List<Phrase>>()
        private val rows=mutableListOf<List<PdfGlyph>>()
        private val stop=listOf(PdfGlyph("\n",0f,0f,0f,0f))
        val page get()=texts.size
        private fun canvas()=(sheet?:doc.startPage(PdfDocument.PageInfo.Builder(W,H,texts.size+1).create()).also{sheet=it;y=M;used=false}).canvas
        private fun turn(){
            if(sheet==null)canvas()
            doc.finishPage(sheet);sheet=null
            texts.add(phrases(rows.toList()));rows.clear();y=M;used=false
        }
        fun chapter(){if(used)turn()}
        fun space(h:Float){if(used)y+=h}
        fun block(text:CharSequence,level:Int,indent:Int){
            val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{
                color=Color.rgb(25,28,32)
                textSize=when(level){0->15.5f;1->23f;2->20f;3->18f;else->16.5f}
                if(level>0)typeface=Typeface.DEFAULT_BOLD
            }
            val left=M+(indent*14f).coerceAtMost(56f)
            val wide=(W-M-left).toInt()
            val layout=StaticLayout.Builder.obtain(text,0,text.length,paint,wide).setLineSpacing(0f,if(level>0)1.25f else 1.5f).setIncludePad(false).build()
            canvas()
            if(used)y+=if(level>0)18f else 8f
            if(level>0&&y>H-M-90)turn()
            var from=0
            while(from<layout.lineCount){
                val top=layout.getLineTop(from).toFloat()
                var to=from
                while(to<layout.lineCount&&y+layout.getLineBottom(to)-top<=H-M)to++
                if(to==from){if(used){turn();continue} else to=from+1}
                val c=canvas()
                val high=layout.getLineBottom(to-1)-top
                c.save();c.clipRect(left-4,y-1,W.toFloat(),y+high+1);c.translate(left,y-top);layout.draw(c);c.restore()
                for(n in from until to)rows.add(words(layout,text,n,left,y-top,paint))
                y+=high;used=true;from=to
                if(from<layout.lineCount)turn()
            }
            rows.add(stop)
        }
        private fun words(l:StaticLayout,text:CharSequence,n:Int,dx:Float,dy:Float,p:TextPaint):List<PdfGlyph>{
            val a=l.getLineStart(n);val z=l.getLineEnd(n)
            val base=l.getLineBaseline(n)+dy
            val t=(base+p.ascent()*.95f)/H;val b=(base+p.descent())/H
            val out=mutableListOf<PdfGlyph>()
            var i=a
            while(i<z){
                val blank=text[i].isWhitespace()
                var j=i+1
                while(j<z&&text[j].isWhitespace()==blank)j++
                if(blank)out.add(PdfGlyph(" ",0f,0f,0f,0f))
                else{
                    val x=l.getPrimaryHorizontal(i);val r=if(j<z)l.getPrimaryHorizontal(j) else l.getLineRight(n)
                    out.add(PdfGlyph(text.subSequence(i,j).toString(),(dx+x)/W,t,(dx+maxOf(r,x+1))/W,b))
                }
                i=j
            }
            return out
        }
        fun image(bytes:ByteArray){
            val o=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            BitmapFactory.decodeByteArray(bytes,0,bytes.size,o)
            if(o.outWidth<24||o.outHeight<24)return
            o.inSampleSize=1;while(maxOf(o.outWidth/o.inSampleSize,o.outHeight/o.inSampleSize)>1400)o.inSampleSize*=2
            o.inJustDecodeBounds=false
            val pic=BitmapFactory.decodeByteArray(bytes,0,bytes.size,o)?:return
            canvas()
            val scale=minOf((W-2*M)/pic.width,(H-2*M)/pic.height,1.2f)
            val w=pic.width*scale;val h=pic.height*scale
            if(used)y+=8f
            if(y+h>H-M&&used)turn()
            canvas().drawBitmap(pic,null,RectF((W-w)/2,y,(W+w)/2,y+h),Paint(Paint.FILTER_BITMAP_FLAG))
            y+=h+6;used=true;rows.add(stop)
        }
        fun finish(dest:File):List<List<Phrase>>{
            if(used)turn()
            sheet?.let{doc.finishPage(it)}
            try{dest.outputStream().use{doc.writeTo(it)}}finally{doc.close()}
            return texts
        }
    }
}
