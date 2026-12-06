"""Verify and optionally stage the original user-supplied APK archives locally.
Does not download, upload, or modify original archives.
"""
import argparse, collections, hashlib, io, json, pathlib, shutil, zipfile

def hash_file(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()

def verify(root, inventory, stage=None, selected=None):
    reports = []
    for app in inventory['apps']:
        if selected and app['package'] != selected:
            continue
        source = root / app['zip']
        item = {'zip': app['zip'], 'package': app['package'], 'zip_match': False,
                'files': [], 'counts': {}, 'status': 'BLOCKED', 'runtime': 'NOT_RUN'}
        reports.append(item)
        if not source.is_file():
            item['reason'] = 'ARCHIVE_MISSING'
            continue
        item['zip_match'] = hash_file(source) == app['zip_sha256']
        if not item['zip_match']:
            item['reason'] = 'ARCHIVE_HASH_MISMATCH'
            continue
        counts = collections.Counter()
        with zipfile.ZipFile(source) as z:
            expected = {f['filename']: f for f in app['files']}
            if set(z.namelist()) != set(expected):
                item['reason'] = 'APK_SET_MISMATCH'
                continue
            for name, spec in expected.items():
                payload = z.read(name)
                digest = hashlib.sha256(payload).hexdigest()
                match = digest == spec['sha256']
                item['files'].append({'filename': name, 'sha256': digest, 'match': match})
                if not match:
                    continue
                with zipfile.ZipFile(io.BytesIO(payload)) as apk:
                    for n in apk.namelist():
                        if n.endswith('.xml'): counts['xml'] += 1
                        if n.startswith('res/layout') and n.endswith('.xml'): counts['layout'] += 1
                        if n.lower().endswith(('.html','.htm')): counts['html'] += 1
                        if n.lower().endswith(('.js','.bundle')): counts['js_bundle'] += 1
            item['counts'] = {k: counts[k] for k in ('xml','layout','html','js_bundle')}
            if not all(f['match'] for f in item['files']):
                item['reason'] = 'APK_HASH_MISMATCH'
                continue
            item['status'] = 'EXACT_INPUT_VERIFIED'
            if stage:
                target = stage / app['package']
                target.mkdir(parents=True, exist_ok=True)
                for name in expected:
                    dest = target / name
                    with z.open(name) as f, dest.open('wb') as out:
                        shutil.copyfileobj(f, out)
                    if hash_file(dest) != expected[name]['sha256']:
                        raise RuntimeError('STAGED_HASH_MISMATCH: '+str(dest))
    if selected and not reports:
        raise ValueError('UNKNOWN_PACKAGE')
    return reports

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--archives', type=pathlib.Path, required=True)
    p.add_argument('--inventory', type=pathlib.Path, default=pathlib.Path('education-native-audit/split_inventory.json'))
    p.add_argument('--stage', type=pathlib.Path)
    p.add_argument('--package')
    p.add_argument('--output', type=pathlib.Path, required=True)
    args=p.parse_args()
    rows=verify(args.archives,json.loads(args.inventory.read_text()),args.stage,args.package)
    result={'apps':rows,'verified_archives':sum(r['status']=='EXACT_INPUT_VERIFIED' for r in rows),
      'verified_apks':sum(f['match'] for r in rows for f in r['files']), 'runtime':'NOT_RUN'}
    args.output.parent.mkdir(parents=True,exist_ok=True)
    args.output.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps({k:v for k,v in result.items() if k!='apps'}))
    return 0 if all(r['status']=='EXACT_INPUT_VERIFIED' for r in rows) else 28
if __name__=='__main__': raise SystemExit(main())
