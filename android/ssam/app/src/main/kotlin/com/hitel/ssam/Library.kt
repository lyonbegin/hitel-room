package com.hitel.ssam

// 내 서재: 받은 책, 만든 새 책, 학교 족보, 내가 넣은 파일이 모두 모이는 곳. 나의 수업의 탭이다
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*
import java.io.File

enum class Shelf(val label:String){Book("책"),Made("새 책"),Exam("족보")}
/** 서재의 한 칸. 새 책은 원본과 따로 한 칸을 차지한다 */
data class Volume(val shelf:Shelf,val book:MyBook,val count:Int=0)
internal fun volumes(books:List<MyBook>,made:Map<String,List<Made>>):List<Volume> =books.flatMap{b->
    val n=made[b.id].orEmpty().count{!it.blank}
    listOfNotNull(if(n>0)Volume(Shelf.Made,b,n) else null,Volume(if(b.from=="exam")Shelf.Exam else Shelf.Book,b))
}
fun TutorModel.openVolume(v:Volume){
    if(busy)return
    openBook(BookCard(v.book.id,v.book.page+1))
    if(v.shelf==Shelf.Made&&reader.book?.id==v.book.id)reader.showMade()
}

/** 폰에 있는 PDF의 첫 페이지. 한 번 그린 것은 책 폴더에 둔다 */
private object FirstPage{
    private val gate=Mutex()
    private val mem=android.util.LruCache<String,ImageBitmap>(40)
    fun ready(id:String):ImageBitmap?=mem.get(id)
    suspend fun load(id:String,pdf:File):ImageBitmap?=ready(id)?:gate.withLock{withContext(Dispatchers.IO){runCatching{
        val f=File(pdf.parentFile,"first.jpg")
        if(!f.exists())ParcelFileDescriptor.open(pdf,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->PdfRenderer(fd).use{r->r.openPage(0).use{p->
            val b=Bitmap.createBitmap(240,(240f*p.height/p.width).toInt().coerceIn(80,700),Bitmap.Config.ARGB_8888);b.eraseColor(android.graphics.Color.WHITE)
            p.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            val t=File(f.path+".part");t.outputStream().use{b.compress(Bitmap.CompressFormat.JPEG,85,it)};t.renameTo(f)
        }}}
        BitmapFactory.decodeFile(f.path)!!.asImageBitmap().also{mem.put(id,it)}
    }.getOrNull()}}
}
@Composable private fun Cover(vm:TutorModel,b:MyBook){
    val pic by produceState(FirstPage.ready(b.id),b.id){if(value==null)value=FirstPage.load(b.id,vm.reader.file(b.id))}
    val shape=RoundedCornerShape(5.dp);val m=Modifier.size(54.dp,74.dp).clip(shape).border(1.dp,Color(0xFFDDE2E4),shape)
    val p=pic
    if(p!=null)Image(p,null,m.background(Color.White).testTag("first-page"),contentScale=ContentScale.Crop) else Box(m.background(Color(0xFFF4F6F6)))
}

@Composable internal fun LibraryView(vm:TutorModel){
    val r=vm.reader
    LaunchedEffect(r.books.map{it.id}){r.books.forEach{Remake.open(vm.getApplication(),it.id)}}
    val all=volumes(r.books,Remake.made)
    var shelf by rememberSaveable{mutableStateOf<Shelf?>(null)}
    var asking by remember{mutableStateOf<MyBook?>(null)}
    val kinds=Shelf.entries.filter{k->all.any{it.shelf==k}};val now=shelf?.takeIf{it in kinds}
    val pick=rememberBookPicker(vm)
    if(kinds.size>1)Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom=6.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        (listOf<Shelf?>(null)+kinds).forEach{k->val on=k==now;val n=if(k==null)all.size else all.count{it.shelf==k}
            Box(Modifier.clip(CircleShape).background(if(on)webAccent else Color(0xFFF4F6F6)).clickable{shelf=k}.testTag("shelf-${k?.name?:"all"}").semantics{selected=on}.padding(horizontal=15.dp,vertical=9.dp)){Word("${k?.label?:"전체"} $n",14,20,600,if(on)Color.White else webInk)}}
    }
    if(all.isEmpty())Para("아직 서재가 비어 있어요. 쌤 책방에서 받은 책과 만든 새 책이 여기에 모여요.",15,23,modifier=Modifier.padding(vertical=14.dp).testTag("library-empty"))
    all.filter{now==null||it.shelf==now}.forEach{v->val b=v.book
        Row(Modifier.fillMaxWidth().clickable{vm.openVolume(v)}.testTag("volume-${v.shelf.name}").padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
            Cover(vm,b);Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)){
                Para(b.title,16,23,600)
                Muted13(if(v.shelf==Shelf.Made)"새 책 · ${v.count}개 만들었어요" else "${v.shelf.label} · ${b.page+1} / ${b.pages}쪽")
            }
            TextButton({vm.bookCourse(b)}){Text("수업 마을")}
            if(v.shelf!=Shelf.Made)Icon(Icons.Outlined.DeleteOutline,b.title+" 서재에서 빼기",Modifier.size(44.dp).clip(CircleShape).clickable{asking=b}.padding(11.dp),tint=Color(0xFF606467))
        }
        Line3()
    }
    Row(Modifier.padding(top=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        BoxBtn("쌤 책방 가기",Modifier.testTag("library-store"),size=15,height=44.dp){vm.page("books")}
        BoxBtn("내 파일 넣기",Modifier.testTag("library-add"),size=15,height=44.dp){pick()}
    }
    if(vm.notice.isNotEmpty())Muted13(vm.notice,Modifier.padding(top=8.dp))
    if(r.saved.isNotEmpty()){
        Para("저장한 표현 ${r.saved.size}개",18,26,700,modifier=Modifier.padding(top=28.dp,bottom=4.dp))
        r.saved.take(30).forEach{p->Column(Modifier.fillMaxWidth().clickable{vm.openBook(BookCard(p.book,p.page+1,p.text))}){Para(p.text,15,22,modifier=Modifier.padding(top=11.dp));Muted13("${p.page+1}쪽",Modifier.padding(bottom=11.dp));Line3()}}
    }
    Muted13("책 파일과 새 책은 이 폰에만 저장돼요. 앱을 지우면 사라져요.",Modifier.padding(top=18.dp))
    asking?.let{b->val n=Remake.made[b.id].orEmpty().count{!it.blank}
        AlertDialog({asking=null},title={Heading("서재에서 뺄까요?")},text={Text("'${b.title}' 파일과 저장한 표현"+(if(n>0)", 만든 새 책 ${n}개까지" else "이")+" 이 폰에서 지워져요. 쌤과 나눈 대화는 남아요.")},
            confirmButton={TextButton({r.remove(b.id);asking=null}){Text("빼기")}},dismissButton={TextButton({asking=null}){Text("취소")}})}
}
