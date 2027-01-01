package com.hitel.ssai.biz
import org.junit.Assert.*
import org.junit.Test

class BizDossierTest{
    @Test fun digestDeterministicAndSensitive(){
        val a=BizDossierData(mapOf("b" to "2","a" to "1"),mapOf("e" to "f".repeat(64)))
        val b=a.copy(fields=mapOf("a" to "1","b" to "2"))
        assertEquals(BizDossier.digest(a),BizDossier.digest(b))
        assertNotEquals(BizDossier.digest(a),BizDossier.digest(a.copy(fields=mapOf("a" to "3","b" to "2"))))
        assertNotEquals(BizDossier.digest(a),BizDossier.digest(a.copy(evidence=mapOf("e" to "0".repeat(64)))))
    }
}
