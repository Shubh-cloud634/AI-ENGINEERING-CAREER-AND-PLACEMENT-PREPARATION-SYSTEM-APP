package com.placementstudio.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.placementstudio.app.network.ApiClient
import com.placementstudio.app.network.LoginRequest
import com.placementstudio.app.network.RegisterRequest
import com.placementstudio.app.network.UserDto
import com.placementstudio.app.ui.components.DarkTextField
import com.placementstudio.app.ui.components.ErrorBanner
import com.placementstudio.app.ui.components.LimePillButton
import com.placementstudio.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onSuccess: (UserDto) -> Unit,
    onSwitchToRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1A1E33), ObsidianBg, ObsidianBg)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Brand header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(LimeAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.ArrowOutward,
                        contentDescription = null,
                        tint = LimeDarkText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "PLACEMENT STUDIO",
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    letterSpacing = 1.sp
                )
            }

            Spacer(Modifier.height(4.dp))

            // Floating role chips (from screenshot 3)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RolePreviewChip("ML Engineer", LimeAccent)
                RolePreviewChip("Software Engineer", PurpleDot)
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                RolePreviewChip("Campus Drive", RoseDot)
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Your next big role starts here.",
                color = TextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 38.sp
            )
            Text(
                text = "Log in to practice mock interviews, check resume gaps, and prepare for campus drives.",
                color = TextMuted,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            ErrorBanner(error)

            DarkTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = "Email",
                keyboardType = KeyboardType.Email
            )

            DarkTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = "Password",
                isPassword = true
            )

            Spacer(Modifier.height(4.dp))

            LimePillButton(
                text = "Log in",
                loading = loading,
                enabled = email.isNotBlank() && password.length >= 10,
                onClick = {
                    scope.launch {
                        loading = true
                        error = null
                        try {
                            val res = ApiClient.api.login(LoginRequest(email.trim(), password))
                            ApiClient.csrfToken = res.csrf
                            onSuccess(res.user)
                        } catch (t: Throwable) {
                            error = ApiClient.readableError(t)
                        } finally {
                            loading = false
                        }
                    }
                }
            )

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "New here? Create an account",
                    color = LimeAccent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable(onClick = onSwitchToRegister)
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onSuccess: (UserDto) -> Unit,
    onSwitchToLogin: () -> Unit
) {
    val roles = listOf("Student", "Graduate", "Recruiter")
    var selectedRole by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var college by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1F223D), ObsidianBg, Color(0xFF132215))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Create your account.",
                color = TextPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Build your profile and prepare with AI mock interviews and skill tracking.",
                color = TextMuted,
                fontSize = 14.sp
            )

            // Segmented pill selector (from screenshot 6)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    roles.forEachIndexed { idx, label ->
                        val active = selectedRole == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (active) LimeAccent else Color.Transparent)
                                .clickable { selectedRole = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) LimeDarkText else TextMuted,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            ErrorBanner(error)

            DarkTextField(value = name, onValueChange = { name = it }, placeholder = "Full name")
            DarkTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = "Email",
                keyboardType = KeyboardType.Email
            )
            DarkTextField(
                value = college,
                onValueChange = { college = it },
                placeholder = "College / University (optional)"
            )
            DarkTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = "Password (min 10 characters)",
                isPassword = true
            )

            LimePillButton(
                text = "Sign up",
                loading = loading,
                enabled = name.trim().length >= 2 && email.isNotBlank() && password.length >= 10,
                onClick = {
                    scope.launch {
                        loading = true
                        error = null
                        try {
                            val res = ApiClient.api.register(
                                RegisterRequest(name.trim(), email.trim(), password)
                            )
                            ApiClient.csrfToken = res.csrf
                            onSuccess(res.user)
                        } catch (t: Throwable) {
                            error = ApiClient.readableError(t)
                        } finally {
                            loading = false
                        }
                    }
                }
            )

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Already have an account? Log in",
                    color = LimeAccent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable(onClick = onSwitchToLogin)
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun RolePreviewChip(label: String, dotColor: Color) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(Modifier.width(8.dp))
            Text(text = label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
