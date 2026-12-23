package com.hitel.ssam

import android.app.Application
import androidx.test.runner.AndroidJUnitRunner

// 음성 안내 창이 다른 화면 시험을 가리지 않게 폰 기본으로 정해 두고 시작한다
class SsamRunner:AndroidJUnitRunner(){
    override fun callApplicationOnCreate(app:Application){
        app.getSharedPreferences("ssam_speech",0).edit().clear().putString("stt","PHONE").putString("tts","PHONE").putBoolean("asked",true).commit()
        super.callApplicationOnCreate(app)
    }
}
