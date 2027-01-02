package com.hitel.ssam

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class WeatherTest {
    private val z=ZoneId.of("Asia/Seoul")
    private fun at(d:Int,h:Int,m:Int=0)=LocalDateTime.of(2027,1,d,h,m).atZone(z).toInstant().toEpochMilli()
    private val dawn=Sky().until(at(4,6),8,0,12,zone=z)
    @Test fun cloudsComeAsFastAsProblemsAreLeft(){
        assertEquals(90,dawn.every);assertEquals(0,dawn.until(at(4,8,29),8,0,12,zone=z).clouds.size)
        assertEquals(6,dawn.until(at(4,16,30),8,0,12,zone=z).clouds.size)
        // 아침에 네 문제를 풀어 두면 절반만 생긴다
        assertEquals(3,dawn.until(at(4,7),8,4,12,zone=z).until(at(4,16,30),8,4,12,zone=z).clouds.size)
        // 한 번에 보내나 나눠 보내나 같다
        var s=dawn;for(m in 1..600)s=s.until(at(4,6)+m*60_000L,8,0,12,zone=z);assertEquals(dawn.until(at(4,16),8,0,12,zone=z).clouds.map{it.id to it.level},s.clouds.map{it.id to it.level})
    }
    @Test fun cloudsGrowWorseUntilLightning(){
        val a=dawn.until(at(4,16,30),8,0,12,zone=z);assertEquals(listOf(3,3,3,2,2,1),a.clouds.map{it.level})
        val b=dawn.until(at(4,23,59),8,0,12,zone=z);assertEquals(Sky.HITS,b.clouds.count{it.level==4});assertEquals(4,b.clouds.first().level)
    }
    @Test fun everyProblemClearsTheWorstAndTheLastClearsAll(){
        var s=dawn.until(at(4,18),8,0,12,zone=z);val n=s.clouds.size;assertEquals(4,s.worst);var before=n
        for(k in 1..8){s=s.until(at(4,18,k),8,k,12,hold=true,zone=z);assertTrue(s.clouds.size<before||before==0);before=s.clouds.size;if(k==1)assertTrue(s.worst<4)}
        assertEquals(0,s.clouds.size);assertEquals(0,s.every)
        // 미션을 마치면 다음 날 아침 7시까지 맑고, 그 뒤로 다시 흐려진다
        assertEquals(0,s.until(at(5,7),8,0,12,zone=z).clouds.size);assertEquals(1,s.until(at(5,8,30),8,0,12,zone=z).clouds.size)
    }
    @Test fun solvingHoldsTheSkyAndRoomIsTheLimit(){
        assertEquals(0,dawn.until(at(4,12),8,0,12,hold=true,zone=z).clouds.size);assertEquals(0,dawn.until(at(4,20),8,0,0,zone=z).clouds.size)
        val long=dawn.until(at(8,20),8,0,5,zone=z);assertEquals(5,long.clouds.size);assertEquals(5,long.clouds.count{it.bolt})
        assertEquals(0,long.until(at(8,21),8,8,5,zone=z).clouds.size);assertEquals(long,json.fromJson(json.toJson(long),Sky::class.java))
    }
    @Test fun yesterdaysCloudsClearWhenTodayIsAlreadySolved(){
        val s=dawn.until(at(4,20),8,0,12,zone=z);assertTrue(s.clouds.size>4)
        assertEquals(0,s.until(at(5,18),8,8,12,zone=z).clouds.size)
        assertTrue(s.until(at(5,6),8,4,12,zone=z).clouds.size<s.until(at(5,6),8,0,12,zone=z).clouds.size)
    }
    @Test fun aClockSetBackStillClearsSolvedProblems(){
        val s=dawn.until(at(4,20),8,0,12,zone=z);assertEquals(0,s.until(at(4,19),8,8,12,zone=z).clouds.size)
        assertEquals(s.clouds.size,s.until(at(4,19),8,0,12,zone=z).clouds.size)
    }
}
