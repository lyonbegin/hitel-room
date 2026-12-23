package com.hitel.ssam

// 해설 속 그림: Gemma는 어떤 도구를 어떤 숫자로 쓸지만 고르고, 선과 값은 이 코드가 그린다. 화면과 PDF가 같은 그림을 쓴다
import android.graphics.*
import android.text.*
import kotlin.math.*

data class Fig(val kind:String="",val args:List<String> = emptyList())
/** 손으로 움직일 수 있는 값 하나 */
data class Knob(val name:String,val label:String,val low:Float,val high:Float,val step:Float,val start:Float)

private fun num(v:Double):String{
    if(v.isNaN()||v.isInfinite())return "없음"
    val r=round(v*100)/100
    return (if(r==floor(r)&&abs(r)<1e9)r.toLong().toString() else r.toString()).replace("-","−")
}
private fun num(v:Float)=num(v.toDouble())

/** 글자와 선을 그리는 공통 부분. 폭 340을 기준으로 그리고 필요한 크기로 늘린다 */
class Pen(private val c:Canvas,private val face:Typeface?){
    private val stroke=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND}
    private val area=Paint(Paint.ANTI_ALIAS_FLAG)
    private val type=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{typeface=face}
    fun line(x:Float,y:Float,x2:Float,y2:Float,color:Int=INK,w:Float=1.6f,dash:Boolean=false){stroke.color=color;stroke.strokeWidth=w;stroke.pathEffect=if(dash)DashPathEffect(floatArrayOf(5f,4f),0f) else null;c.drawLine(x,y,x2,y2,stroke)}
    fun path(p:Path,color:Int,w:Float=2.4f,dash:Boolean=false){stroke.color=color;stroke.strokeWidth=w;stroke.pathEffect=if(dash)DashPathEffect(floatArrayOf(5f,4f),0f) else null;c.drawPath(p,stroke)}
    fun fill(p:Path,color:Int){area.color=color;c.drawPath(p,area)}
    fun box(l:Float,t:Float,r:Float,b:Float,color:Int,edge:Int=0,round:Float=0f,dash:Boolean=false){
        area.color=color;c.drawRoundRect(l,t,r,b,round,round,area)
        if(edge!=0){stroke.color=edge;stroke.strokeWidth=1.5f;stroke.pathEffect=if(dash)DashPathEffect(floatArrayOf(5f,4f),0f) else null;c.drawRoundRect(l,t,r,b,round,round,stroke)}
    }
    fun dot(x:Float,y:Float,r:Float,color:Int){area.color=color;c.drawCircle(x,y,r,area)}
    fun ring(x:Float,y:Float,r:Float,color:Int,w:Float=1.6f){stroke.color=color;stroke.strokeWidth=w;stroke.pathEffect=null;c.drawCircle(x,y,r,stroke)}
    fun text(s:String,x:Float,y:Float,color:Int=INK,size:Float=13f,align:Paint.Align=Paint.Align.CENTER,bold:Boolean=false){
        type.color=color;type.textSize=size;type.textAlign=align;heavy(type,bold)
        c.drawText(s,x,y-(type.ascent()+type.descent())/2,type)
    }
    // 글꼴 하나에 굵기가 모두 들어 있어 원하는 굵기를 직접 고른다
    private fun heavy(p:Paint,bold:Boolean){runCatching{p.fontVariationSettings=if(bold)"'wght' 700" else "'wght' 450"}}
    fun wide(s:String,size:Float):Float{type.textSize=size;return type.measureText(s)}
    /** 여러 줄 글. 차지한 높이를 돌려준다 */
    fun block(s:String,x:Float,y:Float,w:Float,color:Int=INK,size:Float=13f,center:Boolean=false,bold:Boolean=false,draw:Boolean=true):Float{
        type.color=color;type.textSize=size;type.textAlign=Paint.Align.LEFT;heavy(type,bold)
        val l=StaticLayout.Builder.obtain(s,0,s.length,type,w.toInt().coerceAtLeast(1)).setAlignment(if(center)Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f,1.15f).build()
        if(draw){c.save();c.translate(x,y);l.draw(c);c.restore()}
        return l.height.toFloat()
    }
    companion object{
        const val INK=0xFF182232.toInt();const val GRAY=0xFF626A77.toInt();const val LINE=0xFFB9C2C8.toInt()
        const val BLUE=0xFF325DE9.toInt();const val GREEN=0xFF00836C.toInt();const val AMBER=0xFF9A5B00.toInt();const val RED=0xFFB83424.toInt()
        const val BLUE1=0xFFE1E8FD.toInt();const val GREEN1=0xFFD9F0EA.toInt();const val AMBER1=0xFFFDEBC8.toInt()
    }
}

object Figures {
    val names=listOf("그래프","접선","넓이","저울","직각삼각형","원","분수","수직선","점무늬","확률","막대","흐름","비교")
    private fun List<String>.nums()=map{Expr.of(it)?.value()?.takeUnless(Double::isNaN)}
    /** 한 줄 지시를 읽는다. 도구 이름이나 숫자가 맞지 않으면 null */
    fun read(raw:String):Fig?=raw.lines().firstNotNullOfOrNull{one(it)}
    private fun one(line:String):Fig?{
        val parts=line.replace("그림:","").replace("**","").replace("$","").split('|').map{it.trim().trim('"','\'','`')}
        val kind=names.find{it==parts[0].substringAfterLast(':').trim().removePrefix("- ")}?:return null
        val a=parts.drop(1).filter{it.isNotEmpty()}
        return check(Fig(kind,a))
    }
    fun check(f:Fig):Fig?{
        val a=f.args;val n=a.nums()
        fun all(count:Int)=n.size>=count&&n.take(count).all{it!=null}
        fun int(v:Double?)=v!=null&&v==floor(v)
        fun draws(e:Expr?)=e!=null&&"x" in e.names&&(-40..40).count{e.at(it/4.0,mapOf("a" to 1.0,"b" to 1.0,"c" to 1.0,"t" to 1.0)).let{y->!y.isNaN()&&abs(y)<1e6}}>8
        return when(f.kind){
            "그래프"->a.firstOrNull()?.substringAfterLast('=')?.takeIf{draws(Expr.of(it))}?.let{Fig(f.kind,listOf(it))}
            "접선"->if(a.size>=2&&draws(Expr.of(a[0].substringAfterLast('=')))&&Expr.of(a[0].substringAfterLast('='))!!.names==setOf("x")){Expr.of(a[1].substringAfterLast('='))?.value()?.takeIf{!it.isNaN()&&abs(it)<=50}?.let{Fig(f.kind,listOf(a[0].substringAfterLast('='),a[1].substringAfterLast('=')))}} else null
            "넓이"->if(all(2)&&n[0]!! in .5..30.0&&n[1]!! in 1.0..60.0)f else null
            "저울"->if(all(3)&&int(n[0])&&n[0]!! in 1.0..12.0&&n[1]!!>=0&&n[2]!!>n[1]!!&&n[2]!!<1e7)f.copy(args=a.take(3)) else null
            "직각삼각형"->if(all(2)&&n[0]!!>0&&n[1]!!>0&&n[0]!!/n[1]!! in .1..10.0)f.copy(args=a.take(2)) else null
            "원"->if(all(1)&&n[0]!! in 1.0..360.0)f.copy(args=a.take(1)) else null
            "분수"->if(all(2)&&int(n[0])&&int(n[1])&&n[1]!! in 2.0..24.0&&n[0]!! in 0.0..n[1]!!)f.copy(args=a.take(2)) else null
            "수직선"->a.zip(n).filter{it.second!=null}.take(6).takeIf{it.size>=2&&it.map{p->p.second}.distinct().size>=2}?.let{Fig(f.kind,it.map{p->p.first})}
            "점무늬"->if(all(2)&&int(n[0])&&int(n[1])&&n[0]!! in 1.0..12.0&&n[1]!! in 1.0..8.0)f.copy(args=a.take(2)) else null
            "확률"->if(all(2)&&int(n[0])&&int(n[1])&&n[1]!! in 2.0..100.0&&n[0]!! in 0.0..n[1]!!)f.copy(args=a.take(2)) else null
            "막대"->a.filter{p->p.contains('=')&&Expr.of(p.substringAfterLast('=').trim().trimEnd('%','개','명','원'))?.value()?.let{!it.isNaN()&&it>=0}==true}.take(6).map{p->p.substringBeforeLast('=').trim().take(10)+"="+p.substringAfterLast('=').trim().trimEnd('%','개','명','원')}.takeIf{it.size>=2}?.let{Fig(f.kind,it)}
            "흐름"->a.map{it.take(26)}.take(6).takeIf{it.size>=2}?.let{Fig(f.kind,it)}
            "비교"->a.filter{it.contains(':')&&it.substringAfter(':').isNotBlank()}.take(2).takeIf{it.size==2}?.let{Fig(f.kind,it)}
            else->null
        }
    }
    /** 푼 식을 알면 Gemma에게 묻지 않고 알맞은 도구를 고른다 */
    fun forEquation(equation:String,answer:String):Fig?{
        val s=Expr.tidy(equation).split('=');if(s.size!=2)return null
        val l=Expr.of(s[0])?:return null;val r=Expr.of(s[1])?:return null
        if((l.names+r.names)!=setOf("x"))return null
        fun f(x:Double)=l.at(x)-r.at(x)
        val c=f(0.0);val b1=f(1.0)-c;val second=f(2.0)-2*f(1.0)+c
        if(listOf(c,b1,second).any{it.isNaN()})return null
        val third=f(3.0)-3*f(2.0)+3*f(1.0)-c
        val whole={v:Double->abs(v-round(v))<1e-9}
        if(abs(third)<1e-6&&abs(second)<1e-6&&abs(b1)>1e-9){
            val rl=l.at(1.0)-l.at(0.0)
            if(abs(r.at(1.0)-r.at(0.0))<1e-9&&whole(rl))check(Fig("저울",listOf(rl,l.at(0.0),r.at(0.0)).map{num(it).replace("−","-")}))?.let{return it}
            return check(Fig("그래프",listOf("${s[0]}-(${s[1]})")))
        }
        if(abs(third)<1e-6&&abs(second-2)<1e-6){
            val band=b1-1;val root=(-band+sqrt((band*band-4*c).coerceAtLeast(0.0)))/2
            if(band>=1&&whole(band)&&c<0&&whole(root))check(Fig("넓이",listOf(num(root),num(band))))?.let{return it}
        }
        return check(Fig("그래프",listOf("${s[0]}-(${s[1]})")))
    }

    fun knobs(f:Fig):List<Knob>{
        val n=f.args.nums().map{it?:0.0}
        return when(f.kind){
            "그래프"->{
                val e=Expr.of(f.args[0])!!
                (e.names-"x").sorted().map{Knob(it,it,-5f,5f,.5f,1f)}+Knob("x","x의 자리",-6f,6f,.25f,1f)
            }
            "접선"->n[1].toFloat().let{listOf(Knob("x","x의 자리",it-3,it+3,.25f,it),Knob("h","두 점의 간격",0f,2f,.1f,1f))}
            "넓이"->listOf(Knob("x","한 변 x",1f,maxOf(8f,n[0].toFloat()*2),1f,n[0].toFloat()),Knob("b","띠의 폭",2f,maxOf(12f,n[1].toFloat()+2),2f,n[1].toFloat()),Knob("fill","귀퉁이 채우기",0f,1f,1f,0f))
            "저울"->{val x=(n[2]-n[1])/n[0];val step=when{x>=1000->100.0;x>=100->50.0;x>=30->5.0;x==floor(x)->1.0;else->.5};listOf(Knob("x","x에 넣어 볼 값",0f,(ceil(x*1.6/step)*step).toFloat(),step.toFloat(),0f))}
            "직각삼각형"->listOf(Knob("a","밑변",maxOf(.5f,n[0].toFloat()/2),n[0].toFloat()*2,.5f,n[0].toFloat()),Knob("b","높이",maxOf(.5f,n[1].toFloat()/2),n[1].toFloat()*2,.5f,n[1].toFloat()))
            "원"->listOf(Knob("t","각도",0f,360f,5f,n[0].toFloat()))
            "분수"->listOf(Knob("p","색칠한 조각",0f,n[1].toFloat(),1f,n[0].toFloat()),Knob("k","더 잘게 나누기",1f,4f,1f,1f))
            "수직선"->listOf(Knob("x","움직이는 점",floor(n.min()).toFloat()-1,ceil(n.max()).toFloat()+1,if(n.max()-n.min()>40)1f else .5f,n[0].toFloat()))
            "점무늬"->listOf(Knob("n","몇 번째까지",1f,8f,1f,3f))
            "확률"->listOf(Knob("k","일어나는 수",0f,n[1].toFloat(),1f,n[0].toFloat()))
            "흐름"->listOf(Knob("s","여기까지 보기",1f,f.args.size.toFloat(),1f,1f))
            else->emptyList()
        }
    }
    /** 폭 340일 때의 높이 */
    fun height(f:Fig,p:Pen?=null)=when(f.kind){
        "그래프","접선"->250f;"넓이"->250f;"저울"->210f;"직각삼각형"->270f;"원"->230f;"분수"->120f;"수직선"->110f;"점무늬"->190f
        "확률"->Expr.of(f.args[1])!!.value().let{ceil(it/10).toFloat()*26+50};"막대"->f.args.size*38f+16
        "흐름"->f.args.size*52f+4;"비교"->34f+f.args.maxOf{it.substringAfter(':').split(',').size}*46f;else->200f}
    /** 그림 아래에 붙는 한 줄 설명. 움직이면 함께 바뀐다 */
    fun caption(f:Fig,v:Map<String,Float>):String{
        fun g(k:String)=(v[k]?:0f).toDouble()
        val n=f.args.nums().map{it?:0.0}
        return when(f.kind){
            "그래프"->{val e=Expr.of(f.args[0])!!;"x가 ${num(g("x"))}이면 값은 ${num(e.at(g("x"),v.mapValues{it.value.toDouble()}))}이에요."}
            "접선"->{val e=Expr.of(f.args[0])!!;val x=g("x");val h=g("h").let{if(it<.05)1e-4 else it};val s=(e.at(x+h)-e.at(x))/h
                if(g("h")<.05)"두 점이 겹치면 기울기는 ${num(s)}, 이것이 접선의 기울기예요." else "두 점을 이은 선의 기울기는 ${num(s)}이에요. 간격을 0으로 줄여 보세요."}
            "넓이"->{val x=g("x");val b=g("b");val t=x*x+b*x;val q=b/2;if(g("fill")>.5)"(x+${num(q)})²=${num(t)}+${num(q*q)}=${num(t+q*q)}, 한 변은 ${num(x+q)}이라서 x=${num(x)}이에요." else "x²+${num(b)}x=${num(t)}. 귀퉁이 하나가 비어 있어요."}
            "저울"->{val l=n[0]*g("x")+n[1];val d=l-n[2];if(abs(d)<1e-6)"양쪽이 같아졌어요! x=${num(g("x"))}" else "왼쪽은 ${num(l)}, 오른쪽은 ${num(n[2])}. ${if(d<0)"왼쪽이 가벼워요." else "왼쪽이 무거워요."}"}
            "직각삼각형"->{val a=g("a");val b=g("b");"${num(a*a)}+${num(b*b)}=${num(a*a+b*b)}, 빗변은 ${num(sqrt(a*a+b*b))}이에요."}
            "원"->{val t=g("t");"${num(t)}°는 한 바퀴의 ${num(t/360*100)}%예요. sin ${num(sin(Math.toRadians(t)))}, cos ${num(cos(Math.toRadians(t)))}"}
            "분수"->{val k=g("k");"${num(g("p"))}/${num(n[1])}"+(if(k>1)"=${num(g("p")*k)}/${num(n[1]*k)}, 잘게 나누어도 크기는 같아요." else ", 전체 ${num(n[1])}조각 가운데 ${num(g("p"))}조각이에요.")}
            "수직선"->"움직이는 점은 ${num(g("x"))}이에요. 오른쪽으로 갈수록 커져요."
            "점무늬"->{val k=g("n");"${num(k)}번째는 ${num(n[0]+(k-1)*n[1])}개, 처음부터 모두 더하면 ${num(k*(2*n[0]+(k-1)*n[1])/2)}개예요."}
            "확률"->"${num(n[1])}번 가운데 ${num(g("k"))}번, ${num(g("k")/n[1]*100)}%예요."
            "흐름"->if(g("s")<f.args.size)"한 단계씩 넘겨 보세요." else ""
            else->""
        }
    }
    /** 멈춘 그림(PDF)에 알맞은 값 */
    fun still(f:Fig)=knobs(f).associate{it.name to when(it.name){"s"->it.high;"fill"->1f;"h"->0f;"x"->if(f.kind=="저울")((f.args.nums()[2]!!-f.args.nums()[1]!!)/f.args.nums()[0]!!).toFloat() else it.start;else->it.start}}

    fun paint(c:Canvas,f:Fig,v:Map<String,Float>,w:Float,face:Typeface?){
        c.save();c.scale(w/340f,w/340f)
        val p=Pen(c,face)
        fun g(k:String)=(v[k]?:0f)
        val n=f.args.nums().map{it?:0.0}
        when(f.kind){
            "그래프","접선"->plot(p,f,v)
            "넓이"->{
                val x=g("x");val q=g("b")/2;val k=200f/(x+q);val a=x*k;val b=q*k;val l=70f;val t=26f;val full=g("fill")>.5f
                p.box(l,t,l+a,t+a,Pen.BLUE1,Pen.BLUE);p.box(l+a,t,l+a+b,t+a,Pen.GREEN1,Pen.GREEN);p.box(l,t+a,l+a,t+a+b,Pen.GREEN1,Pen.GREEN)
                p.box(l+a,t+a,l+a+b,t+a+b,if(full)Pen.AMBER1 else Color.WHITE,Pen.AMBER,dash=!full)
                p.text("x²",l+a/2,t+a/2,Pen.BLUE,16f,bold=true);if(b>20){p.text("${num(q)}x",l+a+b/2,t+a/2,Pen.GREEN);p.text("${num(q)}x",l+a/2,t+a+b/2,Pen.GREEN);p.text(if(full)num(q*q) else "?",l+a+b/2,t+a+b/2,Pen.AMBER,bold=true)}
                p.text("x",l+a/2,14f,Pen.GRAY);p.text(num(q),l+a+b/2,14f,Pen.GRAY);p.text("x",l-12,t+a/2,Pen.GRAY);p.text(num(q),l-14,t+a+b/2,Pen.GRAY)
            }
            "저울"->{
                val left=n[0]*g("x")+n[1];val tilt=((left-n[2])/maxOf(n[2],1.0)).coerceIn(-1.0,1.0).toFloat()*22
                val even=abs(left-n[2])<1e-6
                p.line(170f,70f,170f,180f,Pen.GRAY,4f);p.line(130f,182f,210f,182f,Pen.GRAY,5f);p.line(70f,70f+tilt,270f,70f-tilt,if(even)Pen.GREEN else Pen.INK,5f);p.dot(170f,70f,6f,Pen.INK)
                for((x,y,s) in listOf(Triple(70f,70f+tilt,listOf((if(n[0]==1.0)"" else num(n[0]))+"x","+ "+num(n[1]))),Triple(270f,70f-tilt,listOf(num(n[2]))))){
                    p.line(x,y,x-34,y+46,Pen.LINE);p.line(x,y,x+34,y+46,Pen.LINE);p.box(x-44,y+46,x+44,y+54,Pen.GRAY,round=4f)
                    val lines=s.filterNot{it=="+ 0"};lines.forEachIndexed{i,t->val top=y+44-(lines.size-i)*22f;p.box(x-32,top,x+32,top+20,if(x<100&&i==0)Pen.BLUE1 else Pen.AMBER1,if(x<100&&i==0)Pen.BLUE else Pen.AMBER,4f);p.text(t,x,top+10,size=12f,bold=true)}
                }
                p.text(if(even)"균형!" else if(tilt<0)"왼쪽이 가벼워요" else "왼쪽이 무거워요",170f,26f,if(even)Pen.GREEN else Pen.GRAY,14f,bold=even)
            }
            "직각삼각형"->{
                val a=g("a");val b=g("b");val hyp=sqrt(a*a+b*b)
                val k=250f/(maxOf(a+b*2,b+a*2).coerceAtLeast(.1f));val ox=20f+b*k;val oy=250f-a*k
                fun shape(vararg q:Float)=Path().apply{moveTo(q[0],q[1]);for(i in 2 until q.size step 2)lineTo(q[i],q[i+1]);close()}
                val ax=ox+a*k;val by=oy-b*k
                p.box(ox,oy,ax,oy+a*k,Pen.BLUE1,Pen.BLUE);p.box(ox-b*k,by,ox,oy,Pen.GREEN1,Pen.GREEN)
                val s=shape(ax,oy,ax+b*k,oy-a*k,ox+b*k,by-a*k,ox,by);p.fill(s,Pen.AMBER1);p.path(s,Pen.AMBER,1.5f)
                val t=shape(ox,oy,ax,oy,ox,by);p.fill(t,Color.WHITE);p.path(t,Pen.INK,2.4f)
                p.box(ox,oy-8,ox+8,oy,0,Pen.INK)
                p.text(num(a*a),(ox+ax)/2,oy+a*k/2,Pen.BLUE,14f,bold=true);p.text(num(b*b),ox-b*k/2,(oy+by)/2,Pen.GREEN,14f,bold=true);p.text(num(hyp*hyp),(ox+ax+b*k)/2,(by+oy-a*k)/2,Pen.AMBER,14f,bold=true)
            }
            "원"->{
                val r=88f;val cx=120f;val cy=115f;val t=g("t")
                val arc=Path().apply{moveTo(cx,cy);arcTo(cx-r,cy-r,cx+r,cy+r,0f,-t.coerceAtMost(359.9f),false);close()}
                p.fill(arc,Pen.GREEN1);p.path(arc,Pen.GREEN,2f);p.ring(cx,cy,r,Pen.LINE);p.line(cx-r-8,cy,cx+r+8,cy,Pen.LINE);p.line(cx,cy-r-8,cx,cy+r+8,Pen.LINE)
                val x=cx+r*cos(Math.toRadians(t.toDouble())).toFloat();val y=cy-r*sin(Math.toRadians(t.toDouble())).toFloat()
                p.line(x,y,x,cy,Pen.RED,2.4f);p.line(cx,cy,x,cy,Pen.BLUE,3f);p.dot(x,y,5f,Pen.INK)
                p.text("${num(t)}°",282f,70f,Pen.GREEN,20f,bold=true);p.text("높이 = sin",282f,112f,Pen.RED);p.text("밑변 = cos",282f,136f,Pen.BLUE)
            }
            "분수"->{
                val k=g("k").toInt().coerceAtLeast(1);val all=n[1].toInt()*k;val on=g("p").toInt()*k;val s=316f/all
                for(i in 0 until all)p.box(12+i*s,22f,12+(i+1)*s,72f,if(i<on)Pen.GREEN1 else Color.WHITE,if(i<on)Pen.GREEN else Pen.LINE)
                for(i in 0..n[1].toInt())p.line(12+i*s*k,18f,12+i*s*k,76f,Pen.INK,2f)
                p.text("0",12f,94f,Pen.GRAY);p.text("1",328f,94f,Pen.GRAY);if(on in 1 until all)p.text("${num(g("p")*k)}/${all}",12+on*s,94f,Pen.GREEN,14f,bold=true)
            }
            "수직선"->{
                val lo=floor(n.min()).toFloat()-1;val hi=ceil(n.max()).toFloat()+1;fun X(q:Float)=24+(q-lo)/(hi-lo)*292
                p.line(12f,60f,328f,60f,Pen.INK,2f);p.line(328f,60f,320f,55f,Pen.INK,2f);p.line(328f,60f,320f,65f,Pen.INK,2f)
                val step=listOf(1,2,5,10,20,50,100,200,500,1000,5000,10000).first{(hi-lo)/it<=12||it==10000}
                var q=ceil(lo/step)*step;while(q<=hi){p.line(X(q),55f,X(q),65f,Pen.INK);p.text(num(q),X(q),80f,Pen.GRAY,11f);q+=step}
                f.args.zip(n).forEach{(s,d)->p.dot(X(d.toFloat()),60f,5.5f,Pen.BLUE);p.text(Proof.pretty(s),X(d.toFloat()),40f,Pen.BLUE,13f,bold=true)}
                p.dot(X(g("x")),60f,7f,Pen.AMBER);p.text(num(g("x")),X(g("x")),20f,Pen.AMBER,13f,bold=true)
            }
            "점무늬"->{
                val m=g("n").toInt();val most=n[0]+7*n[1];val gap=min(16f,138f/most.toFloat())
                for(i in 0 until 8){val count=(n[0]+i*n[1]).toInt();val x=30+i*40f
                    for(j in 0 until count)p.dot(x,156-j*gap,gap*.38f,if(i>=m)0xFFE3E8EA.toInt() else if(j>=count-n[1]&&i>0)Pen.AMBER else Pen.GREEN)
                    p.text(num(count.toDouble()),x,176f,if(i<m)Pen.INK else Pen.LINE,13f,bold=i==m-1)}
            }
            "확률"->{val all=n[1].toInt();val k=g("k").toInt();for(i in 0 until all){val x=34f+(i%10)*30;val y=22f+(i/10)*26;p.dot(x,y,10f,if(i<k)Pen.GREEN else 0xFFE3E8EA.toInt())}
                p.text("${num(g("k"))}/${num(n[1])}",170f,ceil(all/10f)*26+26,Pen.GREEN,17f,bold=true)}
            "막대"->{val rows=f.args.map{it.substringBeforeLast('=') to Expr.of(it.substringAfterLast('='))!!.value().toFloat()};val top=rows.maxOf{it.second}.coerceAtLeast(.001f);val room=rows.maxOf{p.wide(it.first,13f)}.coerceAtMost(130f)
                rows.forEachIndexed{i,(s,q)->val y=10f+i*38;p.text(s,10+room,y+14,align=Paint.Align.RIGHT);val e=20+room+(258-room)*q/top;p.box(20+room,y,e.coerceAtLeast(22+room),y+28,Pen.BLUE1,Pen.BLUE,4f);p.text(num(q),e+8,y+14,Pen.BLUE,13f,Paint.Align.LEFT,true)}}
            "흐름"->{val s=g("s").toInt();f.args.forEachIndexed{i,t->val y=4f+i*52;val on=i<s
                p.box(16f,y,324f,y+36,if(i==s-1)Pen.GREEN1 else if(on)0xFFF4F7F8.toInt() else Color.WHITE,if(i==s-1)Pen.GREEN else Pen.LINE,10f)
                p.dot(36f,y+18,10f,if(on)Pen.GREEN else Pen.LINE);p.text("${i+1}",36f,y+18,Color.WHITE,12f,bold=true)
                p.text(if(on)t else "?",54f,y+18,if(on)Pen.INK else Pen.GRAY,if(p.wide(t,14f)>262)11.5f else 14f,Paint.Align.LEFT,i==s-1)
                if(i<f.args.lastIndex){p.line(36f,y+38,36f,y+49,Pen.LINE,2f);p.line(36f,y+49,32f,y+45,Pen.LINE,2f);p.line(36f,y+49,40f,y+45,Pen.LINE,2f)}}}
            "비교"->f.args.forEachIndexed{i,s->
                val x=8f+i*166;val color=if(i==0)Pen.BLUE else Pen.GREEN
                p.box(x,2f,x+158,height(f)-4,if(i==0)0xFFF5F8FF.toInt() else 0xFFF2FAF7.toInt(),color,10f);p.text(s.substringBefore(':').trim().take(12),x+79,20f,color,14f,bold=true);p.line(x+10,34f,x+148,34f,color,1f)
                s.substringAfter(':').split(',').map{it.trim()}.filter{it.isNotEmpty()}.forEachIndexed{j,t->p.block(t,x+10,42f+j*44,138f,size=13f,center=true)}}
        }
        c.restore()
    }
    private fun plot(p:Pen,f:Fig,v:Map<String,Float>){
        val e=Expr.of(f.args[0])!!;val extra=v.mapValues{it.value.toDouble()};val at=(v["x"]?:0f).toDouble()
        val center=if(f.kind=="접선")Expr.of(f.args[1])!!.value() else 0.0
        // 뿌리와 꼭짓점이 보이도록 폭을 정한다
        var half=6.0
        if(f.kind=="그래프"){val zero=(-400 until 400).map{it/4.0}.filter{val a=e.at(it,extra);val b=e.at(it+.25,extra);!a.isNaN()&&!b.isNaN()&&(a==0.0||a*b<0)};if(zero.isNotEmpty())half=(zero.maxOf{abs(it)}*1.25).coerceIn(6.0,100.0)}
        half=maxOf(half,abs(at-center)+1)
        val xs=(0..160).map{center-half+it*half/80};val ys=xs.map{e.at(it,extra)}.filter{!it.isNaN()&&!it.isInfinite()}.sorted()
        if(ys.isEmpty())return
        var lo=minOf(ys.first(),0.0);var hi=maxOf(ys.last(),0.0)
        // 한쪽으로 치솟는 곡선은 가운데 부분이 보이게 자른다
        val mid=ys[ys.size/2];val near=ys.filter{abs(it-mid)<=(ys[ys.size*3/4]-ys[ys.size/4])*2+1};if(near.size>ys.size*.6){lo=minOf(near.first(),0.0);hi=maxOf(near.last(),0.0)}
        if(hi-lo<1){hi+=1;lo-=1};val pad=(hi-lo)*.08;lo-=pad;hi+=pad
        fun X(q:Double)=(14+(q-center+half)/(2*half)*312).toFloat()
        fun Y(q:Double)=(232-(q-lo)/(hi-lo)*200).toFloat()
        fun step(r:Double)=10.0.pow(floor(log10(r/5))).let{b->listOf(1,2,5,10).map{it*b}.first{r/it<=7}}
        val sx=step(2*half);var q=ceil((center-half)/sx)*sx;while(q<=center+half){p.line(X(q),32f,X(q),232f,0xFFEDF1F2.toInt(),1f);if(abs(q)>1e-9)p.text(num(q),X(q),Y(0.0).coerceIn(32f,232f)+11,Pen.GRAY,10f);q+=sx}
        val sy=step(hi-lo);q=ceil(lo/sy)*sy;while(q<=hi){p.line(14f,Y(q),326f,Y(q),0xFFEDF1F2.toInt(),1f);if(abs(q)>1e-9)p.text(num(q),X(0.0).coerceIn(30f,322f)-5,Y(q),Pen.GRAY,10f,Paint.Align.RIGHT);q+=sy}
        p.line(14f,Y(0.0),326f,Y(0.0),Pen.GRAY);if(X(0.0) in 14f..326f)p.line(X(0.0),32f,X(0.0),232f,Pen.GRAY)
        val path=Path();var pen=false
        for(x in xs){val y=e.at(x,extra);if(y.isNaN()||y<lo||y>hi){pen=false;continue};if(pen)path.lineTo(X(x),Y(y)) else path.moveTo(X(x),Y(y));pen=true}
        p.path(path,Pen.BLUE)
        val y=e.at(at,extra);p.text("y = "+Proof.pretty(f.args[0]),170f,14f,Pen.BLUE,14f,bold=true)
        if(f.kind=="접선"){
            val gap=(v["h"]?:0f).toDouble();val h=if(gap<.05)1e-4 else gap;val s=(e.at(at+h)-y)/h
            if(!s.isNaN()){
                // 그림 밖으로 나가는 부분은 잘라서 긋는다
                var a=center-half;var b=center+half
                if(abs(s)>1e-9){val u=at+(lo-y)/s;val w=at+(hi-y)/s;a=maxOf(a,minOf(u,w));b=minOf(b,maxOf(u,w))}
                if(b>a)p.line(X(a),Y(y+s*(a-at)),X(b),Y(y+s*(b-at)),if(gap<.05)Pen.GREEN else Pen.AMBER,2.4f)
            }
            if(gap>=.05)e.at(at+gap).let{if(it in lo..hi)p.dot(X(at+gap),Y(it),5f,Pen.AMBER)}
        }
        if(!y.isNaN()&&y in lo..hi){if(f.kind=="그래프")p.line(X(at),Y(0.0),X(at),Y(y),Pen.AMBER,1.4f,true);p.dot(X(at),Y(y),6f,if(f.kind=="그래프")Pen.AMBER else Pen.GREEN)}
    }
}
