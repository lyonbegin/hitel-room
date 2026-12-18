import json, sys
from pathlib import Path
from reportlab.pdfgen import canvas
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.cidfonts import UnicodeCIDFont
pdfmetrics.registerFont(UnicodeCIDFont('HYSMyeongJo-Medium'))
exams=json.loads(Path(sys.argv[1]).read_text())
c=canvas.Canvas(sys.argv[2],pagesize=(595,842),pageCompression=1)
for e in exams:
 for p in e['pages']:
  def put(x,y,s,size=11,color=(.09,.14,.23)):
   c.setFillColorRGB(*color);c.setFont('HYSMyeongJo-Medium',size);c.drawString(x,842-y,str(s))
  put(42,48,'SSAM · 예시 시험지',18,(.31,.33,.69))
  put(42,80,f"{e['school']} {e['grade']}학년 · {e['subject']}",14)
  put(42,104,f"{e['year']}년 {e['term']} · 화면 검증용 창작 문항",10)
  c.line(42,722,553,722);y=160
  for q in e['questions']:
   if q['page']!=p: continue
   put(42,y,f"{q['number']}. {q['question']}",12);y+=30
   for i,v in enumerate(q['choices']):
    put(56,y,f"{i+1}) {v}",11);y+=22
   y+=36
  put(42,805,f"예시 통합 PDF · {p}쪽",10)
  c.showPage()
c.save()
