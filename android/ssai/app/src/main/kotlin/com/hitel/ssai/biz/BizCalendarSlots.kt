package com.hitel.ssai.biz
import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import com.google.gson.JsonObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal data class BizCalendarSlot(val start:Long,val end:Long)
internal data class BizCalendarSlotsData(val date:String="",val start:String="09:00",val end:String="18:00",val minutes:Int=30,val checkedAt:Long=0,val slots:List<BizCalendarSlot> = emptyList())
internal object BizCalendarSlots{
    val handlers=setOf("appointment_slots")
    private val zone=ZoneId.of("Asia/Seoul")
    private val time=DateTimeFormatter.ofPattern("HH:mm")
    fun free(start:Long,end:Long,minutes:Int,busy:List<BizCalendarSlot>):List<BizCalendarSlot>{
        require(minutes in 15..120&&end>start&&end-start<=86400000L&&busy.size<=20000)
        require(busy.all{it.start<it.end})
        val duration=minutes*60000L
        val result=mutableListOf<BizCalendarSlot>();var at=start
        while(at+duration<=end){
            val next=at+duration
            if(busy.none{it.start<next&&it.end>at})result.add(BizCalendarSlot(at,next))
            at=next
        }
        return result
    }
    fun query(context:Context,d:BizCalendarSlotsData):BizCalendarSlotsData{
        val (start,end)=BizHiringHandoff.times(d.date,d.start,d.end)
        val uri=CalendarContract.Instances.CONTENT_URI.buildUpon().apply{ContentUris.appendId(this,start);ContentUris.appendId(this,end)}.build()
        val busy=mutableListOf<BizCalendarSlot>()
        val projection=arrayOf(CalendarContract.Instances.BEGIN,CalendarContract.Instances.END,CalendarContract.Events.AVAILABILITY,CalendarContract.Events.STATUS)
        val cursor=context.contentResolver.query(uri,projection,null,null,null)?:error("캘린더 조회 결과를 읽지 못했습니다.")
        cursor.use{c->
            var rows=0
            while(c.moveToNext()){
                require(++rows<=20000){"조회 기간의 일정 수가 너무 많습니다."}
                val a=c.getLong(0);val b=c.getLong(1)
                if(a<b&&(c.isNull(2)||c.getInt(2)!=CalendarContract.Events.AVAILABILITY_FREE)&&
                    (c.isNull(3)||c.getInt(3)!=CalendarContract.Events.STATUS_CANCELED))busy.add(BizCalendarSlot(a,b))
            }
        }
        return d.copy(checkedAt=System.currentTimeMillis(),slots=free(start,end,d.minutes,busy))
    }
    fun format(s:BizCalendarSlot)=time.format(Instant.ofEpochMilli(s.start).atZone(zone))+"–"+time.format(Instant.ofEpochMilli(s.end).atZone(zone))
    fun fresh(d:BizCalendarSlotsData,now:Long=System.currentTimeMillis())=d.checkedAt>0&&now-d.checkedAt in 0..600000L
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject):Triple<String,String,Any?>{
        if(t.id!=r.taskId||"appointment_slots" !in t.allowed_tools||a.get("case_ref")?.asString!=r.id||a.get("calendar_ref")?.asString!="device_calendar")return Triple("blocked","현재 업무의 기기 캘린더 조회만 허용합니다.",null)
        val d=r.calendarSlots?:return Triple("needs_input","기기에서 캘린더 날짜와 조회 범위를 지정하십시오.",null)
        if(a.get("period")?.asString!=d.date||!fresh(d))return Triple("needs_input","지정 날짜의 캘린더를 새로 조회하십시오.",null)
        return Triple("needs_review","기기에서 조회한 일정의 빈 시간 후보입니다. 상대방·기관 예약 가능 여부는 별도 확인이 필요합니다.",
            mapOf("date" to d.date,"timezone" to "Asia/Seoul","checked_at" to d.checkedAt,"minutes" to d.minutes,"slots" to d.slots.map{format(it)},"provider_booking_verified" to false))
    }
}
