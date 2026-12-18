"""Build /education/hitel/ using the already installed pinned OpenUI checkout."""
import json, subprocess, shutil, sys
from pathlib import Path
overlay = Path(__file__).resolve().parent
upstream = Path(sys.argv[1]).resolve()
site = Path(sys.argv[2]).resolve()
src = upstream / '.hitel-customer'
shutil.copytree(upstream/'src', src/'src', dirs_exist_ok=True)
shutil.copy2(upstream/'tsconfig.json', src/'tsconfig.json')
shutil.copytree(overlay/'src', src/'src', dirs_exist_ok=True)
shutil.copytree(overlay/'site', site, dirs_exist_ok=True)
target = site/'agent'
base = '/hitel-room/education/hitel/agent'
cli = upstream/'node_modules/.bin/esbuild'
cmd=[str(cli),'src/upstream-entry.tsx','--bundle','--format=esm','--platform=browser','--jsx=automatic','--minify','--target=es2022',f'--outfile={target}/app.js','--define:process.env.NODE_ENV="production"',f'--define:process.env.NEXT_PUBLIC_BASE_PATH={json.dumps(base)}','--define:process.env.NEXT_PUBLIC_OPENUI_DEVTOOLS="0"','--loader:.txt=text','--loader:.woff=file','--loader:.woff2=file','--loader:.ttf=file','--loader:.eot=file','--loader:.svg=file','--loader:.png=file','--asset-names=assets/[name]-[hash]','--log-level=warning']
subprocess.run(cmd,cwd=src,check=True)
shutil.copy2(upstream/'LICENSE',target/'LICENSE')
# Upstream MapLibre locates its worker relative to import.meta.url.
worker=upstream/'node_modules/maplibre-gl/dist/maplibre-gl-worker.mjs'
if worker.exists():
    d=target/'maplibre-gl/dist';d.mkdir(parents=True,exist_ok=True);shutil.copy2(worker,d/worker.name)

# Publish customer discovery UI after building the assistant.
shutil.copytree(overlay/'customer-v2', site, dirs_exist_ok=True)
