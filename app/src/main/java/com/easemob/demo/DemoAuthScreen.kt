package com.easemob.demo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.easemobcommunity.emkit.catalog.User
import io.github.easemobcommunity.emkit.sdk.DataLayer
import io.github.easemobcommunity.emkit.sdk.EmKitSdk
import io.github.easemobcommunity.emkit.ui.compose.EmKitColors
import kotlinx.coroutines.launch

/**
 * 标准登录/注册页（严格对齐设计稿 01 与 01b）：
 * - 翡翠绿圆角品牌标「环」+ 左对齐标题与副标题；
 * - 「登录 | 注册」分段切换；
 * - 用户名 + 密码（带显隐眼睛图标切换）；
 * - 登录模式支持「保持登录状态」持久化；
 * - 注册模式支持确认密码、选填昵称与「注册并登录」一键闭环。
 */
@Composable
fun DemoAuthScreen(
    onAuthenticated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isRegisterMode by remember { mutableStateOf(false) }

    var username by remember { mutableStateOf(DemoSessionStore.lastUsername().ifBlank { "emkit_android_a" }) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmKitColors.Brand,
        unfocusedBorderColor = EmKitColors.Line,
        focusedLabelColor = EmKitColors.Brand,
        cursorColor = EmKitColors.Brand,
        focusedContainerColor = EmKitColors.Surface,
        unfocusedContainerColor = EmKitColors.Surface
    )

    // 执行登录或「注册并登录」一键闭环
    fun submit() {
        val u = username.trim().lowercase()
        val p = password
        if (u.isEmpty() || p.isEmpty()) {
            errorMsg = "请输入用户名和密码"
            return
        }
        if (isRegisterMode) {
            if (p.length < 6) {
                errorMsg = "密码长度至少 6 位"
                return
            }
            if (p != confirmPassword) {
                errorMsg = "两次输入的密码不一致"
                return
            }
        }
        loading = true
        errorMsg = null
        scope.launch {
            runCatching {
                if (isRegisterMode) {
                    DemoApiClient.register(u, p)
                }
                val loginRes = DemoApiClient.login(u, p)
                DemoSessionStore.saveLogin(loginRes, rememberMe = rememberMe)

                // 注册模式若填写了昵称，立即同步至 server-demo
                var finalNick = loginRes.nickname
                val trimmedNick = nickname.trim()
                if (isRegisterMode && trimmedNick.isNotEmpty()) {
                    val updated = DemoApiClient.updateMe(loginRes.sessionToken, trimmedNick, null)
                    DemoSessionStore.updateProfile(updated)
                    finalNick = updated.nickname
                }

                // 登录环信 5.x SDK
                EmKitSdk.login(loginRes.easemobUserId)
                DataLayer.upsertUsers(
                    listOf(
                        User(
                            userId = loginRes.easemobUserId,
                            nickname = finalNick,
                            avatarUrl = loginRes.avatarUrl.ifBlank { null }
                        )
                    )
                )
            }.onSuccess {
                loading = false
                onAuthenticated()
            }.onFailure { err ->
                loading = false
                errorMsg = (if (isRegisterMode) "注册失败：" else "登录失败：") + (err.message ?: "请检查网络或服务状态")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EmKitColors.Background)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // 翡翠绿圆角品牌标「环」
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(EmKitColors.Brand),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "环",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 左对齐主标题与副标题
        Text(
            text = if (isRegisterMode) "创建环信账号" else "欢迎使用环信 IM",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = EmKitColors.Ink
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isRegisterMode) "注册后自动登录，立即体验即时通讯" else "使用账号密码登录，与多端实时互通",
            fontSize = 14.sp,
            color = EmKitColors.Muted
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 「登录 | 注册」分段切换条
        Surface(
            color = EmKitColors.BrandSoft,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.5.dp, EmKitColors.Line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                SegmentTabButton(
                    title = "登录",
                    selected = !isRegisterMode,
                    onClick = {
                        isRegisterMode = false
                        errorMsg = null
                    },
                    modifier = Modifier.weight(1f)
                )
                SegmentTabButton(
                    title = "注册",
                    selected = isRegisterMode,
                    onClick = {
                        isRegisterMode = true
                        errorMsg = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 表单纯白卡片
        Surface(
            color = EmKitColors.Surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.5.dp, EmKitColors.Line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 用户名输入框
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("用户名") },
                    placeholder = { Text("小写字母、数字、_ - .") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // 密码输入框（带显隐眼睛切换）
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("密码") },
                    placeholder = { Text(if (isRegisterMode) "至少 6 位密码" else "请输入密码") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(onClick = { passwordVisible = !passwordVisible }) {
                            Text(
                                text = if (passwordVisible) "隐藏" else "显示",
                                color = EmKitColors.Brand,
                                fontSize = 12.sp
                            )
                        }
                    },
                    colors = fieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isRegisterMode) {
                    // 注册模式：确认密码（带显隐切换）
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("确认密码") },
                        placeholder = { Text("请再次输入密码") },
                        singleLine = true,
                        visualTransformation = if (confirmPasswordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            TextButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                                Text(
                                    text = if (confirmPasswordVisible) "隐藏" else "显示",
                                    color = EmKitColors.Brand,
                                    fontSize = 12.sp
                                )
                            }
                        },
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 注册模式：选填昵称
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text("昵称（选填）") },
                        placeholder = { Text("默认使用用户名") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 保持登录状态勾选栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { rememberMe = !rememberMe },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = EmKitColors.Brand,
                            uncheckedColor = EmKitColors.Muted
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "保持登录状态",
                        fontSize = 14.sp,
                        color = EmKitColors.Ink
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = EmKitColors.Badge,
                        fontSize = 13.sp
                    )
                }

                // 主操作按钮
                Button(
                    onClick = { submit() },
                    enabled = !loading && username.isNotBlank() && password.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmKitColors.Brand,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = if (isRegisterMode) "注册并登录" else "登录",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/** 分段切换单项按钮 */
@Composable
private fun SegmentTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) EmKitColors.Surface else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) EmKitColors.Brand else EmKitColors.Muted
        )
    }
}
