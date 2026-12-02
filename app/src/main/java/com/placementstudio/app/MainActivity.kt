package com.placementstudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.placementstudio.app.network.ApiClient
import com.placementstudio.app.network.UserDto
import com.placementstudio.app.ui.components.NexoraTopBar
import com.placementstudio.app.ui.screens.*
import com.placementstudio.app.ui.theme.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PlacementStudioTheme {
                PlacementStudioApp()
            }
        }
    }
}

@Composable
fun PlacementStudioApp() {
    var user by remember { mutableStateOf<UserDto?>(null) }
    var showRegister by remember { mutableStateOf(false) }
    var currentScreen by remember { mutableStateOf(AppScreen.DASHBOARD) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBg) {
        val activeUser = user
        if (activeUser == null) {
            if (showRegister) {
                RegisterScreen(
                    onSuccess = { u -> user = u; currentScreen = AppScreen.DASHBOARD },
                    onSwitchToLogin = { showRegister = false }
                )
            } else {
                LoginScreen(
                    onSuccess = { u -> user = u; currentScreen = AppScreen.DASHBOARD },
                    onSwitchToRegister = { showRegister = true }
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = CardSurface,
                        drawerContentColor = TextPrimary
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                "PLACEMENT STUDIO",
                                color = LimeAccent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                letterSpacing = 1.2.sp
                            )
                            Text(activeUser.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(activeUser.email, color = TextMuted, fontSize = 12.sp)
                        }
                        HorizontalDivider(color = CardBorder)
                        Spacer(Modifier.height(8.dp))

                        val navItems = listOf(
                            AppScreen.DASHBOARD to Icons.Default.Dashboard,
                            AppScreen.INTERVIEWS to Icons.Default.ChatBubbleOutline,
                            AppScreen.RESUMES to Icons.Default.Description,
                            AppScreen.QUIZZES to Icons.Default.BookmarkBorder,
                            AppScreen.CODING to Icons.Default.Code,
                            AppScreen.COACH to Icons.Default.AutoAwesome,
                            AppScreen.PROFILE to Icons.Default.Person
                        )
                        navItems.forEach { (screen, icon) ->
                            DrawerRow(
                                label = screen.title,
                                icon = icon,
                                selected = currentScreen == screen,
                                onClick = {
                                    currentScreen = screen
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }

                        Spacer(Modifier.weight(1f))
                        HorizontalDivider(color = CardBorder)
                        DrawerRow(
                            label = "Log out",
                            icon = Icons.Default.Logout,
                            selected = false,
                            onClick = {
                                scope.launch {
                                    try { ApiClient.api.logout() } catch (_: Throwable) {}
                                    ApiClient.clearSession()
                                    drawerState.close()
                                    user = null
                                }
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            ) {
                Column(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
                    NexoraTopBar(
                        userInitial = activeUser.name.firstOrNull()?.toString() ?: "S",
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onAvatarClick = { currentScreen = AppScreen.PROFILE }
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentScreen) {
                            AppScreen.DASHBOARD -> DashboardScreen(activeUser) { currentScreen = it }
                            AppScreen.INTERVIEWS -> InterviewsScreen()
                            AppScreen.RESUMES -> ResumeScreen()
                            AppScreen.QUIZZES -> QuizzesScreen()
                            AppScreen.CODING -> CodingScreen()
                            AppScreen.COACH -> CoachScreen()
                            AppScreen.PROFILE -> ProfileScreen(activeUser) { user = it }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ForestHero else CardSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) LimeAccent else TextMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            color = if (selected) LimeAccent else TextPrimary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}
