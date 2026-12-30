# 뒤 배경: python3 mkback.py 1..8 -> bk{K}.png
import sys
s=open('/tmp/w/diy/back2.py').read()
s=s.replace("/1000/.95","/1000/.55").replace("back{K}.png',50,24,.0","back{K}.png',50,32,.40").replace("point((1.5,13.6,12.3),300","point((-2.6,13.6,12.6),130")
s=s.replace("a=S.index(\"    # 하늘","S=S.replace(\"circ(1.75,48),.06,'sung',(1.5,14.6,12.3)\",\"circ(1.02,40),.06,'sung',(-2.6,14.6,12.6)\").replace('q=2.35','q=1.40').replace('(-.17,0),(.17,0),(0,.62)','(-.12,0),(.12,0),(0,.42)').replace('1.5+q*math.cos(a)*.92,14.7,12.3','-2.6+q*math.cos(a)*.92,14.7,12.6');a=S.index(\"    # 하늘",1)
s=s.replace("card('sung',Q['sun'],emit=1.25)","card('sung',mix_(Q['sun'],Q['a'][0],.25),emit=.72)")
exec(compile(s,'b','exec'))
from PIL import Image
im=Image.open(f'/tmp/w/diy/out/back{K}.png').convert('RGB');im.save(f'/tmp/w/diy/bk{K}.png')
