import pathlib,re,sys,json
root=pathlib.Path(sys.argv[1])
def edit(rel,old,new):
    p=root/rel;s=p.read_text()
    assert s.count(old)==1,(rel,old,s.count(old))
    p.write_text(s.replace(old,new,1))
    print('PATCH',rel,flush=True)
a='com/callproxy/demo/agent/ui/AgentActivity.smali'
edit(a,'    invoke-static {p0}, Lcom/hitel/callproxy/ExternalModels;->attach(Landroid/app/Activity;)V',
    '    invoke-static {p0}, Lcom/hitel/callproxy/ExternalModels;->attach(Landroid/app/Activity;)V\n\n    invoke-static {p0}, Lcom/hitel/callproxy/OutgoingAi;->attach(Landroid/app/Activity;)V')
svc='com/callproxy/demo/service/CallProxyInCallService.smali'
edit(svc,'    invoke-virtual {p1, v3}, Landroid/telecom/Call;->registerCallback(Landroid/telecom/Call$Callback;)V',
    '    invoke-virtual {p1, v3}, Landroid/telecom/Call;->registerCallback(Landroid/telecom/Call$Callback;)V\n\n    invoke-static {v0, p1, p0}, Lcom/hitel/callproxy/OutgoingAi;->onAdded(Ljava/lang/String;Landroid/telecom/Call;Landroid/telecom/InCallService;)V')
p=root/svc;s=p.read_text()
m=re.search(r'(?ms)^\.method[^\n]* onCallRemoved\([^\n]*\n.*?^\.end method',s);assert m
t=m[0];old='    move-result-object p0\n';assert old in t
s=s[:m.start()]+t.replace(old,old+'\n    invoke-static {p0}, Lcom/hitel/callproxy/OutgoingAi;->onRemoved(Ljava/lang/String;)V\n',1)+s[m.end():];p.write_text(s)
p=root/'d0/g.smali';s=p.read_text()
m=re.search(r'(?ms)^\.method[^\n]* s\(J\)V\n.*?^\.end method',s);assert m
t=m[0]
anchor='    :cond_5e8\n    sget-object v0, Ld0/g;->o:Ljava/lang/String;'
assert t.count(anchor)==1
t=t.replace(anchor,'''    :cond_5e8
    sget-object v0, Ld0/g;->o:Ljava/lang/String;
    if-nez v0, :hitel_skip_outgoing_adopt
    sget-object v0, Ld0/g;->p:Ljava/lang/String;
    if-nez v0, :hitel_skip_outgoing_adopt
    sget-object v0, Lg0/e;->b:Ljava/util/concurrent/ConcurrentHashMap;
    sget-object v5, Ld0/g;->w:Ljava/util/concurrent/ConcurrentHashMap$KeySetView;
    sget-object v6, Ld0/g;->v:Ljava/util/concurrent/ConcurrentHashMap$KeySetView;
    invoke-static {v0, v5, v6}, Lcom/hitel/callproxy/OutgoingAi;->adopt(Ljava/util/Map;Ljava/util/Set;Ljava/util/Set;)V

    :hitel_skip_outgoing_adopt
    sget-object v0, Ld0/g;->o:Ljava/lang/String;''')
old='    iget v5, v5, Lg0/b;->d:I\n\n    if-nez v5, :cond_5fb'
assert t.count(old)==1
t=t.replace(old,'''    iget v5, v5, Lg0/b;->d:I
    check-cast v6, Ljava/lang/String;
    invoke-static {v6, v5}, Lcom/hitel/callproxy/OutgoingAi;->allowsDirection(Ljava/lang/String;I)Z
    move-result v5
    if-eqz v5, :cond_5fb''')
p.write_text(s[:m.start()]+t+s[m.end():])
print('PATCH d0/g.smali ACTIVE selection only; ringing policy unchanged')
# Report capture failure independently of phone state.
p=root/'d0/g.smali';s=p.read_text()
m=re.search(r'(?ms)^\.method[^\n]* b\(JLjava/lang/String;Ljava/lang/String;\)V\n.*?^\.end method',s);assert m
t=m[0]
anchor='    if-nez v4, :cond_35e\n'
assert t.count(anchor)==1
t=t.replace(anchor,anchor+'''
    invoke-virtual {v2}, Ld0/c;->b()Ljava/lang/String;
    move-result-object v0
    invoke-static {v0}, Lcom/hitel/callproxy/OutgoingAi;->onEngineCaptureFailed(Ljava/lang/String;)V
''',1)
p.write_text(s[:m.start()]+t+s[m.end():])
print('PATCH d0/g.smali outgoing UI capture-failure event; original fallback unchanged')
def hook_literal(rel,match,method):
    p=root/rel;s=p.read_text();n=0
    def repl(m):
        nonlocal n
        try:value=json.loads(m[2])
        except json.JSONDecodeError:return m[0]
        if not match(value):return m[0]
        n+=1;reg=m[1]
        return m[0]+'\n\n    invoke-static/range {'+reg+' .. '+reg+'}, Lcom/hitel/callproxy/OutgoingAi;->'+method+'(Ljava/lang/String;)Ljava/lang/String;\n    move-result-object '+reg
    s=re.sub(r'(?m)^    const-string(?:/jumbo)? (\w+), ("(?:[^"\\]|\\.)*")$',repl,s)
    assert n==1,(rel,method,n)
    p.write_text(s)
    print('PATCH',rel,method)
hook_literal('W/x0.smali',lambda t:t=='您好，我是机主的智能通话助手，请问找机主有什么事？','greeting')
hook_literal('a/a.smali',lambda t:t.startswith('<|im_start|>system\n你是通话观察器。'),'observerPrompt')
