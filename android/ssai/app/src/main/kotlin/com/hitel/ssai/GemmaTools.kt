package com.hitel.ssai

import com.google.ai.edge.litertlm.OpenApiTool
import com.google.ai.edge.litertlm.ToolProvider
import com.google.ai.edge.litertlm.tool

/** Tool descriptions in the form the on-phone runtime hands to Gemma. SSAI carries the calls out itself. */
object GemmaTools {
    @JvmStatic fun of(descriptions:List<String>):List<ToolProvider> = descriptions.map{json->tool(object:OpenApiTool{
        override fun getToolDescriptionJsonString()=json
        override fun execute(paramsJsonString:String)="{}"
    })}
}
