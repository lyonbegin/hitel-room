import pathlib, re, sys
root=pathlib.Path(sys.argv[1])
p=root/'com/callproxy/demo/agent/ui/AgentActivity.smali'
s=p.read_text()
def patch_method(text,name,fn):
    pat=re.compile(r'(?ms)^\.method[^\n]*\s'+re.escape(name)+r'\([^\n]*\n.*?^\.end method')
    hits=list(pat.finditer(text))
    assert len(hits)==1,(name,len(hits))
    m=hits[0];new=fn(m.group())
    assert new!=m.group(),name
    return text[:m.start()]+new+text[m.end():]
def after_registers(t,code):
    return re.sub(r'(?m)^    \.registers \d+\n',lambda m:m.group()+code,t,count=1)
s=patch_method(s,'onCreate',lambda t:t.replace('    invoke-direct {p0}, Lcom/callproxy/demo/agent/ui/AgentActivity;->bindHome()V\n','    invoke-direct {p0}, Lcom/callproxy/demo/agent/ui/AgentActivity;->bindHome()V\n\n    invoke-static {p0}, Lcom/hitel/callproxy/ExternalModels;->attach(Landroid/app/Activity;)V\n',1))
s=patch_method(s,'onActivityResult',lambda t:after_registers(t,'''
    invoke-static {p0, p1, p2, p3}, Lcom/hitel/callproxy/ExternalModels;->onResult(Landroid/app/Activity;IILandroid/content/Intent;)Z
    move-result v0
    if-eqz v0, :hitel_original_activity_result
    return-void

    :hitel_original_activity_result
'''))
s=patch_method(s,'loadModels',lambda t:after_registers(t,'''
    invoke-static {p0}, Lcom/hitel/callproxy/ExternalModels;->ready(Landroid/content/Context;)Z
    move-result v0
    if-nez v0, :hitel_models_available
    return-void

    :hitel_models_available
'''))
assert s.count('Lcom/hitel/callproxy/ExternalModels;->')==3
p.write_text(s)
print("PATCHED_ONLY_AGENT_ACTIVITY",p)
