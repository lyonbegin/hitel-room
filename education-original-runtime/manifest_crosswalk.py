"""Static crosswalk, not a runtime coverage claim; read input manifests and existing catalog."""
import sys,json,pathlib,zipfile,csv,re,collections
sys.path.insert(0,'education-native-audit')
from split_audit import manifest_nodes
ROOT=pathlib.Path('education-native-audit/installed-sets')
CAT=pathlib.Path('education-ui-shell/assets/screens.tsv')
OUT=pathlib.Path('education-original-runtime')
catalog={r[1]:r for line in CAT.read_text().splitlines() if line and not line.startswith('#') for r in [line.split('|',5)]}
apps={
'com.Classting':('클래스팅','class',('com.Classting.','com.classtinginc.')),
'com.filledu.pulda2':('풀다','pulda',('com.filledu.')),
'com.mathpresso.qanda':('콴다','qanda',('com.mathpresso.',)),
'org.geogebra.android.calculator.suite':('GeoGebra Suite','math',('org.geogebra.',)),
'org.geogebra.math.solver':('GeoGebra Solver','math',('org.geogebra.',)),
'kr.epopsoft.word':('말해보카','vocab',('org.cocos2dx.javascript.',)),
'com.selabs.speak':('스픽','speak',('com.selabs.speak.',)),
'com.education.android.h.intelligence':('Gauth','gauth',('com.gauthmath.','com.gauthmatch.','com.guathmath.','com.ss.android.business.')),
'com.google.android.apps.labs.language.tailwind':('NotebookLM','notes',('com.google.android.apps.labs.language.tailwind.',)),
}
# Explicit activity-name evidence. A mapping is a candidate only, never a confirmed screen match.
rules={
'com.Classting':{'MainActivity':'c_home','LocalFoldersActivity':'','MediaPickerActivity':'','ImagePickerActivity':''},
'com.filledu.pulda2':{'MainActivity':'p_home'},
'com.mathpresso.qanda':{
'MainActivity':'q_home','CameraActivity':'q_camera','CropActivity':'q_crop','EnglishTranslationActivity':'q_translate','ChatActivity':'q_chat',
'ChatReportActivity':'q_report','ChatReviewActivity':'q_review','TeacherProfileActivity':'q_teacher','HistoryTagDetailActivity':'q_tags','CompletedChatActivity':'q_history','TeacherReviewListActivity':'q_review',
'MyScoreWebActivity':'','LocaleActivity':'','LocalStoreActivity':'','LoginActivity':'','TermsActivity':'','NiceCheckPlusActivity':'','SettingActivity':'','NotificationSettingsActivity':'','ServiceActivity':'','FeedbackActivity':'','ProfileStatusMessageActivity':'','ProfileNicknameActivity':'','ContactActivity':'','QalculatorActivity':'','QalculResultActivity':'','ZoomableImageActivity':'','ViewEventActivity':'','ViewEventApplyActivity':'','ViewEventLogActivity':'','ViewEventAcceptActivity':'','ViewNoticeActivity':'','CoinShopActivity':'','SendGarnetActivity':'','ShopCouponDetailActivity':'','ShopCouponListActivity':'','GifticonDetailActivity':'','EmailLoginActivity':'','UserWithDrawActivity':'','LoginSMSActivity':'','MembershipChangeActivity':'','MemberShipTerminateActivity':'','CoinInfoActivity':'','ServiceWebActivity':'','CoinMembershipActivity':'','MembershipStatusActivity':'','ReadGarnetActivity':'','ErrorActivity':'','QandaPairingWebActivity':'','HelpActivity':'','StudentInfoRegistrationActivity':'','SchoolLifeHomeActivity':'','AccountChoiceActivity':'','ParentVerificationActivity':'','VideoExplanationPlayerActivity':'','ParentPaymentActivity':'','PremiumPaywallActivity':'','PremiumStatusActivity':'','PremiumPurchaseCompletedActivity':'','AdFreePurchaseCompletedActivity':'','PremiumContentPlayerActivity':'','PremiumContentWebViewActivity':'','PremiumPromotionActivity':'','AdFreeMemberhsipActivity':'','ScrapNoteMainActivity':'','ScrapNoteSettingActivity':'','ScrapNoteMemoWriteActivity':'','ScrapNoteCardActivity':'','ScrapNoteCreateCardActivity':'','ScrapNoteSectionActivity':'','ScrapNoteStudyActivity':'','QnaHomeWebViewActivity':'q_home'},
'org.geogebra.android.calculator.suite':{'SuiteActivity':'m_home','GeometryActivity':'m_geometry','CasCalculatorActivity':'m_cas','Graphing3DActivity':'m_3d','ScientificCalculatorActivity':'m_scientific','ProbabilityActivity':'m_probability','MainActivity':'m_graph'},
'org.geogebra.math.solver':{'MainActivity':'s_home'},
'kr.epopsoft.word':{'AppActivity':'v_home','LoginActivity':''},
'com.selabs.speak':{'SpeakActivity':'e_home','LaunchConsentActivity':'','PhoneSpeakIncomingCallActivity':'','StreakCountdownTapActivity':''},
'com.education.android.h.intelligence':{
'MainActivity':'g_home','QueryInputPageActivity':'g_query','QueryResultActivity':'g_solution','FullPageQueryResultActivity':'g_solution','HistoryListActivity':'g_history','GLiveTutorActivity':'g_voice','TutorChatActivity':'g_follow','PhotoCropActivity':'g_crop','CameraActivity':'g_camera','StandaloneTakePhotoActivity':'g_camera','CommonPhotoCropActivity':'g_crop',
'ConcurrentSolvingActivity':'','ConcurrentSolvingProDetailActivity':'','AboutUsActivity':'','LanguageSwitchActivity':'','AgeGateActivity':'','AgeGateEmptyActivity':'','InputInvitationCodeActivity':'','PrivacyContentActivity':'','DDLReminderProfileActivity':'','BrandGuideActivity':'','NewUserGuideActivity':'','MessageActivity':'','NoPermissionActivity':'','BanActivity':'','AddInfoShortcutPanelActivity':'','SourceSearchActivity':'','QuizDetailActivity':'','SelectHistoryActivity':'','TranslateActivity':'','TranslateTakePhotoActivity':'','ReviewActivity':'','RefineShortcutPanelActivity':'','ReviewTakePhotoActivity':'','LanguageStudyDetailActivity':'','CourseCreateTakePhotoActivity':'','LanguageStudyCourseSelectionActivity':'','StudyConverterDemoListActivity':'','StudyConverterDetailActivity':'','StudyConverterTakePhotoActivity':'','CalculatorActivity':'','QuizCreateTakePhotoActivity':'','PhotoTipsActivity':'','SignInUpActivity':'','CreatePwdActivity':'','ResetPwdStartActivity':'','VerifyCodeActivity':'','ResetPwdEndActivity':'','SchoolVerifyActivity':'','CreateProfileActivity':'','EditProfileActivity':'','ReadingListActivity':'','ReadingAllBookActivity':'','ReadingSearchActivity':'','WritingResultActivity':'','ExamActivity':'','LessonPlayerActivity':'','ImagePreviewActivity':''},
'com.google.android.apps.labs.language.tailwind':{'MainActivityDev':'n_home','ShareIntentHandlerActivity':''}
}
rows=[]
for pkg,(name,module,prefixes) in apps.items():
 with zipfile.ZipFile(ROOT/pkg/'base.apk') as z:nodes=manifest_nodes(z.read('AndroidManifest.xml'))
 for tag,a in nodes:
  if tag not in ('activity','activity-alias'):continue
  act=a.get('name','');short=act.rsplit('.',1)[-1];route=rules[pkg].get(short) if act.startswith(prefixes) else None
  if route is not None:
   state='CANDIDATE_MATCH' if route else 'NO_DEDICATED_PREVIEW_ROUTE'
  elif act.startswith(prefixes):
   state='APP_NAMESPACE_UNCLASSIFIED'
  else:state='SDK_OR_OTHER_NAMESPACE_UNCLASSIFIED'
  rows.append(dict(app=name,package=pkg,activity=act,source_tag=tag,exported=a.get('exported',''),state=state,preview_route=route or '',preview_title=catalog[route][2] if route else '',runtime_status='NOT_RUN',note='Activity declaration only; not a unique or reachable screen count.'))
with (OUT/'manifest_crosswalk.csv').open('w',encoding='utf-8-sig',newline='') as f:
 w=csv.DictWriter(f,fieldnames=list(rows[0]));w.writeheader();w.writerows(rows)
summary=[]
for pkg,(name,module,pre) in apps.items():
 rs=[x for x in rows if x['package']==pkg];c=collections.Counter(x['state'] for x in rs);routes=[r for r in catalog.values() if r[0]==module and (pkg!='org.geogebra.android.calculator.suite' or r[1].startswith('m_')) and (pkg!='org.geogebra.math.solver' or r[1].startswith('s_'))]
 summary.append(dict(app=name,package=pkg,declared=len(rs),preview=len(routes),candidate=c['CANDIDATE_MATCH'],no_dedicated_route=c['NO_DEDICATED_PREVIEW_ROUTE'],app_unclassified=c['APP_NAMESPACE_UNCLASSIFIED'],sdk_or_other_unclassified=c['SDK_OR_OTHER_NAMESPACE_UNCLASSIFIED'],runtime='NOT_RUN'))
(OUT/'manifest_crosswalk_summary.json').write_text(json.dumps(summary,indent=2,ensure_ascii=False))
print(json.dumps(summary,ensure_ascii=False,indent=2))
