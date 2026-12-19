package com.easemob.demo

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hyphenate.chat.EMClient
import io.github.easemobcommunity.emkit.catalog.EventNames
import io.github.easemobcommunity.emkit.catalog.FeatureCustomPayload
import io.github.easemobcommunity.emkit.catalog.FeatureUnavailablePayload
import io.github.easemobcommunity.emkit.catalog.FeedbackPayload
import io.github.easemobcommunity.emkit.core.EmKit
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.ui.compose.EmKitHomeScreen
import kotlinx.coroutines.launch

/**
 * Demo 主 Activity。
 * 未登录时展示登录表单（调用 EmKitSdk.login 对接 server-demo）；
 * 登录成功后直接呈现环信 UIKit 5.x 开箱即用的 EmKitHomeScreen。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    DemoAppRoot()
                }
            }
        }
    }
}

@Composable
private fun DemoAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loggedIn by remember { mutableStateOf(EMClient.getInstance().isLoggedIn) }
    var userId by remember { mutableStateOf("emkit_android_a") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // 宿主统一处理 UIKit 抛出的反馈与功能占位事件（UIKit 自身不弹 Toast）
    DisposableEffect(Unit) {
        val cancelUnavailable = EmKit.onEvent(EventNames.FEATURE_UNAVAILABLE) { payload ->
            val feature = (payload as? FeatureUnavailablePayload)?.feature ?: ""
            Toast.makeText(context, "下期见 ($feature)", Toast.LENGTH_SHORT).show()
        }
        val cancelCustom = EmKit.onEvent(EventNames.FEATURE_CUSTOM) { payload ->
            val actionId = (payload as? FeatureCustomPayload)?.actionId ?: ""
            Toast.makeText(context, "扩展能力占位：$actionId", Toast.LENGTH_SHORT).show()
        }
        val cancelFeedback = EmKit.onEvent(EventNames.FEEDBACK) { payload ->
            val key = (payload as? FeedbackPayload)?.messageKey ?: ""
            val msg = if (key == "copied") "已复制" else key
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
        onDispose {
            cancelUnavailable()
            cancelCustom()
            cancelFeedback()
        }
    }

    if (loggedIn) {
        EmKitHomeScreen(modifier = Modifier.fillMaxSize())
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("环信 UIKit 5.x Demo", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedTextField(
                value = userId,
                onValueChange = { userId = it },
                label = { Text("用户 ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (loading) {
                CircularProgressIndicator()
            } else {
                Button(
                    enabled = userId.isNotBlank(),
                    onClick = {
                        loading = true
                        errorMsg = null
                        scope.launch {
                            runCatching { EmKitSdk.login(userId.trim()) }
                                .onSuccess {
                                    loading = false
                                    loggedIn = true
                                }
                                .onFailure { err ->
                                    loading = false
                                    errorMsg = "登录失败：${err.message}"
                                }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("登录")
                }
            }
        }
    }
}
