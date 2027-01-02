package com.hitel.ssam

// 마을 날씨. 오늘 미션이 남아 있으면 시간이 갈수록 비구름이 생기고, 문제를 풀면 하나씩 걷힌다
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.*
import kotlin.math.*

/** age: 하늘에 떠 있던 시간(분). bolt: 번개 구름이 됐는지 */
data class Cloud9(val id:Int=0,val age:Double=0.0,val bolt:Boolean=false){
    /** 1 흰 구름, 2 회색 비구름, 3 먹구름, 4 번개 구름 */
    val level get()=if(bolt)4 else if(age>=Sky.DARK)3 else if(age>=Sky.GRAY)2 else 1
}
/** 마을 하나의 하늘. charge: 다음 구름이 얼마나 찼는지(0~1). bolts: 오늘 생긴 번개 구름 수 */
data class Sky(val at:Long=0,val day:String="",val left:Int=0,val total:Int=0,val clouds:List<Cloud9> = emptyList(),val charge:Double=0.0,val next:Int=1,val bolts:Int=0){
    companion object{
        /** 시작값. 써 보면서 고친다. OPEN: 구름이 생기기 시작하는 시, SPAN: 남은 문제 수만큼의 구름이 생기는 데 걸리는 분, GRAY·DARK·BOLT: 다음 단계가 되는 나이(분), HITS: 하루에 생길 수 있는 번개 구름 */
        const val OPEN=7
        const val SPAN=720.0
        const val GRAY=120.0
        const val DARK=300.0
        const val BOLT=540.0
        const val HITS=2
    }
    /** 지금 속도로 구름 하나가 생기는 데 걸리는 분. 미션을 마쳤으면 0 */
    val every get()=if(left<1)0 else (SPAN/left).roundToInt()
    val wait get()=if(left<1)0 else ceil(SPAN/left*(1-charge)).toInt()

    /** minutes만큼 하늘이 흐려진다. room: 구름이 덮을 시설 수 */
    private fun pass(minutes:Double,room:Int):Sky{
        if(left<1||minutes<=0||room<1)return this
        var s=this;var t=minutes
        while(t>0){
            val need=SPAN/left*(1-s.charge);val d=min(t,need);t-=d
            var hit=s.bolts
            val old=s.clouds.map{c->val a=c.age+d;if(!c.bolt&&a>=BOLT&&hit<HITS){hit++;c.copy(age=a,bolt=true)} else c.copy(age=a)}
            s=s.copy(clouds=old,bolts=hit,charge=if(d>=need-1e-9)0.0 else s.charge+d*left/SPAN)
            if(d>=need-1e-9&&s.clouds.size<room)s=s.copy(clouds=s.clouds+Cloud9(s.next),next=s.next+1)
        }
        return s
    }
    /** 시간을 now까지 보낸다. 아침 7시부터 밤 12시까지만 흐려지고, 날이 바뀌면 새 미션이 열린다 */
    fun until(now:Long,today:Int,done:Int,room:Int,hold:Boolean=false,zone:ZoneId=ZoneId.systemDefault()):Sky{
        val end=Instant.ofEpochMilli(now).atZone(zone).toLocalDateTime();val date=end.toLocalDate().toString()
        val rest=(today-done).coerceAtLeast(0)
        if(at==0L)return copy(at=now,day=date,left=rest,total=today)
        // 시계가 뒤로 갔으면 시간은 보내지 않고, 그사이 푼 문제만큼만 걷는다
        if(now<at)return copy(at=now,day=date,left=maxOf(left,rest)).solve(rest,today)
        var s=this;var t=Instant.ofEpochMilli(at).atZone(zone).toLocalDateTime();if(t.isBefore(end.minusDays(14)))t=end.minusDays(14)
        if(!hold)while(t.isBefore(end)){
            val d=t.toLocalDate();if(d.toString()!=s.day)s=s.copy(day=d.toString(),left=if(d==end.toLocalDate())(today-done).coerceAtLeast(0) else today,total=today,bolts=0,charge=0.0)
            val from=maxOf(t,d.atTime(OPEN,0));val to=minOf(end,d.plusDays(1).atStartOfDay())
            if(from.isBefore(to))s=s.pass(Duration.between(from,to).toMillis()/60_000.0,room)
            t=d.plusDays(1).atStartOfDay()
        }
        if(s.day!=date)s=s.copy(day=date,left=(today-done).coerceAtLeast(0),total=today,bolts=0,charge=0.0)
        // 날이 바뀐 뒤 처음이면 그사이 오늘 푼 문제만큼도 걷는다
        return s.copy(at=now,left=if(day!=date)today else s.left).solve(rest,today)
    }
    /** 문제를 하나 풀 때마다 적어도 하나씩 걷는다. 험한 구름부터 걷고, 마지막 문제까지는 모두 걷힌다 */
    private fun solve(rest:Int,today:Int):Sky{
        if(rest>=left)return if(rest==left&&today==total)this else copy(left=rest,total=today)
        var n=clouds.size;for(r in left downTo rest+1)n=floor(n*(r-1.0)/r+1e-9).toInt()
        return copy(left=rest,total=today,clouds=clouds.sortedWith(compareBy<Cloud9>{it.level}.thenBy{it.age}).take(n).sortedBy{it.id},charge=if(rest==0)0.0 else charge)
    }
    val worst get()=clouds.maxOfOrNull{it.level}?:0
}

object Weather{
    var skies by mutableStateOf<Map<String,Sky>>(emptyMap())
        private set
    /** 마을마다 구름이 덮을 수 있는 시설 수. 마을 화면이 알려 준다 */
    private var rooms=mapOf<String,Int>()
    private var app:Context?=null
    private var sent=""
    private data class Kept(val skies:Map<String,Sky> = emptyMap(),val rooms:Map<String,Int> = emptyMap())
    private fun prefs(c:Context)=c.getSharedPreferences("ssam_village",0)
    fun load(c:Context){app=c.applicationContext;val k=runCatching{json.fromJson(prefs(c).getString("sky",null),Kept::class.java)}.getOrNull()?:Kept();skies=k.skies;rooms=k.rooms}
    private fun keep(){app?.let{prefs(it).edit().putString("sky",json.toJson(Kept(skies,rooms))).apply()}}
    fun places(m:Map<String,Int>){if(m.isNotEmpty()&&rooms+m!=rooms){rooms=rooms+m;keep()}}
    /** 지금까지의 시간을 보낸다. hold: 지금 문제를 푸는 마을이라 구름이 늘지 않는다 */
    fun tick(vm:TutorModel?,hold:String="",now:Long=System.currentTimeMillis()){
        val list=vm?.book?.classes?:return;var next=skies
        for(e in list){
            val id=e.course.id;if(Town.book.villages.none{it.id==id&&it.share.isEmpty()})continue
            val d=e.day();if(d.quantity<1)continue
            val old=next[id]?:Sky()
            // 앱이 꺼져 있던 시간은 풀던 시간으로 치지 않는다
            next=next+(id to old.until(now,d.quantity,d.report.progress,rooms[id]?:0,hold==id&&now-old.at<60_000))
        }
        val gone=next.keys-list.map{it.course.id}.toSet();if(gone.isNotEmpty())next=next-gone
        if(next!=skies){skies=next;keep()}
    }
    /** 마을 화면에 알릴 구름. 바뀌지 않았으면 비어 있다 */
    fun news(force:Boolean=false):String{val t=json.toJson(skies.mapValues{(_,s)->s.clouds.map{listOf(it.id,it.level)}});if(!force&&t==sent)return "";sent=t;return t}
}

private val levelNames=listOf("","흰 구름","비구름","먹구름","번개 구름")
@Composable internal fun CloudPic(level:Int,modifier:Modifier=Modifier){
    val c=LocalContext.current;val pic=remember(level){runCatching{c.assets.open("sky/$level.webp").use{BitmapFactory.decodeStream(it).asImageBitmap()}}.getOrNull()}
    if(pic!=null)Image(pic,levelNames[level],modifier) else Spacer(modifier)
}
private fun span9(m:Int)=when{m<60->"${m}분";m%60==0->"${m/60}시간";else->"${m/60}시간 ${m%60}분"}
/** 수업 위쪽의 날씨 한 줄. 누르면 마을이 열린다 */
@Composable internal fun SkyLine(course:String,open:()->Unit){
    val s=Weather.skies[course]?:return;if(s.total<1)return
    val clear=s.left<1
    Row(Modifier.fillMaxWidth().background(Color(if(clear)0xFFFFF6D9 else if(s.worst>=4)0xFFE3E1EE else 0xFFEAF1F7)).clickable(onClick=open).padding(horizontal=14.dp,vertical=6.dp).heightIn(min=34.dp).testTag("sky").semantics(mergeDescendants=true){},verticalAlignment=Alignment.CenterVertically){
        if(s.clouds.isEmpty())SunPic(Modifier.size(26.dp)) else Row(horizontalArrangement=Arrangement.spacedBy((-8).dp)){s.clouds.sortedByDescending{it.level}.take(5).forEach{CloudPic(it.level,Modifier.size(38.dp,26.dp))}}
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)){
            Mo(when{clear->"내일 아침 7시까지 맑음";s.clouds.isEmpty()->"지금은 맑음";s.worst>=4->"비 ${s.clouds.size}곳, 번개가 쳐요";else->"비 ${s.clouds.size}곳"},14,moText,bold=true,lines=1)
            if(!clear)Mo("구름은 ${span9(s.every)}마다 하나. 풀수록 느려져요",12,Color(0xFF4E546E),lines=1)
        }
    }
}
@Composable internal fun SunPic(modifier:Modifier)=androidx.compose.foundation.Canvas(modifier){val r=size.minDimension/2;drawCircle(Color(0xFFF7B733),r*.5f);for(i in 0 until 8){val a=i*PI.toFloat()/4;val d=androidx.compose.ui.geometry.Offset(cos(a),sin(a));drawLine(Color(0xFFF7B733),center+d*(r*.68f),center+d*(r*.95f),r*.16f,StrokeCap.Round)}}
