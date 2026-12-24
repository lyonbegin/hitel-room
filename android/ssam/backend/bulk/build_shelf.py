#!/usr/bin/env python3
"""분류표 CSV를 책방 자료(shelf)로 바꾼다. 모든 줄이 과목 하나, 과정 하나, 상황 하나에 반드시 들어간다.

    python3 backend/bulk/build_shelf.py 있는것만.csv shelf.json     # 실제 자료 (저장소에 올리지 않는다)
    python3 backend/bulk/build_shelf.py --sample app/src/androidTest/assets/sample-shelf.json   # 지어낸 책으로 만든 견본

코너 이름·별명·문구·화면 순서(texts, levels, subjects, courses, moods, sections)는 처음 한 번 SQL에 넣는 값이고,
그 뒤로는 SQL이 원본이다. 화면을 바꾸려면 SQL을 고친다.
"""
import collections,csv,json,random,re,sys,unicodedata
C=collections.Counter
R=lambda p:re.compile(p,re.I)

# 위에서부터 먼저 맞는 상황에 넣는다
RULES=[
('대학·전문',R('유체역학|전자기학|유기화학|선형대수|다변수|정역학|반도체|생물정보|컴퓨터 ?비[전젼]|국제(경영|무역)|수리생물|수목생리|항공정비|음소론|분자 오비탈|입체 화학|알켄|맥스웰|가우스|노광|CSS|Import & Pin|신약|미적분학|비즈니스문해|이론수학대전|그래프이론|의통|정보과학|Postech|KAIST|강의안|산림피해|물리학1\\+10판|창의 물리|Ch\\.5-8')),
('올림피아드·심화',R('KMO|올림피아드|셈본|코카서스|각대칭|수의 분할|경시')),
('실전 모의고사',R('모의고사|모의평가|학력평가|실모|모고|하프타임|디코드|저스트|Just Mock|Onset|시즌\\d|[369]모|[69]평|하프 ')),
('우리 학교 시험',R('중간|기말|정기고사|족보|원안|내신|고사 ?시험|고사 ?분|100발|백발백중|단원평가|시험 ?대비|시험범위|데일리테스트|수행평가|평가문제|서술형|알찬 ?수학')),
('영단어·문법',R('voca|보카|워드 ?마스터|word ?master|단어|어휘|불규칙|숙어|문법|grammar|어법|부정사|분사|수여동사|변화 동사|속담|고사성어|한자용어|그래머')),
('국어 작품실',R('청산별곡|상춘곡|사미인곡|속미인곡|난쟁이|이생규장|자전거도둑|메밀꽃|수난이대|서편제|진달래|가시리|동동|만전춘|원가|두류산|눈맞아|김진옥|광야|슬견설|이옥설|수묵정원|추일서정|꽃|고전시가|현대시|비문학|독서 지문|문학|작품|인간문제|음운|단어의 갈래|국치독|독해력')),
('교과서·자습서',R('교과서(?! ?다품| ?개념| ?대수| ?공통수학| ?기하| ?미적)|익힘|지도서|자습서|부교재|셀파')),
('영어 지문실',R('본문|한줄|해석|분석|lesson|unit|워크북 \\d|10단계|듣기|독해|reading|bloom|채점|phonics|구문|YBM|\\d과|analysis|: *[A-Z][a-z]+ |writing|영어')),
('수능 기출·N제',R('자이 ?스토리|마더텅|기출|N ?제|어삼쉬사|쉬삼쉬사|규칙|이해원|씨뮬|KICE|설레임|수능특강|수능완성|수특|수능|FULL ?수록|NOBAE|파급효과|랑데뷰|킬러|킬링|뉴런|드릴|수분감|프리즘|prism|rebirth|적중예감|하이엔드|사관|올픽|저스트|hurdling|newrun|jmt|올림포스 전국')),
('매일 연산',R('수력 ?충전|(?<!의 )(?<!와 )연산|기탄|기초수학')),
('1등급 도전',R('라벨|일품|1? ?등급|절대 ?등급|고쟁이|TOT|에이급|최상위|고난도|최고득점|이것이알짜|심화')),
('유형 반복',R('쎈|ssen|쏀|RPM|알피엠|유형|마플|수매씽|만렙|우공비|수학의 ?신|수학의 ?힘|짱|100제|문제집')),
('개념 잡기',R('개념|정석|바이블|숨마|완자|한끝|하이 ?탑|시발점|세젤쉬|수학의[+ ]*샘|내공|오투|풍산자|올림포스|EBS|Next Step|디딤돌|우공|체크체크|짤강|단권|다품|아샘|Hi ?(High|Math)|하이매쓰|교안|요약|정리|완쏠|생각의 질서|기본서|뉴 ?런|메가스터디|50일|첫수학|미친개념|통합본')),
]

M=lambda p,t:re.search(p,t,re.I)
MATH='쎈|SSEN|개념원리|RPM|라벨|일품|마플|정석|바이블|수력|풍산자|수매씽|만렙|우공비|절대등급|고쟁이|TOT|에이급|개념\\+유형|개념 유형|하이매쓰|Hi ?High|Hi Math|어삼|이해원|규칙|방정식|함수|도형|확률|통계|수열|미적|기하|벡터|다항식|순열|삼각|랑데뷰|그래프|넓이|KMO|김범준|현우진|한석원|이차|연산|수학|수1|수2|조합|인터그리티|킬링캠프'
ENG='[a-z]{4,} [a-z]{2,} [a-z]{2,}|본문분석|한줄해석|Lesson|Unit ?\\d|단어|voca|워드|YBM|영어|어휘|day ?\\d|유형전략|주제파악|제목파악|심경|주장 파악|선택지|문단|하프모|낱말|빠바|데이 1|뜻 - 시험지|Answer \\d|Steve|Humans|Hilltop|Overhearing|Gateway|상세분석'
def subj(x):
    s=x['2022 세부과목'];t=x['t']
    if s=='판정보류':
        for n,p in[('국어','국어|문학|작품|고전|현대시|맞춤법|음운|품사|단어의 갈래|광야|인간문제|국치독|신동문|교열'),('물리학','물리|전자기|역학|맥스웰|He-3'),('화학','화학반응|알켄|화학|반응요약'),('생명과학','생명|유전|미토|멸종|미밍'),('지구과학','지구|마다가스'),('통합과학','과학|탐구'),('한국사','한국사'),('윤리','윤리|성리학|플라톤|Ethics'),('통합사회','사회|시민|교육 ?불|남중국해|토론|플랫폼|정치'),('기술·가정·보건','의통|조리|가정|간호|보건'),('진로','진로|진학|창업|논술'),('정보','컴퓨터|C프|AI|노코드|인공지능')]:
            if M(p,t):return n
        if M(MATH,t):return '수학'
        if M(ENG,t):return '영어'
        return ''
    s=s.replace('미적분1','미적분Ⅰ').replace('미적분2','미적분Ⅱ').replace('영어1','영어Ⅰ') if '공통' not in s else s
    if '공통수학' in s:return '공통수학1·2' if('1' in s and '2' in s) else s[:5]
    for a in['공통영어','공통국어','통합과학','통합사회']:
        if s.startswith(a):return a
    if s.startswith('한국사'):return '한국사'
    return s

def level(x):
    v=x['학교급'];t=x['t']
    if v!='판정보류':return v
    if x['k']=='대학·전문':return '대학'
    if M('고[123]|고등|수능|KICE|모의고사|자이 ?스토리|마더텅|N제|기출|EBS|NOBAE|하프타임|설레임|22 ?개정.*(기하|대수)|수1|수2|미적',t):return '고등'
    if M('중[123]|중학|[123]-[12](?!\\d)|[123] ?학년|쎈|일품|개념원리|만렙|수력',t) and x['s2'] in('수학','','과학','국어','영어'):return '중등'
    if M('초등|초[1-6]|6학년',t):return '초등'
    return '공용'

def gs(x):
    t=x['t'];g=x['학년'];h=x['학기']
    if x['lv']=='고등':
        m=M('고 ?([123])(?!\\d)',t) or M('([123]) ?학년',t);G=m.group(1) if m else ''
        m=M('([12]) ?학기',t) or M('20\\d\\d[) -]+[123] ([12]) ',t);H=m.group(1) if m else ''
        return G,H
    G=g if g in'123456' else '';H=h if h in('1','2') else ''
    if not G:
        m=M('(?<![\\d.-])([1-6])-([12])(?![\\d-])',t)
        if m:G,H=m.group(1),m.group(2)
        else:
            m=M('([1-6]) ?학년',t);G=m.group(1) if m else G
    return G,H

# ---- 화면에 쓰는 이름표 (SQL의 처음 값)
TEXTS={'name':'쌤 책방','search':'무슨 책 찾아요? 예) 쎈 2-1','empty':'여긴 아직 텅 비었어요. 다른 코너로 놀러 가요.','count':'%d개','path':'다음에 뭐 풀지?','pathnote':'이 순서로 가면 덜 울어요','label':'이 책 정체를 알아요','offline':'서버가 잠깐 자리를 비워서, 지난번에 받아 둔 책방을 보여 드려요.'}
LEVELS=[('e','초등'),('m','중등'),('h','고등'),('x','그 밖')]
# 코드, 이름, 코너 별명, 한 줄, 색, 그림
SUBJECTS=[
('math','수학','풀다가 정들었다','안 풀리면 잠깐 쉬었다 와요','1F5C8A','math'),
('eng','영어','읽었는데 뭔 소리지','아는 단어만 있는데 왜 모르겠죠','7A3B52','eng'),
('sci','과학','폭발은 안 합니다','아마도요','2C6E49','sci'),
('soc','사회·역사','라떼는 조선이야','외울 건 많고 왕은 더 많고','8A5A12','soc'),
('kor','국어','작가도 틀리는 문제','작가님은 그런 뜻이 아니었대요','4B4A8F','kor'),
('mix','시험·종합','일단 한판','과목은 펴 보면 알아요','B5483A','mix'),
('univ','대학 전공','미리 온 대학생','벌써 여기까지 왔어요?','33415C','univ'),
('info','정보','컴퓨터가 시켰어요','세미콜론 하나 찾아 삼만 리','00705E','info'),
('lang','한문·외국어','글자가 왜 이래','그림인지 글자인지','8C2F5A','lang'),
('tech','기술가정·진로','커서 뭐 되지','일단 점심부터 먹고 생각해요','5C6B2F','tech'),
('art','음악·미술','쉬는 시간 아님','이것도 시험 봅니다','9A4F9E','art'),
('box','정체불명','정체불명 택배','보낸 사람도 까먹었어요','6B5B4B','box')]
# 코드, 학교급, 짧은 이름, 진짜 이름, 별명, 한 줄, 색
COURSES=[
('e0','e','저학년·전체','초등 저학년·학년 모름','아직은 놀아도 돼','구구단은 노래로 외워요','D98A2B'),
('e3','e','초3','초등 3학년','분수야, 넌 누구냐','피자를 나누다 싸운 사람 손','E0702F'),
('e4','e','초4','초등 4학년','각도기 분실 신고','분명히 필통에 있었는데','C9772B'),
('e5','e','초5','초등 5학년','통분하다 통곡','분모야 제발 하나로 살자','B5483A'),
('e6','e','초6','초등 6학년','비율 좋은 6학년','키 말고 비와 비율이요','8C2F5A'),
('m11','m','1-1','중1 1학기','x가 나타났다','숫자만 나오던 시절은 끝났어요','1F5C8A'),
('m12','m','1-2','중1 2학기','컴퍼스로 피자 그리기','동그라미 하나는 자신 있죠','2C6E49'),
('m21','m','2-1','중2 1학기','일차함수 롤러코스터','오르막이 있으면 기울기가 양수','4B4A8F'),
('m22','m','2-2','중2 2학기','닮았는데 남이래','닮음은 크기가 달라도 괜찮아요','00705E'),
('m31','m','3-1','중3 1학기','루트 씌운 날','숫자도 가끔은 지붕이 필요해요','7A3B52'),
('m32','m','3-2','중3 2학기','사인 받으러 왔어요','연예인 말고 삼각비요','8A5A12'),
('m0','m','학기 모름','중등 학기 모름','어느 반이더라','일단 앉고 보는 전학생들','33415C'),
('hm1','h','공통수학1','고1 1학기 · 공통수학1','다항식, 길어도 너무 길어','한 줄에 다 안 들어가요','1F5C8A'),
('hm2','h','공통수학2','고1 2학기 · 공통수학2','도형, 좌표를 만나다','원에게도 주소가 생겼어요','2C6E49'),
('halg','h','대수','대수 (예전 수학Ⅰ)','로그인 실패','비밀번호 말고 로그를 찾으세요','4B4A8F'),
('hcal1','h','미적분Ⅰ','미적분Ⅰ (예전 수학Ⅱ)','극한 직업','오늘도 0에 가까워지는 중','B5483A'),
('hprob','h','확률과 통계','확률과 통계','어차피 반반 아닌가요','되거나, 안 되거나','00705E'),
('hcal2','h','미적분Ⅱ','미적분Ⅱ (예전 미적분)','극한 직업 2','속편이 더 무섭습니다','8C2F5A'),
('hgeo','h','기하','기하','벡터 방향치 구조대','화살표만 따라오세요','8A5A12'),
('hmx','h','수학 종합','고등 수학 종합','수학이 한꺼번에 왔다','공통부터 논술까지 다 섞였어요','33415C'),
('heng','h','영어','고등 영어','읽었는데 뭔 소리지','해석은 됐는데 이해가 안 돼요','7A3B52'),
('hkor','h','국어','고등 국어','작가도 틀리는 문제','시인은 그냥 배고팠을지도','4B4A8F'),
('hsci','h','과학','고등 과학','폭발은 안 합니다','물·화·생·지 총출동','2C6E49'),
('hsoc','h','사회·역사','고등 사회·역사','라떼는 조선이야','왕 이름 외우다 왕 될 뻔','8A5A12'),
('hetc','h','시험·그 밖','고등 시험·그 밖','일단 한판','과목 안 적힌 모의고사가 여기 있어요','B5483A'),
('xmath','x','수학','학년 모르는 수학','나이는 숫자에 불과해','그 숫자를 우리가 모릅니다','1F5C8A'),
('xeng','x','영어','학년 모르는 영어','헬로, 근데 누구세요','단어장과 지문이 많아요','7A3B52'),
('xkor','x','국어','학년 모르는 국어','청산에 살어리랏다','얄리얄리 하다 시험 끝','4B4A8F'),
('xsci','x','과학','학년 모르는 과학','실험복은 어디에','가설만 있고 학년이 없어요','2C6E49'),
('xsoc','x','사회·역사','학년 모르는 사회·역사','지도 밖으로 나온 지도','세계를 한 칸에 모았어요','8A5A12'),
('xinfo','x','정보','정보','컴퓨터가 시켰어요','껐다 켜면 될 거예요','00705E'),
('xlang','x','한문·외국어','한문·외국어','글자가 왜 이래','그림인지 글자인지','8C2F5A'),
('xtech','x','기술가정·진로','기술가정·진로','커서 뭐 되지','일단 점심부터 먹고 생각해요','5C6B2F'),
('xart','x','음악·미술','음악·미술','쉬는 시간 아님','이것도 시험 봅니다','9A4F9E'),
('xmix','x','종합','학년 모르는 종합 자료','누가 두고 갔어요','주인 찾는 문제지들','B5483A'),
('xuniv','x','대학','대학 전공','미리 온 대학생','벌써 여기까지 왔어요?','33415C'),
('xbox','x','정체불명','제목으로는 정체를 알 수 없음','정체불명 택배','뜯어보기 전엔 아무도 몰라요','6B5B4B')]
# 코드, 쉬운 이름, 별명, 한 줄, 색
MOODS=[
('concept','개념','기억이 리셋됐을 때','분명히 배웠는데 처음 봐요','E3F1EA'),
('type','유형','알았는데 왜 틀려','손이 머리를 못 따라와요','E2ECFA'),
('top','심화','쉬운 건 이제 하품','어려운 거 내놔요','EBE5F6'),
('calc','연산','손가락 준비운동','7 곱하기 8에서 멈칫한 사람','FCEBCB'),
('school','내신','시험 D-3 비상벨','벼락도 치는 요령이 있어요','F7E1DA'),
('past','수능 기출','수능이 말을 건다','작년 문제가 올해도 인사해요','DDEBF0'),
('mock','모의고사','시계랑 싸우기','시계가 이긴 적이 더 많대요','F3E0E8'),
('word','단어·문법','외워야 산다','어제 외운 거 다 어디 갔죠','FFF1CC'),
('read','지문','지문이 나를 읽네','한 줄씩 끊으면 덜 무서워요','E8EEDC'),
('lit','작품','시인님 왜 그러셨어요','밤에 읽으면 더 슬퍼요','E9E1F2'),
('book','교과서','교과서 어디 뒀더라','사물함 맨 아래에 있을걸요','EFE8DE'),
('sheet','학습지','딱 한 장만','그러다 다섯 장 풀어요','E6F0F2'),
('deep','심화 탐구','선생님도 검색하는 문제','여긴 진짜 어려워요','DCE3EC'),
('what','정체불명','이건 뭐지','아는 사람 손 들어 주세요','ECE7E1')]
MCODE={'개념 잡기':'concept','유형 반복':'type','1등급 도전':'top','매일 연산':'calc','우리 학교 시험':'school','수능 기출·N제':'past','실전 모의고사':'mock','영단어·문법':'word','영어 지문실':'read','국어 작품실':'lit','교과서·자습서':'book','단원별 학습지':'sheet','올림피아드·심화':'deep','대학·전문':'deep','제목 확인 필요':'what'}
# 종류, 제목, 덧붙임, 값(JSON), 보일 학교급('' = 모두)
SECTIONS=[
('ride','','',{},''),
('moods','오늘 상태가 어때요?','솔직하게 골라요',{'max':6},''),
('path','다음에 뭐 풀지?','이 순서로 가면 덜 울어요',{'moods':['concept','type','top']},''),
('mine','펴 둔 책','어디까지 했더라',{},''),
('series','이름만 들어도 아는 애들','전학 온 책도 있어요',{'max':12},''),
('shelf','여기 있는 책','많이 모인 순서예요',{'max':6},''),
('subjects','과목 전부 모여라','하나도 안 뺐어요',{},''),
('box','정체불명 택배','하나 뜯어 볼까요?',{},'')]

SER=[(a,R(p)) for a,p in [
('개념원리 RPM','RPM|알피엠'),('개념원리','개념원리'),('라이트쎈','라이트 ?쎈|라이트쎈'),('베이직쎈','베이직 ?쎈'),('쎈연산','쎈 ?연산'),('개념쎈','개념 ?쎈|쎈 ?개념'),('쎈','쎈|SSEN'),('더 개념 블랙라벨','더 ?개념 ?블랙|the 개념 블랙'),('블랙라벨','블랙 ?라벨'),
('유형만렙','유형 ?\\+? ?만렙'),('만렙','만렙(?! ?찍)'),('개념+유형 최상위탑','최상위 ?탑'),('개념+유형 라이트','(개념|플러스).{0,4}유형.{0,14}라이트'),('개념+유형 파워','(개념|플러스).{0,4}유형.{0,14}파워'),('개념+유형','개념 ?(플러스|\\+|＋|_)? ?유형|개뿔'),
('절대등급','절대 ?등급'),('일등급 수학','일등급'),('1등급 만들기','1 ?등급 ?_?만들기'),('일품','일품'),('마플 시너지','마플 ?시너지'),('마플 교과서','마플 ?교과서'),('마플','마플'),
('자이스토리','자이 ?스토리'),('마더텅','마더텅'),('풍산자','풍산자'),('실력 정석','실력.{0,6}정석'),('기본 정석','기본.{0,8}정석'),('수학의 정석','정석'),('수학의 바이블','바이블'),('수력충전','수력 ?충전'),
('완자 기출픽','기출 ?픽'),('완자','완자'),('수매씽','수매씽'),('숨마쿰라우데','숨마'),('우공비','우공비'),('내공의 힘','내공의 ?힘'),('고쟁이','고쟁이'),('EBS 올림포스 고난도','올림포스.{0,8}고난도'),('EBS 올림포스 유형편','올림포스.{0,8}유형편'),('EBS 올림포스','올림포스'),
('EBS 수능특강','수능특강|수특'),('EBS 50일 수학','50 ?일 ?수학'),('EBS 개념완성','개념완성.{0,12}(통합|물리|화학|생명|지구)|EBS.{0,6}개념완성'),('수능 기출의 미래','기출의 ?미래'),('기출의 파급효과','파급효과'),
('최상위','최상위'),('디딤돌','디딤돌'),('메가스터디 N제','메가스터디.{0,8}N ?제'),('메가스터디','메가스터디'),('수학의 신','수학의 ?신'),('수학의 힘','수학의 ?힘'),('수학의 샘','수학의[ +]*샘'),('개념루트','개념 ?루트'),('해결의 법칙','해결의 ?법칙'),('짤강','짤강'),('개념ZIP','개념[. ]*ZIP'),('유형ZIP','유형 ?ZIP'),('유형반복R','유형 ?반복 ?r'),
('최강 TOT','TOT'),('오투','오투'),('하이탑','하이 ?탑'),('랑데뷰','랑데뷰'),('100발 100중','100 ?발|백발백중'),('세젤쉬','세젤쉬'),('체크체크','체크체크'),('에이급','에이급'),('어삼쉬사','[어쉬]삼쉬사'),('4의 규칙','4의 ?규칙'),('이해원 N제','이해원'),('KICE Anatomy','KICE Anatomy'),('N기출','N ?기출'),('Full수록','Full ?수록'),('설레임 기출분석집','설레임'),('하프타임 모의고사','하프타임'),('김범준 모의고사','김범준'),('워드마스터','워드 ?마스터|word ?master'),('능률보카','능률 ?(보카|voca)'),('짱 시리즈','짱 ?(쉬운|중요한)'),('Hi High','Hi ?High(?! ?School)'),('하이매쓰','하이매쓰'),('아샘','아샘'),('완쏠','완쏠'),('시발점','시발점'),('셀파','셀파'),('한끝','한끝'),('내신콘서트','내신콘서트'),('씨뮬','씨뮬'),('생각의 질서','생각의[ +]*질서'),('교과서 다품','다품'),('적중예감','적중예감'),('N수학 3020','N수학 3020'),('Reading Booster','Reading Booster')]]
# 이름만으로 쓰임이 분명한 시리즈
SMOOD={'유형반복R':'type','Reading Booster':'read','능률보카':'word','워드마스터':'word','개념+유형':'type','하프타임 모의고사':'mock','김범준 모의고사':'mock','내신콘서트':'school','100발 100중':'school','수력충전':'calc','쎈연산':'calc'}
SCI=R('과학|물리|화학|생명|생물|지구|역학|물질|세포|전자기|강수')
def subject(x):
    s=x['s2'];lv=x['lv']
    if lv=='대학':return 'univ'
    if lv=='초등' and s=='진로':s=''
    if not s:return 'box' if x['k']=='제목 확인 필요' else 'mix'
    for code,p in (('info','정보|데이터|컴퓨터'),('math','수학|미적|대수|기하|확률|수리'),('eng','영어'),('lang','한문|일본어|중국어'),('kor','국어|문학|독서|화법|언어|작문')):
        if re.search(p,s):return code
    if SCI.search(s):return 'sci'
    if re.search('사회|한국사|윤리|세계|역사|지리|경제|정치|법',s):return 'soc'
    return 'art' if re.search('음악|미술',s) else 'tech'
def course(x):
    lv,s,k=x['lv'],x['s2'],x['subject']
    if k=='univ':return 'xuniv'
    if lv=='초등':return 'e'+x['g'] if x['g'] in('3','4','5','6') else 'e0'
    if lv=='중등' and k!='box':return 'm'+x['g']+x['h'] if x['g'] in('1','2','3') and x['h'] else 'm0'
    if lv=='고등' and k!='box':
        if k=='math':
            many=len(re.findall('공통수학[12]|대수|미적분[ⅠⅡ]',s))>1 or '·' in s
            if many or s.startswith('고급') or '논술' in s or '인공지능' in s or '경제' in s:return 'hmx'
            for c,p in (('hm1','공통수학1'),('hm2','공통수학2'),('halg','대수|수학Ⅰ$'),('hcal1','미적분Ⅰ|수학Ⅱ$'),('hcal2','미적분'),('hprob','확률'),('hgeo','기하')):
                if re.search(p,s):return c
            return 'hmx'
        return {'eng':'heng','kor':'hkor','sci':'hsci','soc':'hsoc'}.get(k,'hetc')
    return 'x'+k
def clean(t):
    t=re.sub(r'(?i)talkfile|iteach4u|\(?pdf ?파일\)?|\.?\bpdf\b|\.hwp|\.indb?d?.*$|-?\s*unlocked|password[ -]*(removed)?|잠금[ -]*해제됨?|compressed|압축됨|\(보안\)|스캔본|-?복사|@\w+','',t)
    t=re.sub(r'\b\d{8,}\b','',t);t=re.sub(r'[ _-]+\d{6}[ _-]+\d{6}\b','',t);t=re.sub(r'\+',' ',t) if '개념+유형' not in t else t
    t=re.sub(r'_',' ',t);t=re.sub(r'\(\s*\)|\[\s*\]','',t);t=re.sub(r'\s*-\s*(?=-|$)','',t);t=re.sub(r'\s+',' ',t)
    return t.strip(' -_.,·')
def edition(t):
    m=re.search(r'(20)?(22|15|09)\s*(년)?\s*개정',t);return m.group(2)+'개정' if m else ''
def part(t):
    if re.search('빠른|빠답',t):return '빠른 정답'
    if re.search('해설|정답|답지|풀이|해답|\\b답\\b',t):return '정답·해설'
    if re.search('교사용|선생님|teacher|강의용|교안',t,re.I):return '교사용'
    if re.search('워크북|부록|테스트북|test ?book|따라쓰기|복습책|평가책|단어장',t,re.I):return '부록·워크북'
    if re.search('분석|변형|한줄|어휘|오답',t):return '분석·변형'
    if re.search(r'단원|\d+\s*[.강]\s*[가-힣]|\d+\s*[~-]\s*\d+\s*(p|쪽)|part|파트|\d+p|방정식|함수|도형|부등식|소인수|다항식|닮음|삼각비|순열|수열|극한',t,re.I):return '단원별'
    return '본책'
COURSE={c[0]:c for c in COURSES};SUB={s[0]:s for s in SUBJECTS};MOOD={m[0]:m for m in MOODS}
def build(rows):
    out=[]
    for r in rows:
        t=unicodedata.normalize('NFKC',r['원문 제목']).replace('�','');x={'t':t,'2022 세부과목':r['2022 세부과목'],'학교급':r['학교급'],'학년':r['학년'],'학기':r['학기']}
        k='';s0=x['2022 세부과목'];lang=lambda p:re.search(p,s0)
        en=bool(lang('영어'));ko=bool(lang('국어|문학|독서|화법|언어|작문')) and not en;un=s0=='판정보류'
        ma=not(en or ko or un)
        for n,p in RULES:
            if n=='영어 지문실' and not(en or un):continue
            if n=='국어 작품실' and not(ko or un):continue
            if n=='영단어·문법' and ma and not lang('한문|일본어|중국어'):continue
            if n=='유형 반복' and re.search('개념편|개념 ?책',t):continue
            if p.search(t):k=n;break
        if not k:
            words=re.sub(r'\.pdf|talkfile|iteach4u|compressed|unlocked|password|removed|복사|수정|최종|본|이미지|이름 ?없는 ?노트북|스크린샷|스캔|문서|제목|입력|오전|오후|새 폴더|image|ebs|for\d+|병합됨|indb|indd|\W|\d|_','',t,flags=re.I)
            k='제목 확인 필요' if un and (len(words)<3 or x['학교급']=='판정보류') else '영어 지문실' if en else '국어 작품실' if ko else '단원별 학습지'
        x['k']=k;x['s2']=subj(x);x['lv']=level(x);x['g'],x['h']=gs(x)
        if x['s2'] and k=='제목 확인 필요':k=x['k']='단원별 학습지'
        x['subject']=subject(x);x['course']=course(x);x['mood']=MCODE[k]
        if x['subject']=='box':x['mood']='what';x['course']='xbox'
        x['series']=next((a for a,p in SER if p.search(t)),'') if x['subject'] not in('box','univ') else ''
        x['title']=clean(t);x['edition']=edition(t);x['part']=part(t);x['id']=r['문서 ID'];x['no']=int(r['번호']);out.append(x)
    groups=collections.OrderedDict()
    for x in out:
        detail=re.sub(r'[12]$|[12]·.*$','',x['s2']) if x['subject'] in('sci','soc','kor','eng') else ''
        flat=re.sub(r'\W','',x['title']).lower()
        key=('s',x['series'],x['course'],x['subject'],detail) if x['series'] else ('t',x['course'],x['subject'],flat or x['id'])
        groups.setdefault(key,[]).append(x)
    books=[];items=[]
    order=sorted(groups.items(),key=lambda z:(-len(z[1]) if z[0][0]=='s' else 0,z[0][0]=='t',z[1][0]['no']))
    for n,(key,xs) in enumerate(order,1):
        f=xs[0];c=COURSE[f['course']]
        if key[0]=='s':
            place={'m0':'중등','e0':'초등','hmx':'고등','hetc':'고등'}.get(f['course'],('중' if c[1]=='m' else '')+c[2] if c[1]!='x' else '')
            if c[1]=='h' and key[4]:place=''
            title=' '.join(w for w in (f['series'],place,key[4]) if w)
        else:title=f['title'] or '이름표 없는 책 %s'%f['no']
        mood=SMOOD.get(f['series']) or C(x['mood'] for x in xs).most_common(1)[0][0]
        eds=[e for e,_ in C(x['edition'] for x in xs if x['edition']).most_common()]
        books.append([n,title,f['series'],f['subject'],f['course'],mood,' '.join(sorted(set(eds),reverse=True)),C(x['s2'] for x in xs).most_common(1)[0][0]])
        rank={'본책':0,'교사용':1,'정답·해설':2,'빠른 정답':3,'부록·워크북':4,'분석·변형':5,'단원별':6}
        for x in sorted(xs,key=lambda x:(rank[x['part']],x['title'])):items.append([x['id'],n,x['title'] or '이름표 없음 %d'%x['no'],x['part'],x['no']])
    return books,items
def shelf(books,items):
    return {'texts':TEXTS,'levels':[list(l) for l in LEVELS],'subjects':[list(s) for s in SUBJECTS],'courses':[list(c) for c in COURSES],'moods':[list(m) for m in MOODS],'sections':[list(s) for s in SECTIONS],'books':books,'items':items}
def sample():
    rnd=random.Random(4);names={'concept':['새싹 개념','차근차근 원리','처음 수학'],'type':['유형 사냥꾼','손에 착 유형'],'top':['끝판왕','한라산 심화'],'calc':['하루 셈'],'past':['지난 문제집'],'mock':['별똥별 모의고사'],'word':['냠냠 단어'],'read':['지문 돋보기'],'lit':['밤에 읽는 작품'],'school':['우리 반 시험지'],'book':['견본 교과서'],'sheet':['쪽지 문제'],'deep':['깊은 우물']}
    use={'math':['concept','type','top','calc','school'],'eng':['word','read','school'],'kor':['lit','school'],'sci':['concept','type','sheet'],'soc':['concept','sheet'],'mix':['mock','past'],'info':['sheet'],'lang':['word'],'tech':['sheet'],'art':['sheet'],'univ':['deep'],'box':['what']}
    of=lambda c:{'heng':'eng','hkor':'kor','hsci':'sci','hsoc':'soc','hetc':'mix'}.get(c,'math') if c[0]!='x' else c[1:]
    books=[];items=[];n=0;no=0
    for c in COURSES:
        subs=[of(c[0])]+(['eng','sci'] if c[1] in 'em' else [])
        for s in subs:
            for m in use[s]:
                for name in names.get(m,['?','2027 1','제목 없음']):
                    n+=1;title=name if s=='box' else name+' '+c[2]+('' if s=='math' or c[1] in 'hx' else ' '+SUB[s][1]);books.append([n,title,'' if s in('box','univ') else name,s,c[0],m,rnd.choice(['','22개정','22개정 15개정']),SUB[s][1]])
                    for p in ['본책','정답·해설','부록·워크북','단원별'][:1 if s=='box' else rnd.randint(1,4)]:no+=1;items.append([str(100000+no),n,title+('' if p=='본책' else ' '+p),p,no])
    return books,items
if __name__=='__main__':
    if sys.argv[1]=='--sample':b,i=sample();dst=sys.argv[2]
    else:b,i=build(list(csv.DictReader(open(sys.argv[1],encoding='utf-8-sig'))));dst=sys.argv[2]
    d=shelf(b,i);json.dump(d,open(dst,'w',encoding='utf-8'),ensure_ascii=False,separators=(',',':'))
    by=C(x[1] for x in i);co=C();su=C();mo=C()
    for x in b:co[x[4]]+=by[x[0]];su[x[3]]+=by[x[0]];mo[x[5]]+=by[x[0]]
    assert len({x[0] for x in i})==len(i) and sum(co.values())==sum(su.values())==len(i)
    print('자료',len(i),'책',len(b));print({COURSE[c][2] if COURSE[c][1]!='x' else COURSE[c][3]:co[c] for c in COURSE});print({SUB[s][1]:su[s] for s in SUB});print({MOOD[m][1]:mo[m] for m in MOOD})
