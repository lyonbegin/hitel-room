"""Build the pinned upstream MIT open-source UI without changing its UI components."""
import json, os, pathlib, shutil, subprocess, sys
src=pathlib.Path(sys.argv[1]).resolve()
target=pathlib.Path(sys.argv[2]).resolve()
here=pathlib.Path(__file__).resolve().parent
target.mkdir(parents=True,exist_ok=True)
base='/hitel-room/education/intelligent-ui'
for name in ('plan.tsx','plan.css','pages-transport.ts','upstream-entry.tsx','tutor-composer.tsx','tutor-composer.css','tutor-questions.json'):
    shutil.copy2(here/name,src/'src'/name)
with (src/'src'/'tutor-composer.css').open('a', encoding='utf-8') as css:
    css.write('\n' + (here/'tutor-mobile-theme.css').read_text(encoding='utf-8'))
# Generate a separate teacher entry from the pinned Home. Original page and gallery
# remain unchanged and accessible through ?sample=1 and /gallery/.
home=(src/'src/app/page.tsx').read_text()
home=home.replace('import "@/lib/devtools";','import "@/lib/devtools";\nimport { TutorComposer, TutorUserMessage } from "../tutor-composer";')
home=home.replace('className="chat-shell"','className="chat-shell hitel-tutor-shell"').replace('agentName="OpenUI"','agentName="AI 쌤"\n          components={{UserMessage:TutorUserMessage}}')
home=home.replace('          starters={starters}\n','').replace('title="What can I help with?"','title="AI 쌤과 함께 풀어 볼까요?"')
home=home.replace('          <SaveMessages />','          <AgentInterface.Composer><TutorComposer /></AgentInterface.Composer>\n          <SaveMessages />')
assert 'TutorComposer' in home and 'AI 쌤' in home
(src/'src/app/tutor-page.tsx').write_text(home)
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
# Declare navigation opt-in before external CSS so the first reveal can join the home transition.
html=f"""<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>@view-transition{{navigation:auto}}@media(prefers-reduced-motion:reduce){{@view-transition{{navigation:none}}}}</style><title>Open Intelligent UI</title><link rel="stylesheet" href="{base}/app.css?v=study3"><link rel="stylesheet" href="/hitel-room/education/ssam-demo/home-review/noto-sans-kr/index.css"><link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter:wght@100..900&display=swap"><style>body{{font-family:Inter,system-ui,sans-serif}}#root{{width:100%;height:100%}}</style></head><body><div id="root"></div><script src="/hitel-room/education/ssam-demo/home-review/learning-core.js"></script><script src="/hitel-room/education/ssam-demo/home-review/weekly/study.js"></script><script src="/hitel-room/education/ssam-demo/home-review/weekly/model.js"></script><script type="module" src="{base}/app.js?v=study3"></script></body></html>"""
(target/'index.html').write_text(html)
(target/'gallery').mkdir(exist_ok=True)
(target/'gallery/index.html').write_text(html)
(target/'upstream-version.json').write_text(json.dumps({'repository':'thesysdev/open-intelligent-ui','commit':'068982d3135664386641faab7f2c31feebb1969f','library':'@openuidev/intelligent-ui-library','license':'MIT','source_ui':'Original Home (?sample=1), Gallery and renderer unchanged; teacher Home adds only multimodal composer and teacher identity','tutor':'Luna, selectable reasoning, camera/album, Socratic prompt','transport':'browser direct OpenAI Chat Completions adapted to Responses SSE'}))
print('UPSTREAM_STATIC_BUILD_OK',target)

# Build the independent HITEL home and assistant without modifying the SSAM bundle.
subprocess.run([sys.executable, str(here/'hitel/build.py'), str(src), str(target.parent/'hitel')], check=True)
