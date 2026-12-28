package com.hitel.ssai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/*
 * Taxi and map apps open a trip by address only when it carries coordinates; a name alone is thrown away.
 * This turns the owner's words into coordinates with the phone's own geocoder. No key and no server of ours is needed.
 */

data class Place(val name:String,val address:String,val lat:Double,val lng:Double)

/** What can be decided without a phone. */
object PlaceTalk {
    /** The slots that a place fills besides its own name. */
    val sides=listOf("from","to")
    private val here=Regex("^(지금 ?있는 ?곳|여기|이 ?자리|현재 ?위치|현 ?위치|내 ?위치|here|my location|current location)$",RegexOption.IGNORE_CASE)
    fun isHere(s:String)=here.matches(s.trim())
    /** Which places the skills of this request need as coordinates. */
    fun wanted(skills:List<AppSkill>)=sides.filter{side->skills.any{s->s.steps.any{m->"{${side}_lat}" in m.text}}}
    fun values(side:String,p:Place)=mapOf(side+"_lat" to "%.6f".format(Locale.US,p.lat),side+"_lng" to "%.6f".format(Locale.US,p.lng))
    fun meters(a:Place,b:Place):Double {
        fun r(x:Double)=Math.toRadians(x)
        val h=sin(r(b.lat-a.lat)/2).pow(2)+cos(r(a.lat))*cos(r(b.lat))*sin(r(b.lng-a.lng)/2).pow(2)
        return 2*6371000*asin(sqrt(h.coerceIn(0.0,1.0)))
    }
    /** Places that lie close together are one place. */
    fun apart(all:List<Place>)=all.fold(listOf<Place>()){l,p->if(l.any{meters(it,p)<1000})l else l+p}
    fun line(p:Place)=if(p.name.isBlank()||AppTalk.squash(p.name) in AppTalk.squash(p.address))p.address else p.name+" ("+p.address+")"
}

object Places {
    class Problem(val say:String,val permission:Boolean=false):Exception(say)
    private fun place(a:Address)=Place(a.featureName?.takeIf{n->n.any{it.isLetter()}}.orEmpty(),(0..a.maxAddressLineIndex).joinToString(" "){a.getAddressLine(it).orEmpty()}.removePrefix("대한민국 ").trim(),a.latitude,a.longitude)
    private suspend fun ask(call:(Geocoder.GeocodeListener)->Unit,old:()->List<Address>?):List<Address> {
        if(Build.VERSION.SDK_INT<33)return runCatching{old()}.getOrNull().orEmpty()
        return withTimeoutOrNull(12_000){suspendCancellableCoroutine{k->
            call(object:Geocoder.GeocodeListener{
                override fun onGeocode(all:MutableList<Address>){if(k.isActive)k.resume(all.toList())}
                override fun onError(message:String?){if(k.isActive)k.resume(emptyList())}
            })
        }}.orEmpty()
    }
    /** Places in Korea with this name or address, the likeliest first. */
    @Suppress("DEPRECATION") suspend fun search(c:Context,name:String):List<Place> {
        if(!Geocoder.isPresent())throw Problem("이 휴대폰에는 장소를 찾는 기능이 없어요.")
        val g=Geocoder(c,Locale.KOREAN)
        return ask({g.getFromLocationName(name,5,33.0,124.5,38.7,131.9,it)}){g.getFromLocationName(name,5,33.0,124.5,38.7,131.9)}.filter{it.hasLatitude()&&it.hasLongitude()}.map(::place)
    }
    @Suppress("DEPRECATION") private suspend fun name(c:Context,l:Location):Place {
        val g=Geocoder(c,Locale.KOREAN)
        val a=if(Geocoder.isPresent())ask({g.getFromLocation(l.latitude,l.longitude,1,it)}){g.getFromLocation(l.latitude,l.longitude,1)}.firstOrNull() else null
        return Place("",a?.let(::place)?.address.orEmpty(),l.latitude,l.longitude)
    }
    @SuppressLint("MissingPermission") suspend fun here(c:Context):Place {
        if(!PhoneBasics.allowedAny(c,Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))throw Problem("위치 권한이 필요해요.",true)
        val m=c.getSystemService(LocationManager::class.java)?:throw Problem("이 휴대폰에서는 위치를 알 수 없어요.")
        if(!m.isLocationEnabled)throw Problem("휴대폰의 위치가 꺼져 있어요. 위치를 켜 주세요.")
        val from=m.getProviders(true)
        val last=from.mapNotNull{runCatching{m.getLastKnownLocation(it)}.getOrNull()}.maxByOrNull{it.time}
        if(last!=null&&System.currentTimeMillis()-last.time<60_000&&last.accuracy<100)return name(c,last)
        val ways=listOf("fused",LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER).filter{it in from}
        for(way in ways){
            val now=withTimeoutOrNull(10_000){suspendCancellableCoroutine<Location?>{k->
                val stop=CancellationSignal();k.invokeOnCancellation{stop.cancel()}
                if(Build.VERSION.SDK_INT>=30)runCatching{m.getCurrentLocation(way,stop,c.mainExecutor){if(k.isActive)k.resume(it)}}.onFailure{if(k.isActive)k.resume(null)} else k.resume(null)
            }}
            if(now!=null)return name(c,now)
        }
        // An old position would send a taxi to the wrong street.
        return last?.takeIf{System.currentTimeMillis()-it.time<300_000}?.let{name(c,it)}?:throw Problem("지금 위치를 알아내지 못했어요. 출발지를 말해 주세요.")
    }
    /** The request with coordinates added, and what they were found to be. */
    suspend fun fill(c:Context,m:Manual,a:PhoneAsk):Pair<PhoneAsk,List<String>> {
        var values=a.values;val said=mutableListOf<String>()
        for(side in PlaceTalk.wanted(ManualPlan.choices(m,a))){
            val name=values[side]?.takeIf{it.isNotBlank()}?:continue
            val label=PhoneTool.short(side)
            val p=if(PlaceTalk.isHere(name))here(c) else{
                val all=PlaceTalk.apart(search(c,name))
                if(all.isEmpty())throw Problem("‘$name’의 위치를 찾지 못했어요. "+label+"의 주소나 더 정확한 이름을 알려 주세요.")
                if(all.size>1)throw Problem("‘$name’이(가) 여러 곳이에요. 어디인지 알려 주세요: "+all.take(4).joinToString(" / "){PlaceTalk.line(it)})
                all[0]
            }
            values=values+PlaceTalk.values(side,p)
            said+="$label: "+(if(PlaceTalk.isHere(name))"지금 있는 곳" else name)+" = "+PlaceTalk.line(p)
        }
        return a.copy(values=values) to said
    }
}
