package com.hitel.ssam

import org.junit.Assert.*
import org.junit.Test
import java.io.File

// 책방 자료의 모양과 "모든 자료가 어딘가에 있다"를 확인한다. STORE_FILE을 주면 그 파일로 확인한다
class StoreDataTest {
    private val d=StoreData.read(File(System.getenv("STORE_FILE")?:"src/androidTest/assets/sample-shelf.json").readText())
    /** 앱에는 지어낸 책을 넣지 않는다. 책은 서버에서만 온다 */
    @Test fun theAppCarriesNoBooks(){val e=StoreData.read(File("src/main/assets/shelf.json").readText());assertTrue(e.books.isEmpty());assertTrue(e.items.isEmpty());assertEquals(d.courses,e.courses)}
    private val total=d.items.values.sumOf{it.size}
    @Test fun everyItemHasAPlace(){
        assertEquals(total,d.size(d.books));assertTrue(d.books.all{d.size(it)>0&&it.title.isNotBlank()})
        assertEquals(total,d.levels.sumOf{d.size(d.list(Pick(level=it.first)))});assertEquals(total,d.courses.sumOf{d.size(d.list(Pick(course=it.code)))})
        assertEquals(total,d.subjects.sumOf{d.size(d.list(Pick(subject=it.code)))});assertEquals(total,d.moods.sumOf{d.size(d.list(Pick(mood=it.code)))})
        assertEquals(total,d.items.values.flatten().map{it.doc}.toSet().size)
    }
    @Test fun everyCornerNameIsFilled(){
        assertTrue(d.courses.all{it.nick.isNotBlank()&&it.line.isNotBlank()&&it.name.isNotBlank()&&d.levels.any{l->l.first==it.level}});assertTrue(d.subjects.all{it.nick.isNotBlank()});assertTrue(d.moods.all{it.nick.isNotBlank()})
        assertTrue(d.corners.map{it.kind}.containsAll(listOf("ride","moods","subjects","box")))
        assertEquals(Pick("m","m21","math","type","개념+유형"),Pick.of(Pick("m","m21","math","type","개념+유형").toString()))
    }
    /** 책이 없는 과정과 학년은 목차에 없다 */
    @Test fun emptyCoursesAreHidden(){
        val o=com.google.gson.JsonParser.parseString(File("src/androidTest/assets/sample-shelf.json").readText()).asJsonObject;val keep=com.google.gson.JsonArray();o.getAsJsonArray("books").filter{it.asJsonArray[4].asString=="m31"}.forEach(keep::add);o.add("books",keep);val e=StoreData.read(o.toString())
        assertEquals(listOf("m"),e.shownLevels.map{it.first});assertEquals(listOf("m31"),e.shownCourses("m").map{it.code});assertTrue(e.shownCourses("h").isEmpty());assertNull(e.shown("m21"));assertEquals("m31",e.firstShown("e")!!.code);assertEquals(d.levels,d.shownLevels)
    }
    @Test fun pathGoesFromConceptToTop(){
        val steps=d.path(Pick(course="m21"),listOf("concept","type","top"));assertEquals(listOf("concept","type","top"),steps.map{it.mood});assertTrue(steps.all{it.course=="m21"})
    }
    @Test fun partsKeepEveryItem(){val b=d.books.maxBy(d::size);assertEquals(d.size(b),d.parts(b).sumOf{it.second.sumOf{x->x.second}});assertEquals("본책",d.parts(b).first().first)}
    @Test fun searchKnowsStudentWords(){
        val b=d.list(Pick(course="m21")).first{it.series.isNotEmpty()}
        assertTrue(d.search("중2 "+b.series).any{it.id==b.id});assertEquals(b.title,d.search(b.title).first().title);assertTrue(d.search("확통").all{it.course=="hprob"||"확통" in StoreData.flat(d.items[it.id].orEmpty().joinToString{i->i.title})})
        assertTrue(d.search("   ").isEmpty());assertTrue(d.search("없는책이름zzz").isEmpty())
    }
}
