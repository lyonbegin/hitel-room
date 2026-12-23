# relay/public 의 화면 파일을 넣어 Railway Function 용 파일 하나를 만든다.
import re,os
d=os.path.dirname(os.path.abspath(__file__))+'/'; P=d+'../relay/public/'
def rd(n):
    s=open(P+n).read()
    assert '`' not in s and '${' not in s and '\\' not in s,n
    if n.endswith('.js'): s=re.sub(r'^\s*//.*\n','',s,flags=re.M)
    return re.sub(r'\n\s*\n','\n',s).strip()
t=open(d+'server.template.ts').read()
for k,n in {'HOME':'home.html','BOOT':'boot.html','JS':'boot.js','SW':'sw.js'}.items(): t=t.replace('`@@'+k+'`','`'+rd(n)+'`')
assert '@@' not in t; open(d+'index.tsx','w').write(t); print(len(t.encode()),'bytes')
