package com.hitel.ssai.biz

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** Exercise every declared tool binding without actual customer data or external execution. */
class BizWorkflowMatrixTest {
    private fun catalog():BizCatalog{
        val dir=listOf(File("src/main/assets/biz"),File("app/src/main/assets/biz")).first{it.isDirectory}
        val tasks=Gson().fromJson(File(dir,"catalog.json").readText(),Array<BizTask>::class.java).toList()
        val tools=JsonParser.parseString(File(dir,"tools.json").readText()).asJsonArray.map{it.asJsonObject}.associateBy{it.get("name").asString}
        return BizCatalog(tasks,tools)
    }
    private fun args(c:BizCatalog,name:String,t:BizTask,r:BizRecord)=JsonObject().apply{
        c.tools.getValue(name).getAsJsonObject("parameters").getAsJsonObject("properties").entrySet().forEach{(k,v)->
            when(v.asJsonObject.get("type").asString){
                "string"->addProperty(k,when(k){"case_ref"->r.id;"task_id"->t.id;"form_ref"->"internal_draft";"data_ref"->r.id;"rule_set_ref"->BizTools.researchRuleRef;else->"not_provided"})
                "integer","number"->addProperty(k,1)
                "array"->add(k,JsonArray())
                else->error("Unexpected schema type: "+k)
            }
        }
    }
    @Test fun everyBindingHandlesMissingInputAndRejectsForeignCaseWithoutExecuting(){
        val c=catalog();val errors=mutableListOf<String>();var calls=0
        c.tasks.forEach{t->
            val r=BizRecord("fixture-"+t.id,t.id,t.name)
            t.allowed_tools.forEach{n->
                calls++
                runCatching{
                    val a=args(c,n,t,r)
                    val result=BizTools.invoke(t,r,n,a,c)
                    check(result.get("status").asString.isNotBlank())
                    check(!result.get("live_execution").asBoolean)
                    check(result.get("case_ref").asString==r.id)
                    if(a.has("case_ref")){
                        a.addProperty("case_ref","foreign-case")
                        val refused=BizTools.invoke(t,r,n,a,c)
                        check(refused.get("status").asString=="blocked")
                        check(!refused.get("live_execution").asBoolean)
                    }
                }.onFailure{errors.add(t.id+":"+n+" / "+it.javaClass.simpleName+" "+it.message)}
            }
        }
        assertEquals(2477,calls)
        assertTrue(errors.joinToString("\n"),errors.isEmpty())
    }
    @Test fun internalDraftAndBusinessBoundaryForEveryRegisteredTask(){
        val c=catalog()
        c.tasks.forEach{t->
            val r=BizRecord("fixture-"+t.id,t.id,t.name,businessRef="a",values=t.inputs.associateWith{"테스트 확인값"})
            assertTrue(BizTools.missing(t,r).isEmpty())
            val draft=BizTools.draft(t,r)
            assertTrue(draft.contains(t.name))
            assertTrue(draft.contains("공식 서식/접수증 아님"))
            val other=c.tasks.first{it.id!=t.id}
            val bad=BizTools.invoke(other,r,other.allowed_tools.first(),JsonObject(),c)
            assertEquals("blocked",bad.get("status").asString)
        }
    }
}
