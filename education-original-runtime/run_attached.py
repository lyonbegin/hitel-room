"""Run verified attached APKs on an existing isolated Android emulator.
Keep screenshots, hierarchy dumps and original APKs on local storage.
"""
import argparse, json, os, pathlib, subprocess, tempfile, sys
from attached_input import verify

def main():
    p=argparse.ArgumentParser()
    p.add_argument('--archives',required=True,type=pathlib.Path)
    p.add_argument('--inventory',type=pathlib.Path,default=pathlib.Path('education-native-audit/split_inventory.json'))
    p.add_argument('--serial',required=True)
    p.add_argument('--output',required=True,type=pathlib.Path)
    p.add_argument('--package')
    a=p.parse_args()
    if not a.serial.startswith('emulator-'):
        p.error('Requires an isolated Android emulator serial, not a physical device')
    a.output=a.output.resolve()
    a.output.mkdir(parents=True,exist_ok=True)
    env={**os.environ,'ANDROID_SERIAL':a.serial}
    def adb(*args):
        return subprocess.run(['adb','-s',a.serial,*args],env=env,capture_output=True,text=True,timeout=180)
    if adb('get-state').stdout.strip()!='device':
        raise RuntimeError('EMULATOR_NOT_READY')
    if adb('shell','getprop','ro.kernel.qemu').stdout.strip()!='1':
        raise RuntimeError('NOT_EMULATOR')
    explorer=pathlib.Path(__file__).with_name('explore.py').resolve()
    inv=json.loads(a.inventory.read_text())
    results=[]
    with tempfile.TemporaryDirectory(prefix='education-original-') as temp:
        stage=pathlib.Path(temp)
        for app in inv['apps']:
            pkg=app['package']
            if a.package and pkg!=a.package: continue
            out=a.output/pkg; out.mkdir(exist_ok=True)
            source=verify(a.archives,inv,stage,pkg)[0]
            (out/'source.json').write_text(json.dumps(source,ensure_ascii=False,indent=2))
            row={'package':pkg,'source':source['status'],'install':'NOT_RUN','runtime':'NOT_RUN'}
            results.append(row)
            try:
                if source['status']!='EXACT_INPUT_VERIFIED':continue
                (out/'abi.txt').write_text(adb('shell','getprop','ro.product.cpu.abilist').stdout)
                args=[str(stage/pkg/f['filename']) for f in app['files']]
                installed=adb('install-multiple',*args) if len(args)>1 else adb('install',*args)
                (out/'install.txt').write_text(installed.stdout+installed.stderr)
                if installed.returncode!=0 or 'Success' not in installed.stdout:
                    row['install']='FAILED';continue
                row['install']='PASS'
                if 'package:' not in adb('shell','pm','path',pkg).stdout:
                    row['install']='PACKAGE_NOT_FOUND';continue
                proc=subprocess.run([sys.executable,str(explorer),pkg],cwd=out,env=env,capture_output=True,text=True,timeout=900)
                (out/'explorer.log').write_text(proc.stdout+proc.stderr)
                result=out/'runtime-evidence'/'screens.json'
                if result.exists():
                    observed=json.loads(result.read_text())
                    row['runtime']=observed['status']
                    row['observed_app_ui']=sum(s['kind']=='APP_UI' for s in observed['screens'])
                else: row['runtime']='FAILED_NO_EVIDENCE'
            except Exception as e: row['runtime']='FAILED';row['reason']=str(e)
            finally:
                (a.output/'summary.json').write_text(json.dumps(results,ensure_ascii=False,indent=2))
    return 0 if results and all(r['install']=='PASS' and r['runtime']=='OBSERVED_PARTIAL' for r in results) else 1
if __name__=='__main__': raise SystemExit(main())
