package com.hitel.ssai.biz

import java.time.LocalDate
import java.time.YearMonth

internal data class BizLocalImportProof(val businessRef:String,val datasetRef:String,val datasetHash:String,val mode:String)
internal data class BizNumbersImportPreview(val data:BizLocalData,val included:Int,val excluded:Int,val summary:Map<String,Any>)
internal object BizNumbersIntake{
    private val expected=mapOf(
        "tax" to "tax-ledger","payroll" to "payroll","insurance" to "insurance-reconcile"
    )
    private val required=mapOf(
        "tax" to listOf("거래일","구분","공급가액","세액"),
        "payroll" to listOf("직원 ID","귀속월","기본급","수당","공제액"),
        "insurance" to listOf("직원 ID","고지년월","보험 종류","급여 근로자부담액","장부 사업주부담액","고지 근로자부담액","고지 사업주부담액")
    )
    fun eligible(task:BizTask,profile:BizBusiness?):List<BizDataset>{
        val mode=BizNumbers.mode(task)?:return emptyList()
        val datasets=profile?.ops?.datasets.orEmpty()
        val category=if(mode=="tax")"세무" else "노무"
        return datasets.filter{d->d.category==category&&required.getValue(mode).all{it in d.columns}&&
            (d.mapping==null||d.mapping.templateId==expected[mode])&&BizDatasetMapping.valid(d,datasets)}
    }
    private fun month(raw:String):YearMonth{
        val value=raw.trim()
        val canonical=if(value.matches(Regex("[0-9]{6}")))value.take(4)+"-"+value.takeLast(2) else value
        require(canonical.matches(Regex("[0-9]{4}-(0[1-9]|1[0-2])"))){"월은 YYYY-MM 또는 YYYYMM 형식이어야 합니다."}
        return YearMonth.parse(canonical)
    }
    private fun won(value:String):String{
        val v=value.trim()
        require(v.matches(Regex("[0-9]{1,13}"))||v.matches(Regex("[0-9]{1,3}(,[0-9]{3}){1,4}"))){"빈칸·음수·소수 또는 잘못된 금액 형식은 자동 보정하지 않습니다."}
        val n=v.replace(",","").toLong()
        require(n in 0L..1_000_000_000_000L){"금액 범위 초과"}
        return n.toString()
    }
    private fun id(profile:String,vararg parts:String)="r"+BizCollection.hash(listOf(profile)+parts.toList()).take(30)
    fun preview(task:BizTask,profile:BizBusiness,datasetId:String,period:String):BizNumbersImportPreview{
        val mode=BizNumbers.mode(task)?:error("지원하지 않는 업무")
        val selected=month(period)
        require(selected.toString()==period){"집계 대상 월은 YYYY-MM입니다."}
        val d=eligible(task,profile).singleOrNull{it.id==datasetId}?:error("현재 사업장에서 사용할 수 있는 표준 자료를 선택하십시오.")
        val columns=d.columns.withIndex().associate{it.value to it.index}
        fun cell(r:List<String>,key:String)=r[columns.getValue(key)].trim()
        var skipped=0
        val rows=d.rows.mapIndexedNotNull{i,r->
            try{
                if(mode=="tax"){
                    val date=cell(r,"거래일");require(BizCommon.validDate(date)){"거래일 형식 확인"}
                    if(YearMonth.from(LocalDate.parse(date))!=selected){skipped++;return@mapIndexedNotNull null}
                    val kind=cell(r,"구분");require(kind in listOf("매출","매입")){"매출·매입 구분 확인"}
                    listOf(id(profile.id,d.id,(i+1).toString()),date,kind,won(cell(r,"공급가액")),won(cell(r,"세액")))
                }else{
                    val rowPeriod=month(cell(r,if(mode=="payroll")"귀속월" else "고지년월"))
                    if(rowPeriod!=selected){skipped++;return@mapIndexedNotNull null}
                    val worker=cell(r,"직원 ID");require(worker.isNotBlank()&&worker.length<=120){"직원 내부 ID 확인"}
                    if(mode=="payroll"){
                        val base=won(cell(r,"기본급"));val allowance=won(cell(r,"수당"));val deduction=won(cell(r,"공제액"))
                        // Explicit 0 is required for genuinely absent allowances/deductions.
                        val recorded=r.getOrNull(columns["실지급액"]?:-1).orEmpty().trim()
                        if(recorded.isNotBlank())require(won(recorded).toLong()==base.toLong()+allowance.toLong()-deduction.toLong()){"실지급액이 기본급·수당·공제 산술 결과와 다릅니다."}
                        listOf(id(profile.id,worker),base,allowance,deduction)
                    }else{
                        val insurance=cell(r,"보험 종류")
                        listOf(id(profile.id,worker,insurance),insurance,won(cell(r,"급여 근로자부담액")),won(cell(r,"장부 사업주부담액")),won(cell(r,"고지 근로자부담액")),won(cell(r,"고지 사업주부담액")))
                    }
                }
            }catch(e:IllegalArgumentException){throw IllegalArgumentException("${i+1}행: "+(e.message?:"형식 확인"))}
        }
        require(rows.isNotEmpty()){"선택한 월에 자료가 없습니다."}
        val header=when(mode){"tax"->BizNumbers.taxHeader;"insurance"->BizNumbers.insuranceHeader;else->BizNumbers.payHeader}
        val proof=BizLocalImportProof(profile.id,d.id,BizCollection.hash(d),mode)
        val data=BizLocalData(period,header+"\n"+rows.joinToString("\n"){it.joinToString("\t")},importProof=proof)
        val summary=when(mode){
            "tax"->BizNumbers.tradeTotals(BizNumbers.trades(data))
            "insurance"->BizNumbers.insuranceTotals(BizNumbers.insurance(data))
            else->BizNumbers.payTotals(BizNumbers.payroll(data))
        }
        return BizNumbersImportPreview(data,rows.size,skipped,summary)
    }
    fun valid(task:BizTask,profile:BizBusiness?,data:BizLocalData):Boolean{
        val p=data.importProof?:return true
        if(profile==null||profile.id!=p.businessRef||BizNumbers.mode(task)!=p.mode)return false
        return runCatching{val current=preview(task,profile,p.datasetRef,data.period).data; current.importProof==p&&current.rows==data.rows}.getOrDefault(false)
    }
}
