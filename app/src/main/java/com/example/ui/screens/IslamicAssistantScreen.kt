package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.AiChatMessage
import com.example.ui.MainViewModel
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.EmeraldGreenPrimary
import kotlinx.coroutines.delay

@Composable
fun IslamicAssistantScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val isLoading by viewModel.isAiLoading.collectAsStateWithLifecycle()
    val streamingMessageId by viewModel.streamingMessageId.collectAsStateWithLifecycle()
    val speechState by viewModel.aiSpeechPlayer.state.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var isAutoReadReplies by remember { mutableStateOf(false) }
    var isListeningSpeech by remember { mutableStateOf(false) }
    var speechStatusHint by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    val startListeningAction: () -> Unit = {
        if (speechRecognizer == null) {
            speechStatusHint = "الإملاء الصوتي غير متوفر على هذا الجهاز، يمكنك الكتابة والإرسال مباشرة."
        } else {
            viewModel.aiSpeechPlayer.stop()
            speechStatusHint = "تحدّث الآن بالعربية..."
            isListeningSpeech = true
            speechRecognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListeningSpeech = false
                }

                override fun onError(error: Int) {
                    isListeningSpeech = false
                    speechStatusHint = "لم يُلتقط صوت واضح، يمكنك إعادة الضغط على الميكروفون أو الكتابة."
                }

                override fun onResults(results: Bundle?) {
                    isListeningSpeech = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val recognized = matches?.firstOrNull()?.trim().orEmpty()
                    if (recognized.isNotEmpty()) {
                        speechStatusHint = null
                        inputText = ""
                        viewModel.sendAiQuestion(recognized) { replyText ->
                            if (isAutoReadReplies) {
                                val msgId = viewModel.aiMessages.value.lastOrNull()?.id ?: System.currentTimeMillis()
                                viewModel.aiSpeechPlayer.speak(msgId, replyText)
                            }
                        }
                    } else {
                        speechStatusHint = "لم يتم التعرف على الكلام، حاول مجدداً أو اكتب سؤالك."
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        speechStatusHint = "«$partial»"
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            try {
                speechRecognizer.startListening(intent)
            } catch (_: Exception) {
                isListeningSpeech = false
                speechStatusHint = "تعذر تشغيل الميكروفون حالياً، يمكنك الكتابة والإرسال."
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startListeningAction()
        } else {
            speechStatusHint = "تم رفض إذن الميكروفون؛ يمكنك الكتابة والإرسال نصياً."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { speechRecognizer?.destroy() } catch (_: Exception) {}
        }
    }

    val quickPrompts = remember {
        listOf(
            "مواقيت الصلاة اليوم",
            "أذكار وأدعية مأثورة",
            "فضل سورة الكهف",
            "التاريخ الهجري اليوم",
            "نصيحة للخشوع وتدبر القرآن"
        )
    }

    BackHandler {
        viewModel.aiSpeechPlayer.stop()
        viewModel.navigateBack()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(streamingMessageId) {
        if (streamingMessageId != null) {
            while (true) {
                delay(120L)
                val layoutInfo = listState.layoutInfo
                val total = layoutInfo.totalItemsCount
                if (total > 0) {
                    val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
                    val nearBottom = lastVisible != null && lastVisible.index >= total - 2
                    if (nearBottom) {
                        listState.scrollToItem(total - 1, scrollOffset = Int.MAX_VALUE)
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("islamic_assistant_screen")
    ) {
        // Quick Suggestion Chips + Optional Auto-Read Voice Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = quickPrompts,
                    key = { it },
                    contentType = { "prompt_chip" }
                ) { prompt ->
                    SuggestionChip(
                        onClick = {
                            if (!isLoading) {
                                viewModel.sendAiQuestion(prompt) { replyText ->
                                    if (isAutoReadReplies) {
                                        val msgId = viewModel.aiMessages.value.lastOrNull()?.id ?: System.currentTimeMillis()
                                        viewModel.aiSpeechPlayer.speak(msgId, replyText)
                                    }
                                }
                            }
                        },
                        label = {
                            Text(
                                text = prompt,
                                fontFamily = CairoArabicFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = SuggestionChipDefaults.suggestionChipBorder(
                            enabled = true,
                            borderColor = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            FilterChip(
                selected = isAutoReadReplies,
                onClick = {
                    isAutoReadReplies = !isAutoReadReplies
                    if (!isAutoReadReplies) {
                        viewModel.aiSpeechPlayer.stop()
                    }
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isAutoReadReplies) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.AutoMirrored.Filled.VolumeOff
                        },
                        contentDescription = "تبديل النطق التلقائي للردود",
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        text = if (isAutoReadReplies) "صوت تلقائي" else "قراءة صامتة",
                        fontFamily = CairoArabicFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldGreenPrimary,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("ai_auto_voice_toggle")
            )
        }

        // Conversation List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = messages,
                key = { it.id },
                contentType = { if (it.isUser) "user_msg" else "ai_msg" }
            ) { msg ->
                val isStreamingThis = streamingMessageId == msg.id
                val isSpeakingThis = speechState.speakingMessageId == msg.id
                val isPreparingThis = isSpeakingThis && speechState.isPreparing

                if (isStreamingThis) {
                    StreamingAssistantBubble(viewModel = viewModel)
                } else {
                    AssistantMessageBubble(
                        message = msg,
                        isStreaming = false,
                        isSpeaking = isSpeakingThis,
                        isPreparingSpeech = isPreparingThis,
                        onToggleSpeak = {
                            if (isSpeakingThis) {
                                viewModel.aiSpeechPlayer.stop()
                            } else {
                                viewModel.aiSpeechPlayer.speak(msg.id, msg.text)
                            }
                        },
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Islamic Assistant Reply", msg.text))
                            Toast.makeText(context, "تم نسخ الرد", Toast.LENGTH_SHORT).show()
                        },
                        onRetry = {
                            viewModel.retryLastAiQuestion { replyText ->
                                if (isAutoReadReplies) {
                                    val msgId = viewModel.aiMessages.value.lastOrNull()?.id ?: System.currentTimeMillis()
                                    viewModel.aiSpeechPlayer.speak(msgId, replyText)
                                }
                            }
                        }
                    )
                }
            }
        }

        // Live Microphone / Speech Hint Banner right above the input bar
        AnimatedVisibility(visible = isListeningSpeech || !speechStatusHint.isNullOrBlank()) {
            Surface(
                color = if (isListeningSpeech) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isListeningSpeech) Icons.Default.GraphicEq else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (isListeningSpeech) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = speechStatusHint.orEmpty(),
                            fontFamily = CairoArabicFamily,
                            fontSize = 12.sp,
                            color = if (isListeningSpeech) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = {
                            if (isListeningSpeech) {
                                speechRecognizer?.stopListening()
                                isListeningSpeech = false
                            }
                            speechStatusHint = null
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Bottom Input Bar: Text Field + Microphone Button beside Send/Stop Button
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_question_input"),
                    placeholder = {
                        Text(
                            text = "اكتب سؤالك هنا...",
                            fontFamily = CairoArabicFamily,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Microphone button right next to Send button
                IconButton(
                    onClick = {
                        if (isListeningSpeech) {
                            speechRecognizer?.stopListening()
                            isListeningSpeech = false
                            speechStatusHint = null
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                startListeningAction()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isListeningSpeech) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        )
                        .testTag("ai_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListeningSpeech) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = if (isListeningSpeech) "إيقاف الميكروفون" else "التحدث بالميكروفون",
                        tint = if (isListeningSpeech) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                if (isLoading) {
                    IconButton(
                        onClick = { viewModel.stopAiGeneration() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                            .testTag("ai_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "إيقاف التوليد",
                            tint = Color.White
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            val trimmed = inputText.trim()
                            if (trimmed.isNotEmpty()) {
                                inputText = ""
                                speechStatusHint = null
                                viewModel.sendAiQuestion(trimmed) { replyText ->
                                    if (isAutoReadReplies) {
                                        val msgId = viewModel.aiMessages.value.lastOrNull()?.id ?: System.currentTimeMillis()
                                        viewModel.aiSpeechPlayer.speak(msgId, replyText)
                                    }
                                }
                            }
                        },
                        enabled = inputText.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (inputText.isNotBlank()) {
                                    EmeraldGreenPrimary
                                } else {
                                    EmeraldGreenPrimary.copy(alpha = 0.45f)
                                }
                            )
                            .testTag("ai_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "إرسال",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingAssistantBubble(
    viewModel: MainViewModel
) {
    val liveText by viewModel.streamingMessageText.collectAsStateWithLifecycle()
    val placeholderMsg = remember(liveText) {
        AiChatMessage(id = -1L, isUser = false, text = liveText)
    }
    AssistantMessageBubble(
        message = placeholderMsg,
        isStreaming = true,
        isSpeaking = false,
        isPreparingSpeech = false,
        onToggleSpeak = {},
        onCopy = {},
        onRetry = {}
    )
}

@Composable
private fun AssistantMessageBubble(
    message: AiChatMessage,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    isPreparingSpeech: Boolean,
    onToggleSpeak: () -> Unit,
    onCopy: () -> Unit,
    onRetry: () -> Unit
) {
    val cleanDisplay = remember(message.text) {
        message.text
            .replace("**", "")
            .replace("##", "")
            .trimStart()
    }
    val displayText = when {
        isStreaming && cleanDisplay.isBlank() -> "جاري التفكير والكتابة... ▍"
        isStreaming -> "$cleanDisplay ▍"
        else -> cleanDisplay
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 4.dp else 18.dp,
                bottomEnd = if (message.isUser) 18.dp else 4.dp
            ),
            color = when {
                message.isUser -> EmeraldGreenPrimary
                message.isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.surface
            },
            tonalElevation = if (message.isUser) 0.dp else 2.dp,
            modifier = Modifier
                .widthIn(max = 336.dp)
                .then(
                    if (!message.isUser) {
                        Modifier.border(
                            width = 1.dp,
                            color = if (message.isError) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = 18.dp,
                                bottomEnd = 4.dp
                            )
                        )
                    } else Modifier
                )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!message.isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (message.isError) Icons.Default.WifiOff else Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "المساعد الإسلامي",
                                fontFamily = CairoArabicFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }

                        if (!isStreaming && message.text.isNotBlank() && !message.isError) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onCopy,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "نسخ الرد",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onToggleSpeak,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    if (isPreparingSpeech) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isSpeaking) {
                                                Icons.Default.StopCircle
                                            } else {
                                                Icons.AutoMirrored.Filled.VolumeUp
                                            },
                                            contentDescription = if (isSpeaking) "إيقاف القراءة" else "استماع بصوت Gemini",
                                            tint = if (isSpeaking) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Text(
                    text = displayText,
                    fontFamily = CairoArabicFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 22.sp,
                    color = if (message.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Right
                )

                if (message.isError && !isStreaming) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ai_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "إعادة المحاولة",
                            fontFamily = CairoArabicFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
