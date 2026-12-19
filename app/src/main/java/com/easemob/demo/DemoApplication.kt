package com.easemob.demo

import android.app.Application
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMOptions
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.sdk.KitConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Demo 宿主 Application。
 * 职责边界：
 * 1. 由宿主直接用 AppKey 初始化环信 5.x SDK；
 * 2. 通过 EmKitSdk.setup 接入已初始化的 EMClient，并通过 tokenProvider 向 server-demo 申请登录 Token。
 */
class DemoApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // 1. 初始化环信 SDK（显式赋值局部变量避免 Kotlin apply 作用域遮蔽）
        val key = EasemobConfig.APP_KEY
        val options = EMOptions().apply {
            setAppKey(key)
            setIncludeSendMessageInMessageListener(false)
        }
        EMClient.getInstance().init(this, options)

        // 2. 接入环信 UIKit 5.x
        EmKitSdk.setup(
            emClient = EMClient.getInstance(),
            cfg = KitConfig(
                tokenProvider = { userId -> fetchTokenFromAppServer(userId, EasemobConfig.DEFAULT_PASSWORD) }
            )
        )
    }

    companion object {
        /** 向本地 server-demo 请求指定用户的环信登录 Token */
        suspend fun fetchTokenFromAppServer(userId: String, password: String): String =
            withContext(Dispatchers.IO) {
                val url = URL("${EasemobConfig.SERVER_BASE}/api/login")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                conn.connectTimeout = 10_000
                conn.readTimeout = 10_000
                val payload = """{"username":"$userId","password":"$password"}"""
                conn.outputStream.use { it.write(payload.toByteArray()) }
                val text = try {
                    conn.inputStream.bufferedReader().readText()
                } finally {
                    conn.disconnect()
                }
                JSONObject(text).getString("token")
            }
    }
}
