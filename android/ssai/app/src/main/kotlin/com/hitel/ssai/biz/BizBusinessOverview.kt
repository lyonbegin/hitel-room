package com.hitel.ssai.biz

import androidx.compose.runtime.*
import com.hitel.ssai.*
import java.time.Instant
import java.time.ZoneId

internal data class BizDomainOverview(val domain:String,val registeredTasks:Int,val ownCases:Int,val dataTables:Int,val dataRows:Int,val latestImport:Long?)
internal object BizBusinessOverview {
    fun rows(profile:BizBusiness,tasks:List<BizTask>,records:List<BizRecord>):List<BizDomainOverview>{
        val byTask=tasks.associateBy{it.id}
        val own=records.filter{it.businessRef==profile.id}
        val tables=profile.ops?.datasets.orEmpty()
        return BizOperations.categories.map{domain->
            val d=tables.filter{it.category==domain}
            BizDomainOverview(domain,tasks.count{it.domain==domain},own.count{byTask[it.taskId]?.domain==domain},d.size,d.sumOf{it.rows.size},d.maxOfOrNull{it.importedAt})
        }
    }
}
@Composable internal fun BizBusinessOverviewPanel(profile:BizBusiness,catalog:BizCatalog,records:List<BizRecord>,openData:()->Unit,openProvider:()->Unit,openDomain:(String)->Unit){
    val ops=profile.ops?:BizBusinessOps()
    val basic=BizProfileSources.fields.count{BizProfileSources.field(ops.identity,it).isNotBlank()}
    val linked=BizProfileSources.fields.count{BizProfileSources.valid(ops,it)}
    var expanded by remember(profile.id){mutableStateOf(false)}
    Section("사업장 자료 현황")
    Hint("상세정보 입력 "+basic+"/"+BizProfileSources.fields.size+"개 · 기관 자료 대조 "+linked+"개")
    Hint("기관 자료 대조는 사용자가 연결한 파일 기준이며 인증·기관 조회의 성공을 뜻하지 않습니다.")
    Secondary("사업장 정보·자료 관리"){openData()}
    Secondary("기관 자료 연결"){openProvider()}
    Secondary(if(expanded)"분야별 현황 닫기" else "분야별 자료·업무 확인"){expanded=!expanded}
    if(expanded)BizBusinessOverview.rows(profile,catalog.tasks,records).forEach{row->
        CardBlock{
            Label(row.domain,15f,700)
            Hint("등록 업무 "+row.registeredTasks+"개 · 이 사업장 업무 "+row.ownCases+"건")
            Hint("가져온 표 "+row.dataTables+"개 · "+row.dataRows+"행")
            Hint(row.latestImport?.let{"최근 가져오기: "+Instant.ofEpochMilli(it).atZone(ZoneId.of("Asia/Seoul")).toLocalDate()}?:"아직 가져온 자료 없음")
            if(row.registeredTasks>0)Secondary("이 분야 업무 보기"){openDomain(row.domain)}
        }
    }
}
