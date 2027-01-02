package com.hitel.ssai.biz

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.hitel.ssai.*
import java.time.Instant
import java.time.ZoneId

internal data class BizDomainOverview(val domain:String,val registeredTasks:Int,val ownCases:Int,val dataTables:Int,val dataRows:Int,val latestImport:Long?,val officialRoutes:Int=0)
internal data class BizTemplateReadiness(val id:String,val name:String,val tables:Int,val completeRows:Int,val incompleteRows:Int,val staleTables:Int)
internal object BizBusinessOverview {
    /** Only a user-mapped table or exact canonical header set is counted. No legal applicability inference. */
    fun templates(profile:BizBusiness,domain:String):List<BizTemplateReadiness>{
        val all=profile.ops?.datasets.orEmpty()
        return BizDatasetMapping.templates.filter{it.category==domain}.map{t->
            val canonical=t.fields.map{it.name}.toSet()
            val matched=all.filter{d->d.category==domain&&
                (d.mapping?.templateId==t.id||(d.mapping==null&&d.columns.toSet()==canonical))}
            val current=matched.filter{runCatching{BizDatasetMapping.valid(it,all)}.getOrDefault(false)}
            val required=t.fields.filter{it.required}.map{it.name}
            val complete=current.sumOf{d->d.rows.count{row->required.all{f->row.getOrNull(d.columns.indexOf(f))?.isNotBlank()==true}}}
            BizTemplateReadiness(t.id,t.name,current.size,complete,current.sumOf{it.rows.size}-complete,matched.size-current.size)
        }
    }

    fun rows(profile:BizBusiness,tasks:List<BizTask>,records:List<BizRecord>):List<BizDomainOverview>{
        val byTask=tasks.associateBy{it.id}
        val own=records.filter{it.businessRef==profile.id}
        val tables=profile.ops?.datasets.orEmpty()
        return BizOperations.categories.map{domain->
            val d=tables.filter{it.category==domain}
            BizDomainOverview(domain,tasks.count{it.domain==domain},own.count{byTask[it.taskId]?.domain==domain},d.size,d.sumOf{it.rows.size},d.maxOfOrNull{it.importedAt},tasks.count{it.domain==domain&&BizPortals.route(it.id)!=null})
        }
    }
}
@Composable internal fun BizBusinessOverviewPanel(profile:BizBusiness,catalog:BizCatalog,records:List<BizRecord>,openData:()->Unit,openProvider:()->Unit,openDomain:(String)->Unit,openIndustry:()->Unit,openSector:()->Unit){
    val ops=profile.ops?:BizBusinessOps()
    val context=LocalContext.current
    val industries=remember{runCatching{BizIndustryCatalog.read(context)}.getOrNull()}
    val sector=remember{runCatching{BizSectorDutyCatalog.read(context)}.getOrNull()}
    val chosen=industries?.let{BizIndustryRules.actual(it,ops)}.orEmpty()
    val suggested=BizIndustryRules.suggested(chosen)
    val basic=BizProfileSources.fields.count{BizProfileSources.field(ops.identity,it).isNotBlank()}
    val linked=BizProfileSources.fields.count{BizProfileSources.valid(ops,it)}
    var expanded by remember(profile.id){mutableStateOf(false)}
    var detail by remember(profile.id){mutableStateOf("")}
    Section("사업장 자료 현황")
    Hint("상세정보 입력 "+basic+"/"+BizProfileSources.fields.size+"개 · 기관 자료 대조 "+linked+"개")
    Hint("기관 자료 대조는 사용자가 연결한 파일 기준이며 인증·기관 조회의 성공을 뜻하지 않습니다.")
    Hint("내부 준비 마침 기록 "+records.count{it.businessRef==profile.id&&it.localPreparation!=null}+"건 · 현재 유효 여부는 업무 상세에서 확인")
    Secondary("사업장 정보·자료 관리"){openData()}
    Secondary("기관 자료 연결"){openProvider()}
    if(industries!=null&&sector!=null){
        Hint("실제 영업 선택 "+chosen.size+"개 · 업종 의무 추천 후보 "+sector.entries.count{it.group in suggested}+"건")
        val status=remember(profile,sector){sector.entries.groupingBy{BizSectorDutyReview.status(profile,it)}.eachCount()}
        Hint("사용자 적용 확인 "+(status["사용자가 적용 확인"]?:0)+"건 · 재확인 필요 "+((status["자료·조건 재확인 필요"]?:0)+(status["추가 확인 필요"]?:0))+"건 · 미검토 "+(status["미검토"]?:0)+"건")
        Secondary("실제 영업 선택·인허가"){openIndustry()}
        Secondary("업종별 의무 검토"){openSector()}
    }else Hint("업종 조사 자료를 불러오지 못했습니다.")
    Secondary(if(expanded)"분야별 현황 닫기" else "분야별 자료·업무 확인"){expanded=!expanded}
    if(expanded)BizBusinessOverview.rows(profile,catalog.tasks,records).forEach{row->
        CardBlock{
            Label(row.domain,15f,700)
            Hint("등록 업무 "+row.registeredTasks+"개 · 공식 사이트 경로 "+row.officialRoutes+"개 · 이 사업장 업무 "+row.ownCases+"건")
            Hint("가져온 표 "+row.dataTables+"개 · "+row.dataRows+"행")
            Hint(row.latestImport?.let{"최근 가져오기: "+Instant.ofEpochMilli(it).atZone(ZoneId.of("Asia/Seoul")).toLocalDate()}?:"아직 가져온 자료 없음")
            if(row.registeredTasks>0)Secondary("이 분야 업무 보기"){openDomain(row.domain)}
            val templates=BizBusinessOverview.templates(profile,row.domain)
            if(templates.isNotEmpty())Secondary(if(detail==row.domain)"표준 자료 확인 닫기" else "표준 자료 확인 ("+templates.size+"종)"){detail=if(detail==row.domain)"" else row.domain}
            if(detail==row.domain){
                Hint("사업장에 실제 적용되는 양식만 준비하십시오. 필수 칸 입력 여부이며 값의 진위·법정 충족을 확인하지 않습니다. 원본과 열 연결이 끝난 표 또는 정확히 같은 표준 열을 가진 자료만 집계합니다.")
                templates.forEach{t->
                    Label(t.name,13f,600)
                    Hint(if(t.tables==0)"현재 양식 일치 자료 없음" else "유효한 표 "+t.tables+"개 / 필수 칸 입력 "+t.completeRows+"행 / 빈 필수 칸 "+t.incompleteRows+"행")
                    if(t.staleTables>0)Hint("원본 재확인 필요 "+t.staleTables+"개")
                }
                Secondary("표준 자료 가져오기·직접 작성"){openData()}
            }
        }
    }
}
