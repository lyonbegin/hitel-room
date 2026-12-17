"""Build the pinned upstream MIT open-source UI without changing its UI components."""
import json, os, pathlib, shutil, subprocess, sys
src=pathlib.Path(sys.argv[1]).resolve()
target=pathlib.Path(sys.argv[2]).resolve()
here=pathlib.Path(__file__).resolve().parent
target.mkdir(parents=True,exist_ok=True)
base='/hitel-room/education/intelligent-ui'
for name in ('pages-transport.ts','upstream-entry.tsx'):
    shutil.copy2(here/name,src/'src'/name)
# Retain the original API handler algorithms. Browser fetch must not set User-Agent.
for name in ('wiki','image-search','street-route'):
    p=src/'src/app/api'/name/'route.ts'
    data=p.read_text().replace('headers: HEADERS, ','').replace('headers: { "User-Agent": "open-intelligent-ui (https://github.com/thesysdev/open-intelligent-ui)" }, ','')
    if name=='image-search':
        data=data.replace('formatversion: "2", ...params','formatversion: "2", origin: "*", ...params')
    p.write_text(data)
cli=src/'node_modules/.bin/esbuild'
cmd=[str(cli),'src/upstream-entry.tsx','--bundle','--format=esm','--platform=browser','--jsx=automatic','--minify','--target=es2022',f'--outfile={target}/app.js','--define:process.env.NODE_ENV="production"',f'--define:process.env.NEXT_PUBLIC_BASE_PATH={json.dumps(base)}','--define:process.env.NEXT_PUBLIC_OPENUI_DEVTOOLS="0"','--loader:.txt=text','--loader:.woff=file','--loader:.woff2=file','--loader:.ttf=file','--loader:.eot=file','--loader:.svg=file','--loader:.png=file','--asset-names=assets/[name]-[hash]','--log-level=warning']
subprocess.run(cmd,cwd=src,check=True)
for p in (src/'public').iterdir():
    if p.is_file():shutil.copy2(p,target/p.name)
    elif p.is_dir():shutil.copytree(p,target/p.name,dirs_exist_ok=True)
shutil.copy2(src/'LICENSE',target/'LICENSE')
# Upstream MapLibre locates its worker relative to import.meta.url.
worker=src/'node_modules/maplibre-gl/dist/maplibre-gl-worker.mjs'
if worker.exists():
    d=target/'maplibre-gl/dist';d.mkdir(parents=True,exist_ok=True);shutil.copy2(worker,d/worker.name)
html=f"""<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Open Intelligent UI</title><link rel="stylesheet" href="{base}/app.css"><link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter:wght@100..900&display=swap"><style>body{{font-family:Inter,system-ui,sans-serif}}#root{{width:100%;height:100%}}</style></head><body><div id="root"></div><script type="module" src="{base}/app.js"></script></body></html>"""
(target/'index.html').write_text(html)
(target/'gallery').mkdir(exist_ok=True)
(target/'gallery/index.html').write_text(html)
(target/'upstream-version.json').write_text(json.dumps({'repository':'thesysdev/open-intelligent-ui','commit':'068982d3135664386641faab7f2c31feebb1969f','library':'@openuidev/intelligent-ui-library','license':'MIT','source_ui':'upstream Home and Gallery, unchanged','transport':'browser direct OpenAI Chat Completions adapted to Responses SSE'}))
print('UPSTREAM_STATIC_BUILD_OK',target)
