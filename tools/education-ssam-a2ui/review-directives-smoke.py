#!/usr/bin/env python3
"""SSAM v5 re-review directives: profile, curriculum, resume, search and room settlement."""
import os, sys
from playwright.sync_api import sync_playwright

base=sys.argv[1].rstrip('/')+'/'
home=base+'ssam-demo/home-review/?browse=1'
profile={'schoolId':'s07','school':'등촌중학교','region':'서울 강서구','level':'중','grade':2,'books':[0],'academy':'a1'}

def new_page(browser,width=390,profile_data=None):
    page=browser.new_page(viewport={'width':width,'height':844},is_mobile=True,has_touch=True)
    errors=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.add_init_script("localStorage.setItem('ssam-home-profile-v2',JSON.stringify(%s));sessionStorage.setItem('ssam-profile-deferred','1')"%__import__('json').dumps(profile_data or profile,ensure_ascii=False))
    page.errors=errors
    return page

def goto(page,hash_value):
    page.goto(home+hash_value,wait_until='domcontentloaded')
    page.wait_for_function('window.SSAMCourseCatalog?.count===1476')

def main():
  evidence=os.environ.get('SSAM_REVIEW_EVIDENCE','')
  if evidence:os.makedirs(evidence,exist_ok=True)
  with sync_playwright() as p:
    browser=p.chromium.launch()
    page=new_page(browser)
    goto(page,'#home')
    page.locator('#kb-home .kb-row').first.wait_for()
    rec=page.locator('#kb-rec').inner_text()
    assert '등촌중학교 · 2학년' in rec and '고등 대수' not in rec and '고등 수학' not in rec,rec
    assert '중2' in page.locator('#today').inner_text(),page.locator('#today').inner_text()
    assert '고등 대수' not in page.locator('#kb-home').inner_text()
    assert '대수' not in page.locator('#slides .slide').first.locator('strong').inner_text()
    assert page.locator('#slides .slide').first.locator('img:visible').count()==0
    assert '9788961335973' not in page.locator('#today').inner_html() and '9788928349012' not in page.locator('#today').inner_html()
    if evidence:page.screenshot(path=evidence+'/review-home-390.png',full_page=True)
    page.locator('#subjects [data-index="2"]').click()
    page.wait_for_function("document.querySelector('#kb-rec .kb-profile-rule')?.textContent.includes('영어')")
    page.wait_for_timeout(700)
    assert '수학 ·' not in page.locator('#kb-rec').inner_text()
    assert '고등' not in page.locator('#today').inner_text()
    print('PASS_PROFILE_MIDDLE2_HOME_AND_SUBJECT',flush=True)

    page.locator('#kb-rec [data-sc-action="open"]').first.click()
    page.locator('#section-view .sc-title').wait_for()
    target=page.locator('#section-view .sc-tags').inner_text()
    assert '중2' in target or '중등' in target,target
    assert '고등' not in target
    for course_id,weeks in [('c0743',2),('c0031',4)]:
        page.evaluate('id=>SSAMCourseCatalog.openById(id,true)',course_id)
        page.locator('#section-view .kb-plan h2').wait_for()
        assert page.locator('#section-view .kb-plan h2').inner_text()==f'{weeks}주 학습 계획'
        assert page.locator('#section-view .sc-weeks li').count()==weeks
    internal=page.evaluate("SSAMLibrary.c.find(x=>x[2]==='중등'&&x[3]===2&&x[6].length===1&&x[6][0]==='내신')[0]")
    page.evaluate('id=>SSAMCourseCatalog.openById(id,true)',internal)
    assert page.locator('#section-view .sc-weeks li').count()==3
    assert '시험 범위' in page.locator('#section-view .kb-plan').inner_text()
    assert '겹치는 문항' in page.locator('#section-view .kb-plan').inner_text()
    print('PASS_2_3_4_WEEK_CURRICULUM_AND_PRIORITIES',flush=True)

    page.evaluate("location.hash='#academies'")
    page.locator('#section-view [data-sc-action="academy-groups"]').first.click()
    first=page.locator('.kb-academy-group').first
    first.locator('summary').click()
    assert '조사' in first.inner_text()
    assert first.locator('.sc-ref a, summary~p a').count()>=1
    assert '자체 과정은 포함하지 않습니다' in page.locator('#sc-results').inner_text()
    print('PASS_ACADEMY_SOURCE_GROUPS',flush=True)

    goto(page,'#home')
    page.locator('#q').fill('수학')
    page.locator('#search').evaluate('form=>form.requestSubmit()')
    page.locator('#section-view .cat-head h1').filter(has_text='통합 검색 결과').wait_for()
    assert page.locator('[data-cat-action="result-subject"]').count()==6
    result=page.locator('#section-view').inner_text()
    assert '등촌중학교 2학년 반영' in result and '등촌고등학교' not in result,result
    page.locator('[data-cat-action="result-subject"][data-cat-id="영어"]').click()
    assert '영어' in page.locator('#section-view .cat-tabs').nth(1).inner_text()
    print('PASS_SEARCH_SUBJECT_GRADE_AND_SCHOOL_ID',flush=True)

    goto(page,'#home')
    page.evaluate("show('복습·선행 비교',SSAMCourseCatalog.goalComparison(profile,'수학'))")
    assert page.locator('#sheet .kb-goal-compare>section').count()==2
    assert '고등' not in page.locator('#sheet').inner_text()
    page.locator('#close').click()
    print('PASS_GOAL_COMPARISON_ELIGIBILITY',flush=True)

    page.evaluate("SSAMCourseCatalog.ensureMine('c0743');SSAMHub.sync();SSAMHub.home()")
    resume=page.locator('#learn-home .lh-resume')
    resume.wait_for()
    href=resume.get_attribute('href')
    token=page.evaluate('u=>new URL(u,location.href).searchParams.get("lesson")',href)
    updated=page.evaluate('''token=>{
      const ticket=JSON.parse(sessionStorage.getItem('ssam-lesson-ticket:'+token));
      return SSAMLearning.update(ticket,'thread-resume','마지막 질문을 저장해요.',{status:'review',understood:false,required:true,question:'이어서 확인할까요?',questionId:'q-3',unitId:'unit-2',bookId:'book-1',page:20});
    }''',token)
    assert updated,page.evaluate('token=>({ticket:JSON.parse(sessionStorage.getItem("ssam-lesson-ticket:"+token)),tasks:SSAMLearning.get(0).tasks,linked:SSAMLearning.linked()})',token)
    page.evaluate('SSAMHub.home()')
    text=resume.inner_text();href=resume.get_attribute('href')
    assert 'q-3' in text and '20쪽' in text and '마지막 질문 복원' in text,text
    assert 'questionId=q-3' in href and 'page=20' in href and 'thread=thread-resume' in href
    print('PASS_EXACT_LEARNING_CHECKPOINT_RESUME',flush=True)

    page.evaluate("location.hash='#reminder-settings'")
    page.locator('#rem-settings input[type=time]').wait_for()
    assert '예약 발송은 지원하지 않습니다' in page.locator('#section-view').inner_text()
    page.locator('#rem-settings input[type=time]').fill('06:30')
    page.locator('#rem-settings button').click()
    assert page.evaluate("JSON.parse(localStorage.getItem('ssam-reminder-settings-v1')).time")=='06:30'
    print('PASS_NOTIFICATION_TIME_AND_STATIC_LIMIT',flush=True)

    page.evaluate("location.hash='#together/find'")
    page.locator('#tg-room-search').wait_for()
    page.locator('[data-tg="filter"][data-v="우리 학교"]').click()
    rooms=page.locator('.tg .select')
    assert rooms.count()==1,rooms.all_inner_texts()
    assert '중2 1학기 수학' in rooms.first.inner_text()
    assert '등촌고' not in page.locator('#section-view').inner_text()
    page.locator('#tg-room-search input[name=query]').fill('교과 핵심')
    page.locator('#tg-room-search button').click()
    assert page.locator('.tg .select').count()==1
    print('PASS_ROOM_SCHOOL_ID_BOOK_AND_START_SEARCH',flush=True)

    page.evaluate("location.hash='#together/choose'")
    page.locator('[data-tg="pick"]').first.click()
    page.locator('#tg-total').fill('50001')
    page.locator('#tg-capacity').select_option('4')
    page.locator('[data-tg="go"][data-v="detail"]').click()
    page.locator('.cat-head h1').filter(has_text='수강 조건 확인').wait_for()
    detail=page.locator('#section-view').inner_text()
    assert '50,001원' in detail and '12,501원' in detail and '나머지 1원' in detail,detail
    page.locator('[data-tg="join"]').click()
    for _ in range(3):
        page.evaluate("location.hash='#together/invite'")
        page.locator('[data-tg="add"]').wait_for()
        page.locator('[data-tg="add"]').click()
    page.evaluate("location.hash='#together/bill'")
    page.locator('[data-tg="confirm-final"]').wait_for()
    bill=page.locator('#section-view').inner_text()
    assert '12,501원' in bill and '12,500원' in bill and '합계' in bill and '50,001원' in bill,bill
    page.locator('[data-tg="confirm-final"]').click()
    page.locator('[data-tg="pay-status"]').click()
    assert '결제 대기' in page.locator('#section-view').inner_text()
    stored=page.evaluate("Object.values(JSON.parse(localStorage.getItem('ssam-study-rooms-2')))[0]")
    assert stored['capacity']==4 and stored['total']==50001 and stored['finalConsent'] and not stored.get('paid',False)
    page.evaluate("location.hash='#together/manage'")
    page.locator('[data-tg="drop"]').click()
    stored=page.evaluate("Object.values(JSON.parse(localStorage.getItem('ssam-study-rooms-2')))[0]")
    assert not stored['finalConsent'] and stored['paymentStatus']=='reconsent_required'
    print('PASS_ROOM_TOTAL_CAPACITY_REMAINDER_AND_RECONSENT',flush=True)

    assert page.evaluate('document.documentElement.scrollWidth<=innerWidth+1')
    if evidence:page.screenshot(path=evidence+'/review-directives-390.png',full_page=True)
    assert not page.errors,page.errors
    page.close()
    for width in (360,414):
        page=new_page(browser,width)
        goto(page,'#home')
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth+1')
        assert page.evaluate("getComputedStyle(document.body).getPropertyValue('--indigo').trim().toUpperCase()==='#5055B1'")
        assert page.evaluate("getComputedStyle(document.documentElement).getPropertyValue('--positive').trim().toUpperCase()==='#4DAC27'")
        assert page.evaluate("getComputedStyle(document.documentElement).getPropertyValue('--warning').trim().toUpperCase()==='#EC1F2D'")
        assert page.evaluate("getComputedStyle(document.querySelector('nav [data-nav=home]')).color") == 'rgb(80, 85, 177)'
        if evidence:page.screenshot(path=f'{evidence}/review-home-{width}.png',full_page=True)
        page.evaluate("location.hash='#learning'")
        page.locator('#myclass .lh-tabs .active').wait_for()
        assert page.locator('#myclass .lh-tabs .active').evaluate('e=>getComputedStyle(e).color') == 'rgb(80, 85, 177)'
        assert not page.errors,page.errors
        page.close()
    high={'schoolId':'s01','school':'등촌고등학교','region':'서울 강서구','level':'고','grade':2,'books':[0],'academy':'a1'}
    page=new_page(browser,390,high)
    goto(page,'#home')
    page.locator('#kb-home .kb-row').first.wait_for()
    high_text=page.locator('#kb-rec').inner_text()
    assert '등촌고등학교 · 2학년' in high_text and '중2' not in high_text,high_text
    assert not page.errors,page.errors
    page.close()
    print('PASS_PROFILE_HIGH2_RECOMMENDATIONS',flush=True)

    page=new_page(browser)
    page.route('**/intelligent-ui/**',lambda route:route.fulfill(status=200,content_type='text/html',body='<html><body>수업 연결 확인</body></html>'))
    goto(page,'#academy-detail')
    page.evaluate("SSAMCourseCatalog.openById('c0743',true)")
    page.locator('[data-sc-action="first-lesson"]').click()
    page.wait_for_url('**/intelligent-ui/**')
    assert page.url.split('lesson=')[1] and 'unit=' in page.url
    page.close()
    print('PASS_FIRST_LESSON_OPENS_LESSON_TICKET',flush=True)
    browser.close()
  print('SSAM_REVIEW_DIRECTIVES_SMOKE passed at 360/390/414px',flush=True)

if __name__=='__main__':main()
