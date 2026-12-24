// Generated from the web app's own icons (Lucide 0.468.0, ISC licence, and app.js paths) so both look the same.
package com.hitel.ssai

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private fun icon(name:String,width:Float,vararg paths:String):ImageVector {
    val b=ImageVector.Builder(name,24.dp,24.dp,24f,24f)
    paths.forEach{b.addPath(addPathNodes(it),stroke=SolidColor(Color.Black),strokeLineWidth=width,strokeLineCap=StrokeCap.Round,strokeLineJoin=StrokeJoin.Round)}
    return b.build()
}

internal object Lucide {
    val Globe2 by lazy{icon("globe-2",2f,"M21.54 15H17a2 2 0 0 0-2 2v4.54","M7 3.34V5a3 3 0 0 0 3 3a2 2 0 0 1 2 2c0 1.1.9 2 2 2a2 2 0 0 0 2-2c0-1.1.9-2 2-2h3.17","M11 21.95V18a2 2 0 0 0-2-2a2 2 0 0 1-2-2v-1a2 2 0 0 0-2-2H2.05","M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z")}
    val Volume2 by lazy{icon("volume-2",2f,"M11 4.702a.705.705 0 0 0-1.203-.498L6.413 7.587A1.4 1.4 0 0 1 5.416 8H3a1 1 0 0 0-1 1v6a1 1 0 0 0 1 1h2.416a1.4 1.4 0 0 1 .997.413l3.383 3.384A.705.705 0 0 0 11 19.298z","M16 9a5 5 0 0 1 0 6","M19.364 18.364a9 9 0 0 0 0-12.728")}
    val History by lazy{icon("history",2f,"M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8","M3 3v5h5","M12 7v5l4 2")}
    val Camera by lazy{icon("camera",2f,"M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3l-2.5-3z","M9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z")}
    val AudioLines by lazy{icon("audio-lines",2f,"M2 10v3","M6 6v11","M10 3v18","M14 8v7","M18 5v13","M22 10v3")}
    val Send by lazy{icon("send",2f,"M14.536 21.686a.5.5 0 0 0 .937-.024l6.5-19a.496.496 0 0 0-.635-.635l-19 6.5a.5.5 0 0 0-.024.937l7.93 3.18a2 2 0 0 1 1.112 1.11z","m21.854 2.147-10.94 10.939")}
    val Settings2 by lazy{icon("settings-2",2f,"M20 7h-9","M14 17H5","M14 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z","M4 7a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z")}
    val Info by lazy{icon("info",2f,"M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0Z","M12 16v-4","M12 8h.01")}
    val MapPin by lazy{icon("map-pin",2f,"M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0","M9 10a3 3 0 1 0 6 0a3 3 0 1 0 -6 0Z")}
    val Phone by lazy{icon("phone",2f,"M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z")}
    val Languages by lazy{icon("languages",2f,"m5 8 6 6","m4 14 6-6 2-3","M2 5h12","M7 2h1","m22 22-5-10-5 10","M14 18h6")}
    val PlaneLanding by lazy{icon("plane-landing",2f,"M2 22h20","M3.77 10.77 2 9l2-4.5 1.1.55c.55.28.9.84.9 1.45s.35 1.17.9 1.45L8 8.5l3-6 1.05.53a2 2 0 0 1 1.09 1.52l.72 5.4a2 2 0 0 0 1.09 1.52l4.4 2.2c.42.22.78.55 1.01.96l.6 1.03c.49.88-.06 1.98-1.06 2.1l-1.18.15c-.47.06-.95-.02-1.37-.24L4.29 11.15a2 2 0 0 1-.52-.38Z")}
    val Map by lazy{icon("map",2f,"M14.106 5.553a2 2 0 0 0 1.788 0l3.659-1.83A1 1 0 0 1 21 4.619v12.764a1 1 0 0 1-.553.894l-4.553 2.277a2 2 0 0 1-1.788 0l-4.212-2.106a2 2 0 0 0-1.788 0l-3.659 1.83A1 1 0 0 1 3 19.381V6.618a1 1 0 0 1 .553-.894l4.553-2.277a2 2 0 0 1 1.788 0z","M15 5.764v15","M9 3.236v15")}
    val CarFront by lazy{icon("car-front",2f,"m21 8-2 2-1.5-3.7A2 2 0 0 0 15.646 5H8.4a2 2 0 0 0-1.903 1.257L5 10 3 8","M7 14h.01","M17 14h.01","M5 10h14a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2Z","M5 18v2","M19 18v2")}
    val House by lazy{icon("house",2f,"M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8","M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")}
    val Utensils by lazy{icon("utensils",2f,"M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2","M7 2v20","M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3Zm0 0v7")}
    val ScanLine by lazy{icon("scan-line",2f,"M3 7V5a2 2 0 0 1 2-2h2","M17 3h2a2 2 0 0 1 2 2v2","M21 17v2a2 2 0 0 1-2 2h-2","M7 21H5a2 2 0 0 1-2-2v-2","M7 12h10")}
    val BusFront by lazy{icon("bus-front",2f,"M4 6 2 7","M10 6h4","m22 7-2-1","M6 3h12a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2Z","M4 11h16","M8 15h.01","M16 15h.01","M6 19v2","M18 21v-2")}
    val Smartphone by lazy{icon("smartphone",2f,"M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-16a2 2 0 0 1 2 -2Z","M12 18h.01")}
    val Footprints by lazy{icon("footprints",2f,"M4 16v-2.38C4 11.5 2.97 10.5 3 8c.03-2.72 1.49-6 4.5-6C9.37 2 10 3.8 10 5.5c0 3.11-2 5.66-2 8.68V16a2 2 0 1 1-4 0Z","M20 20v-2.38c0-2.12 1.03-3.12 1-5.62-.03-2.72-1.49-6-4.5-6C14.63 6 14 7.8 14 9.5c0 3.11 2 5.66 2 8.68V20a2 2 0 1 0 4 0Z","M16 17h4","M4 13h4")}
    val MessageCircle by lazy{icon("message-circle",2f,"M7.9 20A9 9 0 1 0 4 16.1L2 22Z")}
    val More by lazy{icon("more",3f,"M5 12h.01","M12 12h.01","M19 12h.01")}
    val Keypad by lazy{icon("grip",3f,"M5 5h.01","M12 5h.01","M19 5h.01","M5 12h.01","M12 12h.01","M19 12h.01","M5 19h.01","M12 19h.01","M19 19h.01")}
    val Bot by lazy{icon("bot",2f,"M12 8V4H8","M6 8h12a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2Z","M2 14h2","M20 14h2","M15 13v2","M9 13v2")}
    val Video by lazy{icon("video",2f,"m16 13 5.223 3.482a.5.5 0 0 0 .777-.416V7.870a.5.5 0 0 0-.752-.432L16 10.500","M4 6h10a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2Z")}
    val Note by lazy{icon("file-text",2f,"M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z","M14 2v4a2 2 0 0 0 2 2h4","M8 13h8","M8 17h8")}
    val Heart by lazy{icon("heart",2f,"M12 20S3 14 3 8.500A4.500 4.500 0 0 1 12 6a4.500 4.500 0 0 1 9 2.500C21 14 12 20 12 20Z")}
    val Ban by lazy{icon("ban",2f,"M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0Z","m5 5 14 14")}
    val Link by lazy{icon("link",2f,"M10 13a5 5 0 0 0 7.540.540l3-3a5 5 0 0 0-7.070-7.070l-1.720 1.710","M14 11a5 5 0 0 0-7.540-.540l-3 3a5 5 0 0 0 7.070 7.070l1.710-1.710")}
    val Check by lazy{icon("check",2f,"M20 6 9 17l-5-5")}
    val X by lazy{icon("x",2f,"M18 6 6 18","m6 6 12 12")}
}

/** The line icons app.js draws for the web app. */
internal object SsaiIcons {
    val Home by lazy{icon("home",1.9f,"M3 10 12 2l9 8v11h-6v-8H9v8H3Z")}
    val Chat by lazy{icon("chat",1.9f,"M4 4h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H9l-6 4V5Z M8 11h.1m4 0h.1m4 0h.1")}
    val Phone by lazy{icon("phone",1.9f,"M7 3H4c-3 1 0 9 4 13s12 7 13 4v-4l-5-2-2 2q-4-2-6-6l2-2Z M14 3q7 0 7 7m-7-3q3 0 3 3")}
    val Receive by lazy{icon("receive",1.9f,"M4 3h3.5L10 9l-2.5 2Q10 16 15 18l2-2.5 4 2.5v2.5q0 2.5-5 0.5Q5 17 2.5 6Q2 3 4 3Z M13 9l2.2-6 2.2 6M14 7h2.5M20.5 3v6")}
    val Agent by lazy{icon("agent",1.9f,"M10 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM2.5 21v-2a5 5 0 0 1 5-5h5a5 5 0 0 1 5 5v2M20 3l.75 2.25L23 6l-2.25.75L20 9l-.75-2.25L17 6l2.25-.75Z")}
    val Bell by lazy{icon("bell",1.9f,"M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M9 21h6")}
    val Menu by lazy{icon("menu",1.9f,"M3 5h18M3 12h18M3 19h18")}
    val Search by lazy{icon("search",1.9f,"M18 10A8 8 0 1 1 2 10a8 8 0 0 1 16 0m-2 6 6 6")}
    val Back by lazy{icon("back",1.9f,"M15 4 7 12l8 8")}
    val Next by lazy{icon("next",1.9f,"M9 4l8 8-8 8")}
    val Bag by lazy{icon("bag",1.9f,"M3 7h18v14H3zM8 7V3h8v4M3 13h18M11 13v2h2v-2")}
    val Book by lazy{icon("book",1.9f,"M3 5q4-2 9 0 5-2 9 0v15q-4-2-9 0-5-2-9 0ZM12 5v15")}
    val Food by lazy{icon("food",1.9f,"M4 2v6q3 4 6 0V2M7 2v19M19 21V2q-6 5-4 11h4")}
    val Plus by lazy{icon("plus",1.9f,"M9 3h6v6h6v6h-6v6H9v-6H3V9h6Z")}
    val Train by lazy{icon("train",1.9f,"M5 4q7-3 14 0v13H5ZM5 11h14M8 17l-3 5m11-5 3 5M8 14h.1m8 0h.1")}
    val Tool by lazy{icon("tool",1.9f,"M14 3a6 6 0 0 0-5 8l-7 7 4 4 7-7a6 6 0 0 0 8-6l-4 3-5-5Z")}
    val Star by lazy{icon("star",1.9f,"m12 2 3 7 7 3-7 3-3 7-3-7-7-3 7-3Z")}
    val Grid by lazy{icon("grid",1.9f,"M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z")}
    val Mic by lazy{icon("mic",1.9f,"M9 5a3 3 0 0 1 6 0v7a3 3 0 0 1-6 0zM5 11a7 7 0 0 0 14 0M12 18v4")}
    val Time by lazy{icon("time",1.9f,"M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M12 6v6l4 2")}
    val Camera by lazy{icon("camera",1.9f,"M3 6h5l2-3h4l2 3h5v14H3zm13 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0")}
    // desk.js, used on the receive and crew screens
    val Edit by lazy{icon("edit",1.8f,"M3 21l5-1L21 7l-4-4L4 16zM14 6l4 4")}
    val Add by lazy{icon("add",1.8f,"M12 5v14M5 12h14")}
    val Arrow by lazy{icon("arrow",1.8f,"M4 12h16m-6-6 6 6-6 6")}
    val Play by lazy{icon("play",1.8f,"M7 4v16l13-8z")}
    val Voice by lazy{icon("voice",1.8f,"M3 9v6m4-9v12m5-15v18m5-14v10m4-7v4")}
    val Down by lazy{icon("down",1.8f,"M6 9l6 6 6-6")}
    val Profile by lazy{icon("profile",1.8f,"M16 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0M4 21c0-9 16-9 16 0")}
    /** One icon per home topic, in the order of catalog.json. */
    fun named(key:String):ImageVector = when(key){
        "home"->Home
        "chat"->Chat
        "phone"->Phone
        "receive"->Receive
        "agent"->Agent
        "bell"->Bell
        "menu"->Menu
        "search"->Search
        "back"->Back
        "next"->Next
        "bag"->Bag
        "book"->Book
        "food"->Food
        "plus"->Plus
        "train"->Train
        "tool"->Tool
        "star"->Star
        "grid"->Grid
        "mic"->Mic
        "time"->Time
        "camera"->Camera
        else->Chat
    }
    /** The selected home tab: filled, with the door cut out. */
    val homeFilled by lazy{
        val b=ImageVector.Builder("home-filled",24.dp,24.dp,24f,24f)
        b.addPath(addPathNodes("M3 10 12 2l9 8v11h-6v-8H9v8H3Z"),fill=SolidColor(Color.Black),stroke=SolidColor(Color.Black),strokeLineWidth=1.9f,strokeLineJoin=StrokeJoin.Round)
        b.build()
    }
}
