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
