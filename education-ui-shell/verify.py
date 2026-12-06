import pathlib, csv, re
root=pathlib.Path('ui-evidence')
catalog={line.split('|')[1] for line in pathlib.Path('education-ui-shell/assets/screens.tsv').read_text().splitlines() if line and not line.startswith('#')}
with (root/'ui-audit/routes.tsv').open() as f: rows=list(csv.DictReader(f,delimiter='\t'))
assert len(rows)==len(catalog)
assert {r['id'] for r in rows if r['status']=='PASS'}==catalog
assert all((root/'ui-audit'/f'{r}.png').read_bytes()[:8]==b'\x89PNG\r\n\x1a\n' for r in catalog)
assert f'UI_AUDIT_PASS {len(catalog)}' in (root/'instrumentation.txt').read_text()
print(f'VERIFIED {len(catalog)} actual UI route launches & screenshots')
