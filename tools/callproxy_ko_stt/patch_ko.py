import pathlib,re,sys,json
root=pathlib.Path(sys.argv[1])
def replace_method(p, signature, body):
    s=p.read_text()
    pattern=r'(?ms)^(\.method[^\n]* '+re.escape(signature)+r')\n.*?^\.end method'
    s,n=re.subn(pattern,lambda m:m.group(1)+'\n'+body+'\n.end method',s)
    assert n==1,(p,signature,n)
    p.write_text(s)
# Keep recognized Korean text intact. Disable only the Chinese phonetic rewrite,
# and its static/dynamic lexicon loading. All audio and endpoint handling stays original.
replace_method(root/'R/n.smali','e(Ljava/lang/String;Ljava/lang/String;)LR/l;', '''    .registers 4
    invoke-static {}, Ljava/util/Collections;->emptyList()Ljava/util/List;
    move-result-object v0
    new-instance v1, LR/l;
    invoke-direct {v1, p0, v0, v0}, LR/l;-><init>(Ljava/lang/String;Ljava/util/List;Ljava/util/List;)V
    return-object v1''')
replace_method(root/'R/n.smali','c(Landroid/content/Context;Lb0/r;)J','    .registers 5\n    const-wide/16 v0, 0x0\n    return-wide v0')
replace_method(root/'R/i.smali','a(Landroid/content/Context;Lb0/r;)J','    .registers 4\n    const-wide/16 v0, 0x0\n    return-wide v0')
replace_method(root/'b0/q.smali','d(Ljava/lang/String;)Ljava/lang/String;','    .registers 3\n    const-string v0, ""\n    return-object v0')
# Android offline Korean voice: preserve the existing actual-installed / offline checks.
p=root/'e0/l.smali';s=p.read_text()
for old,new in [('chi','ko'),('chn','kor'),('zh','ko'),('zho','kor')]:
    assert '"'+old+'"' in s,old
    s=s.replace('"'+old+'"','"'+new+'"')
p.write_text(s)
p=root/'e0/k.smali';s=p.read_text();assert '"CN"' in s;s=s.replace('"CN"','"KR"');p.write_text(s)
p=root/'e0/j.smali';s=p.read_text();assert '->SIMPLIFIED_CHINESE:' in s and '"zh"' in s
s=s.replace('->SIMPLIFIED_CHINESE:','->KOREAN:').replace('"zh"','"ko"')
p.write_text(s)
# Translate the diagnostics of the voice adapter, not arbitrary engine grammar.
for p in [root/'e0/l.smali',root/'e0/j.smali',root/'com/callproxy/demo/agent/ui/AgentActivity.smali']:
    s=p.read_text()
    def translate(m):
        try:t=json.loads(m.group())
        except Exception:return m.group()
        if 'TTS' not in t and 'voice' not in t and '음성' not in t and '播报' not in t:return m.group()
        new=t.replace('중국어','한국어').replace('中文','한국어').replace('→zh:','→ko:').replace('ms zh=','ms ko=')
        return json.dumps(new,ensure_ascii=True) if new!=t else m.group()
    s=re.sub(r'"(?:[^"\\]|\\.)*"',translate,s);p.write_text(s)
print('KOREAN_ASR_NO_PINYIN_AND_KOREAN_OFFLINE_TTS_PATCHED')
