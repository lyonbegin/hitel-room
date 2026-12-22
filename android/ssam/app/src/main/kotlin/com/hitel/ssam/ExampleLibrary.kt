package com.hitel.ssam

// 체험 예시에서만 보이는 추천 쌤·인기 과정·순위·수업 미리보기 (index.html ssam-catalogue)
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*

private val starts=listOf(128,94,81,73,62,55,42,35,26)
internal class Stat(val course:Sample,val subject:String,val starts:Int)
private fun TutorModel.rankList():List<Stat>{
    val s=explore.browse
    return samples.mapIndexed{i,c->Stat(c,subjectOf(c),starts.getOrElse(i){20})}
        .filter{s.rank=="전체"||it.subject==s.rank}
        .map{Stat(it.course,it.subject,when(s.period){"이번 달"->it.starts*3;"이번 주"->it.starts;else->maxOf(1,it.starts/7)})}
        .sortedByDescending{it.starts}
}
internal fun TutorModel.sampleMatches(subject:String,q:String)=samples.mapIndexed{i,c->Stat(c,subjectOf(c),starts.getOrElse(i){20})}.filter{s->
    (subject=="전체"||s.subject==subject)&&(q.isEmpty()||(listOf(s.course.title,s.course.goal,s.subject)+s.course.units.map{it.name}).joinToString(" ").lowercase().contains(q))}
private fun TutorModel.openSample(id:String){explore.browse=explore.browse.copy(course=id);explore.unit=0;page("preview")}

@Composable internal fun SampleRow(vm:TutorModel,s:Stat){
    CatRow(s.course.title,s.subject+" · 예시 시작 ${s.starts}회",{vm.openSample(s.course.id)},Modifier.testTag("sample-row")){
        Tile(48.dp,64.dp,tilePaths[s.subject]?:paperPath,23.dp)
    }
}

// 자료 탐색 아래쪽
@Composable internal fun PopularBlocks(vm:TutorModel){
    val width=(LocalConfiguration.current.screenWidthDp-32)*.74f
    val shape=RoundedCornerShape(12.dp)
    Column{
        Block("이번 주 추천 쌤"){
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(IntrinsicSize.Max),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                vm.samples.take(4).forEach{c->
                    Column(Modifier.width(width.dp).fillMaxHeight().clip(shape).border(1.dp,line3,shape).clickable{vm.openSample(c.id)}.padding(12.dp)){
                        Para(c.title,16,24,700);Muted13(vm.subjectOf(c)+" · "+c.goal)
                    }
                }
            }
        }
        Block("학년별 인기 과정"){
            Muted13("집계는 화면 확인용 예시입니다.")
            vm.rankList().take(3).forEach{SampleRow(vm,it)}
            TextLink("전체 순위 보기",Modifier.testTag("rank")){vm.explore.browse=vm.explore.browse.copy(rank="전체");vm.page("rank")}
        }
    }
}

@Composable internal fun RankPage(vm:TutorModel){
    val x=vm.explore;val s=x.browse;val p=vm.profile
    Page(vm,"인기 과정 순위"){
        item{Muted13((if(p!=null)"${p.grade}학년" else "전체 학년")+" · 예시 시작 수 집계")}
        item{Pills(listOf("전체")+x.catalog.five,s.rank,Modifier.padding(top=14.dp)){x.browse=s.copy(rank=it)}}
        item{Pills(listOf("오늘","이번 주","이번 달"),s.period,Modifier.padding(top=18.dp,bottom=22.dp)){x.browse=s.copy(period=it)}}
        vm.rankList().forEachIndexed{i,stat->
            item(key=stat.course.id){
                Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
                    Word("%02d".format(i+1),18,24,700,webAccent);Spacer(Modifier.width(14.dp))
                    Box(Modifier.weight(1f)){SampleRow(vm,stat)}
                }
                Line3()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun SamplePreview(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog
    val c=vm.sample(x.browse.course)?:catalog.subjectCourse(bookAt(catalog,x.browse.book).subject)?:catalog.samples.first()
    val u=c.units.getOrElse(x.unit){c.units.first()}
    Page(vm,"수업 미리보기"){
        item{
            Row(Modifier.fillMaxWidth().padding(top=15.dp,bottom=18.dp),verticalAlignment=Alignment.Top){
                Tile(72.dp,96.dp)
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)){Para(c.title,20,28,700,modifier=Modifier.padding(top=1.dp,bottom=5.dp));Muted13(c.goal)}
            }
            Line3()
        }
        item{Block("선택 단원"){
            FlowRow(horizontalArrangement=Arrangement.spacedBy(16.dp)){
                c.units.forEachIndexed{n,v->TextLink("${n+1}. ${v.name}",Modifier.testTag("pick$n")){x.unit=n}}
            }
        }}
        item{Block("과외 범위"){
            Muted13(u.name+" · 첫 예시 문항부터 시작")
            Wide("이 단원에서 1:1 쌤 시작"){vm.open(Session(name=c.title,draft="'${c.title}' 수업의 '${u.name}' 단원을 공부하고 싶어요."))}
        }}
    }
}
