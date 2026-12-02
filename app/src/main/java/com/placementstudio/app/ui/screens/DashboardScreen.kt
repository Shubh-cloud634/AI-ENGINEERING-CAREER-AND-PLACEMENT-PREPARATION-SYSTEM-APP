package com.placementstudio.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.placementstudio.app.network.ApiClient
import com.placementstudio.app.network.DashboardDto
import com.placementstudio.app.network.UserDto
import com.placementstudio.app.ui.components.DarkCard
import com.placementstudio.app.ui.components.ErrorBanner
import com.placementstudio.app.ui.theme.*

enum class AppScreen(val title: String) {
    DASHBOARD("Overview"),
    INTERVIEWS("Mock interviews"),
    RESUMES("Resume studio"),
    QUIZZES("Skill quizzes"),
    CODING("Coding practice"),
    COACH("AI Coach & Models"),
    PROFILE("Your profile")
}

@Composable
fun DashboardScreen(
    user: UserDto,
    onNavigate: (AppScreen) -> Unit
) {
    var data by remember { mutableStateOf<DashboardDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        error = null
        try {
            data = ApiClient.api.dashboard()
        } catch (t: Throwable) {
            error = ApiClient.readableError(t)
        } finally {
            loading = false
        }
    }

    val firstName = user.name.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Student" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "YOUR PREPARATION, IN PERSPECTIVE",
            color = LimeAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
        Text(
            text = "Make your next move, $firstName.",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 34.sp
        )
        Text(
            text = "Small, focused steps today. More confidence for tomorrow.",
            color = TextMuted,
            fontSize = 14.sp
        )

        ErrorBanner(error)

        // Hero card (screenshot 5)
        DarkCard(
            containerColor = ForestHero,
            borderColor = ForestBorder
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, LimeAccent.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "YOUR NEXT CHAPTER STARTS HERE",
                    color = LimeAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Practice with purpose.\nShow up with confidence.",
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 28.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Turn what you know into answers that land. Your AI interviewer is ready when you are.",
                color = TextPrimary.copy(alpha = 0.8f),
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onNavigate(AppScreen.INTERVIEWS) },
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LimeAccent,
                    contentColor = LimeDarkText
                )
            ) {
                Text("Start a mock interview", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Default.ArrowOutward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }

        if (loading && data == null) {
            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LimeAccent)
            }
        }

        val counts = data?.counts
        val quizAvg = data?.quiz_average?.let { "$it%" } ?: "—"

        // 2x2 Metrics Grid (screenshot 1)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                title = "Mock interviews",
                value = "${counts?.interviews ?: 0}",
                subtitle = "Conversations started",
                icon = Icons.Default.ChatBubbleOutline,
                iconTint = PurpleDot,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.INTERVIEWS) }
            )
            MetricTile(
                title = "Resume reviews",
                value = "${counts?.resumes ?: 0}",
                subtitle = "Know where you stand",
                icon = Icons.Default.Description,
                iconTint = LimeAccent,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.RESUMES) }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                title = "Quizzes completed",
                value = "${counts?.quizzes ?: 0}",
                subtitle = "Put knowledge into practice",
                icon = Icons.Default.BookmarkBorder,
                iconTint = RoseDot,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.QUIZZES) }
            )
            MetricTile(
                title = "Quiz average",
                value = quizAvg,
                subtitle = "Based on completed quizzes",
                icon = Icons.Default.TrackChanges,
                iconTint = PurpleDot,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate(AppScreen.QUIZZES) }
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Your preparation toolkit",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        ToolkitCard(
            number = "01",
            title = "Make your resume count",
            description = "Compare your experience with a role. Find the gaps and your next steps.",
            icon = Icons.Default.Description,
            iconTint = AmberDot,
            onClick = { onNavigate(AppScreen.RESUMES) }
        )
        ToolkitCard(
            number = "02",
            title = "Put your skills to the test",
            description = "Quick topic quizzes in DSA, SQL, Python, and OOP with instant feedback.",
            icon = Icons.Default.BookmarkBorder,
            iconTint = PurpleDot,
            onClick = { onNavigate(AppScreen.QUIZZES) }
        )
        ToolkitCard(
            number = "03",
            title = "Coding practice",
            description = "Explore 320+ placement coding problems across key DSA topics.",
            icon = Icons.Default.Code,
            iconTint = LimeAccent,
            onClick = { onNavigate(AppScreen.CODING) }
        )
        ToolkitCard(
            number = "04",
            title = "Ask your AI career coach",
            description = "Get tailored study plans, resume feedback, and career role predictions.",
            icon = Icons.Default.AutoAwesome,
            iconTint = RoseDot,
            onClick = { onNavigate(AppScreen.COACH) }
        )

        // Learning plan (screenshot 4)
        DarkCard {
            Text("Your learning plan", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            val steps = data?.next_steps.orEmpty()
            if (steps.isEmpty()) {
                Text(
                    "Compare your resume with a target job to build your learning plan.",
                    color = TextMuted,
                    fontSize = 13.sp
                )
            } else {
                steps.take(3).forEachIndexed { idx, step ->
                    Row(
                        modifier = Modifier.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(shape = RoundedCornerShape(8.dp), color = ObsidianBg) {
                            Text(
                                text = String.format("%02d", idx + 1),
                                color = TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(step.skill, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(step.action, color = TextMuted, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Recent activity (screenshot 4)
        DarkCard {
            Text("Recent activity", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            val activity = data?.activity.orEmpty()
            if (activity.isEmpty()) {
                Text(
                    "Your story starts with your first practice session.",
                    color = TextMuted,
                    fontSize = 13.sp
                )
            } else {
                activity.take(5).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(item.kind.uppercase(), color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Explore role fit (screenshot 4)
        DarkCard {
            Text("Explore role fit", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            val recs = data?.recommendations.orEmpty()
            if (recs.isEmpty()) {
                Text("Update your profile skills to see role coverage.", color = TextMuted, fontSize = 13.sp)
            } else {
                recs.forEach { rec ->
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(rec.role, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${rec.coverage}%", color = LimeAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (rec.coverage.coerceIn(0, 100)) / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = LimeAccent,
                            trackColor = ObsidianBg
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    DarkCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = TextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(value, color = TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(subtitle, color = TextMuted, fontSize = 12.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun ToolkitCard(
    number: String,
    title: String,
    description: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit
) {
    DarkCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Text(number, color = TextMuted.copy(alpha = 0.5f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(description, color = TextMuted, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = CardBorder)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Let's get started", color = TextPrimary.copy(alpha = 0.85f), fontSize = 13.sp)
            Icon(Icons.Default.ArrowOutward, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(16.dp))
        }
    }
}
