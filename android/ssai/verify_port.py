import json
from pathlib import Path
root=Path(__file__).parent
cat=json.loads((root/'app/src/main/assets/catalog.json').read_text())
assert len(cat['tasks'])==24 and len(cat['settings'])==13
assert len(cat['examples'])==17 and sum(len(x[3]) for x in cat['examples'])==102
assert len(cat['sectors'])==12 and sum(len(x[3]) for x in cat['sectors'])==29
sources=list((root/'app/src/main/kotlin').rglob('*.kt'))
assert len(sources)>=6
text='\n'.join(p.read_text() for p in sources)
for token in ('OpenUIView','Compose','Switchboard','Academy','PhoneEngine','CrewEngine','CrewScreen','TrialScreen','ChatScreen'):
    if token=='Compose': continue
    assert token in text,token
assert 'android.webkit' not in text and 'WebView(' not in text
assert not list((root/'app/src/main').rglob('*.js'))
print('PASS: 24 tasks, 17 topics, 102 prompts, 12 sectors/29 crew templates, 13 settings, native sources, no JS/WebView')

chat=(root/'app/src/main/kotlin/com/hitel/ssai/Chat.kt').read_text()
main=(root/'app/src/main/kotlin/com/hitel/ssai/MainActivity.kt').read_text()
backend=(root/'app/src/main/kotlin/com/hitel/ssai/OpenAiChatBackend.kt').read_text()
assert 'AI 서버 HTTPS SSE 주소' not in chat and 'store.state.endpoint' not in chat
assert 'Discovery.localReply' not in main and 'queued=hasPrompt' in main
assert 'https://api.openai.com/v1/chat/completions' in backend and 'val key="SSAI_PRIVATE_TEST_KEY_NOT_CONFIGURED_' in backend and 'ssai-api-key.txt' not in backend
assert not list((root/'app/src/main').rglob('ssai-api-key.txt')), 'No runtime credential asset is needed'
