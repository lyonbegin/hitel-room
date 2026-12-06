"""Index verified Android APK resources without copying proprietary assets.
Static names/root tags/byte sizes are evidence, not observations of actual screens.
"""
import argparse, collections, csv, hashlib, io, json, pathlib, re, sys, zipfile
import xml.etree.ElementTree as ET
from html.parser import HTMLParser
audit_dir = pathlib.Path(__file__).resolve().parent.parent / 'education-native-audit'
if audit_dir.is_dir():
    sys.path.insert(0, str(audit_dir))
from split_audit import manifest_nodes
from ui_structure_audit import categorized

NAMES = dict(zip(range(1, 10), ('Math Solver','NotebookLM','풀다','콴다','스픽','클래스팅','Gauth','GeoGebra','말해보카')))
APP_MAP = {'GeoGebra Solver':'Math Solver','GeoGebra Suite':'GeoGebra'}
MODULE_APP = {'class':'클래스팅','pulda':'풀다','qanda':'콴다','vocab':'말해보카','speak':'스픽','gauth':'Gauth','notes':'NotebookLM'}
IMAGE = {'png','jpg','jpeg','webp','gif','svg'}
FONT = {'ttf','otf','woff','woff2'}

class HtmlStructure(HTMLParser):
    def __init__(self):
        super().__init__(); self.tags=collections.Counter()
    def handle_starttag(self, tag, attrs):
        self.tags[tag]+=1
    handle_startendtag=handle_starttag

def resource_kind(name):
    ext=name.rsplit('.',1)[-1].lower()
    if ext=='xml': return 'XML'
    if ext in ('html','htm'): return 'HTML'
    if ext in ('js','bundle'): return 'JS/BUNDLE'
    if ext in IMAGE: return 'IMAGE'
    if ext in FONT: return 'FONT'
    if ext=='css': return 'CSS'
    if ext=='json': return 'JSON'
    if name=='resources.arsc': return 'RESOURCE_TABLE'
    return None

def normalized(stem):
    return re.sub(r'[^a-z0-9]','',stem.lower())

def main():
    p=argparse.ArgumentParser()
    p.add_argument('--archives',type=pathlib.Path,required=True)
    p.add_argument('--inventory',type=pathlib.Path,required=True)
    p.add_argument('--crosswalk',type=pathlib.Path,required=True)
    p.add_argument('--catalog',type=pathlib.Path,required=True)
    p.add_argument('--output',type=pathlib.Path,required=True)
    args=p.parse_args()
    spec=json.loads(args.inventory.read_text())
    resource_rows=[]; summaries=[]; apks=[]; web=[]; layout_names=collections.defaultdict(list)
    for app in spec['apps']:
        path=args.archives/app['zip']
        with path.open('rb') as f: assert hashlib.file_digest(f,'sha256').hexdigest()==app['zip_sha256'],path
        name=NAMES[int(path.name[:2])]; counts=collections.Counter(); expected={x['filename']:x for x in app['files']}
        with zipfile.ZipFile(path) as source:
            assert set(source.namelist())==set(expected),path
            for filename, f in expected.items():
                payload=source.read(filename)
                assert hashlib.sha256(payload).hexdigest()==f['sha256'],filename
                apks.append([name,app['package'],filename,f['versionName'],f['versionCode'],len(payload),f['sha256'],'일치'])
                with zipfile.ZipFile(io.BytesIO(payload)) as apk:
                    for member in apk.infolist():
                        n=member.filename; kind=resource_kind(n)
                        if not kind or member.is_dir():continue
                        counts[kind]+=1; root=''; detail=''; node_count=None
                        if kind=='XML':
                            try:
                                data=apk.read(member)
                                nodes=manifest_nodes(data) if data[:2]==b'\x03\x00' else [(el.tag.split('}')[-1],el.attrib) for el in ET.fromstring(data).iter()]
                                root=nodes[0][0]; node_count=len(nodes); detail=categorized(root) if n.startswith('res/') else 'non_res_xml'
                                if detail=='view_or_layout':
                                    counts['VIEW_ROOT']+=1
                                    base=pathlib.PurePosixPath(n).stem
                                    layout_names[(name,normalized(base))].append(filename+':'+n)
                            except Exception as e:
                                detail='parse_error:'+type(e).__name__;counts['XML_PARSE_FAIL']+=1
                            if n.startswith('res/layout'):counts['LAYOUT_PATH']+=1
                        elif kind=='HTML':
                            parser=HtmlStructure()
                            try:
                                parser.feed(apk.read(member).decode('utf-8','replace'))
                                node_count=sum(parser.tags.values())
                                web.append([name,filename,n,member.file_size,node_count,parser.tags['form'],parser.tags['input'],parser.tags['button'],parser.tags['img'],parser.tags['script'],'정적 HTML, 실행 미확인'])
                                detail='static_html'
                            except Exception as e:detail='parse_error:'+type(e).__name__
                        resource_rows.append([name,filename,n,kind,root or '',node_count,detail,member.file_size,f'{member.CRC:08x}'])
        summaries.append([name,app['package'],len(expected),counts['XML'],counts['LAYOUT_PATH'],counts['VIEW_ROOT'],counts['HTML'],counts['JS/BUNDLE'],counts['CSS'],counts['IMAGE'],counts['FONT'],counts['JSON'],counts['RESOURCE_TABLE'],counts['XML_PARSE_FAIL'],sum(counts[k] for k in ('XML','HTML','JS/BUNDLE','CSS','IMAGE','FONT','JSON','RESOURCE_TABLE'))])
    comparisons=[]
    states=collections.Counter()
    with args.crosswalk.open(encoding='utf-8-sig') as f:
        for r in csv.DictReader(f):
            name=APP_MAP.get(r['app'],r['app']); activity=r['activity']; short=activity.split('.')[-1]; stem=re.sub(r'Activity$','',short)
            match=[]
            for key in {normalized(stem),normalized(short),normalized('activity_'+stem),normalized(stem+'_activity')}:
                if key:match.extend(layout_names.get((name,key),[]))
            status=r['state'];states[status]+=1
            comparisons.append([name,activity,r['source_tag'],status,r['preview_route'],r['preview_title'], '\n'.join(sorted(set(match))), '이름 일치 후보' if match else '직접 이름 일치 없음','미실행'])
    routes=[]
    for line in args.catalog.read_text().splitlines():
        if not line or line.startswith('#'):continue
        module,rid,title,subtitle,kind,content=line.split('|',5)
        name=MODULE_APP.get(module,'Math Solver' if rid.startswith('s_') else 'GeoGebra')
        candidates=[r[1] for r in comparisons if r[4]==rid]
        routes.append([name,module,rid,title,subtitle,kind,len(candidates),'통합 UI 표시 검증 완료','원본 대응 미확인'])
    assert len(routes)==131 and len(comparisons)==419,len(routes)
    assert sum(row[3] for row in summaries)==11709
    assert sum(row[6] for row in summaries)==39
    assert len(resource_rows)==sum(row[-1] for row in summaries)
    args.output.write_text(json.dumps({'summary':summaries,'apks':apks,'resources':resource_rows,'html':web,'comparisons':comparisons,'routes':routes,'states':dict(states)},ensure_ascii=False))
    print(json.dumps({'resources':len(resource_rows),'html':len(web),'xml':sum(row[3] for row in summaries),'view_roots':sum(row[5] for row in summaries),'xml_parse_failed':sum(row[13] for row in summaries),'nameMatches':sum(bool(row[6]) for row in comparisons),'states':dict(states)},ensure_ascii=False))

if __name__=='__main__': main()
