"""Extract screen identifiers and launcher images from supplied source APK bundles."""
import io
import json
import sys
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

SOURCE = Path(sys.argv[1])
OUT = Path(__file__).resolve().parents[1] / 'app/src/main/assets'
ICONS = OUT / 'icons'
ICONS.mkdir(parents=True, exist_ok=True)
IDS = ['math', 'notebook', 'pulda', 'qanda', 'speak', 'classting', 'gauth', 'geogebra', 'vocab']
EXCLUDE = ('abc_', 'design_', 'mtrl_', 'material_', 'exo_', 'notification_', 'browser_actions_', 'com_google_', 'firebase_', 'goog_', 'applovin_', 'admob_', 'mbridge_', 'tt_', 'ia_', 'support_')
PREFERRED = {
    'math': ['res/mipmap-mdpi-v4/ic_launcher.png'],
    'notebook': ['assets/NotebookLM_prod.assets/assets/logo/logo_GoogleG_FullColor_rgb_20px.png'],
    'pulda': ['res/mipmap-mdpi-v4/ic_launcher.png'],
    'qanda': ['res/mipmap-mdpi-v4/ic_launcher.png'],
    'speak': ['res/mipmap-mdpi-v4/ic_launcher.png', 'res/mipmap/ic_launcher.png'],
    'classting': ['res/mipmap-mdpi-v4/ic_launcher.png', 'res/mipmap/ic_launcher.png'],
    'gauth': ['assets/offline/lynx-plus-center/PlusCenterChannel/resource/images/gauth_logo.79ed2877.png'],
    'geogebra': ['org/geogebra/common/icons/png/geogebra-logo.png'],
    'vocab': ['res/mipmap-mdpi-v4/ic_launcher.png'],
}

result = {}
for src, name in zip(sorted(SOURCE.glob('*.zip')), IDS):
    with ZipFile(src) as bundle, ZipFile(io.BytesIO(bundle.read('base.apk'))) as apk:
        paths = apk.namelist()
        native = sorted({Path(p).stem for p in paths if p.startswith('res/layout/') and p.endswith('.xml') and Path(p).stem.startswith(('activity_', 'fragment_', 'screen_', 'page_')) and not Path(p).stem.startswith(EXCLUDE)})
        flutter = [Path(p).name for p in paths if p.startswith('assets/flutter_assets/assets/') and p.lower().endswith('.svg') and not any('/2.0x/' in p or '/3.0x/' in p for _ in [1])]
        flutter = sorted(set(flutter))[:100]
        locale = {}
        for lang in ['ko', 'en']:
            candidate = f'assets/flutter_assets/assets/translations/{lang}.json'
            if candidate in paths:
                raw = json.loads(apk.read(candidate))
                def flatten(data, prefix=''):
                    for k, v in data.items():
                        key = f'{prefix}.{k}' if prefix else k
                        if isinstance(v, dict):
                            yield from flatten(v, key)
                        elif isinstance(v, str) and len(v) <= 90 and not '<' in v:
                            yield (key, v)
                locale[lang] = dict(list(flatten(raw))[:60])
        icon = False
        for file in PREFERRED[name]:
            if file in paths:
                try:
                    image = Image.open(io.BytesIO(apk.read(file))).convert('RGBA')
                    image.thumbnail((96, 96))
                    image.save(ICONS / f'{name}.png', optimize=True)
                    icon = True
                    break
                except Exception:
                    pass
        result[name] = {'screenCandidates': native, 'assetNames': flutter, 'localeStrings': locale, 'nativeLayoutCount': len([p for p in paths if p.startswith('res/layout/') and p.endswith('.xml')]), 'icon': icon}
        print(src.stem, 'screen candidates', len(native), 'layout count', result[name]['nativeLayoutCount'], 'icon', icon)

(OUT / 'catalog.js').write_text('window.SOURCE_CATALOG=' + json.dumps(result, ensure_ascii=False, separators=(',', ':')) + ';\n', encoding='utf-8')
