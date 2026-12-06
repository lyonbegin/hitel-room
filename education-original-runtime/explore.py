"""Read-only bounded UI exploration on original installed app. Screens only, no account/paid actions."""
import subprocess as sp, pathlib,sys, time,json,re,hashlib,xml.etree.ElementTree as ET,collections,os
pkg=sys.argv[1];out=pathlib.Path('runtime-evidence');out.mkdir(exist_ok=True)
state={'package':pkg,'screens':[],'transitions':[],'status':'NOT_RUN','coverage_complete':False}
def adb(*x,timeout=90):
 return sp.run(['adb',*map(str,x)],capture_output=True,timeout=timeout)
def sh(*x):return adb('shell',*x).stdout.decode('utf8','replace')
def snapshot():
 sh('rm','-f','/sdcard/original-ui.xml')
 sh('uiautomator','dump','/sdcard/original-ui.xml')
 raw=sh('cat','/sdcard/original-ui.xml')
 try:root=ET.fromstring(raw)
 except ET.ParseError:return raw,[],None
 nodes=[]
 for n in root.iter('node'):
  d=n.attrib
  if d.get('package')!=pkg:continue
  b=re.fullmatch(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]',d.get('bounds',''))
  if not b:continue
  x1,y1,x2,y2=map(int,b.groups())
  if x2-x1<12 or y2-y1<12:continue
  nodes.append({'label':(d.get('text') or d.get('content-desc') or '').strip(),'id':d.get('resource-id',''),'cls':d.get('class',''),'click':d.get('clickable')=='true','enabled':d.get('enabled')=='true','scroll':d.get('scrollable')=='true','x':(x1+x2)//2,'y':(y1+y2)//2})
 sig=hashlib.sha256(json.dumps([(n['label'],n['id'],n['cls'],n['x']//20,n['y']//20) for n in nodes],ensure_ascii=False).encode()).hexdigest() if nodes else None
 return raw,nodes,sig
# Only clearly navigational labels. Do not click ambiguous consent, accounts, external links,
# purchase, submit, message, share, upload, delete, recording, etc.
ALLOW=re.compile(r'^(홈|학습|교실|클래스|과목|설정|더보기|기록|문제|수학|영어|그래프|기하|계산기|도구|도움말|검색|목록|뒤로|다음|건너뛰기|닫기|취소|메뉴|보기|탐색|복습|내 정보|내 학습|home|learn|class(?:es)?|settings|more|history|math|english|graph|geometry|calculator|tools|help|search|back|next|skip|close|cancel|menu|explore|review|profile)$',re.I)
def candidates(ns):return [n for n in ns if n['click'] and n['enabled'] and ALLOW.fullmatch(n['label'])][:12]
def dump():
 (out/'screens.json').write_text(json.dumps(state,ensure_ascii=False,indent=2))
def launch():
 sh('am','force-stop',pkg);sh('monkey','-p',pkg,'-c','android.intent.category.LAUNCHER','1');time.sleep(float(os.environ.get('HITEL_EDU_LAUNCH_WAIT','15')))
def match(n,ns):return next((x for x in ns if x['label']==n['label'] and x['click'] and x['enabled'] and (not n['id'] or n['id']==x['id'])),None)
queue=collections.deque([([],None)]);seen={};start=time.monotonic();attempts=0
try:
 if 'package:' not in sh('pm','path',pkg):raise RuntimeError('NOT_INSTALLED')
 while queue and len(seen)<35 and attempts<65 and time.monotonic()-start<600:
  path,edge=queue.popleft();attempts+=1;launch();valid=True
  for action in path:
   xml,ns,sig=snapshot();n=match(action,ns)
   if not n:valid=False;break
   sh('input','tap',n['x'],n['y']);time.sleep(1.3)
  if not valid:
   if edge is not None:state['transitions'][edge].update(status='REPLAY_CONTROL_NOT_FOUND',target=None)
   dump();continue
  xml,ns,sig=snapshot()
  if not sig:
   # Preserve diagnostic screenshot without claiming an app-owned screen.
   sig='no_app_nodes_'+str(attempts)
  if sig in seen:
   if edge is not None:state['transitions'][edge].update(status='OBSERVED',target=seen[sig])
   dump();continue
  idx=f'{len(state["screens"]):03d}';seen[sig]=idx
  shot=adb('exec-out','screencap','-p').stdout
  (out/(idx+'.png')).write_bytes(shot);(out/(idx+'.xml')).write_text(xml)
  labels=[n['label'] for n in ns if n['label']]
  cl='APP_UI' if ns and labels else 'UNVERIFIED_OR_SYSTEM'
  focus=sh('dumpsys','activity','activities').split('topResumedActivity=')[-1].splitlines()
  state['screens'].append({'id':idx,'kind':cl,'labels':labels,'path':[n['label'] for n in path],'sha256':hashlib.sha256(shot).hexdigest(),'focus':focus[0][:240] if focus else '', 'controls':[{'label':n['label'],'id':n['id'],'class':n['cls'],'enabled':n['enabled'],'navigational_allowlist':bool(ALLOW.fullmatch(n['label']))} for n in ns if n['click']]})
  if edge is not None:state['transitions'][edge].update(status='OBSERVED' if cl=='APP_UI' else 'SYSTEM_OR_UNVERIFIED',target=idx)
  if len(path)<4 and cl=='APP_UI':
   for n in candidates(ns):
    edge_id=len(state['transitions']);state['transitions'].append({'from':idx,'control':n['label'],'control_id':n['id'],'target':None,'status':'NOT_YET_OBSERVED'})
    queue.append((path+[n],edge_id))
  dump()
 state['remaining_paths']=len(queue);state['attempts']=attempts;state['status']='OBSERVED_PARTIAL' if any(s['kind']=='APP_UI' for s in state['screens']) else 'BLOCKED_NO_APP_UI'
except Exception as e:state['status']='FAILED';state['reason']=str(e)
finally:
 dump()
 try:(out/'logcat.txt').write_text(sh('logcat','-d','-t','300'))
 except Exception as e:(out/'logcat-error.txt').write_text(str(e))
print(json.dumps({k:v for k,v in state.items() if k not in ('screens','transitions')},ensure_ascii=False))

