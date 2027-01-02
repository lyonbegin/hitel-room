package com.hitel.ssai.biz

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hitel.ssai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable internal fun BizBusinessIdentityPanel(profile:BizBusiness,onSave:(BizBusinessOps)->Boolean,hasCases:Boolean=false){
    val ops=profile.ops?:BizBusinessOps()
    var x by remember(profile.id,ops.identity){mutableStateOf(ops.identity)}
    var notice by remember(profile.id){mutableStateOf("")}
    Section("사업자 상세정보 (기기 보관)")
    Hint("사업자등록증과 공식 자료의 내용을 입력하십시오. AI 기본정보 도구로 자동 전송되지 않습니다. 비밀번호나 인증서는 등록하지 마십시오.")
    Input("사업자등록번호",x.businessNumber,{x=x.copy(businessNumber=it.filter(Char::isDigit).take(10))})
    Input("법인등록번호",x.corporateNumber,{x=x.copy(corporateNumber=it.filter(Char::isDigit).take(13))})
    Input("대표자",x.representative,{x=x.copy(representative=it.take(200))})
    Input("사업장 주소",x.address,{x=x.copy(address=it.take(200))})
    Input("개업일",x.opened,{x=x.copy(opened=it.take(10))},placeholder="YYYY-MM-DD")
    Input("과세유형",x.taxType,{x=x.copy(taxType=it.take(80))})
    Input("보험 사업장관리번호",x.insuranceNumber,{x=x.copy(insuranceNumber=it.take(60))})
    Hint("등록상호·업태·종목은 공식 등록 자료에 표시된 값입니다. 사업장 별칭과 실제 영업 유형은 별도로 관리합니다. 업종코드는 자료에 명시된 경우만 입력하십시오.")
    BizProfileSources.registrationFields.forEach{f->Input(f,BizProfileSources.field(x,f),{x=BizProfileSources.replace(x,f,it.take(200))})}
    Primary("상세정보 저장"){runCatching{check(onSave(BizProfileSources.manual(ops,x,hasCases)))}.onSuccess{notice="기기에 저장했습니다."}.onFailure{notice=it.message?:"저장 실패"}}
    if(notice.isNotBlank())Hint(notice)
}

@Composable internal fun BizBusinessDataPanel(profile:BizBusiness,onSave:(BizBusinessOps)->Boolean,source:String?=null,initialCategory:String="세무",initialTemplate:String=""){
    val ops=profile.ops?:BizBusinessOps()
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    var cat by remember(profile.id,source,initialCategory){mutableStateOf(initialCategory.takeIf{it in BizOperations.categories}?:"세무")}
    var notice by remember(profile.id){mutableStateOf("")}
    var busy by remember(profile.id){mutableStateOf(false)}
    var pending by remember(profile.id){mutableStateOf<BizDataset?>(null)}
    var viewed by remember(profile.id){mutableStateOf("")}
    var index by remember(profile.id,viewed){mutableIntStateOf(0)}
    var templateId by remember(profile.id,cat,initialTemplate){mutableStateOf(initialTemplate.takeIf{id->BizDatasetMapping.templates.any{it.id==id&&it.category==cat}}.orEmpty())}
    val template=BizDatasetMapping.templates.firstOrNull{it.id==templateId&&it.category==cat}
    val inputColumns=template?.fields?.map{it.name}?:BizOperations.columns.getValue(cat)
    var manual by remember(profile.id,cat,templateId){mutableStateOf(false)}
    var name by remember(profile.id,cat,templateId){mutableStateOf("")}
    var manualRow by remember(profile.id,cat,templateId){mutableStateOf(List(inputColumns.size){""})}
    var manualRows by remember(profile.id,cat,templateId){mutableStateOf(emptyList<List<String>>())}
    var delete by remember(profile.id){mutableStateOf<BizDataset?>(null)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){busy=true;val category=cat
            scope.launch{
                try{pending=withContext(Dispatchers.IO){
                    val n=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{c->if(c.moveToFirst())c.getString(0) else null}.orEmpty()
                    val bytes=context.contentResolver.openInputStream(uri)?.use(BizSpreadsheet::read)?:error("파일 열기 실패")
                    BizSpreadsheet.parse(bytes,n.ifBlank{"자료.csv"},category).let{if(source!=null)it.copy(origin=source) else it}
                };notice="미리보기를 확인한 후 저장하십시오."}
                catch(e:kotlinx.coroutines.CancellationException){throw e}
                catch(e:Exception){notice=e.message?.take(200)?:"자료를 읽을 수 없습니다."}finally{busy=false}
            }
        }
    }
    val download=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
        if(uri!=null)runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(BizSpreadsheet.csv(inputColumns))}?:error("출력 실패")}.onSuccess{notice="엑셀에서 열 수 있는 CSV 양식을 저장했습니다."}.onFailure{notice="양식 저장 실패"}
    }
    Section("사업장 자료함")
    Hint("XLSX(1개 시트, 수식 제외), CSV, TSV를 가져오거나 직접 입력합니다. 첫 행은 열 제목입니다. 날짜·금액 형식을 검토하십시오. PDF 등은 업무별 증빙 첨부 기능에서 보관합니다.")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){BizOperations.categories.forEach{c->Pill(c,cat==c){if(!busy&&pending==null&&!manual)cat=c}}}
    Hint("입력·다운로드 양식 선택")
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        Pill("기본",templateId.isBlank()){if(!busy&&pending==null&&!manual)templateId=""}
        BizDatasetMapping.templates.filter{it.category==cat}.forEach{t->Pill(t.name,templateId==t.id){if(!busy&&pending==null&&!manual)templateId=t.id}}
    }
    Secondary("엑셀·CSV 가져오기",!busy&&pending==null){picker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet","text/*","application/octet-stream"))}
    Secondary("표준 CSV 양식",!busy){download.launch(cat+"_양식.csv")}
    Secondary(if(manual)"직접 입력 닫기" else "직접 자료 입력",!busy&&pending==null){manual=!manual}
    if(manual){
        Input("자료명",name,{name=it.take(160)},placeholder="예: 이번 달 직원명부")
        inputColumns.forEachIndexed{i,c->Input(c,manualRow[i],{v->manualRow=manualRow.toMutableList().also{it[i]=v.take(2000)}})}
        Secondary("행 추가 ("+manualRows.size+")",manualRow.any{it.isNotBlank()}&&manualRows.size<500){manualRows=manualRows+listOf(manualRow);manualRow=List(manualRow.size){""}}
        if(manualRows.isNotEmpty())Secondary("마지막 행 취소"){manualRows=manualRows.dropLast(1)}
        Primary("입력자료 검토",name.isNotBlank()&&(manualRows.isNotEmpty()||manualRow.any{it.isNotBlank()})){
            val data=BizDataset(name=name,category=cat,columns=inputColumns,rows=manualRows+(if(manualRow.any{it.isNotBlank()})listOf(manualRow) else emptyList()),origin=source?:"직접 입력")
            runCatching{BizOperations.validateDataset(data);pending=data;manual=false}.onFailure{notice=it.message?:"입력 확인 필요"}
        }
    }
    pending?.let{p->
        CardBlock{
            Label(p.name,16f,700);Hint(p.columns.size.toString()+"개 열 · "+p.rows.size+"행 · "+p.origin)
            p.columns.forEachIndexed{i,c->Input("열 "+(i+1),c,{v->pending=p.copy(columns=p.columns.toMutableList().also{it[i]=v.take(120)})})}
            p.rows.take(3).forEachIndexed{i,r->Hint((i+1).toString()+"행: "+r.joinToString(" | "){it.take(100)})}
            if(p.rows.size>3)Hint("나머지 행은 저장 후 열람할 수 있습니다.")
            Primary("검토한 자료 기기 저장",!busy){runCatching{BizOperations.validateDataset(p);check(onSave(ops.copy(datasets=ops.datasets+p)))}.onSuccess{pending=null;manualRows=emptyList();manualRow=List(manualRow.size){""};name="";viewed=p.id;notice="자료를 기기에 암호화하여 저장했습니다."}.onFailure{notice=it.message?:"저장 실패"}}
            Secondary("가져오기 취소"){pending=null}
        }
    }
    ops.datasets.filter{it.category==cat&&(source==null||it.origin==source)}.forEach{d->
        CardBlock{
            RowItem(d.name,d.rows.size.toString()+"행 · "+d.columns.size+"열 · "+d.origin){viewed=if(viewed==d.id)"" else d.id}
            if(viewed==d.id){
                d.documentOrigin?.let{Hint("문서 출처: "+it.label+" / SHA-256 "+it.sha256)}
                val row=d.rows.getOrNull(index)
                if(row!=null){Label((index+1).toString()+" / "+d.rows.size+"행",13f,600);d.columns.forEachIndexed{i,c->Hint(c+": "+row[i])}}
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Secondary("이전 행",index>0){index--};Secondary("다음 행",index+1<d.rows.size){index++}}
                key(d.id){BizDatasetMappingPanel(d,ops,onSave)}
            }
            val hasDerived=ops.datasets.any{it.mapping?.sourceId==d.id}
            if(hasDerived)Hint("연결된 표준 자료를 먼저 삭제해야 원본을 제거할 수 있습니다.")
            Secondary("자료 삭제",!hasDerived){delete=d}
        }
    }
    delete?.let{d->Confirm("사업장 자료 삭제","선택한 자료를 기기에서 삭제합니다.",{delete=null}){if(onSave(ops.copy(datasets=ops.datasets.filter{it.id!=d.id}))){delete=null;viewed="";notice="삭제했습니다."}}}
    if(notice.isNotBlank())Hint(notice)
}

@Composable internal fun BizCaseDataPanel(profile:BizBusiness?,task:BizTask,record:BizRecord,enabled:Boolean,save:(BizRecord)->Boolean){
    val list=BizCaseInputLinks.eligible(task,profile)
    if(list.isEmpty()&&record.inputLinks.orEmpty().isEmpty())return
    var chosen by remember(profile?.id,task.id){mutableStateOf("")}
    var row by remember(chosen){mutableIntStateOf(0)}
    var column by remember(chosen){mutableStateOf("")}
    val candidates=task.inputs.filterNot(BizCaseInputLinks::restricted)
    var field by remember(task.id){mutableStateOf(candidates.firstOrNull().orEmpty())}
    val data=list.firstOrNull{it.id==chosen}
    var confirm by remember(record.id,chosen,row,column,field){mutableStateOf(false)}
    var detach by remember(record.id){mutableStateOf("")}
    var notice by remember(record.id){mutableStateOf("")}
    Section("사업장 저장자료 불러오기")
    Hint("일반 업무 값만 연결합니다. 개인정보·계좌·인증정보 등으로 표시된 열은 제외합니다. 나머지 값도 민감정보인지 직접 확인하십시오.")
    record.inputLinks.orEmpty().forEach{(f,link)->
        val valid=BizCaseInputLinks.valid(record,task,profile,f)
        Hint(f+" · "+(if(valid)"연결 원본 현재 유효" else "원본 변경·삭제: 재확인 필요")+" / "+(link.row+1)+"행 "+link.column)
        Secondary("직접 확인 값으로 전환: "+f,enabled){detach=f}
    }
    if(detach.isNotBlank())Confirm("자료 출처 연결 해제","현재 값을 직접 확인하셨습니까? 원본 연결을 해제하면 자료 변경 추적을 하지 않습니다. 값을 직접 확인한 경우에만 선택하십시오.",{detach=""}){
        if(save(BizCaseInputLinks.detach(record,detach)))notice="직접 확인 입력으로 전환했습니다." else notice="저장 실패"
        detach=""
    }
    if(list.isEmpty())Hint("현재 유효한 자료가 없습니다. 사업장 자료함에서 원본을 확인하십시오.")
    Row(Modifier.horizontalScroll(rememberScrollState())){list.forEach{d->Pill(d.name,chosen==d.id){if(enabled)chosen=d.id}}}
    if(data!=null&&profile!=null){
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Secondary("이전 행",enabled&&row>0){row--};Hint((row+1).toString()+"/"+data.rows.size);Secondary("다음 행",enabled&&row+1<data.rows.size){row++}}
        Row(Modifier.horizontalScroll(rememberScrollState())){data.columns.filterNot(BizCaseInputLinks::restricted).forEach{c->Pill(c,column==c){if(enabled)column=c}}}
        Row(Modifier.horizontalScroll(rememberScrollState())){candidates.forEach{f->Pill(f,field==f){if(enabled)field=f}}}
        val value=if(BizCaseInputLinks.restricted(column))"" else BizProfileSources.cell(data,row,column)
        if(value.isNotBlank())Hint("선택값: "+value.take(200)+" → "+field)
        Primary("선택값 및 원본 업무에 연결",enabled&&value.isNotBlank()&&field in candidates){confirm=true}
        if(confirm)Confirm("업무 입력 확인","이 값과 원본 행·열을 업무에 연결합니다. 이후 민감정보가 아닌 값만 AI 요청 시 전송될 수 있습니다. 원본 변경 시 재확인해야 합니다.",{confirm=false}){
            runCatching{check(save(BizCaseInputLinks.bind(task,record,profile,data.id,row,column,field,true)))}
                .onSuccess{notice="원본과 업무 값을 연결했습니다."}.onFailure{notice=it.message?:"연결 실패"}
        }
    }
    if(notice.isNotBlank())Hint(notice)
}
