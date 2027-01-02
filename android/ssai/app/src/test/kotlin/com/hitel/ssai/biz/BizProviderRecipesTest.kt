package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizProviderRecipesTest{
    @Test fun recipesLinkKnownProvidersAndMatchingTemplates(){
        val providers=BizProviderAuth.guides.map{it.name}.toSet()
        assertEquals(45,BizProviderRecipes.all.size)
        assertEquals(45,BizProviderRecipes.all.map{it.id}.distinct().size)
        assertEquals(providers,BizProviderRecipes.all.map{it.provider}.toSet())
        for(r in BizProviderRecipes.all){
            assertTrue(r.provider in providers)
            assertTrue(BizReferences.safeUrl(r.entryUrl))
            assertTrue(r.guideUrl.isEmpty()||BizReferences.safeUrl(r.guideUrl))
            assertTrue(r.fields.isNotEmpty())
            if(r.templateId.isNotBlank())assertTrue(BizDatasetMapping.templates.any{it.id==r.templateId&&it.category==r.category})
        }
        assertTrue(BizProviderRecipes.forProvider("홈택스").any{it.templateId=="tax-audit-calendar"})
        assertEquals("msds-supplier",BizProviderRecipes.forProvider("안전보건공단 MSDS").single().templateId)
        assertEquals("mediation-calendar",BizProviderRecipes.forProvider(BizAdministrativePortal.mediationProvider).single().templateId)
        assertTrue(BizProviderRecipes.forProvider("정부24").any{it.templateId=="permit-procedure"})
        assertEquals("safety-provider",BizProviderRecipes.forProvider(BizSafetyPortal.provider).single().templateId)
        assertTrue(BizProviderRecipes.forProvider("건강보험 EDI").any{it.templateId=="health-check-plan"})
        assertTrue(BizProviderRecipes.forProvider("홈택스").any{it.templateId=="registration-identity"})
        assertTrue(BizProviderRecipes.forProvider("하이코리아").any{it.templateId=="immigration-calendar"})
        assertEquals("ads",BizProviderRecipes.forProvider("당근비즈니스").single().templateId)
        assertEquals("land-use",BizProviderRecipes.forProvider("토지이음").single().templateId)
        assertEquals("labor-dispute-calendar",BizProviderRecipes.forProvider("노동위원회").single().templateId)
        assertEquals("support-calendar",BizProviderRecipes.forProvider("K-Startup").single().templateId)
        assertTrue(BizProviderRecipes.forProvider("정부24").any{it.entryUrl.contains("12100000016")})
    }
}
