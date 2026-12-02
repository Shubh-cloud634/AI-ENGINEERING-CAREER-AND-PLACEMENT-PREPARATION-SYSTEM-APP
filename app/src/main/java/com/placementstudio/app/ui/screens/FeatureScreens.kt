package com.placementstudio.app.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.placementstudio.app.network.*
import com.placementstudio.app.ui.components.DarkCard
import com.placementstudio.app.ui.components.DarkTextField
import com.placementstudio.app.ui.components.ErrorBanner
import com.placementstudio.app.ui.components.LimePillButton
import com.placementstudio.app.ui.theme.*
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

// ── Profile Screen (matches screenshot 2 in dark-lime theme) ──
@Composable
fun ProfileScreen(user: UserDto, onUpdated: (UserDto) -> Unit) {
    var targetRole by remember(user) { mutableStateOf(user.profile.target_role ?: "Backend developer") }
    var college by remember(user) { mutableStateOf(user.profile.college ?: "") }
    var cgpa by remember(user) { mutableStateOf(user.profile.cgpa?.toString() ?: "") }
    var skillsText by remember(user) { mutableStateOf(user.profile.skills?.joinToString(", ") ?: "") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("YOUR PROFILE", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text("Give your preparation a direction.", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("${user.name} · ${user.email}", color = TextMuted, fontSize = 13.sp)

        ErrorBanner(error)
        if (saved) {
            DarkCard(containerColor = ForestHero, borderColor = ForestBorder) {
                Text("Profile saved successfully.", color = LimeAccent, fontWeight = FontWeight.SemiBold)
            }
        }

        DarkCard {
            Text("About your journey", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            DarkTextField(value = targetRole, onValueChange = { targetRole = it }, placeholder = "Target role (e.g. Backend developer)")
            Spacer(Modifier.height(10.dp))
            DarkTextField(value = college, onValueChange = { college = it }, placeholder = "College or university")
            Spacer(Modifier.height(10.dp))
            DarkTextField(
                value = cgpa,
                onValueChange = { cgpa = it },
                placeholder = "CGPA (optional, out of 10)",
                keyboardType = KeyboardType.Decimal
            )
            Spacer(Modifier.height(10.dp))
            DarkTextField(
                value = skillsText,
                onValueChange = { skillsText = it },
                placeholder = "Skills separated by commas (Python, SQL, Git)"
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Use names such as Python, SQL, React, Git, Docker, DSA, OOP, Machine learning.",
                color = TextMuted,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(14.dp))
            LimePillButton(
                text = "Save profile",
                loading = busy,
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        saved = false
                        try {
                            val skills = skillsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            val updated = ApiClient.api.updateProfile(
                                ProfileUpdateRequest(
                                    target_role = targetRole.trim().ifEmpty { "Backend developer" },
                                    college = college.trim(),
                                    cgpa = cgpa.trim().toDoubleOrNull(),
                                    skills = skills
                                )
                            )
                            saved = true
                            onUpdated(user.copy(profile = updated))
                        } catch (t: Throwable) {
                            error = ApiClient.readableError(t)
                        } finally {
                            busy = false
                        }
                    }
                }
            )
        }
    }
}

// ── Resume Studio Screen ──────────────────────────────────────
@Composable
fun ResumeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var resumeText by remember { mutableStateOf("") }
    var jobText by remember { mutableStateOf("Looking for a Backend developer skilled in Python, SQL, FastAPI, Docker, and Testing.") }
    var resumes by remember { mutableStateOf<List<ResumeRecordDto>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            error = null
            try {
                var filename = "resume.pdf"
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) filename = c.getString(idx)
                }
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Cannot read selected file.")
                val part = MultipartBody.Part.createFormData(
                    "file",
                    filename,
                    bytes.toRequestBody("application/octet-stream".toMediaTypeOrNull())
                )
                resumeText = ApiClient.api.parseResumeFile(part).text
            } catch (t: Throwable) {
                error = ApiClient.readableError(t)
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(Unit) {
        try { resumes = ApiClient.api.listResumes() } catch (_: Throwable) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("RESUME STUDIO", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text("Make your resume count.", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        ErrorBanner(error)

        DarkCard {
            OutlinedButton(
                onClick = { filePicker.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain")) },
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, LimeAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Upload PDF / DOCX resume", color = LimeAccent, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(10.dp))
            DarkTextField(
                value = resumeText,
                onValueChange = { resumeText = it },
                placeholder = "Or paste your resume text (min 40 characters)...",
                singleLine = false,
                minLines = 5
            )
            Spacer(Modifier.height(10.dp))
            DarkTextField(
                value = jobText,
                onValueChange = { jobText = it },
                placeholder = "Target job description (min 20 characters)...",
                singleLine = false,
                minLines = 3
            )
            Spacer(Modifier.height(14.dp))
            LimePillButton(
                text = "Analyze skill match",
                loading = busy,
                enabled = resumeText.trim().length >= 40 && jobText.trim().length >= 20,
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            ApiClient.api.analyzeResume(ResumeAnalyzeRequest(resumeText.trim(), jobText.trim()))
                            resumes = ApiClient.api.listResumes()
                        } catch (t: Throwable) {
                            error = ApiClient.readableError(t)
                        } finally {
                            busy = false
                        }
                    }
                }
            )
        }

        resumes.forEach { r ->
            DarkCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(r.title ?: "Resume review", color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text("${r.score ?: 0}% match", color = LimeAccent, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text("Matched: ${r.matched.joinToString(", ").ifBlank { "None" }}", color = TextPrimary, fontSize = 13.sp)
                Text("Missing: ${r.missing.joinToString(", ").ifBlank { "None" }}", color = RoseDot, fontSize = 13.sp)
                r.suggestions.take(3).forEach { s ->
                    Text("• $s", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

// ── Quizzes Screen ────────────────────────────────────────────
@Composable
fun QuizzesScreen() {
    val scope = rememberCoroutineScope()
    var topics by remember { mutableStateOf(listOf("DSA", "SQL", "Python", "OOP")) }
    var activeQuiz by remember { mutableStateOf<QuizSessionDto?>(null) }
    val answers = remember { mutableStateMapOf<String, Int>() }
    var result by remember { mutableStateOf<QuizResultDto?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try { topics = ApiClient.api.quizTopics() } catch (_: Throwable) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("SKILL QUIZZES", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text("Put your skills to the test.", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        ErrorBanner(error)

        if (activeQuiz == null && result == null) {
            topics.forEach { topic ->
                DarkCard(onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            answers.clear()
                            activeQuiz = ApiClient.api.startQuiz(QuizStartRequest(topic))
                        } catch (t: Throwable) {
                            error = ApiClient.readableError(t)
                        } finally {
                            busy = false
                        }
                    }
                }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(topic, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("4 curated multiple-choice questions", color = TextMuted, fontSize = 12.sp)
                        }
                        Text("Start →", color = LimeAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        activeQuiz?.let { quiz ->
            quiz.questions.forEachIndexed { idx, q ->
                DarkCard {
                    Text("Q${idx + 1}. ${q.question}", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    q.options.forEachIndexed { optIdx, opt ->
                        val selected = answers[q.id] == optIdx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ForestHero else ObsidianBg,
                            border = BorderStroke(1.dp, if (selected) LimeAccent else CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { answers[q.id] = optIdx }
                        ) {
                            Text(opt, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }
            LimePillButton(
                text = "Submit quiz",
                loading = busy,
                enabled = answers.size == quiz.questions.size,
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            result = ApiClient.api.submitQuiz(quiz.id, QuizSubmitRequest(answers.toMap()))
                            activeQuiz = null
                        } catch (t: Throwable) {
                            error = ApiClient.readableError(t)
                        } finally {
                            busy = false
                        }
                    }
                }
            )
        }

        result?.let { res ->
            DarkCard(containerColor = ForestHero, borderColor = ForestBorder) {
                Text("${res.topic} Score: ${res.score}%", color = LimeAccent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            res.results.forEach { item ->
                DarkCard {
                    Text(item.question, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (item.selected == item.correct) "✓ Correct: ${item.options[item.correct]}"
                        else "✗ Answer: ${item.options[item.correct]}",
                        color = if (item.selected == item.correct) LimeAccent else RoseDot,
                        fontSize = 13.sp
                    )
                    Text(item.explanation, color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
            LimePillButton(text = "Take another quiz", onClick = { result = null })
        }
    }
}

// ── Coding Practice Screen ────────────────────────────────────
@Composable
fun CodingScreen() {
    var problems by remember { mutableStateOf<List<CodingProblemDto>>(emptyList()) }
    var selected by remember { mutableStateOf<CodingProblemDto?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try { problems = ApiClient.api.codingProblems() }
        catch (t: Throwable) { error = ApiClient.readableError(t) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("CODING PRACTICE", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text("Sharpen problem solving.", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        ErrorBanner(error)

        val current = selected
        if (current != null) {
            Text("← Back to problems", color = LimeAccent, modifier = Modifier.clickable { selected = null })
            DarkCard {
                Text(current.title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${current.topic} · ${current.difficulty}", color = LimeAccent, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Text(current.description, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
                Spacer(Modifier.height(12.dp))
                Text("Starter signature:", color = TextMuted, fontSize = 12.sp)
                Surface(shape = RoundedCornerShape(10.dp), color = ObsidianBg, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text(current.signature, color = LimeAccent, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                }
            }
        } else {
            problems.take(40).forEach { p ->
                DarkCard(onClick = { selected = p }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.title, color = TextPrimary, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(p.difficulty, color = LimeAccent, fontSize = 12.sp)
                    }
                    if (p.topic.isNotBlank()) {
                        Text(p.topic, color = TextMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ── AI Coach & Models Screen ──────────────────────────────────
@Composable
fun CoachScreen() {
    val scope = rememberCoroutineScope()
    var task by remember { mutableStateOf("study") }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf<CoachResponse?>(null) }
    var models by remember { mutableStateOf<List<ModelInfoDto>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try { models = ApiClient.api.listModels().models } catch (_: Throwable) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("AI COACH & MODEL LAB", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text("Ask your placement coach.", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        ErrorBanner(error)

        DarkCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("study", "resume", "coding", "interview").forEach { t ->
                    val active = task == t
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) LimeAccent else ObsidianBg,
                        modifier = Modifier.clickable { task = t }
                    ) {
                        Text(
                            t.replaceFirstChar { it.uppercase() },
                            color = if (active) LimeDarkText else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            DarkTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = "Ask for a 2-week DSA study plan, resume advice, or coding help...",
                singleLine = false,
                minLines = 4
            )
            Spacer(Modifier.height(12.dp))
            LimePillButton(
                text = "Ask AI Coach",
                loading = busy,
                enabled = prompt.trim().length >= 10,
                onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            answer = ApiClient.api.askCoach(CoachRequest(task, prompt.trim()))
                        } catch (t: Throwable) {
                            error = ApiClient.readableError(t)
                        } finally {
                            busy = false
                        }
                    }
                }
            )
        }

        answer?.let { res ->
            DarkCard(containerColor = ForestHero, borderColor = ForestBorder) {
                Text("Coach (${res.model})", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(res.answer, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }

        if (models.isNotEmpty()) {
            Text("Registered AI/ML Models", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            models.forEach { m ->
                DarkCard {
                    Text(m.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(m.type, color = TextMuted, fontSize = 12.sp)
                    Text("Status: ${m.status}", color = LimeAccent, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
