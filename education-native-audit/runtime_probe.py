#!/usr/bin/env python3
"""Owner-authorized emulator smoke for original packages; no modification or bypass."""
import argparse, hashlib, json, pathlib, subprocess, time, xml.etree.ElementTree as ET
from datetime import datetime, timezone

def adb(serial,*args,binary=False):
    cmd=['adb','-s',serial,*map(str,args)]
    return subprocess.check_output(cmd,stderr=subprocess.STDOUT,timeout=240,text=not binary)

def sha(p):
    with p.open('rb') as f:return hashlib.file_digest(f,'sha256').hexdigest()

def main():
    p=argparse.ArgumentParser()
    p.add_argument('inventory',type=pathlib.Path);p.add_argument('packages',type=pathlib.Path)
    p.add_argument('evidence',type=pathlib.Path);p.add_argument('--serial',required=True)
    p.add_argument('--split-inventory',type=pathlib.Path,required=True);p.add_argument('--package',action='append')
    a=p.parse_args();a.evidence.mkdir(parents=True,exist_ok=True)
    # Don't install third-party apps on a real user device.
    if not a.serial.startswith('emulator-') or adb(a.serial,'shell','getprop','ro.kernel.qemu').strip()!='1':
        raise SystemExit('Dedicated Android emulator required')
    report=[]
    split_sets={x['package']:x for x in json.loads(a.split_inventory.read_text())['apps']}
    abis=set(adb(a.serial,'shell','getprop','ro.product.cpu.abilist').strip().split(','))
    (a.evidence/'environment.json').write_text(json.dumps({'serial':a.serial,'abis':sorted(abis),'sdk':adb(a.serial,'shell','getprop','ro.build.version.sdk').strip(),'time_utc':datetime.now(timezone.utc).isoformat()},indent=2))
    for item in json.loads(a.inventory.read_text())['apps']:
        pkg=item['package']
        if a.package and pkg not in a.package:continue
        out=a.evidence/pkg;out.mkdir(exist_ok=True)
        result={'package':pkg,'status':'NOT_RUN','functional_status':'NOT_RUN'}
        try:
            folder=a.packages/pkg
            files=sorted(folder.glob('*.apk')) if folder.is_dir() else []
            base=[x for x in files if sha(x)==item['sha256']]
            if len(base)!=1:
                result.update(status='BLOCKED',reason='Exact base APK missing');continue
            if item['split_required'] and len(files)<2:
                result.update(status='BLOCKED',reason='Missing split APK package');continue
            result['apk_sha256']={x.name:sha(x) for x in files}
            verified=split_sets.get(pkg,{})
            if verified.get('status')!='STATIC_PASS' or result['apk_sha256']!={x['filename']:x['sha256'] for x in verified['files']}:
                result.update(status='BLOCKED',reason='Input set does not match verified split hashes');continue
            native_abis={abi for x in verified['files'] for abi in x['native_libs_by_abi']}
            if native_abis and not (native_abis & abis):
                result.update(status='BLOCKED',reason='No matching native ABI');continue
            adb(a.serial,'logcat','-c')
            if len(files)>1:
                output=adb(a.serial,'install-multiple','-r',base[0],*[x for x in files if x!=base[0]])
            else: output=adb(a.serial,'install','-r',base[0])
            (out/'install.txt').write_text(output)
            if 'Success' not in output:raise RuntimeError('Install did not return Success')
            adb(a.serial,'shell','am','force-stop',pkg)
            start=adb(a.serial,'shell','monkey','-p',pkg,'-c','android.intent.category.LAUNCHER','1')
            (out/'launch.txt').write_text(start)
            time.sleep(4)
            activity=adb(a.serial,'shell','dumpsys','activity','activities')
            (out/'activity.txt').write_text(activity)
            adb(a.serial,'shell','uiautomator','dump','/sdcard/education-window.xml')
            xml=adb(a.serial,'shell','cat','/sdcard/education-window.xml')
            root=ET.fromstring(xml);(out/'window.xml').write_text(xml)
            (out/'screen.png').write_bytes(adb(a.serial,'exec-out','screencap','-p',binary=True))
            (out/'logcat.txt').write_text(adb(a.serial,'logcat','-d','-t','1500'))
            if not any(pkg in ln and ('ResumedActivity' in ln or 'topResumedActivity' in ln) for ln in activity.splitlines()):
                raise RuntimeError('Package is not resumed')
            if not any(n.get('package')==pkg for n in root.iter('node')):
                raise RuntimeError('No app-owned visible UI node')
            result['status']='SMOKE_PASS';result['functional_status']='NOT_RUN'
        except (subprocess.SubprocessError,RuntimeError,ET.ParseError,OSError) as e:
            result.update(status='FAIL',reason=str(e))
        finally:report.append(result)
    (a.evidence/'results.json').write_text(json.dumps(report,indent=2)+'\n')
    print(json.dumps(report,indent=2))
    return 0 if report and all(x['status']=='SMOKE_PASS' for x in report) else 1
if __name__=='__main__':raise SystemExit(main())
