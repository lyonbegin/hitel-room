package com.hitel.ssai.biz
import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import com.google.gson.Gson
import com.google.gson.JsonObject
import java.util.UUID

internal data class BizCalendarChoice(val id:Long,val name:String)
internal data class BizCalendarCommitData(val caseId:String,val businessRef:String,val operationId:String,val state:String,val createdAt:Long,val eventId:Long?=null)
internal object BizCalendarCommit{
    val handlers=setOf("appointment_commit")
    private val gson=Gson()
    private fun prefs(c:Context)=c.applicationContext.getSharedPreferences("ssai_biz_calendar_journal",Context.MODE_PRIVATE)
    @Synchronized fun read(c:Context,id:String):BizCalendarCommitData?=prefs(c).getString(id,null)?.let{gson.fromJson(BizCipher.decrypt(it,"biz-calendar:"+id),BizCalendarCommitData::class.java)}
    private fun write(c:Context,d:BizCalendarCommitData){check(prefs(c).edit().putString(d.caseId,BizCipher.encrypt(gson.toJson(d),"biz-calendar:"+d.caseId)).commit())}
    @Synchronized fun clear(c:Context,id:String){check(prefs(c).edit().remove(id).commit())}
    fun hasPermission(c:Context)=listOf(Manifest.permission.READ_CALENDAR,Manifest.permission.WRITE_CALENDAR).all{c.checkSelfPermission(it)==PackageManager.PERMISSION_GRANTED}
    fun choices(c:Context):List<BizCalendarChoice>{
        require(hasPermission(c)){"캘린더 읽기·쓰기 권한이 필요합니다."}
        val cols=arrayOf(CalendarContract.Calendars._ID,CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
        val selection=CalendarContract.Calendars.VISIBLE+"=1 AND "+CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL+">=?"
        return c.contentResolver.query(CalendarContract.Calendars.CONTENT_URI,cols,selection,arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString()),null)?.use{cur->
            buildList{while(cur.moveToNext()){require(size<500);add(BizCalendarChoice(cur.getLong(0),cur.getString(1)?.take(150).orEmpty()))}}
        }?:error("캘린더 목록을 읽지 못했습니다.")
    }
    @Synchronized fun insert(c:Context,t:BizTask,r:BizRecord,p:BizAppointmentPlan,calendarId:Long):BizCalendarCommitData{
        require(t.id==r.taskId&&"appointment_commit" in t.allowed_tools)
        BizActionPreparation.appointment(t,p)
        require(choices(c).any{it.id==calendarId}){"선택 캘린더가 더 이상 쓰기 가능하지 않습니다."}
        require(read(c,r.id)==null){"이미 일정 저장 시도 기록이 있습니다. 중복 등록을 막기 위해 다시 실행하지 않습니다."}
        val (start,end)=BizHiringHandoff.times(p.date,p.start,p.end)
        val action=BizCalendarCommitData(r.id,r.businessRef?:error("사업장 연결 필요"),UUID.randomUUID().toString(),"pending",System.currentTimeMillis())
        write(c,action)
        try{
            val values=ContentValues().apply{
                put(CalendarContract.Events.CALENDAR_ID,calendarId);put(CalendarContract.Events.TITLE,p.title)
                put(CalendarContract.Events.EVENT_LOCATION,p.location);put(CalendarContract.Events.DTSTART,start)
                put(CalendarContract.Events.DTEND,end);put(CalendarContract.Events.EVENT_TIMEZONE,"Asia/Seoul")
            }
            val uri=c.contentResolver.insert(CalendarContract.Events.CONTENT_URI,values)?:error("이벤트 저장 응답 없음")
            val id=ContentUris.parseId(uri)
            val cols=arrayOf(CalendarContract.Events.CALENDAR_ID,CalendarContract.Events.TITLE,CalendarContract.Events.DTSTART,CalendarContract.Events.DTEND,CalendarContract.Events.EVENT_LOCATION)
            val verified=c.contentResolver.query(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI,id),cols,null,null,null)?.use{q->
                q.moveToFirst()&&q.getLong(0)==calendarId&&q.getString(1)==p.title&&q.getLong(2)==start&&q.getLong(3)==end&&q.getString(4).orEmpty()==p.location
            }==true
            require(verified){"저장된 일정 대조 실패"}
            return action.copy(state="verified_local",eventId=id).also{write(c,it)}
        }catch(e:Exception){write(c,action.copy(state="uncertain"));error("일정 등록 결과가 불확실합니다. 캘린더를 직접 확인하십시오.")}
    }
    fun verified(d:BizCalendarCommitData?,caseId:String,businessRef:String?)=d!=null&&d.caseId==caseId&&d.businessRef==businessRef&&d.state=="verified_local"&&d.eventId!=null&&d.eventId>=0
    fun invoke(t:BizTask,r:BizRecord,a:JsonObject):Triple<String,String,Any?>{
        if(t.id!=r.taskId||"appointment_commit" !in t.allowed_tools||a.get("case_ref")?.asString!=r.id||a.get("action_ref")?.asString!=r.id||a.get("approval_ref")?.asString!="device_user_confirmation")
            return Triple("blocked","현재 업무의 사용자 직접 확인만 허용합니다.",null)
        val d=r.calendarCommit?.takeIf{it.caseId==r.id&&it.businessRef==r.businessRef}
        return Triple("needs_review",if(verified(d,r.id,r.businessRef))"기기 캘린더의 저장 후 대조 기록입니다. 외부 기관 또는 참가자의 예약 확정은 아닙니다." else "선택 캘린더의 실제 등록은 기기에서 사용자가 별도로 확인해야 합니다.",
            mapOf("route" to "calendar_device","calendar_state" to (d?.state?:"not_started"),"local_event_verified" to verified(d,r.id,r.businessRef),"external_booking_verified" to false,"write_by_this_call" to false))
    }
}
