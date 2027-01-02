package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizDatasetMappingTest{
    private val t=BizDatasetMapping.templates.first{it.id=="contracts"}
    private val d=BizDataset(id="raw",name="계약자료",category="법무",columns=listOf("계약명","계약종료일","계좌"),rows=listOf(listOf("계약","2027-01-31","제외값")),origin="사용자 파일")
    @Test fun mappingPreservesOriginalAndOnlySelectedFields(){
        val selected=BizDatasetMapping.suggest(d,t)
        assertEquals("계약명",selected["문서 종류"])
        assertEquals("계약종료일",selected["만료일"])
        val mapped=BizDatasetMapping.create(d,t,selected,true)
        assertEquals("2027-01-31",mapped.rows.single()[mapped.columns.indexOf("만료일")])
        assertFalse(mapped.rows.single().contains("제외값"))
        assertTrue(BizDatasetMapping.valid(mapped,listOf(d,mapped)))
        assertFalse(BizDatasetMapping.valid(mapped,listOf(mapped)))
        assertFalse(BizDatasetMapping.valid(mapped,listOf(d.copy(rows=listOf(listOf("계약","2027-02-28","제외값"))),mapped)))
        assertFalse(BizDatasetMapping.valid(mapped.copy(rows=listOf(listOf("변조"))),listOf(d,mapped)))
    }
    @Test fun ambiguityAndWrongScopeAreNotGuessed(){
        val ambiguous=d.copy(columns=listOf("계약명","계약종류","계약종료일"),rows=listOf(listOf("계약","다른값","2027-01-31")))
        assertFalse(BizDatasetMapping.suggest(ambiguous,t).containsKey("문서 종류"))
        assertTrue(runCatching{BizDatasetMapping.create(ambiguous,t,BizDatasetMapping.suggest(ambiguous,t),true)}.isFailure)
        assertTrue(runCatching{BizDatasetMapping.create(d,t,BizDatasetMapping.suggest(d,t),false)}.isFailure)
        assertTrue(runCatching{BizOperations.validate(BizBusinessOps(datasets=listOf(BizDatasetMapping.create(d,t,BizDatasetMapping.suggest(d,t),true))))}.isFailure)
    }
}
