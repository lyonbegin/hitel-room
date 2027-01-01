package com.hitel.ssai.biz

import com.google.gson.GsonBuilder
import java.time.LocalDate
import java.security.MessageDigest

internal data class VatLedgerSummary(
    val period:String,val sourceSha256:String,val count:Int,val salesCount:Int,val purchaseCount:Int,
    val salesNet:Long,val purchaseNet:Long,val salesVat:Long,val purchaseVat:Long,val deductibleVat:Long
)
internal object BizVatLedger{
    const val header="id\tdate\ttype\tnet\tvat\tdeductible_vat"
    private fun amount(s:String):Long{
        require(s.matches(Regex("[0-9]{1,13}"))){"금액은 원 단위 0 이상 정수만 허용됩니다."}
        return s.toLong().also{require(it<=1000000000000L){"개별 금액 범위 초과"}}
    }
    fun summarize(period:String,raw:String):VatLedgerSummary{
        require(period.matches(Regex("20[0-9]{2}-H[12]"))){"과세기간 YYYY-H1/H2 확인"}
        require(raw.length in 1..200000){"자료 크기 확인"}
        val year=period.take(4).toInt();val first=if(period.endsWith("H1"))1 else 7
        val lines=raw.removePrefix("\uFEFF").lineSequence().filter{it.isNotBlank()}.toList()
        require(lines.firstOrNull()==header&&lines.size in 2..2001){"TSV 열 순서 또는 1~2000행 제한 확인"}
        val ids=mutableSetOf<String>()
        var sc=0;var pc=0;var sn=0L;var pn=0L;var sv=0L;var pv=0L;var dv=0L
        lines.drop(1).forEach{line->
            val f=line.split('\t').map{it.trim()}
            require(f.size==6&&f[0].matches(Regex("[A-Za-z0-9_-]{1,64}"))&&ids.add(f[0])){"열 개수 또는 거래 ID 중복/형식 오류"}
            val date=runCatching{LocalDate.parse(f[1])}.getOrElse{throw IllegalArgumentException("거래일 형식 오류")};require(date.year==year&&date.monthValue in first..first+5){"과세기간 밖 거래가 있습니다."}
            val net=amount(f[3]);val vat=amount(f[4]);val eligible=amount(f[5]);require(net>0&&vat>0&&eligible<=vat){"일반 과세 양수 거래와 공제액 범위를 확인하십시오."}
            when(f[2]){
                "매출"->{require(eligible==0L){"매출의 공제 매입세액은 0이어야 합니다."};sc++;sn+=net;sv+=vat}
                "매입"->{pc++;pn+=net;pv+=vat;dv+=eligible}
                else->throw IllegalArgumentException("매출/매입 구분 오류")
            }
        }
        require(listOf(sn,pn,sv,pv,dv).all{it<=1000000000000L}){"합계 금액 허용 범위 초과"}
        val sha=MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it.toInt() and 255)}
        return VatLedgerSummary(period,sha,sc+pc,sc,pc,sn,pn,sv,pv,dv)
    }
    fun apply(s:VatLedgerSummary)=BizVatData(s.period,s.salesVat.toString(),s.purchaseVat.toString(),s.deductibleVat.toString(),true,s)
    fun checked(d:BizVatData):VatLedgerSummary{
        val s=d.ledger?:throw IllegalArgumentException("장부 집계 자료가 없습니다.")
        require(d.confirmed&&d.period==s.period&&d.salesVat==s.salesVat.toString()&&d.totalPurchaseVat==s.purchaseVat.toString()&&d.eligiblePurchaseVat==s.deductibleVat.toString())
        require(s.count in 1..2000&&s.count==s.salesCount+s.purchaseCount&&s.salesCount>=0&&s.purchaseCount>=0&&s.sourceSha256.matches(Regex("[0-9a-f]{64}")))
        require(listOf(s.salesNet,s.purchaseNet,s.salesVat,s.purchaseVat,s.deductibleVat).all{it in 0..1000000000000L}&&s.deductibleVat<=s.purchaseVat)
        return s
    }
    fun draft(d:BizVatData):Map<String,Any>{
        val s=checked(d)
        return mapOf("schema" to "ssai.internal.vat.return-prep.v1","purpose" to "일반과세 국내 양수 거래 신고 입력 검토자료",
            "source_sha256" to s.sourceSha256,"rows" to s.count,"sales_count" to s.salesCount,"purchase_count" to s.purchaseCount,
            "sales_net_recorded" to s.salesNet,"purchase_net_recorded" to s.purchaseNet,
            "aggregate" to BizVat.compute(d),"official_electronic_return" to false,"submitted" to false,
            "unverified" to listOf("과세표준 및 세액의 법적 적정성","영세율·면세·과세 제외 및 가감 수정 거래","세금계산서·카드·현금영수증 유형별 합계","공제 적격 증빙 및 기타 공제·가산세·예정납부","공식 서식과 최종 신고세액"))
    }
    fun json(d:BizVatData)=GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(draft(d))
}
