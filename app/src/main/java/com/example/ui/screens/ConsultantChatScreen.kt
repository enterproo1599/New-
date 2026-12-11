package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.domain.model.ChatMessageRecord
import com.example.domain.security.Permissions
import com.example.ui.theme.SiteProgressThemeTokens
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ConsultantChatScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    onCreateProject: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val brand = SiteProgressThemeTokens.colors
    val listState = rememberLazyListState()

    var textInput by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activeAudioFile by remember { mutableStateOf<File?>(null) }

    val canAccess = Permissions.canAccessConsultantChat(state.currentRole, viewModel.actorEmail)
    val canModerate = Permissions.canModerateConsultantChat(state.currentRole, viewModel.actorEmail)

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startAudioRecording(context, { recorder, file ->
                mediaRecorder = recorder
                activeAudioFile = file
                isRecording = true
            }, { err ->
                viewModel.showToast(err)
            })
        } else {
            viewModel.showToast("يرجى منح صلاحية تسجيل الصوت لإرسال رسائل صوتية")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && state.activeProject != null) {
            viewModel.processAndAttachSitePhoto(
                context = context,
                sourceUri = uri,
                parentType = "chat",
                parentId = state.activeProject.id,
                assetCode = "CHAT"
            ) { att ->
                viewModel.sendChatMessage(
                    text = "📷 صورة من الموقع",
                    imageLocalPath = att.localPath,
                    imageRemoteUrl = att.remoteUrl
                )
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                mediaRecorder?.stop()
                mediaRecorder?.release()
            }
        }
    }

    LaunchedEffect(state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.size - 1)
        }
    }

    if (!canAccess) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Card(
                colors = CardDefaults.cardColors(containerColor = scheme.errorContainer),
                border = BorderStroke(if (brand.isHighContrast) 2.dp else 1.dp, scheme.outline),
                modifier = Modifier.padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "دردشة المكتب والفريق مخصصة لأعضاء المكتب والإشراف والاستشاريين.",
                        color = scheme.onErrorContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "صلاحية الحساب الحالي: ${state.currentRole.arabicLabel}",
                        color = scheme.onErrorContainer
                    )
                }
            }
        }
        return
    }

    if (state.activeProject == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    "أنشئ أو اختر مشروعاً لبدء دردشة المكتب الفورية",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(onClick = onCreateProject) { Text("إنشاء أو اختيار مشروع") }
            }
        }
        return
    }

    // Authentic WhatsApp-inspired palette tuned for Light, Dark, and Sunlight High-Contrast modes
    val headerBg = when {
        brand.isHighContrast -> scheme.surface
        brand.isDark -> Color(0xFF1F2C34)
        else -> Color(0xFF075E54)
    }
    val headerFg = if (brand.isHighContrast) scheme.onSurface else Color.White
    val headerSubFg = if (brand.isHighContrast) scheme.onSurfaceVariant else Color(0xFFD1FAE5)
    val wallpaperBg = when {
        brand.isHighContrast -> scheme.background
        brand.isDark -> Color(0xFF0B141A)
        else -> Color(0xFFEFEAE2)
    }
    val actionCircleBg = when {
        isRecording -> brand.rejectedCrimson
        brand.isHighContrast -> scheme.primary
        else -> Color(0xFF00A884)
    }
    val actionCircleFg = if (brand.isHighContrast && !isRecording) scheme.onPrimary else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(wallpaperBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
                .imePadding()
        ) {
            // WhatsApp-style Group Chat Header
            Surface(
                color = headerBg,
                border = if (brand.isHighContrast) BorderStroke(1.5.dp, scheme.outline) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = if (brand.isHighContrast) scheme.primaryContainer else Color(0xFF25D366),
                        shape = CircleShape,
                        border = if (brand.isHighContrast) BorderStroke(1.5.dp, scheme.outline) else null,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = if (brand.isHighContrast) scheme.onPrimaryContainer else Color(0xFF075E54)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مجموعة المكتب • ${state.activeProject.name}",
                            color = headerFg,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.chatMessages.size} رسالة • تواصل مباشر بالصوت والصور",
                            color = headerSubFg,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "إرسال صورة", tint = headerFg)
                    }
                }
            }

            // Messages Stream
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (state.chatMessages.isEmpty()) {
                    item(key = "whatsapp_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = if (brand.isHighContrast) scheme.surface else scheme.surface.copy(alpha = 0.92f),
                                border = BorderStroke(if (brand.isHighContrast) 1.5.dp else 1.dp, scheme.outline),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = "ابدأ المحادثة الفورية بين أعضاء المكتب والمهندسين هنا 👷‍♂️💬",
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = state.chatMessages,
                    key = { _, m -> m.id }
                ) { idx, msg ->
                    val prevMsg = state.chatMessages.getOrNull(idx - 1)
                    val curDay = dayLabel(msg.createdAtMillis)
                    val prevDay = prevMsg?.let { dayLabel(it.createdAtMillis) }
                    if (curDay != prevDay) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = if (brand.isHighContrast) scheme.surfaceVariant else scheme.surface.copy(alpha = 0.92f),
                                border = if (brand.isHighContrast) BorderStroke(1.dp, scheme.outline) else null,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = curDay,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    WhatsAppBubbleItem(
                        msg = msg,
                        isMe = msg.senderUid == viewModel.actorUid || msg.senderUid == "local_field_user",
                        canDelete = canModerate || msg.senderUid == viewModel.actorUid,
                        onDelete = { viewModel.deleteChatMessage(msg.id) }
                    )
                }
            }

            // Authentic WhatsApp Input Composer Row (Rounded Pill + Smart Mic/Send Floating Circle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = scheme.surface,
                    border = BorderStroke(if (brand.isHighContrast) 2.dp else 1.dp, scheme.outline),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 6.dp)
                        ) {
                            if (textInput.isEmpty()) {
                                Text(
                                    text = if (isRecording) "جاري التسجيل الصوتي... اضغط للإيقاف" else "رسالة...",
                                    color = scheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            BasicTextField(
                                value = textInput,
                                onValueChange = { textInput = it },
                                textStyle = TextStyle(
                                    color = scheme.onSurface,
                                    fontSize = 15.sp
                                ),
                                cursorBrush = SolidColor(scheme.primary),
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_input_field")
                            )
                        }

                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = "إرفاق صورة",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Smart WhatsApp Send / Voice Mic Button
                val hasText = textInput.isNotBlank()
                IconButton(
                    onClick = {
                        if (hasText) {
                            val txt = textInput.trim()
                            if (txt.isNotBlank()) {
                                viewModel.sendChatMessage(text = txt)
                                textInput = ""
                            }
                        } else if (isRecording) {
                            runCatching {
                                mediaRecorder?.stop()
                                mediaRecorder?.release()
                            }
                            mediaRecorder = null
                            isRecording = false
                            activeAudioFile?.let { file ->
                                viewModel.sendChatMessage(
                                    text = "🎤 رسالة صوتية",
                                    audioLocalPath = file.absolutePath,
                                    audioDurationSec = 5
                                )
                            }
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                startAudioRecording(context, { rec, file ->
                                    mediaRecorder = rec
                                    activeAudioFile = file
                                    isRecording = true
                                }, { err ->
                                    viewModel.showToast(err)
                                })
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .background(actionCircleBg, CircleShape)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = when {
                            hasText -> Icons.AutoMirrored.Rounded.Send
                            isRecording -> Icons.Rounded.Stop
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = if (hasText) "إرسال" else "تسجيل صوتي",
                        tint = actionCircleFg
                    )
                }
            }
        }
    }
}

@Composable
private fun WhatsAppBubbleItem(
    msg: ChatMessageRecord,
    isMe: Boolean,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val brand = SiteProgressThemeTokens.colors
    val timeStr = SimpleDateFormat("hh:mm a", Locale.US).format(Date(msg.createdAtMillis))

    val bubbleBg = when {
        brand.isHighContrast && isMe -> scheme.primaryContainer
        brand.isHighContrast -> scheme.surface
        isMe && brand.isDark -> Color(0xFF005C4B)
        isMe -> Color(0xFFD9FDD3)
        brand.isDark -> Color(0xFF202C33)
        else -> Color.White
    }
    val bubbleTextColor = when {
        brand.isHighContrast && isMe -> scheme.onPrimaryContainer
        brand.isHighContrast -> scheme.onSurface
        brand.isDark -> Color.White
        else -> Color(0xFF111B21)
    }
    val metaColor = when {
        brand.isHighContrast -> scheme.onSurfaceVariant
        brand.isDark -> Color(0xFF94A3B8)
        else -> Color(0xFF667781)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleBg,
            border = if (brand.isHighContrast) BorderStroke(1.5.dp, scheme.outline) else null,
            shadowElevation = if (brand.isHighContrast) 0.dp else 1.dp,
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isMe) 14.dp else 2.dp,
                bottomEnd = if (isMe) 2.dp else 14.dp
            ),
            modifier = Modifier.widthIn(min = 120.dp, max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isMe) "أنت (${msg.senderRole})" else "${msg.senderName} • ${msg.senderRole}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (brand.isHighContrast) bubbleTextColor else if (isMe) brand.gravel2Emerald else scheme.primary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "حذف الرسالة",
                                tint = brand.rejectedCrimson,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                if (!msg.imageLocalPath.isNullOrBlank() || !msg.imageRemoteUrl.isNullOrBlank()) {
                    val imgModel: Any? = msg.imageLocalPath?.let { File(it).takeIf { f -> f.exists() } } ?: msg.imageRemoteUrl
                    if (imgModel != null) {
                        AsyncImage(
                            model = imgModel,
                            contentDescription = "صورة مرفقة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }

                if (!msg.audioLocalPath.isNullOrBlank() || !msg.audioRemoteUrl.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val path = msg.audioLocalPath ?: msg.audioRemoteUrl ?: return@runCatching
                                MediaPlayer().apply {
                                    setDataSource(path)
                                    prepare()
                                    start()
                                    setOnCompletionListener { release() }
                                }
                            }
                        },
                        border = BorderStroke(1.dp, if (brand.isHighContrast) scheme.outline else metaColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = bubbleTextColor)
                        Spacer(Modifier.width(6.dp))
                        Text("تشغيل الصوت (${msg.audioDurationSec}ث)", color = bubbleTextColor)
                    }
                }

                Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = bubbleTextColor
                )

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor
                    )
                    if (isMe) {
                        Icon(
                            imageVector = if (msg.uploaded) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                            contentDescription = null,
                            tint = if (msg.uploaded && !brand.isHighContrast) Color(0xFF53BDEB) else metaColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun dayLabel(millis: Long): String {
    val msgCal = Calendar.getInstance().apply { timeInMillis = millis }
    val today = Calendar.getInstance()
    if (msgCal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        msgCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
    ) {
        return "اليوم"
    }
    today.add(Calendar.DAY_OF_YEAR, -1)
    if (msgCal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        msgCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
    ) {
        return "أمس"
    }
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(millis))
}

private fun startAudioRecording(
    context: Context,
    onStarted: (MediaRecorder, File) -> Unit,
    onError: (String) -> Unit
) {
    runCatching {
        val audioDir = File(context.filesDir, "chat_audio").apply { mkdirs() }
        val audioFile = File(audioDir, "AUD_${System.currentTimeMillis()}.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(audioFile.absolutePath)
            prepare()
            start()
        }
        onStarted(recorder, audioFile)
    }.onFailure { err ->
        onError("تعذر بدء التسجيل الصوتي: ${err.localizedMessage ?: "خطأ"}")
    }
}
