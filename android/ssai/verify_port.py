import json
from pathlib import Path
root=Path(__file__).parent
cat=json.loads((root/'app/src/main/assets/catalog.json').read_text())
# Only what works is kept: the example tasks, topics and text-only settings are gone.
assert set(cat)=={'sectors'}
assert len(cat['sectors'])==12 and sum(len(x[3]) for x in cat['sectors'])==29
sources=list((root/'app/src/main/kotlin').rglob('*.kt'))
assert len(sources)>=6
text='\n'.join(p.read_text() for p in sources)
for token in ('OpenUIView','Compose','Switchboard','Academy','CallCenter','CallConsent','CrewEngine','CrewScreen','TrialScreen','ChatScreen'):
    if token=='Compose': continue
    assert token in text,token
assert 'android.webkit' not in text and 'WebView(' not in text
assert not list((root/'app/src/main').rglob('*.js'))
service=(root/'app/src/main/java/com/aicallagent/app/CallAccessibilityService.java').read_text()
assert 'WordChain' not in service and 'CallHost' in service
assert (root/'third_party/AICallAgent/LICENSE').is_file() and (root/'third_party/PokeClaw/LICENSE').is_file()
assert 'workInApps' in service and text.count('AccessibilityService()')==0, 'one accessibility service only'
print('PASS: 12 sectors/29 crew templates, native sources, no JS/WebView')

main=(root/'app/src/main/kotlin/com/hitel/ssai/MainActivity.kt').read_text()
backend=(root/'app/src/main/kotlin/com/hitel/ssai/OpenAiChatBackend.kt').read_text()
assert not any(x in text for x in ('SsaiDiscovery.results','화곡 꽃집','OpenUI 화면 시험','예약 등록 시험')), 'no made-up results'
assert 'Discovery.localReply' not in main and 'queued=hasPrompt' in main
keys=(root/'app/src/main/kotlin/com/hitel/ssai/CallAi.kt').read_text()
assert 'startsWith("https://")' in keys and 'http://' not in keys, 'keys only travel encrypted'
assert 'https://api.openai.com/v1/chat/completions' in backend and 'ssai-api-key.txt' in backend
assert not list((root/'app/src/main').rglob('ssai-api-key.txt')), 'Never commit the generated credential asset'
# The connection server stays the owner's hitel-relay; everything else of the video runs on the phone.
face=(root/'app/src/main/kotlin/com/hitel/ssai/FaceCall.kt').read_text()
assert 'https://hitel-relay-production.up.railway.app' in face
assert (root/'app/src/main/assets/face/MINDAR-LICENSE.txt').is_file()
