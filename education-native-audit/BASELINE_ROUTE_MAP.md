# Existing HITEL education baseline — native integration anchors
Verified from deploy/education-static-pages-20261206 on 2026-12-06. The web deployment remains unchanged.
- public/hitel-class-home.js blob 76908ff3813c22a8f96fb2073aba3f5d96457b17: root tabs groups (학습반), groupLearning (학습), groupAITutor (AI 과외), bankSearch (족보).
- public/hitel-exam-hub.js blob 5cb10e78d064783f7e7ac17e1b44f0846a4e044d: bankExamExplore, bankExamDetail, bankExamClass.
- public/hitel-ask-ui.js blob 06df6b2f5b57e9059023ac10e3db818776bad9eb: roots groups, groupLearning, groupAITutor, bankSearch, bankExamExplore, settings.

| Existing HITEL entry | Native feature system candidate |
|---|---|
| groups / groupSearch / groupTutorMine | Class workflow |
| groupLearning / groupLearningResources / groupLearningExams / groupMissionJourney / groupMissionPlay | Curriculum and problem workflow; independent math and English study systems |
| groupAITutor / groupTutorCatalog / groupTutorOffer / groupBookDetail / groupCoachProfile | Problem help, real-time tutor, source-grounded study |
| bankSearch / bankExamExplore / bankExamDetail / bankExamClass | Exam bank exploration, source detail, classroom linkage |
No external APK UI or proprietary assets are copied. The candidate route map preserves existing HITEL behavior semantics; native navigation and functional integration have not been implemented or verified yet.