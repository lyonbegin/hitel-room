"""Browser acceptance flows using original UI, a generated two-page paper and no paid APIs."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import traceback
base='http://127.0.0.1:8767/hitel-room/education/ssam-demo/v5/'
out=Path("evidence");out.mkdir(exist_ok=True)
errors=[]
with sync_playwright() as p:
 b=p.chromium.launch()
 pdf=b.new_page()
 pdf.set_content('<h1>Practice A</h1><h2 style="break-before:page">Practice B</h2>')
 data=pdf.pdf();pdf.close()
 def click(label,root=None):
  (root or pg).get_by_role('button',name=label,exact=True).click()
 def shot(label):
  pg.wait_for_timeout(240)
  pg.screenshot(path=out/(label+'.png'),timeout=6500)
 def close():click('닫기')
 def tutor():
  f=pg.frame_locator('iframe')
  f.get_by_role('textbox',name='쌤에게 질문').wait_for()
  return f
 def school():
  rows=[dict(SCHUL_NM='테스트고등학교',SCHUL_KND_SC_NM='고등학교',ORG_RDNMA=x,SD_SCHUL_CODE=str(k)) for k,x in enumerate(['부산','서울'],1)]
  pg.route('https://open.neis.go.kr/**',lambda r:r.fulfill(json={'schoolInfo':[{},dict(row=rows)]},headers={'Access-Control-Allow-Origin':'*'}))
  pg.get_by_label('학교 이름').fill('테스트고등학교');click('학교 검색')
  pg.get_by_text('테스트고등학교 · 서울',exact=True).wait_for();shot('19-same')
  click('테스트고등학교 · 서울');pg.locator('#schoolGrade').select_option('고2');click('저장하기')
  pg.reload();assert pg.evaluate("[state.schoolId,state.grade,state.region]")==['2','고2','서울']
 def profile():
  pg.get_by_label('학교 이름').fill('테스트학교');pg.get_by_label('지역 · 동명 학교 구분').fill('서울');click('저장하기')
  pg.reload();pg.locator('.hero').wait_for()
  assert not pg.locator('#sheet').is_visible()
  print('CATALOG',pg.evaluate('[lib.books.length,lib.materials.length,lib.academy.length]'))
  for n in ['이번 학기 복습','학원별 과정','이번 주 추천']:
   click(n);shot(n);close()
  click('학원별 과정')
  opts=pg.locator('#sheet article input[type=checkbox]')
  opts.nth(0).check();opts.nth(1).check();click('두 과정 비교 (2/2)');shot('12-compare');close()
  pg.locator('[data-view=문제집]').click()
  click('개념');pg.locator('.book').first.click();shot('34-scope')
  click('관련 과정');shot('28-duration');click('단원 다시 선택')
  pg.get_by_label('수업 단원').select_option(index=1)
  pg.get_by_label('시작 쪽').fill('12');pg.get_by_label('마지막 쪽').fill('16')
  click('선택 범위로 과외')
  f=tutor();assert '12~16쪽' in f.locator('summary').first.inner_text()
  shot('35-unit');click('뒤로',f)
  assert pg.locator('main').inner_text().startswith('고2')
 def graph():
  click('그래프 질문');shot('11-graph');click('그림과 함께 질문')
  f=tutor()
  f.get_by_role('img',name='학습 자료.jpg').wait_for()
  assert '얼마나' in f.get_by_role('textbox',name='쌤에게 질문').input_value()
  shot('20-transfer');click('뒤로',f)
  click('그래프 질문');click('직접 풀기')
  pg.get_by_label('나의 답').fill('7');click('답 확인');shot('37-wrong')
  click('기초 보충');shot('39-hint');click('원래 문제로')
  click('이 문제로 질문');f=tutor()
  a=f.get_by_role('textbox',name='쌤에게 질문');a.fill('2');click('연습 답 확인',f)
  f.get_by_text('정답이에요.',exact=False).first.wait_for()
  shot('97-grade');click('뒤로',f);click('오답 다시 보기');shot('63-history')
  assert '남은 오답이 없습니다' in pg.locator('#sheet').inner_text()
  close();pg.reload();pg.get_by_text('지난 질문을 이어서 볼까요?').wait_for();shot('03-resume');click('계속하기')
  assert '처음 답 7' in pg.locator('#sheet').inner_text()
  click('수업 끝내기');shot('18-summary');click('내 수업에 기록')
 def papers():
  pg.get_by_label('학교 이름').fill('테스트학교');pg.get_by_label('지역 · 동명 학교 구분').fill('서울');click('저장하기')
  pg.locator('[data-view=학교족보]').click();click('시험지 추가')
  pg.get_by_label('내 시험지 PDF').set_input_files({'name':'practice.pdf','mimeType':'application/pdf','buffer':data})
  pg.get_by_label('문항 번호와 쪽').fill('1=1, 2=2');click('시험지 등록')
  pg.get_by_role('button',name='테스트학교 ·',exact=False).first.click()
  shot('17-shelf');click('2번');pg.get_by_text('2번 · 2 / 2쪽').wait_for();shot('58-pdf')
  click('선택 영역으로 질문');f=tutor();f.get_by_role('img',name='학습 자료.jpg').wait_for()
  assert '2쪽 2번' in f.locator('summary').first.inner_text()
  shot('58-crop');click('뒤로',f);click('교재와 조합');pg.locator('input[type=checkbox]').first.check()
  click('범위 확정');pg.get_by_text('1개 사용 가능',exact=False).wait_for();shot('59-mix')
  close();pg.locator('[data-view=문제집]').click();pg.locator('.book').first.click()
  click('이 단원에 교재 PDF 연결')
  pg.get_by_label('내 교재 PDF').set_input_files({'name':'copy.pdf','mimeType':'application/pdf','buffer':data})
  pg.get_by_label('문항 번호와 쪽').fill('2=2, 1=1');click('교재 문항 등록')
  pg.get_by_label('시작 쪽').fill('2');click('범위 첫 문항 열기')
  pg.get_by_text('2번 · 2 / 2쪽').wait_for();shot('35-first');close()
  pg.locator('[data-view=학교족보]').click();click('교재와 조합')
  checks=pg.locator('#sheet input[type=checkbox]');assert checks.count()==2
  for x in checks.all():x.check()
  click('범위 확정');pg.get_by_text('2개 사용 가능 · 0개 제외 · 중복 제외 2문항',exact=True).wait_for();shot('59-unique')
 def budget():
  pg.locator('nav [data-view=함께]').click();click('함께 수강 계획 만들기')
  pg.get_by_label('참여 인원').select_option('3');pg.locator('#sheet summary').click()
  assert '16,666원' in pg.locator('#sheet').inner_text()
  assert pg.evaluate('Array.from({length:10},(_,i)=>shares(50000,i+1).reduce((a,b)=>a+b)).every(x=>x===50000)')
  shot('71-split');click('계획 저장');click('조건 보기');shot('72-room');click('모집 마감')
  pg.locator('nav [data-view=용돈미션]').click();click('미션 만들기');click('미션 시작')
  click('오늘 문제 풀기');pg.get_by_label('나의 답').fill('2');click('답 확인');click('답 확인');close()
  pg.locator('nav [data-view=용돈미션]').click()
  assert '1 / 5개' in pg.locator('main').inner_text()
  shot('81-progress');click('응원 요청 보기');shot('79-share')
 def periods():
  for name in ['2주 기본','3주 내신','4주 방학','2주 복습']:
   click(name);shot(name);click('과정 시작');code=pg.locator('#sheet strong').inner_text().split()[-1]
   click('문제 풀기');pg.get_by_label('나의 답').fill('2');click('답 확인');close()
   pg.evaluate('scrollTo(0,0)');click('전체 메뉴');click('인쇄 자료 찾기');pg.get_by_label('학습지 수업 번호').fill(code);click('찾기')
   shot('44-code');click('다음 주로');assert '2주 ·' in pg.locator('#sheet').inner_text()
   close()
 def ranking():
  click('이번 주 추천');click('인기 집계 참여 켜기');click('닫기')
  pg.locator('[data-view=문제집]').click();pg.locator('.book').first.click()
  click('선택 범위로 과외');f=tutor();click('뒤로',f)
  pg.locator('nav [data-view=홈]').click();click('이번 주 추천')
  pg.get_by_text('이번 주 인기 과정',exact=True).wait_for()
  pg.get_by_text('1위 · 1회 시작',exact=False).first.wait_for();shot('26-rank')
  pg.locator('#sheet .book').first.click();shot('32-bottom');click('닫기')
  pg.get_by_text('이번 주 인기 과정',exact=True).wait_for();close()
  pg.locator('nav [data-view=함께]').click();click('함께 수강 계획 만들기')
  pg.get_by_label('한 반 수강료').fill('0');click('계획 저장');click('조건 보기')
  click('모집방 등록');click('등록 확인');click('모집 마감');click('0원 부담 동의')
  shot('75-confirm');click('내 수업에 등록');pg.get_by_text('공동 수강 · ',exact=False).first.wait_for();click('내 단계 완료');pg.get_by_text('나의 진도 1 /',exact=False).wait_for();shot('75-private')
 def scroll():
  for w in [360,390,414]:
   pg.set_viewport_size({'width':w,'height':844})
   pg.evaluate('scrollTo(0,0)')
   assert pg.evaluate("getComputedStyle(document.querySelector('h1')).lineHeight==='34px' && document.querySelector('#search').getBoundingClientRect().height===40")
   assert pg.evaluate('document.documentElement.scrollWidth<=innerWidth')
   pg.evaluate('scrollTo(0,500)');pg.wait_for_timeout(400)
   assert pg.locator('nav').evaluate('e=>e.getBoundingClientRect().top>=innerHeight')
   assert not pg.locator('.tabs').is_visible() and pg.locator('#subjects').is_visible()
   pg.evaluate('scrollTo(0,0)');pg.wait_for_timeout(350)
   click('1:1 쌤 열기');f=tutor()
   assert f.get_by_role('button',name='보내기',exact=True).is_disabled()
   click('뒤로',f);pg.locator('iframe').wait_for(state='detached')
 for task in [school,profile,graph,papers,budget,periods,ranking,scroll]:
  pg=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
  pg.set_default_timeout(9000)
  pg.on('pageerror',lambda e:print('JS_ERROR',str(e)))
  pg.route('**/api.openai.com/**',lambda r:r.abort())
  try:
   pg.goto(base,wait_until='domcontentloaded')
   if task not in [school,profile,papers]:close()
   task();print('ACCEPTED',task.__name__,flush=True)
  except Exception as e:
   print('BROKEN',task.__name__,str(e)[:450]);traceback.print_exc()
   errors.append(task.__name__);shot('failure-'+task.__name__)
  finally:pg.close()
 b.close()
assert not errors,errors
