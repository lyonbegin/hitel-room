package com.hitel.ssam

// village/tribe.js에서 만든 파일이다. 손으로 고치지 말고 tribe.js를 고친 뒤 village에서 npm run build를 한다
data class Tribe(val name:String,val icon:String,val color:Long,val can:List<String>,val no:List<String>,val what:List<String>)
/** score: 힘, 빠르기, 꾀. lean: 다 하는 몬이 그나마 잘하는 일 */
data class Kin(val name:String,val tribe:Int,val score:List<Int>,val say:String,val mood:Int,val lean:Int)
val tribes=listOf(
    Tribe("캐는 몬","M4 10C8 5 16 5 20 10M12 7V21",0xFF3F9D5F,listOf("돌, 흙, 나무, 철 캐기","밭과 숲 가꾸기"),listOf("공장 돌리기","짓기","시장에서 사고팔기"),listOf("하루에 나오는 양","걷고 캐는 속도","비료와 씨앗을 아낌")),
    Tribe("만드는 몬","M4 21V11L9 14V11L14 14V11L20 14V21Z",0xFFD0533F,listOf("벽돌, 널빤지, 철, 유리 만들기","빵과 간식 만들기"),listOf("캐기","짓기","시장에서 사고팔기"),listOf("하루에 만드는 양","걷고 일하는 속도","재료를 아낌")),
    Tribe("짓는 몬","M4 21V10L12 4L20 10V21M9 21V14H15V21",0xFF3A78C9,listOf("시설과 땅 짓기, 고치기","물과 전기 대기"),listOf("캐기","공장 돌리기","시장에서 사고팔기"),listOf("지은 것이 오래감","걷고 짓는 속도","남은 재료를 돌려줌")),
    Tribe("파는 몬","M3 5H6L8 15H18L20 8H7M8 19H10M16 19H18",0xFFD79A1E,listOf("중앙 시장에서 사고팔기","이웃의 짐 나르기"),listOf("캐기","공장 돌리기","짓기"),listOf("한 번에 지는 짐","걷는 속도","값을 더 받음")),
    Tribe("다 하는 몬","M12 3L14.5 9.5L21 12L14.5 14.5L12 21L9.5 14.5L3 12L9.5 9.5Z",0xFF7D8794,listOf("캐기, 만들기, 짓기, 팔기를 모두"),listOf("전문 몬만큼 하기 (20~30%만 해요)"),listOf("하는 일의 양","걷는 속도","재료와 값을 아낌")))
val statNames=listOf("힘","빠르기","꾀")
val jobNames=listOf("캐기","만들기","짓기","팔기")
val moods=listOf("성격이 급해요. 재료를 조금만 쌓고 크게 빌려요","꼼꼼해요. 재료를 넉넉히 쌓고 덜 빌려요","욕심이 많아요. 삯을 많이 받고 크게 빌려요","다정해요. 삯을 적게 받아요","느긋해요. 저녁에 일찍 쉬어요")
val kins=listOf(
    Kin("토리봉",4,listOf(3,3,3),"캐기를 그나마 잘해요. 캐는 몬을 도와요",0,0),
    Kin("퐁이",2,listOf(3,3,3),"우물에서 물이 절반 더 나와요",3,-1),
    Kin("별콩",3,listOf(1,4,4),"값이 떨어진 날에도 제값을 받아요",1,-1),
    Kin("막둥이",4,listOf(4,2,3),"만들기를 그나마 잘해요. 만드는 몬을 도와요",0,1),
    Kin("갯돌",3,listOf(2,2,5),"많이 팔아도 값이 덜 떨어져요",2,-1),
    Kin("뿌리사슴",0,listOf(3,4,2),"숲에서 나무가 40% 더 나와요",3,-1),
    Kin("솜구름",2,listOf(2,5,2),"풍차가 전기를 절반 더 내요",4,-1),
    Kin("딸랑이",3,listOf(2,4,3),"이웃을 재워 줘요. 이웃은 다섯 시간만 자도 되고 하루 1원을 내요",4,-1),
    Kin("이끼북",0,listOf(4,1,4),"밭과 숲에 비료가 절반만 들어요",3,-1),
    Kin("몽글이",0,listOf(2,2,5),"씨앗이 안 들어요",1,-1),
    Kin("붕붕콩",0,listOf(1,5,3),"밭과 온실에서 40% 더 거둬요",0,-1),
    Kin("두더기",0,listOf(5,2,2),"돌과 철이 30% 더 나와요",1,-1),
    Kin("흙뭉이",1,listOf(4,2,3),"찰흙이 절반만 들어요",1,-1),
    Kin("가마동",1,listOf(3,2,4),"불을 쓰는 곳에 나무가 안 들어요",0,-1),
    Kin("대장쿵",1,listOf(5,1,3),"철과 부품을 40% 더 만들어요",2,-1),
    Kin("갉작이",1,listOf(2,4,3),"나무와 널빤지가 절반만 들어요",1,-1),
    Kin("찌릿콩",2,listOf(2,4,3),"수로와 전기선을 재료 없이 이어요",0,-1),
    Kin("딸깍이",1,listOf(2,5,2),"공장이 저녁에 한 번 더 만들어요",1,-1),
    Kin("다리몽",2,listOf(4,3,2),"땅과 계단을 재료 없이 놓아요",3,-1),
    Kin("뚝딱콩",2,listOf(4,4,1),"집을 짓는 시간이 절반이에요",0,-1),
    Kin("책갈피",4,listOf(2,3,4),"짓기를 그나마 잘해요. 짓는 몬을 도와요",1,2),
    Kin("수레몽",3,listOf(5,2,2),"짐을 절반 더 실어요",0,-1),
    Kin("흥정게",3,listOf(2,3,4),"시장에서 20% 싸게 사 와요",2,-1),
    Kin("둥둥이",4,listOf(2,5,2),"팔기를 그나마 잘해요. 파는 몬을 도와요",3,3))
fun kinOf(kind:Int)=kins[kind%kins.size]
fun tribeOf(kind:Int)=tribes[kinOf(kind).tribe]
