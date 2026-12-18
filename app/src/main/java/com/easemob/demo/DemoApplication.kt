package com.easemob.demo

import android.app.Application
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMOptions

class DemoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val options = EMOptions().apply { appKey = EasemobConfig.APP_KEY }
        EMClient.getInstance().init(this, options)
    }
}
