import json,shutil,sys
from pathlib import Path
app,overlay,target=map(lambda p:Path(p).resolve(),sys.argv[1:])
root=app/'src/app'
for p in root.iterdir():
    if p.name=='globals.css':continue
    if p.is_dir():shutil.rmtree(p)
    else:p.unlink()
for name in ('page.tsx','layout.tsx'):shutil.copyfile(overlay/('demo-'+name),root/name)
shutil.copyfile(overlay/'demo-next.config.ts',app/'next.config.ts')
(app/'src/proxy.ts').unlink(missing_ok=True)
s=(overlay/'demo-data.js').read_text().strip()
assert s.startswith('window.SSAM_DEMO_DATA=')
data=json.loads(s.removeprefix('window.SSAM_DEMO_DATA=').removesuffix(';'))
(root/'ssam-sample.json').write_text(json.dumps(data,ensure_ascii=False))
catalog=json.loads((app/'src/a2ui/export/catalog.json').read_text())
assert len(catalog['components'])==121
assert len(catalog['functions'])==16
print('ORIGINAL_A2UI_CATALOG',len(catalog['components']),len(catalog['functions']))
shutil.copyfile(overlay/'motion-mascot.tsx',root/'motion-mascot.tsx')
with (root/'globals.css').open('a') as f:f.write('\n'+(overlay/'motion-demo.css').read_text())
assets=app/'public/ssam-assets';assets.mkdir(parents=True,exist_ok=True)
for p in (overlay/'subject-art').glob('*.svg'):shutil.copyfile(p,assets/p.name)
demo=target/'ssam-demo'
if demo.exists():shutil.rmtree(demo)
p=target/'migration-version.json'
v=json.loads(p.read_text());v['ssam_demo']='official-a2ui-rive-v4';p.write_text(json.dumps(v,ensure_ascii=False))

shutil.copytree(overlay/'home-review',app/'public/home-review',dirs_exist_ok=True)

# The Next.js export recreates ssam-demo and replaces the earlier staging directory.
import gzip
public_home=app/'public/home-review'
archive=public_home/'library.js.gz'
content=gzip.decompress(archive.read_bytes()).decode('utf-8')
if not content.startswith('window.SSAMLibrary='):
    raise ValueError('Missing SSAM course and book index')
library=json.loads(content.removeprefix('window.SSAMLibrary=').strip().removesuffix(';'))
assert library['c'] and library['d'] and library['p']
(public_home/'library.js').write_text(content,encoding='utf-8')
archive.unlink()
print('SSAM_PUBLIC_LIBRARY',len(library['c']),len(library['d']),sum(map(len,library['p'].values())))
