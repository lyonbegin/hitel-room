package com.hitel.ssam

import android.app.Application
import androidx.test.runner.AndroidJUnitRunner

// 음성 안내 창이 다른 화면 시험을 가리지 않게 폰 기본으로 정해 두고 시작한다
// 실제 서버에는 절대 붙지 않는다. 연동 시험만 -e server로 받은 시험용 서버를 쓴다
class SsamRunner:AndroidJUnitRunner(){
    private var server=""
    override fun onCreate(arguments:android.os.Bundle?){server=arguments?.getString("server").orEmpty();Cloud.base=server;super.onCreate(arguments)}
    override fun callApplicationOnCreate(app:Application){
        Cloud.base=server
        app.getSharedPreferences("ssam_speech",0).edit().clear().putString("stt","PHONE").putString("tts","PHONE").putBoolean("asked",true).commit()
        // 처음 켰을 때의 소개는 그것만 보는 시험(StartTest)에서 연다
        app.getSharedPreferences("ssam_start",0).edit().putBoolean("done",true).commit()
        super.callApplicationOnCreate(app)
    }
}
