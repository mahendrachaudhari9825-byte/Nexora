package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.domain.model.StudioModelOption
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.sin

@Composable
fun LiveVoiceStudioPanel(
    onRunSingleModel: suspend (StudioModelOption, String, String?) -> Result<Pair<String, Long>>,
    onNotify: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Ready for voice capture or text-to-speech playback.") }
    var transcript by remember { mutableStateOf("") }
    var summaryText by remember { mutableStateOf("") }
    var isSummarizing by remember { mutableStateOf(false) }
    var rmsLevel by remember { mutableFloatStateOf(0.15f) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var speechPitch by remember { mutableFloatStateOf(1.0f) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        statusText = if (granted) "Microphone enabled. Tap Start Listening." else "Microphone permission denied."
    }

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { code ->
            if (code == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
            }
        }
        instance
    }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(Unit) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                statusText = "Listening..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0.12f, 1f)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
                statusText = "Processing speech..."
            }
            override fun onError(error: Int) {
                isListening = false
                rmsLevel = 0.12f
                statusText = "Speech recognition paused (code $error). You can type or retry."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                rmsLevel = 0.12f
                val best = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!best.isNullOrBlank()) {
                    transcript = if (transcript.isBlank()) best else "$transcript\n$best"
                    statusText = "Captured transcript."
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) statusText = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            recognizer?.destroy()
            tts.stop()
            tts.shutdown()
        }
    }

    val infinite = rememberInfiniteTransition(label = "voice_wave")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeoCard(contentPadding = 16.dp) {
            Text("Live Voice & Audio Studio", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.ink)
            Text(statusText, style = MaterialTheme.typography.bodySmall, color = colors.mute)
            Spacer(Modifier.height(12.dp))

            // Animated Google 4-color audio visualizer bars
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.bg)
            ) {
                val barCount = 24
                val gap = 6.dp.toPx()
                val totalGap = gap * (barCount - 1)
                val barW = ((size.width - 28.dp.toPx() - totalGap) / barCount).coerceAtLeast(3.dp.toPx())
                val palette = listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen)
                val activeAmp = if (isListening) rmsLevel else if (isSpeaking) 0.72f else 0.14f

                for (i in 0 until barCount) {
                    val x = 14.dp.toPx() + i * (barW + gap)
                    val oscillation = 0.5f + 0.5f * sin(wavePhase + i * 0.45f)
                    val barH = (10.dp.toPx() + size.height * 0.62f * activeAmp * oscillation).coerceAtMost(size.height - 12.dp.toPx())
                    val topY = (size.height - barH) / 2f
                    drawRoundRect(
                        color = palette[i % palette.size].copy(alpha = if (isListening || isSpeaking) 0.92f else 0.35f),
                        topLeft = Offset(x, topY),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeoButton(
                    text = if (isListening) "Stop Mic" else "Start Listening",
                    onClick = {
                        if (!hasMicPermission) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (recognizer == null) {
                            onNotify("Speech recognition service unavailable on this device.")
                        } else if (isListening) {
                            recognizer.stopListening()
                            isListening = false
                        } else {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                            }
                            recognizer.startListening(intent)
                        }
                    },
                    containerColor = if (isListening) GoogleRed else GoogleBlue,
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, null, modifier = Modifier.size(18.dp), tint = Color.White) }
                )
                NeoButton(
                    text = if (isSpeaking) "Stop Audio" else "Speak Text",
                    onClick = {
                        if (isSpeaking) {
                            tts.stop()
                            isSpeaking = false
                        } else if (transcript.isNotBlank()) {
                            tts.setSpeechRate(speechRate)
                            tts.setPitch(speechPitch)
                            tts.speak(transcript, TextToSpeech.QUEUE_FLUSH, null, "nexora_tts")
                            isSpeaking = true
                            statusText = "Playing speech via Android TTS..."
                        } else {
                            onNotify("Enter or record text first.")
                        }
                    },
                    containerColor = GoogleGreen,
                    contentColor = Color.White,
                    leadingIcon = { Icon(if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp, null, modifier = Modifier.size(18.dp), tint = Color.White) }
                )
            }

            Spacer(Modifier.height(10.dp))
            Text("Speed: ${String.format("%.2f", speechRate)}x", style = MaterialTheme.typography.labelSmall, color = colors.mute)
            Slider(value = speechRate, onValueChange = { speechRate = it }, valueRange = 0.6f..1.8f)
            Text("Pitch: ${String.format("%.2f", speechPitch)}x", style = MaterialTheme.typography.labelSmall, color = colors.mute)
            Slider(value = speechPitch, onValueChange = { speechPitch = it }, valueRange = 0.6f..1.5f)
        }

        NeoCard(contentPadding = 14.dp) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Transcript", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.ink)
                if (transcript.isNotBlank()) {
                    TextButton(onClick = { transcript = ""; summaryText = "" }) { Text("Clear", color = GoogleRed) }
                }
            }
            OutlinedTextField(
                value = transcript,
                onValueChange = { transcript = it },
                placeholder = { Text("Speak with the mic or type text to synthesize & summarize...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            Spacer(Modifier.height(8.dp))
            NeoButton(
                text = if (isSummarizing) "Summarizing..." else "Summarize with Gemini",
                onClick = {
                    if (transcript.isBlank()) {
                        onNotify("Add transcript text first.")
                        return@NeoButton
                    }
                    isSummarizing = true
                    scope.launch {
                        val res = onRunSingleModel(
                            StudioModelOption.FLASH_38,
                            "Summarize this transcript in 3 concise bullet points and extract any action items:\n\n$transcript",
                            "You are a concise voice note summarizer."
                        )
                        res.onSuccess { (txt, _) -> summaryText = txt }
                            .onFailure { err -> onNotify(err.message ?: "Summarization failed") }
                        isSummarizing = false
                    }
                },
                enabled = !isSummarizing,
                containerColor = colors.ink,
                contentColor = colors.card,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    if (isSummarizing) CircularProgressIndicator(Modifier.size(16.dp), color = colors.card, strokeWidth = 2.dp)
                    else Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = colors.card)
                }
            )
            if (summaryText.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(colors.bg).padding(10.dp)) {
                    Text(summaryText, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                }
            }
        }
    }
}
