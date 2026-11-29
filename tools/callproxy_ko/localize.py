import pathlib, re, json, collections, sys
from xml.etree import ElementTree as ET
root=pathlib.Path(sys.argv[1])
out=pathlib.Path(sys.argv[2]); out.mkdir(parents=True,exist_ok=True)
base=pathlib.Path(__file__).parent
han=re.compile(r'[\u3400-\u4dbf\u4e00-\u9fff\uf900-\ufaff]')
resources=dict(line.split('\t',1) for line in (base/'resources-ko.tsv').read_text().splitlines() if '\t' in line)
dex=json.loads((base/'dex-ui-ko.json').read_text())
long={
'‖为什么需要演示模式‖':"""‖데모 모드가 필요한 이유‖
통화 녹음 수집은 VOICE_CALL / VOICE_DOWNLINK 음원을 사용하며 CAPTURE_AUDIO_OUTPUT 권한으로 보호됩니다. 이 권한의 보호 수준은 signature|privileged|role입니다. 시스템과 같은 서명을 사용하거나 priv-app에 사전 설치되어 privapp-permissions 허용 목록에 등록된 앱에만 부여됩니다. 일반 앱은 매니페스트에 선언하더라도 권한을 받지 못하며 실제 수신 전화에서 모든 바이트가 0으로 읽힙니다.

‖자동 응대 방식‖
수신 전화를 받은 후 VOICE_CALL → VOICE_DOWNLINK 순서로 읽기를 시도합니다. 0이 아닌 데이터가 있으면 그 음원을 사용하고 기기 마이크를 음소거하며 스피커폰을 켜지 않습니다. 두 음원 모두 0이면 통화를 사용자에게 돌려주며 안내 음성을 재생하지 않고 미응대 기록을 남깁니다. 각 시도의 결과는 CallAudioCapture 로그에 남습니다.

‖전체 자동 응대 기능 활성화 조건‖
평가용 기기 이미지의 priv-app에 앱을 사전 설치하고 privapp-permissions 허용 목록에서 CAPTURE_AUDIO_OUTPUT 권한을 승인하는 경우 사용할 수 있습니다. 패키지별 권한이므로 감사 및 철회가 가능하며 서명 키를 제공할 필요는 없습니다. 앱을 추가 수정하지 않아도 권한이 부여되면 첫 음원에서 데이터를 읽을 수 있습니다.

‖데모 모드 작동 방식‖
전화망을 사용하지 않습니다. 휴대전화에 말을 하면 도우미가 스피커로 응답합니다. 모델, 응대 문구, 상태 머신, 기록 저장은 실제 수신 전화와 동일하며 음성 입력 경로만 다릅니다.""",
'‖演示模式‖':"""‖데모 모드‖
휴대전화 마이크로 녹음한 사용자 음성과 TTS로 합성한 도우미 음성을 발생 순서대로 결합합니다. 도우미 음성은 이미 기기에서 생성된 디지털 신호이므로 마이크로 다시 녹음하지 않습니다.

‖실제 자동 응대‖
발신자 음성은 해당 통화 녹음에서 가져오며 도우미 음성은 TTS 합성 음원을 사용합니다.

‖도우미 음성을 마이크로 녹음하지 않는 이유‖
자동 응대는 반이중 방식입니다. 도우미가 말하는 동안 마이크 프레임은 인식하지 않습니다. 그렇지 않으면 스피커에서 나온 음성이 다시 입력되어 도우미가 자기 음성에 응답할 수 있습니다. 이는 듣기에만 적용되고 기록에는 TTS 음원이 사용됩니다.""",
'下面这些还没开通':"다음 권한이 아직 허용되지 않아 해당 기능을 사용할 수 없습니다.\n\n%1$s\n\n다른 기능에는 영향이 없습니다.",
'让繁忙的生活轻松些':"바쁜 일상을 조금 더 편하게\n택배 · 음식 배달 · 호출 차량 · 중개 · 보험\n기록할 내용은 기록하고 결정할 사항은 사용자에게 전달합니다.",
'通话状态\n%1$s':"통화 상태\n%1$s",
'通话状态\n当前无通话':"통화 상태\n현재 통화 없음",
'采集状态\n正在录音: %1$s\n采集模式: %2$s\n已采集字节数: %3$d\n错误: %4$s':"수집 상태\n녹음 중: %1$s\n수집 모드: %2$s\n수집한 바이트: %3$d\n오류: %4$s",
'采集状态\n正在录音: %1$s\n采集模式: %2$s\n已采集字节数: %3$d':"수집 상태\n녹음 중: %1$s\n수집 모드: %2$s\n수집한 바이트: %3$d",
}
def res_translate(v):
    raw=v.strip()
    quoted=raw.startswith('"') and raw.endswith('"')
    key=raw[1:-1] if quoted else raw
    key=key.replace('\\n','\n')
    t=resources.get(key)
    if t is None:
        for k,u in sorted(long.items(),key=lambda i:-len(i[0])):
            if key==k or (k.startswith('‖') or k.startswith('下面') or k.startswith('让')) and key.startswith(k):
                t=u;break
    if t is None:return None
    # Keep Android formatting placeholders and resource quoting.
    assert sorted(re.findall(r'%\d+\$[a-zA-Z]',key))==sorted(re.findall(r'%\d+\$[a-zA-Z]',t)), (key,t)
    t=t.replace('\n','\\n')
    return ('"'+t+'"') if quoted else t
changes=[];residual=[]
for p in (root/'res').rglob('*.xml'):
    rel=str(p.relative_to(root))
    # Japanese localizations are not Chinese; retain their locale.
    folder=p.parent.name
    if folder.startswith('values-ja'): continue
    # Only XML text and attribute values, not names or resource references.
    tree=ET.parse(p); changed=False
    for n in tree.iter():
        for field,val in [('text',n.text),('tail',n.tail),*list(n.attrib.items())]:
            if val is None or not han.search(val): continue
            # Other languages may contain shared Han characters (e.g. Korean historical text).
            if folder.startswith('values-') and not folder.startswith(('values-zh','values-b+zh')): continue
            t=res_translate(val)
            if t is None:
                residual.append([rel,field,val]);continue
            if field=='text': n.text=t
            elif field=='tail': n.tail=t
            else:n.attrib[field]=t
            changed=True;changes.append([rel,val,t])
    if changed: tree.write(p,encoding='utf-8',xml_declaration=True)
(out/'resource-changes.json').write_text(json.dumps(changes,ensure_ascii=False,indent=2))
(out/'resource-unmapped.json').write_text(json.dumps(residual,ensure_ascii=False,indent=2))
print('RESOURCE_TRANSLATED',len(changes),'UNMAPPED',len(residual))
for r in residual: print('RESOURCE_UNMAPPED',json.dumps(r,ensure_ascii=False))
if residual: raise SystemExit('Refuse to build with untranslated default or zh UI resources')
lit=re.compile(r'(^\s*const-string(?:/jumbo)?\s+\w+,\s*)("(?:[^"\\]|\\.)*")',re.M)
changes=[];residual=[];preserved=[]
def scope(path):
    return path.startswith(('com/callproxy/demo/agent/ui/','com/callproxy/demo/agent/telephony/','com/callproxy/demo/service/','a0/','c0/','e0/','d0/','T/')) or path in ('androidx/emoji2/text/s.smali','a/a.smali','W/W.smali')
for directory in root.glob('smali*'):
    for p in directory.rglob('*.smali'):
        path=str(p.relative_to(directory));s=p.read_text()
        def repl(m):
            try:v=json.loads(m[2])
            except Exception:return m[0]
            if not han.search(v):return m[0]
            # Explicit display-only allowlist; preserve model prompts, regex and speech templates.
            t=dex.get(v) if scope(path) else None
            if t is None and path.startswith(('com/callproxy/demo/agent/ui/','a0/','c0/')):t=resources.get(v)
            if t is None:
                (residual if scope(path) else preserved).append([path,v]);return m[0]
            changes.append([path,v,t])
            return m[1]+json.dumps(t,ensure_ascii=True)
        updated=lit.sub(repl,s)
        if updated!=s:p.write_text(updated)
(out/'dex-changes.json').write_text(json.dumps(changes,ensure_ascii=False,indent=2))
(out/'dex-unmapped-ui-candidates.json').write_text(json.dumps(residual,ensure_ascii=False,indent=2))
(out/'dex-preserved-engine.json').write_text(json.dumps(preserved,ensure_ascii=False,indent=2))
print('DEX_TRANSLATED',len(changes),'UI_SCOPE_UNMAPPED',len(residual),'ENGINE_PRESERVED',len(preserved))
for p,v in residual:
    if p.startswith('com/callproxy/demo/agent/ui/'):print('MAIN_UI_UNMAPPED',p,json.dumps(v,ensure_ascii=False))
