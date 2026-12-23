package com.hitel.ssam

import com.google.gson.JsonObject
import org.junit.Assert.*
import org.junit.Test
import java.io.File

// 책방 내용 파일은 통째로 바뀔 수 있으므로 모양이 맞는지 확인한다. STORE_FILE을 주면 그 파일로 확인한다
class StoreDataTest {
    private val d=StoreData(json.fromJson(File(System.getenv("STORE_FILE")?:"src/main/assets/store.json").readText(),JsonObject::class.java))
    @Test fun contentFileIsComplete(){
        assertTrue(d.groups.size>=5);assertEquals("25",d.groups.first().code);assertTrue(d.groups.all{it.list.isNotEmpty()});assertTrue(d.groups.any{it.ranked})
        assertTrue(d.books.all{it.title.isNotBlank()&&it.key.isNotBlank()});assertEquals(d.books.size,d.books.map{it.shop}.toSet().size)
        assertEquals(listOf("best","new","all","pick","mine"),d.menu.map{it.first});assertTrue(d.hero.isNotEmpty())
        for(h in d.hero)if(h.go.startsWith("cat:"))assertNotNull(h.go,d.cats[h.go.drop(4)])
    }
    @Test fun listsKeepOrderAndPlace(){
        val g=d.groups.first();val b=d.of(g).first();assertEquals(g.code,d.group(b)?.code);assertEquals(1,d.places(b).first{it.first.code==g.code}.second)
        val sub=d.subs(g.code).first();assertEquals(g.code,sub.parent);assertEquals(d.all(g).size,d.all(g).toSet().size)
        assertTrue(d.fresh().zipWithNext().all{(a,b)->a.date>=b.date}&&d.fresh().all(d::out));assertTrue(d.soon().none(d::out))
    }
    @Test fun searchFindsTitleFirst(){
        val b=d.books[5];val r=d.search(b.title);assertEquals(b.title,r.first().title)
        assertTrue(d.search(b.title.take(4)+" "+b.publisher).any{it.id==b.id});assertTrue(d.search("   ").isEmpty());assertTrue(d.search("없는책이름zzz").isEmpty())
    }
}
