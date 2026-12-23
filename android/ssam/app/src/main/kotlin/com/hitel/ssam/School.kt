package com.hitel.ssam

// 학교 시험 족보, 시험지, 교재 범위, 수업 자료 조합 (index.html ssam-school-study)
import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.io.FileOutputStream

internal class Picked(val id:String,val course:Sample,val number:Int,val unit:Unit_)
private fun picked(catalog:Catalog,id:String):Picked?{
    val course=catalog.samples.find{it.id==id.substringBefore(':')}?:return null
    val i=id.substringAfter(':').toIntOrNull()?:return null
    return course.units.getOrNull(i)?.let{Picked(id,course,i+1,it)}
}
private fun chosen(catalog:Catalog,s:StudyState)=(s.paperSelected+if(s.mix=="혼합")s.bookSelected else emptyList()).distinct().mapNotNull{picked(catalog,it)}

// 선택한 문항으로 쌤에게 가기 (웹 tutor)
private fun TutorModel.tutorWith(ids:List<String>,fromBook:Boolean,onSubjects:(List<String>)->Unit){
    val catalog=explore.catalog;val s=explore.study(profile)
    val qs=ids.mapNotNull{picked(catalog,it)}
    if(qs.isEmpty())return
    // 체험 예시는 창을 거치지 않고 바로 1:1 쌤으로 간다
    if(explore.example){
        val q=qs.first()
        open(Session(name=q.course.title,draft="'${q.unit.name}' 문항을 같이 풀어 주세요.\n"+qs.take(5).joinToString("\n"){it.unit.question}))
        return
    }
    val subjects=qs.map{catalog.five[it.course.subject]}.distinct()
    if(subjects.size>1){onSubjects(subjects);return}
    val sources=qs.mapNotNull{q->catalog.exams.find{it.course==q.course.id&&it.id==s.exam}?:catalog.exams.find{it.course==q.course.id}}
        .map{"${it.school} ${it.year} ${it.term}"}.distinct()
    val hasBook=fromBook||ids.any{it in s.bookSelected&&s.mix=="혼합"}
    val book=bookAt(catalog,s.book).book.title
    explore.material=Material(
        listOf(if(hasBook)book else "",if(fromBook)"" else sources.joinToString(", ").ifEmpty{"선택 시험 자료"}).filter{it.isNotEmpty()}.joinToString(" · "),
        subjects[0],qs.map{it.unit.name}.distinct().joinToString(" · "),qs.map{listOf(it.unit.question)+it.unit.choices})
}

@Composable internal fun PaperRow(vm:TutorModel,e:Exam,school:Boolean){
    val open={
        vm.explore.keepStudy(vm.explore.study(vm.profile).copy(exam=e.id))
        vm.page("exam-detail")
    }
    CatRow("${e.school} ${e.term}",if(school)"${e.year}년 · ${e.grade}학년 · ${e.subject} · ${e.questions.size}문항" else "${e.year}년 · ${e.grade}학년 · ${e.subject}",open,
        Modifier.testTag("paper")){Tile(48.dp,64.dp,paperPath,23.dp)}
}
private fun filtered(catalog:Catalog,s:StudyState)=catalog.exams.filter{e->(s.school=="전체"||e.school==s.school)&&(s.grade=="전체"||e.grade.toString()==s.grade)
    &&(s.subject=="전체"||e.subject==s.subject)&&(s.term=="전체"||e.term==s.term)&&(s.year=="전체"||e.year.toString()==s.year)}

@Composable private fun BoxSection(title:String,content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth().padding(vertical=6.dp)){
        Column(Modifier.padding(vertical=14.dp)){Para(title,20,28,700);Spacer(Modifier.height(5.dp));content()}
        Line3()
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Actions(content:@Composable FlowRowScope.()->Unit){
    FlowRow(Modifier.fillMaxWidth().padding(vertical=14.dp),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
private val softEdge=Color(0xFFD5D5D5)

@Composable fun SchoolHome(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val p=vm.profile;val s=x.study(p)
    val list=filtered(catalog,s)
    val matched=remember(s.subject,p){catalog.shelf(p,s.subject,"내신")}
    Page(vm,"학교 시험 족보"){
        item{Muted13(if(p!=null)"${p.school} · ${p.grade}학년" else "학교와 학년을 선택해 주세요.",Modifier.padding(bottom=16.dp))}
        item{Muted13("학교·학년별 시험지와 선택 문항을 확인하세요. 모든 시험지는 창작 예시입니다.")}
        item{Actions{
            BoxBtn("학교·학년 설정"){x.profileSheet=true}
            BoxBtn("기출 자료 전체 보기",Modifier.testTag("papers")){vm.page("school-papers")}
        }}
        item{BoxSection("최근 시험지"){
            list.take(3).forEach{PaperRow(vm,it,true)}
            if(list.isEmpty())Muted13("조건에 맞는 예시 시험지가 없어요.")
        }}
        item{BoxSection("시험 대비"){
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){TextLink("과목별 교재 찾기"){vm.page("books")};TextLink("학습 계획 보기"){vm.openLearning("plan")}}
        }}
        shelfBlock(vm,matched,s.subject,"내신")
    }
}

@Composable private fun FilterBox(label:String,value:String,options:List<String>,modifier:Modifier,onPick:(String)->Unit){
    Column(modifier){
        Word(label,14,22,500,Color(0xFF454545));Spacer(Modifier.height(5.dp))
        WebSelect(value,options,Modifier.fillMaxWidth().testTag("select-$label"),44.dp,Color(0xFFC8C8C8),15,onPick=onPick)
    }
}
@Composable fun SchoolPapers(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val p=vm.profile;val s=x.study(p)
    val list=filtered(catalog,s)
    fun all(v:List<String>)=listOf("전체")+v.distinct()
    Page(vm,"우리 학교 시험지"){
        item{Muted13("시험지의 학교, 학년, 시험 시기와 원문 쪽수를 확인할 수 있어요.",Modifier.padding(bottom=16.dp))}
        item{Column(Modifier.padding(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(22.dp)){
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                FilterBox("학교",s.school,all(catalog.exams.map{it.school}+listOfNotNull(p?.school)),Modifier.weight(1f)){x.keepStudy(s.copy(school=it))}
                FilterBox("학년",s.grade,listOf("전체","1","2","3"),Modifier.weight(1f)){x.keepStudy(s.copy(grade=it))}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                FilterBox("과목",s.subject,all(catalog.exams.map{it.subject}),Modifier.weight(1f)){x.keepStudy(s.copy(subject=it))}
                FilterBox("시험",s.term,all(catalog.exams.map{it.term}),Modifier.weight(1f)){x.keepStudy(s.copy(term=it))}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                FilterBox("연도",s.year,all(catalog.exams.map{it.year.toString()}),Modifier.weight(1f)){x.keepStudy(s.copy(year=it))}
                Spacer(Modifier.weight(1f))
            }
        }}
        item{Muted13("창작 예시 · ${list.size}개 시험지")}
        items(list,key={it.id}){PaperRow(vm,it,true)}
        if(list.isEmpty())item{Empty("조건에 맞는 시험지가 없어요. 필터를 바꿔 주세요.")}
        item{Actions{
            BoxBtn("필터 초기화"){x.keepStudy(s.copy(school="전체",grade="전체",subject="전체",term="전체",year="전체"))}
            BoxBtn("선택 문항 보기"){vm.page("exam-compose")}
        }}
    }
}

@Composable private fun PaperBox(title:String,content:@Composable ColumnScope.()->Unit){
    val shape=RoundedCornerShape(2.dp)
    Column(Modifier.fillMaxWidth().shadow(1.dp,shape).background(Color.White,shape).border(1.dp,softEdge,shape).padding(16.dp)){
        Para(title,20,28,700)
        content()
    }
}

// 앱에 든 통합 시험지 PDF를 쪽 단위로 보여준다
@Composable private fun PdfPages(start:Int,onClose:()->Unit){
    val context=LocalContext.current
    val file=remember{File(context.cacheDir,"sample-exams.pdf").also{f->context.assets.open("sample-exams.pdf").use{input->f.outputStream().use(input::copyTo)}}}
    var page by remember{mutableIntStateOf(start-1)}
    var total by remember{mutableIntStateOf(0)}
    val image=remember(page){
        ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->PdfRenderer(fd).use{r->
            total=r.pageCount
            r.openPage(page.coerceIn(0,r.pageCount-1)).use{pg->
                val bitmap=Bitmap.createBitmap(pg.width*2,pg.height*2,Bitmap.Config.ARGB_8888);bitmap.eraseColor(android.graphics.Color.WHITE)
                pg.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);bitmap.asImageBitmap()
            }
        }}
    }
    Dialog(onClose,DialogProperties(usePlatformDefaultWidth=false)){
        Column(Modifier.fillMaxSize().background(Color(0xFF3A3A3A))){
            Row(Modifier.fillMaxWidth().height(52.dp).background(Color.White).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                Word("통합 PDF 원문 · ${page+1} / ${total}쪽",16,23,700,modifier=Modifier.weight(1f).testTag("pdf"))
                Box(Modifier.size(40.dp).clickable(onClick=onClose).semantics{contentDescription="닫기"},contentAlignment=Alignment.Center){Glyph("close",webInk)}
            }
            Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),contentAlignment=Alignment.TopCenter){
                Image(image,null,Modifier.fillMaxWidth().padding(8.dp),contentScale=ContentScale.FillWidth)
            }
            Row(Modifier.fillMaxWidth().background(Color.White).padding(12.dp),horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally)){
                BoxBtn("‹ 이전 쪽",enabled=page>0){page--}
                BoxBtn("다음 쪽 ›",enabled=page<total-1){page++}
            }
        }
    }
}

@Composable fun ExamDetail(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val s=x.study(vm.profile)
    val e=catalog.exams.find{it.id==s.exam}?:catalog.exams.first()
    var pdf by remember{mutableStateOf(false)}
    Page(vm,"시험지 미리보기"){
        item{Muted13("${e.school} · ${e.grade}학년 · ${e.subject} · ${e.year}년 ${e.term}",Modifier.padding(bottom=16.dp))}
        item{Row(Modifier.padding(bottom=2.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            BoxBtn("통합 PDF 원문 열기 · ${e.pages.first()}쪽"){pdf=true}
            BoxBtn("선택 문항 보기"){vm.page("exam-compose")}
        }}
        item{Spacer(Modifier.height(0.dp));PaperBox("창작 예시 시험지"){
            e.questions.forEach{q->
                val id="${e.course}:${q.number-1}";val on=id in s.paperSelected
                CheckRow(on,"${q.number}번 · ${q.unit}","기출 예시 · PDF ${q.page}쪽 · ${q.question}",Modifier.testTag("q${q.number}"),8.dp){
                    x.keepStudy(s.copy(paperSelected=if(on)s.paperSelected-id else s.paperSelected+id))
                }
            }
        }}
        item{Actions{
            BoxBtn("모두 선택",Modifier.testTag("all")){x.keepStudy(s.copy(paperSelected=(s.paperSelected+e.questions.map{"${e.course}:${it.number-1}"}).distinct()))}
            BoxBtn("선택 문항 확인",Modifier.testTag("compose")){vm.page("exam-compose")}
        }}
    }
    if(pdf)PdfPages(e.pages.first()){pdf=false}
}

@Composable fun Scope(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val s=x.study(vm.profile)
    val b=bookAt(catalog,s.book)
    val course=catalog.subjectCourse(b.subject)?:catalog.samples.first()
    var subjects by remember{mutableStateOf(emptyList<String>())}
    fun ids()=s.scope.map{"${course.id}:$it"}
    Page(vm,"교재 범위 선택"){
        item{BookHero(b.book.isbn,b.book.title,"판본 연결 및 쪽수는 예시입니다. 필요한 단원만 고르세요.")}
        itemsIndexed(course.units){i,u->
            val on=i in s.scope
            CheckRow(on,u.name,"${12+i*8}–${19+i*8}쪽 · 관련 문항 1개",Modifier.testTag("scope$i")){x.keepStudy(s.copy(scope=if(on)s.scope-i else s.scope+i))}
        }
        item{Actions{
            BoxBtn("전체 선택"){x.keepStudy(s.copy(scope=course.units.indices.toList()))}
            BoxBtn("선택 문항에 합치기",Modifier.testTag("merge")){
                x.keepStudy(s.copy(bookSelected=(s.bookSelected+ids()).distinct(),mix="혼합"));vm.page("exam-compose")}
            BoxBtn("선택 범위로 과외",enabled=s.scope.isNotEmpty()){vm.tutorWith(ids(),true){subjects=it}}
        }}
    }
    if(subjects.isNotEmpty())SubjectSheet(subjects,{subjects=emptyList()}){}
}
@Composable private fun SubjectSheet(subjects:List<String>,onClose:()->Unit,onPick:(String)->Unit){
    Sheet("과목을 선택해 주세요",onClose){subjects.forEach{s->SheetRow(s){onClose();onPick(s)}}}
}

private fun printQuestions(context:Context,qs:List<Picked>)=
    printSheet(context,"쌤 선택 문항","선택 문항 모음","",qs.map{it.unit.question to it.unit.choices},qs.map{"${it.number}. "})
// 문항을 A4 PDF로 만들어 안드로이드 인쇄 화면에 넘긴다
internal fun printSheet(context:Context,job:String,heading:String,note:String,items:List<Pair<String,List<String>>>,numbers:List<String>){
    val manager=context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    manager.print(job,object:PrintDocumentAdapter(){
        override fun onLayout(old:PrintAttributes?,new:PrintAttributes?,signal:CancellationSignal?,callback:LayoutResultCallback,extras:Bundle?){
            if(signal?.isCanceled==true){callback.onLayoutCancelled();return}
            callback.onLayoutFinished(PrintDocumentInfo.Builder("ssam-questions.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(),true)
        }
        override fun onWrite(pages:Array<out PageRange>?,destination:ParcelFileDescriptor,signal:CancellationSignal?,callback:WriteResultCallback){
            val pdf=PdfDocument()
            val paint=TextPaint().apply{isAntiAlias=true;textSize=12f;color=android.graphics.Color.BLACK}
            val title=TextPaint(paint).apply{textSize=18f;isFakeBoldText=true}
            var number=1
            var page=pdf.startPage(PdfDocument.PageInfo.Builder(595,842,number).create());var y=48f
            fun draw(text:String,p:TextPaint,gap:Float){
                val layout=StaticLayout.Builder.obtain(text,0,text.length,p,499).build()
                if(y+layout.height>800f){pdf.finishPage(page);number++;page=pdf.startPage(PdfDocument.PageInfo.Builder(595,842,number).create());y=48f}
                page.canvas.save();page.canvas.translate(48f,y);layout.draw(page.canvas);page.canvas.restore();y+=layout.height+gap
            }
            draw(heading,title,if(note.isEmpty())18f else 6f)
            if(note.isNotEmpty())draw(note,paint,18f)
            items.forEachIndexed{n,(question,choices)->draw(numbers.getOrElse(n){""}+question,TextPaint(paint).apply{isFakeBoldText=true},6f);choices.forEachIndexed{i,v->draw("${i+1}) $v",paint,4f)};y+=14f}
            pdf.finishPage(page)
            try{FileOutputStream(destination.fileDescriptor).use(pdf::writeTo);callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))}
            catch(e:Exception){callback.onWriteFailed(e.message)}
            finally{pdf.close()}
        }
    },null)
}

@Composable fun Compose_(vm:TutorModel){
    val x=vm.explore;val catalog=x.catalog;val s=x.study(vm.profile)
    val qs=chosen(catalog,s)
    val context=LocalContext.current
    var subjects by remember{mutableStateOf(emptyList<String>())}
    Page(vm,"수업 자료 조합"){
        item{Muted13("기출과 교재에서 선택한 문항을 중복 없이 모았습니다.",Modifier.padding(bottom=16.dp))}
        item{Pills(listOf("기출만","혼합"),s.mix){x.keepStudy(s.copy(mix=it))}}
        item{Spacer(Modifier.height(12.dp));BoxSection("선택 문항 ${qs.size}개"){
            qs.forEach{q->CheckRow(true,q.unit.name,q.course.title+" · "+q.unit.question){x.keepStudy(s.copy(paperSelected=s.paperSelected-q.id,bookSelected=s.bookSelected-q.id))}}
            if(qs.isEmpty())Muted13("먼저 시험지나 교재에서 문항을 선택하세요.")
        }}
        if(qs.isNotEmpty())item{PaperBox("선택 문항 모음"){
            qs.forEach{q->
                Line3()
                Column(Modifier.padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Para("${q.number}. ${q.unit.question}",15,22,700)
                    q.unit.choices.forEachIndexed{i,v->Para("${i+1}) $v")}
                }
            }
        }}
        item{Actions{
            BoxBtn("시험지 추가"){vm.page("school-papers")}
            BoxBtn("교재 추가"){vm.page("scope")}
            if(qs.isNotEmpty()){
                BoxBtn("PDF로 인쇄"){printQuestions(context,qs)}
                BoxBtn("선택 범위로 과외",Modifier.testTag("tutor")){vm.tutorWith(qs.map{it.id},false){subjects=it}}
            }
        }}
    }
    if(subjects.isNotEmpty())SubjectSheet(subjects,{subjects=emptyList()}){subject->
        vm.tutorWith(qs.filter{catalog.five[it.course.subject]==subject}.map{it.id},false){}
    }
}
