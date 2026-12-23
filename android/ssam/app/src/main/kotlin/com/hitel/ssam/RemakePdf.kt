package com.hitel.ssam

// 새 책을 A4 PDF로 내보낸다. 움직이는 그림은 알맞은 값에 멈춘 모습으로 들어간다
import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.text.*
import java.io.File

object RemakePdf {
    private const val W=595;private const val H=842;private const val M=56f
    fun face(c:Context):Typeface=runCatching{androidx.core.content.res.ResourcesCompat.getFont(c,R.font.noto_sans_kr)}.getOrNull()?:Typeface.DEFAULT
    fun write(c:Context,title:String,rows:List<Made>,out:File):Int{
        val doc=PdfDocument();val face=face(c)
        var page:PdfDocument.Page?=null;var y=0f;var count=0
        fun type(size:Float,color:Int,bold:Boolean=false)=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{typeface=face;textSize=size;this.color=color;runCatching{fontVariationSettings=if(bold)"'wght' 700" else "'wght' 400"}}
        fun end(){page?.let{p->val t=type(8.5f,Pen.GRAY);p.canvas.drawText(title.take(46)+" · 우리식 해설",M,H-30f,t);val n="$count";p.canvas.drawText(n,W-M-t.measureText(n),H-30f,t);doc.finishPage(p)};page=null}
        fun fresh(){end();count++;page=doc.startPage(PdfDocument.PageInfo.Builder(W,H,count).create());page!!.canvas.drawColor(Color.WHITE);y=M}
        fun room(h:Float){if(page==null||y+h>H-M)fresh()}
        fun lay(s:String,p:TextPaint,w:Float)=StaticLayout.Builder.obtain(s,0,s.length,p,w.toInt()).setLineSpacing(0f,1.32f).setIncludePad(false).build()
        fun text(s:String,p:TextPaint,x:Float=M,w:Float=W-2*M,after:Float=6f,keep:Float=0f){
            val l=lay(s,p,w);var from=0
            room(minOf(l.height.toFloat(),l.getLineBottom(minOf(1,l.lineCount-1)).toFloat())+keep)
            // 긴 글은 줄 단위로 다음 쪽에 잇는다
            while(from<l.lineCount){
                var to=from;while(to<l.lineCount&&y+l.getLineBottom(to)-l.getLineTop(from)<=H-M)to++
                if(to==from){fresh();if(l.getLineBottom(from)-l.getLineTop(from)>H-2*M)to=from+1 else continue}
                val cv=page!!.canvas;cv.save();cv.translate(x,y-l.getLineTop(from));cv.clipRect(0f,l.getLineTop(from).toFloat(),w,l.getLineBottom(to-1).toFloat());l.draw(cv);cv.restore()
                y+=l.getLineBottom(to-1)-l.getLineTop(from);from=to
                if(from<l.lineCount)fresh()
            }
            y+=after
        }
        for(m in rows.filterNot{it.blank}){
            fresh()
            text("원본 ${m.page+1}쪽"+(if(m.at>=0)" · ${if(m.kind=="solve")"문제" else "고른 부분"}" else ""),type(10f,Pen.GRAY),after=2f)
            text(m.name.ifEmpty{"해설"},type(21f,Pen.INK,true),after=10f)
            page!!.canvas.drawRect(M,y,W-M,y+1.2f,Paint().apply{color=Pen.GREEN});y+=14f
            for(p in m.parts){
                text(p.title,type(13.5f,Pen.GREEN,true),after=5f,keep=44f)
                for(b in p.text.split('\n').filter{it.isNotBlank()}){
                    val n=Regex("^\\s*(\\d+[.)]|-)\\s*").find(b)
                    if(n==null)text(b.trim(),type(11.5f,Pen.INK)) else{room(34f);val at=y;page!!.canvas.drawText(n.groupValues[1],M,at+11f,type(11.5f,Pen.GREEN,true));text(b.drop(n.range.last+1),type(11.5f,Pen.INK),M+20,W-2*M-20)}
                }
                p.fig?.let{f->
                    val w=330f;val h=Figures.height(f)*w/340f
                    val v=Figures.still(f);val say=Figures.caption(f,v)
                    room(h+26);val cv=page!!.canvas;cv.save();cv.translate((W-w)/2,y);Figures.paint(cv,f,v,w,face);cv.restore();y+=h+4
                    if(say.isNotEmpty()){val t=type(9.5f,Pen.GRAY);val l=lay(say,t,W-2*M);room(l.height+6f);cvText(page!!.canvas,l,M+((W-2*M)-l.getLineWidth(0))/2,y);y+=l.height+6}
                }
                if(p.title==RemakeText.titles[5]||p.title==RemakeText.titles[6]){room(40f);repeat(2){y+=16;page!!.canvas.drawLine(M,y,W-M,y,Paint().apply{color=Pen.LINE;strokeWidth=.7f})};y+=4}
                y+=8f
            }
            if(m.answer.isNotEmpty()){text("답: ${m.answer}"+when(m.proof){"ok"->"  (식에 넣어 확인함)";"wrong"->"  (맞는지 다시 확인해 주세요)";else->"  (AI가 푼 답)"},type(11.5f,if(m.proof=="wrong")Pen.RED else Pen.GREEN,true))}
            if(m.doubt.isNotEmpty())text("다시 확인할 계산: "+m.doubt.joinToString(", "),type(10f,Pen.RED))
        }
        end()
        if(count==0){doc.close();return 0}
        out.parentFile?.mkdirs();out.outputStream().use(doc::writeTo);doc.close();return count
    }
    private fun cvText(c:Canvas,l:StaticLayout,x:Float,y:Float){c.save();c.translate(x,y);l.draw(c);c.restore()}
}
