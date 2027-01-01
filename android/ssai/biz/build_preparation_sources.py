import csv,json,re
from collections import Counter
from pathlib import Path
root=Path('v10')
tasks={r['업무ID']:r for r in csv.DictReader(open(root/'01_업무정의_163개.csv',encoding='utf-8-sig'))}
rows=list(csv.DictReader(open(root/'03_준비자료_목록.csv',encoding='utf-8-sig')))
old_to_id={int(t['기존ID(0부터)']):t['업무ID'] for t in tasks.values()}
def classify(t,name):
 dom=t['대분류']; i=t['업무ID']
 def has(*xs):return any(x in name for x in xs)
 def official(provider,menu,url,note='공식 공개 안내 기준; 회원권한·자료 제공범위 확인 필요'):
  return dict(mode='공식 조회 후 가져오기',provider=provider,menu=menu,url=url,note=note)
 def internal(provider='사업자 보유 자료',menu='비즈 → 자료 관리 또는 업무별 증빙 첨부',note='사용자 입력·엑셀·PDF·사진으로 수집; 실제 원문 확인'):
  return dict(mode='직접 입력/파일',provider=provider,menu=menu,url='',note=note)
 ref=re.match(r'^(\d+)(?:~(\d+))?번',name)
 if ref:
  ids=[old_to_id[n] for n in range(int(ref.group(1)),int(ref.group(2) or ref.group(1))+1)]
  return dict(mode='기존 업무 확인/재사용',provider='SSAI 관련 업무',menu=' · '.join(k+' '+tasks[k]['기존 세부 항목'] for k in ids),url='',note='원본 0부터 시작하는 기존ID 대조 완료. 관련 업무의 준비자료·결과물을 확인하고 사용자 승인 후 재사용',relatedTaskIds=ids)
 if has('인증 수단','인증정보','인증값','본인 인증','수임정보','위임정보','계정 권한','계정·사업자·개발자','권한과 이용','접근 권한','촬영권한','등록 권한','광고주 인증'):
  return dict(mode='사용자 직접 인증/승인',provider='해당 기관 또는 서비스',menu='비즈 → 기관 연결 후 공식 로그인',url='',note='인증서·비밀번호·OTP를 자료함 또는 AI에 입력하지 않음')
 if has('사업자등록증','사업자등록정보','사업자등록·과세유형','사업자등록번호','사업자·대표자'):
  return official('홈택스','사업자등록증명 및 사업자 정보 확인','https://www.hometax.go.kr/')
 if has('전자세금계산서','매출·매입 세금계산서','세금계산서','카드·현금영수증') and not has('종이'):
  return official('홈택스','계산서·영수증·카드 → 전자세금계산서 및 사업용 카드·현금영수증 조회','https://www.hometax.go.kr/','거래 유형별 공식 자료 확인, 혼합 자료는 별도 대조')
 if has('보험료 고지','보험 고지','보험 산출','공단 고지','보수월액','보험가입 기간','보험별 가입'):
  return official('건강보험 EDI / 4대사회보험','받은문서 → 보험료 고지(산출)내역서 또는 가입자 명부','https://edi.nhis.or.kr/','가입기간·보수월액·실제 급여는 서로 대조')
 if has('사업장관리번호','직원 명단','직원 기본정보','자격취득','취득·상실','근로자 식별정보'):
  return official('4대사회보험','사업장 로그인 → 사업장 가입자 명부','https://www.4insure.or.kr/','실제 입사·퇴사 및 인사자료는 사업자 자료와 대조')
 if has('은행내역','은행·카드 내역','은행·카드','입금기록','차임 납입','지급내역','입출금','이체 총액','납입증빙'):
  return internal('사업용 은행·카드사 자료','해당 은행 거래내역 조회/내보내기 → 자료함','은행·수취인·개인 계좌자료는 권한과 개인정보 확인 후 가져오기')
 if dom=='세무' and has('신고서','신고내역','접수증','납부서','납부','환급','원천징수영수증','고지','중간예납','선납세액','처분서','통지','과세유형'):
  return official('홈택스','세금신고 → 해당 세목 신고내역 / 나의 홈택스 → 납부체납','https://www.hometax.go.kr/','작성 대상 신고서와 이전 제출본을 구분; 지방세는 위택스 별도')
 if has('등기사항','법인 등기','법인등기','현 등기','현재 등기','부동산 등기','등기·정관'):
  return official('인터넷등기소','법인·부동산 등기 열람/발급','https://www.iros.go.kr/','정관·주주명부 등 내부자료는 별도 입력')
 if dom=='법무' and has('사건번호','사건기록','상대방 서면','소장 부본','집행권원','송달·확정','송달 관련','공탁'):
  return official('전자소송·전자공탁','나의전자소송 → 나의사건관리·나의문서함 / 공탁은 나의공탁','https://ecfs.scourt.go.kr/','해당 사건 및 당사자 권한 확인; 공탁은 별도 공식 사이트')
 if i in ['B086','B087','B088','B089','B090'] and has('여권','외국인등록','체류','입국일','고용주'):
  return internal('외국인 본인 제공서류·사업주 고용자료','본인 체류 관련 서류 제공 / 권한 있는 고용24·하이코리아 조회','직원 개인 여권·체류정보는 필요한 범위와 권한 확인')
 if i=='B083' and has('연구인력','조직도','연구활동','연구원'):
  return official('기업부설연구소 신고관리시스템','신고내역 확인 및 출력 / 연구 인력 현황','https://www.rnd.or.kr/','등록된 자료와 실제 조직·시설·재직자료 대조')
 if i=='B082' and has('기업정보','벤처','투자','기술력'):
  return official('벤처확인시스템','회원 로그인 → 신청내역·확인서','https://www.smes.go.kr/venturein/auth/login','사업계획·연구개발·재무·투자 증빙은 별도 입력')
 if dom=='행정' and has('기존 허가','기존 증서','허가','접수번호','보완 공문','처리통지','기존 민원','건축물','유효기간'):
  return official('정부24 / 실제 관할기관','MyGOV → 나의 신청내역 → 서비스 신청내역 / 건축물대장','https://www.gov.kr/','기존 허가를 발급한 실제 관할기관과 신청내역 확인')
 if dom=='구인' and has('지원서','지원자','공고','전형','이력서','지원 방법'):
  return internal('SSAI 자체 채용 / 고용24 / 채용 플랫폼','기업회원의 채용·지원현황에서 허용된 자료 내보내기','지원자 자료는 채용 목적과 접근권한 확인; 공개 공고 API가 기업 지원자 조회를 대체하지 않음')
 if dom=='광고' and has('캠페인','광고계정','입찰','전환','광고 주','성과','노출','광고예산'):
  return official('네이버 광고주센터 또는 실제 광고 플랫폼','광고 관리 / 보고서 / 광고 정보 일괄 다운로드','https://ads.naver.com/','실제 플랫폼 및 계정 권한 확인; 보고서·CSV 가져오기')
 if dom=='광고' and has('업체','점포','매장','영업시간','메뉴','주소'):
  return official('네이버 스마트플레이스','내 업체 → 업체정보 / 통계','https://new.smartplace.naver.com/','관리권한 확인; 기타 매장 자료는 내부 입력')
 if dom=='안전·보건관리' and has('위험성평가','TBM','위험평가'):
  return official('산업안전포털 KRAS','나의 위험성평가 → 결과관리','https://portal.kosha.or.kr/kras/my-evaluation/manage','기존 결과와 실제 현장 확인을 별도로 수행')
 if dom=='안전·보건관리' and has('MSDS','유해물질','화학물질'):
  return internal('실제 사용 제품 공급자','공급자 최신 MSDS·제품 목록 등록','안전보건공단 자료는 참고용이며 실제 제품 자료를 대체하지 않음')
 if dom=='안전·보건관리' and has('건강진단','검진','복귀 소견','건강정보','문진'):
  return internal('업무상 적격 검진기관·근로자 제공자료','필요 최소 범위의 업무 적합 소견과 검진 이력','민감 건강정보 별도 보호; AI로 원문 전송하지 않음')
 if dom=='안전·보건관리' and has('측정','성적서','장비·교정','검사'):
  return internal('적격 측정·검사기관 또는 사업장 현장','측정·검사 결과서와 대상 설비 정보 입력','실측·법정검사를 자동화로 대체하지 않음')
 return internal()
result=[]
for r in rows:
 t=tasks[r['업무ID']]
 result.append(dict(taskId=r['업무ID'],inputId=r['준비자료ID'],name=r['자료명'],**classify(t,r['자료명'])))
assert len(result)==538 and len({r['taskId'] for r in result})==163 and len({r['inputId'] for r in result})==538
Path('stage/preparation_sources.json').write_text(json.dumps(result,ensure_ascii=False,separators=(',',':')))
print(Counter(r['mode'] for r in result));print(len(result))
