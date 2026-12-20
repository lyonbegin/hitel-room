"""Generate the portable SSAI page with the same relative assets as home-review."""
import re, shutil, sys, subprocess
from pathlib import Path
root=Path(__file__).resolve().parent
out=Path(sys.argv[1])
out.mkdir(parents=True,exist_ok=True)
def inline(tag,m):
    p=(root/m[1]).resolve()
    assert p.is_relative_to(root.parent)
    data=p.read_text()
    assert '</'+tag not in data
    return f'<{tag}>\n{data}\n</{tag}>'
html=(root/'index.html').read_text()
html,n=re.subn(r'<link rel="stylesheet" href="(.*?)">',lambda m:inline('style',m),html)
html,k=re.subn(r'<script src="(.*?)"></script>',lambda m:inline('script',m),html)
assert (n,k)==(6,12)
(out/'index.html').write_text(html)
shutil.copytree(root/'media',out/'media',dirs_exist_ok=True)
subprocess.run([sys.executable,str(root/"photos.py"),str(out)],check=True)
