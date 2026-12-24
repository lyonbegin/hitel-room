# 진짜 Gemma로 새 책 만들기 시험. 바탕 책은 이 시험을 위해 직접 쓴 글이다 (python newbook_real.py 결과폴더)
import os,sys
here=os.path.dirname(os.path.abspath(__file__));out=os.path.abspath(sys.argv[1]);os.makedirs(out,exist_ok=True)
g={'say':lambda *a:print(*a,flush=True)}
def stop(t):print(t);sys.exit(1)
g['stop']=stop
exec(compile(open(here+'/../bulk/newbook.py',encoding='utf-8').read(),'newbook.py','exec'),g)
PAGES=['''비례식 이야기
두 수의 비를 나타낼 때 2 : 3처럼 적습니다. 앞의 수와 뒤의 수에 0이 아닌 같은 수를 곱해도 비율은 변하지 않습니다.
비율이 같은 두 비를 등호로 이은 것을 비례식이라고 부릅니다. 비례식에서는 바깥쪽 두 수의 곱과 안쪽 두 수의 곱이 언제나 같습니다.
이 성질을 쓰면 모르는 수가 하나 있는 비례식을 곱셈과 나눗셈만으로 풀 수 있습니다.''',
'''비례식 연습
1. 민지는 밀가루 14컵과 우유 6컵으로 반죽을 만들었습니다. 밀가루를 35컵 쓰려면 우유는 몇 컵이 필요한지 구하시오.
2. 지도에서 4 cm인 길의 실제 거리는 18 km입니다. 지도에서 10 cm인 길의 실제 거리를 구하시오.
3. 8 : 12 = x : 27 일 때 x의 값을 구하시오.''',
'''현재완료 익히기
현재완료는 have 또는 has 뒤에 과거분사를 붙여 만듭니다. 과거에 시작된 일이 지금까지 이어지거나 지금에 영향을 줄 때 씁니다.
My grandmother has lived beside the old harbor since she was a little girl.
for 뒤에는 기간이, since 뒤에는 시작한 때가 옵니다. 뚜렷한 과거를 나타내는 yesterday와는 함께 쓰지 않습니다.''']
def source(path):
    from reportlab.pdfgen import canvas;from reportlab.lib.utils import ImageReader
    import pypdfium2,textwrap,io
    g['nb_fonts']();b=io.BytesIO();c=canvas.Canvas(b)
    for p in PAGES:
        y=780
        for l in p.split('\n'):
            for x in textwrap.wrap(l,40):c.setFont('Nb',12);c.drawString(50,y,x);y-=22
        c.showPage()
    c.save();d=pypdfium2.PdfDocument(b.getvalue());c=canvas.Canvas(path)
    # 스캔한 책처럼 글자 없이 그림만 넣는다
    for i in range(len(d)):c.drawImage(ImageReader(d[i].render(scale=2).to_pil().convert('L')),0,0,595,842);c.showPage()
    c.save()
lib=g['nb_tools']();book=os.path.join(out,'직접 쓴 시험 책.pdf');source(book)
r=g['nb_make'](lib,g['nb_model'](),book,'',(1,10**9),out)
if not r or r['units']<2 or r['problems']<3:stop('새 책이 너무 비었어요: %s'%r)
t='\n'.join(p.get_textpage().get_text_bounded() for p in lib.PdfDocument(r['path']))
print('\n=====\n'+t);src=g['NbSource'](PAGES)
bad=[l for l in t.splitlines() if src.same(l)]
print('\n원본과 겹친 줄:',bad)
if bad:sys.exit(1)
