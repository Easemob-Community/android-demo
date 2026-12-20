package com.easemob.demo

import android.app.Application
import com.hyphenate.chat.EMClient
import com.hyphenate.chat.EMOptions
import io.github.easemobcommunity.emkit.catalog.ContactSearchUserInput
import io.github.easemobcommunity.emkit.catalog.ContactSearchUserOutput
import io.github.easemobcommunity.emkit.catalog.Ops
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.sdk.KitConfig

/**
 * Demo 宿主 Application。
 * 职责边界：
 * 1. 初始化本地会话存储（DemoSessionStore）与环信 5.x SDK；
 * 2. 通过 EmKitSdk.setup 接入已初始化的 EMClient，并注入 tokenProvider；
 * 3. 通过 EmKit.override(Ops.contactSearchUser) 接入 server-demo 真模糊搜索。
 */
class DemoApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // 0. 初始化持久化会话存储
        DemoSessionStore.init(this)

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
                tokenProvider = { userId -> resolveEasemobToken(userId) }
            )
        )

        // 3. 覆盖 contact.searchUser，对接 server-demo GET /api/users/search 真模糊搜索
        EmKit.override(Ops.contactSearchUser) { input: ContactSearchUserInput, _ ->
            val keyword = input.keyword.trim()
            if (keyword.isEmpty()) {
                ContactSearchUserOutput(items = emptyList())
            } else {
                val sessionToken = DemoSessionStore.activeSessionToken
                if (sessionToken.isBlank()) {
                    throw IllegalStateException("会话未登录，请重新登录后再搜索")
                }
                val profiles = DemoApiClient.searchUsers(sessionToken, keyword)
                val users = profiles.map { p ->
                    User(
                        userId = p.userId,
                        nickname = p.nickname,
                        avatarUrl = p.avatarUrl.ifBlank { null }
                    )
                }
                DataLayer.upsertUsers(users)
                ContactSearchUserOutput(items = users)
            }
        }
    }

    /**
     * 获取指定用户的环信 Token：
     * 优先消费登录刚换取的一次性 Token；否则使用 sessionToken 调 /api/easemob/token 续签。
     */
    private suspend fun resolveEasemobToken(userId: String): String {
        DemoSessionStore.consumePendingEasemobToken(userId)?.let { return it }
        val sessionToken = DemoSessionStore.activeSessionToken
        if (sessionToken.isNotBlank()) {
            return DemoApiClient.refreshEasemobToken(sessionToken)
        }
        // 兜底：兼容未走密码登录流程的测试账号
        val loginRes = DemoApiClient.login(userId, EasemobConfig.DEFAULT_PASSWORD)
        DemoSessionStore.saveLogin(loginRes, rememberMe = false)
        return loginRes.token
    }
}
