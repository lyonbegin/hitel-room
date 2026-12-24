package com.hitel.ssam

import org.junit.Assert.*
import org.junit.Test

// 내 서재: 새 책은 원본과 따로 보이고, 족보는 족보로 모인다
class LibraryTest {
    @Test fun everythingHasItsShelf(){
        val a=MyBook("a","쎈",10,from="store");val b=MyBook("b","중간고사",4,from="exam");val c=MyBook("c","내 PDF",3)
        val v=volumes(listOf(a,b,c),mapOf("a" to listOf(Made(page=0,parts=listOf(MadePart("t","x"))),Made(page=1,parts=listOf(MadePart("t","x")))),"c" to emptyList()))
        assertEquals(listOf(Shelf.Made to "a",Shelf.Book to "a",Shelf.Exam to "b",Shelf.Book to "c"),v.map{it.shelf to it.book.id});assertEquals(2,v[0].count)
    }
    @Test fun oldBooksStillOpen(){val b=com.google.gson.Gson().fromJson("""{"id":"x","title":"옛 책","pages":3,"page":1,"kind":"pdf"}""",MyBook::class.java);assertEquals("",b.from);assertEquals(Shelf.Book,volumes(listOf(b),emptyMap()).single().shelf)}
}
