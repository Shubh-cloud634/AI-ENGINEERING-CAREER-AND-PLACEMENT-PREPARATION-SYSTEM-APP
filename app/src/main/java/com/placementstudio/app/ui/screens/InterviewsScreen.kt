package com.placementstudio.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.placementstudio.app.network.*
import com.placementstudio.app.ui.components.DarkCard
import com.placementstudio.app.ui.components.DarkTextField
import com.placementstudio.app.ui.components.ErrorBanner
import com.placementstudio.app.ui.components.LimePillButton
import com.placementstudio.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.sqrt

@Composable
fun InterviewsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var status by remember { mutableStateOf<InterviewStatusDto?>(null) }
    var past by remember { mutableStateOf<List<InterviewSessionDto>>(emptyList()) }
    var session by remember { mutableStateOf<InterviewSessionDto?>(null) }

    var role by remember { mutableStateOf("Backend developer") }
    var kind by remember { mutableStateOf("Technical") }
    var rounds by remember { mutableStateOf(3) }
    var language by remember { mutableStateOf("English") }
    var answer by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var listening by remember { mutableStateOf(false) }
    var micSecondsLeft by remember { mutableStateOf(60) }

    // Camera & Microphone preview state
    var cameraEnabled by remember { mutableStateOf(false) }
    var micMonitorEnabled by remember { mutableStateOf(false) }
    var micLevel by remember { mutableStateOf(0f) }

    // Android Text-to-Speech for reading interviewer questions aloud
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { code ->
            ttsReady = (code == TextToSpeech.SUCCESS)
        }
        engine
    }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
            recognizer?.destroy()
        }
    }

    // 1-minute (60s) auto-stop countdown when mic is recording speech
    LaunchedEffect(listening) {
        if (!listening) {
            micSecondsLeft = 60
            return@LaunchedEffect
        }
        micSecondsLeft = 60
        while (micSecondsLeft > 0 && listening) {
            kotlinx.coroutines.delay(1000L)
            micSecondsLeft -= 1
        }
        if (listening) {
            recognizer?.stopListening()
            listening = false
        }
    }

    // Live Mic Level Meter (paused automatically while SpeechRecognizer is listening)
    LaunchedEffect(micMonitorEnabled, listening) {
        if (!micMonitorEnabled || listening) {
            micLevel = 0f
            return@LaunchedEffect
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            micMonitorEnabled = false
            return@LaunchedEffect
        }
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)
        @SuppressLint("MissingPermission")
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
        } catch (_: Exception) { null }

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            return@LaunchedEffect
        }

        val buffer = ShortArray(minBuf / 2)
        try {
            recorder.startRecording()
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sum = 0.0
                        for (i in 0 until read) {
                            sum += buffer[i].toDouble() * buffer[i].toDouble()
                        }
                        val rms = sqrt(sum / read)
                        val normalized = (rms / 8000.0).toFloat().coerceIn(0f, 1f)
                        micLevel = normalized
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            try { recorder.stop() } catch (_: Exception) {}
            recorder.release()
            micLevel = 0f
        }
    }

    fun speakText(text: String) {
        if (!ttsReady || text.isBlank()) return
        tts.language = if (language == "Hindi") Locale("hi", "IN") else Locale("en", "IN")
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "q")
    }

    fun startVoiceCapture() {
        if (recognizer == null) {
            error = "Speech recognition is unavailable on this device. Please type your answer."
            return
        }
        error = null
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onError(err: Int) { listening = false }
            override fun onResults(results: Bundle?) {
                listening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) {
                    answer = if (answer.isBlank()) text else "$answer $text"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == "Hindi") "hi-IN" else "en-IN")
        }
        recognizer.startListening(intent)
    }

    val mediaPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val camOk = grants[Manifest.permission.CAMERA] == true
        val micOk = grants[Manifest.permission.RECORD_AUDIO] == true
        if (camOk) cameraEnabled = true
        if (micOk) micMonitorEnabled = true
        if (!camOk && !micOk) {
            error = "Camera/Microphone permission denied. You can still practice with text."
        }
    }

    val voicePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceCapture() else error = "Microphone permission denied. You can still type answers."
    }

    fun refresh() {
        scope.launch {
            try {
                status = ApiClient.api.interviewStatus()
                past = ApiClient.api.listInterviews()
            } catch (t: Throwable) {
                error = ApiClient.readableError(t)
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("THE INTERVIEW ROOM", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text("Your AI interviewer is ready.", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)

        // Status pill
        DarkCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (status?.ready == true) LimeAccent else AmberDot)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (status?.ready == true) "Connected to ${status?.model}" else "Checking AI model...",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "Refresh",
                    color = LimeAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { refresh() }
                )
            }
        }

        // Camera & Microphone Preview Card
        DarkCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("YOUR INTERVIEW SETUP", color = LimeAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Camera & microphone", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Surface(shape = RoundedCornerShape(12.dp), color = ObsidianBg) {
                    Text(
                        "Device-local",
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (cameraEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBg)
                ) {
                    FrontCameraPreview(modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(10.dp))
            }

            if (micMonitorEnabled) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Mic, contentDescription = null, tint = LimeAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    LinearProgressIndicator(
                        progress = { if (listening) 0.5f else micLevel },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = LimeAccent,
                        trackColor = ObsidianBg
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (listening) "Listening" else "Mic live",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        if (cameraEnabled || micMonitorEnabled) {
                            cameraEnabled = false
                            micMonitorEnabled = false
                        } else {
                            val camGranted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            val micGranted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (camGranted && micGranted) {
                                cameraEnabled = true
                                micMonitorEnabled = true
                            } else {
                                mediaPermLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, if (cameraEnabled) ErrorRed else LimeAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        if (cameraEnabled) Icons.Default.VideocamOff else Icons.Default.Videocam,
                        contentDescription = null,
                        tint = if (cameraEnabled) ErrorRed else LimeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (cameraEnabled) "Stop camera & mic preview" else "Start camera & mic preview",
                        color = if (cameraEnabled) ErrorRed else LimeAccent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        ErrorBanner(error)

        val current = session
        if (current == null) {
            // Setup new session
            DarkCard {
                Text("Make this session yours", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text("Target role", color = TextMuted, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                DarkTextField(value = role, onValueChange = { role = it }, placeholder = "Backend developer")

                Spacer(Modifier.height(12.dp))
                Text("Interview type", color = TextMuted, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Technical", "HR", "Behavioral", "Project").forEach { option ->
                        val active = kind == option
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) LimeAccent else ObsidianBg,
                            border = BorderStroke(1.dp, if (active) LimeAccent else CardBorder),
                            modifier = Modifier.clickable { kind = option }
                        ) {
                            Text(
                                option,
                                color = if (active) LimeDarkText else TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rounds: $rounds", color = TextPrimary, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 5).forEach { r ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (rounds == r) LimeAccent else ObsidianBg,
                                modifier = Modifier.clickable { rounds = r }
                            ) {
                                Text(
                                    "$r",
                                    color = if (rounds == r) LimeDarkText else TextMuted,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("English", "Hindi").forEach { lang ->
                        val active = language == lang
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) LimeAccent else ObsidianBg,
                            modifier = Modifier.clickable { language = lang }
                        ) {
                            Text(
                                lang,
                                color = if (active) LimeDarkText else TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                LimePillButton(
                    text = "Start AI interview",
                    loading = busy,
                    enabled = role.trim().length >= 2 && status?.ready == true,
                    onClick = {
                        scope.launch {
                            busy = true
                            error = null
                            try {
                                val started = ApiClient.api.startInterview(
                                    StartInterviewRequest(role.trim(), kind, null, rounds, language)
                                )
                                session = started
                                answer = ""
                                started.messages.lastOrNull()?.content?.let { speakText(it) }
                                refresh()
                            } catch (t: Throwable) {
                                error = ApiClient.readableError(t)
                            } finally {
                                busy = false
                            }
                        }
                    }
                )
            }

            // Past conversations
            DarkCard {
                Text("Previous conversations", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                if (past.isEmpty()) {
                    Text("Your first conversation starts here.", color = TextMuted, fontSize = 13.sp)
                } else {
                    past.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { session = s }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.role, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    "${s.interview_type} · ${s.evaluations.size}/${s.rounds} answers",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = ObsidianBg) {
                                Text(
                                    s.status,
                                    color = if (s.status == "active") LimeAccent else TextMuted,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Active or completed conversation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${current.interview_type} · ${current.role}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "← All sessions",
                    color = LimeAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        tts.stop()
                        session = null
                    }
                )
            }

            current.messages.forEach { msg ->
                val isAi = msg.role == "assistant"
                DarkCard(
                    containerColor = if (isAi) CardSurface else ForestHero,
                    borderColor = if (isAi) CardBorder else ForestBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isAi) "AI INTERVIEWER" else "YOU",
                            color = if (isAi) LimeAccent else TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (isAi) {
                            Icon(
                                Icons.Default.VolumeUp,
                                contentDescription = "Read aloud",
                                tint = LimeAccent,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { speakText(msg.content) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(msg.content, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }

            if (current.status == "active") {
                DarkCard {
                    Text("Your answer", color = TextMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    DarkTextField(
                        value = answer,
                        onValueChange = { answer = it },
                        placeholder = "Speak with the mic button or type your answer...",
                        singleLine = false,
                        minLines = 4
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (listening) {
                                    recognizer?.stopListening()
                                    listening = false
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startVoiceCapture()
                                    else voicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, if (listening) ErrorRed else LimeAccent),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(
                                if (listening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = null,
                                tint = if (listening) ErrorRed else LimeAccent
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (listening) "Stop (${micSecondsLeft}s)" else "Speak",
                                color = if (listening) ErrorRed else LimeAccent
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            LimePillButton(
                                text = "Send answer",
                                loading = busy,
                                enabled = answer.trim().length >= 5,
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        error = null
                                        try {
                                            val updated = ApiClient.api.submitAnswer(
                                                current.id,
                                                AnswerRequest(answer.trim(), current.evaluations.size)
                                            )
                                            session = updated
                                            answer = ""
                                            if (updated.status == "active") {
                                                updated.messages.lastOrNull()?.content?.let { speakText(it) }
                                            }
                                            refresh()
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
            }

            if (current.evaluations.isNotEmpty()) {
                Text("Coaching feedback", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                current.evaluations.forEachIndexed { idx, ev ->
                    DarkCard {
                        Text("ANSWER ${idx + 1}", color = LimeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ScoreBadge("Correctness", ev.correctness)
                            ScoreBadge("Clarity", ev.clarity)
                            ScoreBadge("Depth", ev.depth)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(ev.feedback, color = TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FrontCameraPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val cameraHolder = remember { arrayOfNulls<CameraDevice>(1) }
    val sessionHolder = remember { arrayOfNulls<CameraCaptureSession>(1) }

    DisposableEffect(Unit) {
        onDispose {
            try { sessionHolder[0]?.close() } catch (_: Exception) {}
            try { cameraHolder[0]?.close() } catch (_: Exception) {}
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    @SuppressLint("MissingPermission")
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                            != PackageManager.PERMISSION_GRANTED
                        ) return
                        try {
                            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                            val frontId = manager.cameraIdList.firstOrNull { id ->
                                manager.getCameraCharacteristics(id)
                                    .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
                            } ?: manager.cameraIdList.firstOrNull() ?: return

                            manager.openCamera(frontId, object : CameraDevice.StateCallback() {
                                override fun onOpened(camera: CameraDevice) {
                                    cameraHolder[0] = camera
                                    val surface = Surface(st)
                                    val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                        addTarget(surface)
                                    }
                                    @Suppress("DEPRECATION")
                                    camera.createCaptureSession(
                                        listOf(surface),
                                        object : CameraCaptureSession.StateCallback() {
                                            override fun onConfigured(s: CameraCaptureSession) {
                                                sessionHolder[0] = s
                                                try { s.setRepeatingRequest(req.build(), null, null) } catch (_: Exception) {}
                                            }
                                            override fun onConfigureFailed(s: CameraCaptureSession) {}
                                        },
                                        null
                                    )
                                }
                                override fun onDisconnected(camera: CameraDevice) { camera.close() }
                                override fun onError(camera: CameraDevice, error: Int) { camera.close() }
                            }, null)
                        } catch (_: Exception) {}
                    }
                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean = true
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                }
            }
        }
    )
}

@Composable
private fun ScoreBadge(label: String, score: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$score/5", color = LimeAccent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(label, color = TextMuted, fontSize = 11.sp)
    }
}
