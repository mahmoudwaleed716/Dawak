package com.example.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.example.data.chat.ChatDisplayItem
import com.example.data.chat.ChatLimits
import com.example.data.chat.ChatMessageStatus
import com.example.data.chat.ChatPolicyUtils
import com.example.i18n.Strings
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakDeepestNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakTokens
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.util.ChatFileTooLargeException
import com.example.util.ChatMediaUtils
import com.example.util.ChatVoicePlayer
import com.example.util.ChatVoiceRecorder
import com.example.util.CompressedPhotoResult
import com.example.util.PickedFileResult
import com.example.util.VoicePlayerUiState
import com.example.util.VoiceRecordingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private fun hasPermission(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

private const val CHAT_PICKER_TAG = "ChatAttachPicker"
private const val CHAT_PHOTO_LOG_TAG = "ChatPhotoSend"

private enum class PendingAttachPickerAction {
    GALLERY,
    CAMERA,
    FILE
}

@Stable
class ChatMediaSession(
    val openAttachSheet: () -> Unit,
    val openFullScreenImage: (String) -> Unit,
    private val isRecordingVoiceState: State<Boolean>,
    private val isHoldRecordingState: State<Boolean>,
    private val holdRecordingElapsedSecState: State<Int>,
    private val holdWillCancelState: State<Boolean>,
    val voiceActionSlot: @Composable () -> Unit,
    val activeRecorderBarSlot: @Composable () -> Unit,
    val voicePlayerSlot: @Composable (ChatDisplayItem, Boolean) -> Unit,
    val fileBubbleSlot: @Composable (ChatDisplayItem, Boolean) -> Unit,
    val overlaysSlot: @Composable () -> Unit
) {
    val isRecordingVoice: Boolean get() = isRecordingVoiceState.value
    val isHoldRecording: Boolean get() = isHoldRecordingState.value
    val holdRecordingElapsedSec: Int get() = holdRecordingElapsedSecState.value
    val holdWillCancel: Boolean get() = holdWillCancelState.value
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberChatMediaSession(
    strings: Strings,
    enabled: Boolean,
    unavailableReason: String? = null,
    onSendImage: (photo: CompressedPhotoResult, caption: String?) -> Unit,
    onSendVoice: (file: File, durationSec: Int, mimeType: String, waveform: List<Int>) -> Unit,
    onSendFile: (picked: PickedFileResult) -> Unit,
    onResolveVoiceSource: suspend (ChatDisplayItem) -> Result<String> = { item ->
        val fallback = item.localFilePath?.takeIf { it.isNotBlank() }
            ?: item.mediaUrl?.takeIf { it.isNotBlank() }
        if (fallback != null) Result.success(fallback) else Result.failure(IllegalStateException("No audio source"))
    },
    onShowMessage: (String) -> Unit
): ChatMediaSession {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val stringsLatest by rememberUpdatedState(strings)
    val enabledLatest by rememberUpdatedState(enabled)
    val unavailableReasonLatest by rememberUpdatedState(unavailableReason)
    val onSendImageLatest by rememberUpdatedState(onSendImage)
    val onSendVoiceLatest by rememberUpdatedState(onSendVoice)
    val onSendFileLatest by rememberUpdatedState(onSendFile)
    val onResolveVoiceSourceLatest by rememberUpdatedState(onResolveVoiceSource)
    val onShowMessageLatest by rememberUpdatedState(onShowMessage)
    val keyboardControllerLatest by rememberUpdatedState(keyboardController)
    val focusManagerLatest by rememberUpdatedState(focusManager)

    val voicePlayer = remember(scope) { ChatVoicePlayer(scope) }
    val voiceRecorder = remember(context) { ChatVoiceRecorder(context) }
    val playerStateHolder = voicePlayer.state.collectAsStateWithLifecycle()

    DisposableEffect(voicePlayer, voiceRecorder) {
        onDispose {
            voiceRecorder.cancelAndDelete()
            voicePlayer.release()
        }
    }

    LaunchedEffect(playerStateHolder.value.error) {
        if (!playerStateHolder.value.error.isNullOrBlank()) {
            onShowMessageLatest(stringsLatest.chatVoiceError)
        }
    }

    var showAttachSheet by remember { mutableStateOf(false) }
    var pendingAttachAction by remember { mutableStateOf<PendingAttachPickerAction?>(null) }
    var isCompressingPhoto by remember { mutableStateOf(false) }
    var isPreparingFile by remember { mutableStateOf(false) }
    var pendingCompressedPhoto by remember { mutableStateOf<CompressedPhotoResult?>(null) }
    var fullScreenImageTarget by remember { mutableStateOf<String?>(null) }
    var downloadingFileIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loadingVoiceIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    var showCameraRationale by remember { mutableStateOf(false) }
    var showCameraDeniedSettings by remember { mutableStateOf(false) }
    var showMicRationale by remember { mutableStateOf(false) }
    var showMicDeniedSettings by remember { mutableStateOf(false) }

    val isRecordingVoiceState = remember { mutableStateOf(false) }
    val isHoldRecordingState = remember { mutableStateOf(false) }
    val holdWillCancelState = remember { mutableStateOf(false) }
    val recordingElapsedSecState = remember { mutableIntStateOf(0) }
    var isRecordingVoice by isRecordingVoiceState
    var isHoldRecording by isHoldRecordingState
    var holdWillCancel by holdWillCancelState
    var isRecordingPaused by remember { mutableStateOf(false) }
    var recordingElapsedSec by recordingElapsedSecState

    fun startVoiceRecordingNow(asHold: Boolean = false): Boolean {
        voicePlayer.release()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isRecordingVoice = true
        isHoldRecording = asHold
        holdWillCancel = false
        isRecordingPaused = false
        recordingElapsedSec = 0
        scope.launch {
            val started = withContext(Dispatchers.IO) { voiceRecorder.startRecording() }
            if (started.isFailure) {
                isRecordingVoice = false
                isHoldRecording = false
                holdWillCancel = false
                isRecordingPaused = false
                onShowMessageLatest(stringsLatest.chatVoiceError)
            }
        }
        return true
    }

    fun finishAndSendRecording() {
        isRecordingVoice = false
        isHoldRecording = false
        holdWillCancel = false
        isRecordingPaused = false
        scope.launch {
            val res: VoiceRecordingResult? = withContext(Dispatchers.IO) {
                voiceRecorder.stopAndReturnResult()
            }
            if (res != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSendVoiceLatest(res.file, res.durationSec, res.mimeType, res.waveform)
            } else {
                onShowMessageLatest(stringsLatest.chatVoiceTooShort)
            }
        }
    }

    fun cancelRecordingNow() {
        isRecordingVoice = false
        isHoldRecording = false
        holdWillCancel = false
        isRecordingPaused = false
        scope.launch(Dispatchers.IO) {
            voiceRecorder.cancelAndDelete()
        }
        onShowMessageLatest(stringsLatest.chatRecordingCancelled)
    }

    fun reportPhotoFailure(stepLabel: String, err: Throwable?) {
        Log.e(CHAT_PHOTO_LOG_TAG, "[$stepLabel] Photo handling failed: ${err?.message}", err)
        if (err is ChatFileTooLargeException) {
            onShowMessageLatest(stringsLatest.chatFileTooLargeError)
        } else {
            val detail = err?.message?.takeIf { it.isNotBlank() }
            val userMsg = if (detail != null) {
                "${stringsLatest.chatPhotoError} ($detail)"
            } else {
                stringsLatest.chatPhotoError
            }
            onShowMessageLatest(userMsg)
        }
    }

    fun dispatchCompressedPhotoImmediately(compressed: CompressedPhotoResult, sourceLabel: String) {
        Log.d(
            CHAT_PHOTO_LOG_TAG,
            "[Step 3] ($sourceLabel) Compression complete (${compressed.sizeBytes / 1024} KB, ${compressed.width}x${compressed.height}), immediately creating pending IMAGE bubble"
        )
        pendingCompressedPhoto = null
        onSendImageLatest(compressed, null)
    }

    fun processSelectedPhotoUri(uri: Uri, sourceLabel: String = "Gallery") {
        Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.2] ($sourceLabel) Launching compression for URI=$uri")
        isCompressingPhoto = true
        scope.launch {
            val result = ChatMediaUtils.compressChatPhotoToTempFile(context, uri)
            isCompressingPhoto = false
            result.fold(
                onSuccess = { compressed ->
                    dispatchCompressedPhotoImmediately(compressed, sourceLabel)
                },
                onFailure = { err ->
                    reportPhotoFailure("Step 2.ERR/$sourceLabel", err)
                }
            )
        }
    }

    fun processCapturedPhotoFile(file: File, fallbackUri: Uri?) {
        Log.d(
            CHAT_PHOTO_LOG_TAG,
            "[Step 1.2] (Camera) Launching compression for file=${file.absolutePath} (exists=${file.exists()}, len=${file.length()})"
        )
        isCompressingPhoto = true
        scope.launch {
            val result = if (file.exists() && file.length() > 0L) {
                ChatMediaUtils.compressChatPhotoFileToTempFile(
                    context = context,
                    sourceFile = file,
                    deleteSourceWhenDone = true
                )
            } else if (fallbackUri != null) {
                Log.w(CHAT_PHOTO_LOG_TAG, "[Step 1.3] Camera file empty, falling back to camera URI=$fallbackUri")
                ChatMediaUtils.compressChatPhotoToTempFile(context, fallbackUri)
            } else {
                Result.failure(IllegalStateException("Camera output file is missing or empty"))
            }
            isCompressingPhoto = false
            result.fold(
                onSuccess = { compressed ->
                    dispatchCompressedPhotoImmediately(compressed, "Camera")
                },
                onFailure = { err ->
                    reportPhotoFailure("Step 2.ERR/Camera", err)
                }
            )
        }
    }

    fun processSelectedDocumentUri(uri: Uri) {
        isPreparingFile = true
        scope.launch {
            val result = ChatMediaUtils.copyDocumentUriToTempFile(context, uri)
            isPreparingFile = false
            result.fold(
                onSuccess = { picked ->
                    onSendFileLatest(picked)
                },
                onFailure = { err ->
                    if (err is ChatFileTooLargeException) {
                        onShowMessageLatest(stringsLatest.chatFileTooLargeError)
                    } else {
                        onShowMessageLatest(stringsLatest.chatFileError)
                    }
                }
            )
        }
    }

    fun hideKeyboardAndFocus() {
        runCatching { focusManagerLatest.clearFocus(force = true) }
        runCatching { keyboardControllerLatest?.hide() }
    }

    fun processCameraPreviewBitmap(bitmap: Bitmap) {
        Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.2] (CameraPreviewFallback) Launching compression for bitmap=${bitmap.width}x${bitmap.height}")
        isCompressingPhoto = true
        scope.launch {
            val tempResult = ChatMediaUtils.compressChatBitmapToTempFile(context, bitmap)
            isCompressingPhoto = false
            tempResult.fold(
                onSuccess = { compressed ->
                    dispatchCompressedPhotoImmediately(compressed, "CameraPreviewFallback")
                },
                onFailure = { err ->
                    reportPhotoFailure("Step 2.ERR/CameraPreviewFallback", err)
                }
            )
        }
    }

    // Primary Gallery: Zero-permission Android Photo Picker (Play Policy compliant)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.1] PickVisualMedia result uri=$uri")
        if (uri != null) {
            processSelectedPhotoUri(uri, "PickVisualMedia")
        } else {
            Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.1] PickVisualMedia cancelled by user (uri=null)")
        }
    }

    // Fallback Gallery 1: Standard ACTION_GET_CONTENT ("image/*")
    val galleryFallbackContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.1] GetContent(image/*) result uri=$uri")
        if (uri != null) {
            processSelectedPhotoUri(uri, "GetContent")
        } else {
            Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.1] GetContent(image/*) cancelled by user (uri=null)")
        }
    }

    // Fallback Gallery 2: SAF OpenDocument ("image/*")
    val galleryFallbackDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.1] OpenDocument(image/*) result uri=$uri")
        if (uri != null) {
            processSelectedPhotoUri(uri, "OpenDocument")
        } else {
            Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.1] OpenDocument(image/*) cancelled by user (uri=null)")
        }
    }

    // Primary File: Zero-permission SAF Document Picker
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            processSelectedDocumentUri(uri)
        }
    }

    // Fallback File: Standard ACTION_GET_CONTENT ("*/*")
    val fileFallbackContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            processSelectedDocumentUri(uri)
        }
    }

    // Primary Camera: Full-resolution FileProvider capture
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uriStr = pendingCameraUriString
        val filePath = pendingCameraFilePath
        pendingCameraUriString = null
        pendingCameraFilePath = null
        val uri = uriStr?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val file = filePath?.let { File(it) }
        Log.d(
            CHAT_PHOTO_LOG_TAG,
            "[Step 1.1] TakePicture callback: success=$success, filePath=$filePath (exists=${file?.exists()}, len=${file?.length()}), uri=$uri"
        )
        if (success) {
            if (file != null) {
                processCapturedPhotoFile(file, uri)
            } else if (uri != null) {
                processSelectedPhotoUri(uri, "TakePictureUri")
            } else {
                reportPhotoFailure(
                    "Step 1.ERR/TakePicture",
                    IllegalStateException("Camera capture returned but target file reference was lost")
                )
            }
        } else {
            Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.1] TakePicture cancelled by user (success=false)")
            runCatching { file?.delete() }
        }
    }

    // Fallback Camera: Thumbnail/preview bitmap capture when FileProvider capture fails
    val cameraPreviewFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.1] TakePicturePreview callback: bitmap=${bitmap != null}")
        if (bitmap != null) {
            processCameraPreviewBitmap(bitmap)
        } else {
            Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.1] TakePicturePreview cancelled by user (bitmap=null)")
        }
    }

    fun launchGalleryPicker() {
        hideKeyboardAndFocus()
        Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.0] Launching Gallery picker")
        val launchedPrimary = try {
            galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            true
        } catch (e: Exception) {
            Log.w(CHAT_PICKER_TAG, "PickVisualMedia failed, trying GetContent fallback", e)
            false
        }
        if (launchedPrimary) return

        val launchedFallback1 = try {
            galleryFallbackContentLauncher.launch("image/*")
            true
        } catch (e: Exception) {
            Log.w(CHAT_PICKER_TAG, "GetContent(image/*) failed, trying OpenDocument fallback", e)
            false
        }
        if (launchedFallback1) return

        try {
            galleryFallbackDocumentLauncher.launch(arrayOf("image/*"))
        } catch (e: Exception) {
            Log.e(CHAT_PICKER_TAG, "All gallery pickers failed", e)
            onShowMessageLatest(stringsLatest.chatGalleryUnavailableError)
        }
    }

    fun launchFilePicker() {
        hideKeyboardAndFocus()
        val launchedPrimary = try {
            documentLauncher.launch(arrayOf("*/*"))
            true
        } catch (e: Exception) {
            Log.w(CHAT_PICKER_TAG, "OpenDocument failed, trying GetContent(*/*) fallback", e)
            false
        }
        if (launchedPrimary) return

        try {
            fileFallbackContentLauncher.launch("*/*")
        } catch (e: Exception) {
            Log.e(CHAT_PICKER_TAG, "All file pickers failed", e)
            onShowMessageLatest(stringsLatest.chatFilePickerUnavailableError)
        }
    }

    fun launchCameraCapture() {
        hideKeyboardAndFocus()
        Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.0] Launching Camera capture")
        val launchedPrimary = try {
            val (uri, file) = ChatMediaUtils.createChatCameraPhotoUri(context)
            pendingCameraUriString = uri.toString()
            pendingCameraFilePath = file.absolutePath
            Log.d(CHAT_PHOTO_LOG_TAG, "[Step 1.0] Created camera target file=${file.absolutePath}, uri=$uri")
            cameraCaptureLauncher.launch(uri)
            true
        } catch (e: Exception) {
            Log.w(CHAT_PICKER_TAG, "TakePicture failed, trying TakePicturePreview fallback", e)
            runCatching { pendingCameraFilePath?.let { File(it).delete() } }
            pendingCameraUriString = null
            pendingCameraFilePath = null
            false
        }
        if (launchedPrimary) return

        try {
            cameraPreviewFallbackLauncher.launch(null)
        } catch (e: ActivityNotFoundException) {
            Log.e(CHAT_PICKER_TAG, "No camera app found", e)
            onShowMessageLatest(stringsLatest.chatCameraUnavailableError)
        } catch (e: Exception) {
            Log.e(CHAT_PICKER_TAG, "Camera capture fallback failed", e)
            onShowMessageLatest(stringsLatest.chatCameraUnavailableError)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            showCameraDeniedSettings = true
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecordingNow()
        } else {
            showMicDeniedSettings = true
        }
    }

    // Wait until the attach bottom sheet is fully dismissed & detached before launching system pickers
    LaunchedEffect(pendingAttachAction, showAttachSheet) {
        val action = pendingAttachAction
        if (action == null || showAttachSheet) return@LaunchedEffect
        hideKeyboardAndFocus()
        delay(95L)
        pendingAttachAction = null
        when (action) {
            PendingAttachPickerAction.GALLERY -> launchGalleryPicker()
            PendingAttachPickerAction.CAMERA -> {
                if (hasPermission(context, Manifest.permission.CAMERA)) {
                    launchCameraCapture()
                } else {
                    showCameraRationale = true
                }
            }
            PendingAttachPickerAction.FILE -> launchFilePicker()
        }
    }

    // Live timer + real audio amplitude sampling loop with NO maximum duration limit
    LaunchedEffect(isRecordingVoice, isRecordingPaused) {
        if (!isRecordingVoice) {
            recordingElapsedSec = 0
            return@LaunchedEffect
        }
        while (isRecordingVoice) {
            recordingElapsedSec = voiceRecorder.currentElapsedSec()
            if (!isRecordingPaused) {
                voiceRecorder.sampleAmplitude()
            }
            delay(80L)
        }
    }

    val density = LocalDensity.current
    val slideCancelPx = with(density) { 88.dp.toPx() }
    val slideCancelPxLatest by rememberUpdatedState(slideCancelPx)

    // Stable single-instance ChatMediaSession: NEVER recreated on playerState/timer/sheet updates,
    // so overlaysSlot & ModalBottomSheet are never torn down by unrelated state changes.
    return remember(voicePlayer, voiceRecorder) {
        ChatMediaSession(
            openAttachSheet = {
                when {
                    !enabledLatest -> {
                        val reason = unavailableReasonLatest?.takeIf { it.isNotBlank() }
                            ?: stringsLatest.chatAttachUnavailableMessage
                        onShowMessageLatest(reason)
                    }
                    isCompressingPhoto -> {
                        onShowMessageLatest(stringsLatest.chatCompressingPhoto)
                    }
                    isPreparingFile -> {
                        onShowMessageLatest(stringsLatest.chatPreparingFile)
                    }
                    else -> {
                        hideKeyboardAndFocus()
                        showAttachSheet = true
                    }
                }
            },
            openFullScreenImage = { target ->
                fullScreenImageTarget = target
            },
            isRecordingVoiceState = isRecordingVoiceState,
            isHoldRecordingState = isHoldRecordingState,
            holdRecordingElapsedSecState = recordingElapsedSecState,
            holdWillCancelState = holdWillCancelState,
            voiceActionSlot = {
                val isDark = LocalIsDarkTheme.current
                val isHoldingNow = isRecordingVoice && isHoldRecording
                val micContainerColor = when {
                    isHoldingNow && holdWillCancel -> StatusError
                    isHoldingNow -> StatusError.copy(alpha = 0.92f)
                    isDark -> DawakPrimaryBlue
                    else -> DawakBrightBlue
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_mic_button")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (!enabledLatest) return@awaitEachGesture
                                if (!hasPermission(context, Manifest.permission.RECORD_AUDIO)) {
                                    // Wait for pointer up then show mic rationale
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.changes.all { !it.pressed }) break
                                    }
                                    showMicRationale = true
                                    return@awaitEachGesture
                                }

                                val pressStartMs = System.currentTimeMillis()
                                val started = startVoiceRecordingNow(asHold = true)
                                if (!started) return@awaitEachGesture

                                val startX = down.position.x
                                var cancelledBySlide = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) {
                                        break
                                    }
                                    val deltaX = kotlin.math.abs(change.position.x - startX)
                                    val nowCancel = deltaX >= slideCancelPxLatest
                                    if (nowCancel != cancelledBySlide) {
                                        cancelledBySlide = nowCancel
                                        holdWillCancel = nowCancel
                                        if (nowCancel) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    change.consume()
                                }

                                val heldMs = System.currentTimeMillis() - pressStartMs
                                when {
                                    cancelledBySlide -> cancelRecordingNow()
                                    heldMs < 420L -> {
                                        // Quick tap switches seamlessly into hands-free recording bar (unlimited duration)
                                        isHoldRecording = false
                                        holdWillCancel = false
                                    }
                                    else -> finishAndSendRecording()
                                }
                            }
                        }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = micContainerColor,
                        modifier = Modifier
                            .size(if (isHoldingNow) 46.dp else 42.dp)
                            .graphicsLayer {
                                val sc = if (isHoldingNow) 1.08f else 1f
                                scaleX = sc
                                scaleY = sc
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isHoldingNow && holdWillCancel) Icons.Filled.DeleteOutline else Icons.Filled.Mic,
                                contentDescription = stringsLatest.chatMicAction,
                                tint = DawakWhite,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            },
            activeRecorderBarSlot = {
                ChatActiveVoiceRecorderBar(
                    elapsedSec = recordingElapsedSec,
                    isPaused = isRecordingPaused,
                    strings = stringsLatest,
                    onCancel = { cancelRecordingNow() },
                    onTogglePause = {
                        if (isRecordingPaused) {
                            if (voiceRecorder.resumeRecording()) {
                                isRecordingPaused = false
                            }
                        } else {
                            if (voiceRecorder.pauseRecording()) {
                                isRecordingPaused = true
                            }
                        }
                    },
                    onSend = { finishAndSendRecording() }
                )
            },
            voicePlayerSlot = { item, isOwn ->
                val playerState = playerStateHolder.value
                val isLoadingChunks = item.id in loadingVoiceIds
                ChatVoiceNoteBubbleContent(
                    item = item,
                    isOwnMessage = isOwn,
                    playerState = playerState,
                    isLoadingChunks = isLoadingChunks,
                    strings = stringsLatest,
                    onTogglePlay = {
                        if (isLoadingChunks) return@ChatVoiceNoteBubbleContent
                        if (playerState.activeMessageId == item.id) {
                            voicePlayer.togglePlayPause(
                                messageId = item.id,
                                source = "",
                                fallbackDurationSec = item.mediaDurationSec ?: 0
                            )
                            return@ChatVoiceNoteBubbleContent
                        }
                        val immediateLocal = item.localFilePath?.takeIf { it.isNotBlank() && File(it).exists() }
                        if (immediateLocal != null) {
                            voicePlayer.togglePlayPause(
                                messageId = item.id,
                                source = immediateLocal,
                                fallbackDurationSec = item.mediaDurationSec ?: 0
                            )
                        } else {
                            loadingVoiceIds = loadingVoiceIds + item.id
                            scope.launch {
                                val resolved = onResolveVoiceSourceLatest(item)
                                loadingVoiceIds = loadingVoiceIds - item.id
                                resolved.fold(
                                    onSuccess = { audioPathOrUrl ->
                                        voicePlayer.togglePlayPause(
                                            messageId = item.id,
                                            source = audioPathOrUrl,
                                            fallbackDurationSec = item.mediaDurationSec ?: 0
                                        )
                                    },
                                    onFailure = {
                                        onShowMessageLatest(stringsLatest.chatVoiceError)
                                    }
                                )
                            }
                        }
                    },
                    onSeek = { fraction ->
                        voicePlayer.seekToFraction(item.id, fraction)
                    },
                    onCycleSpeed = {
                        voicePlayer.cyclePlaybackSpeed()
                    }
                )
            },
            fileBubbleSlot = { item, isOwn ->
                val isDownloading = item.id in downloadingFileIds
                ChatFileAttachmentBubbleContent(
                    item = item,
                    isOwnMessage = isOwn,
                    isDownloading = isDownloading,
                    strings = stringsLatest,
                    onOpenOrDownload = {
                        val source = item.mediaUrl?.takeIf { it.isNotBlank() }
                            ?: item.localFilePath?.takeIf { it.isNotBlank() }
                        if (!source.isNullOrBlank() && !isDownloading) {
                            downloadingFileIds = downloadingFileIds + item.id
                            scope.launch {
                                val res = ChatMediaUtils.downloadAndOpenChatFile(
                                    context = context,
                                    sourceUrlOrPath = source,
                                    fileName = item.mediaName,
                                    mimeType = item.mediaMimeType
                                )
                                downloadingFileIds = downloadingFileIds - item.id
                                if (res.isFailure) {
                                    onShowMessageLatest(stringsLatest.chatOpenFileError)
                                }
                            }
                        }
                    }
                )
            },
            overlaysSlot = {
                val activeStrings = stringsLatest
                if (isCompressingPhoto || isPreparingFile) {
                    Surface(
                        color = DawakDarkNavy.copy(alpha = 0.52f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = DawakDarkNavy,
                                border = BorderStroke(1.dp, DawakSkyBlue.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = DawakBrightBlue,
                                        strokeWidth = 2.6.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = if (isCompressingPhoto) activeStrings.chatCompressingPhoto else activeStrings.chatPreparingFile,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DawakWhite
                                    )
                                }
                            }
                        }
                    }
                }

                if (showAttachSheet) {
                    ChatAttachmentSourceBottomSheet(
                        strings = activeStrings,
                        onDismiss = { showAttachSheet = false },
                        onActionAfterDismiss = { chosenAction ->
                            showAttachSheet = false
                            pendingAttachAction = chosenAction
                        }
                    )
                }

                pendingCompressedPhoto?.let { compressed ->
                    ChatPhotoCaptionDialog(
                        compressed = compressed,
                        strings = activeStrings,
                        onCancel = {
                            compressed.file.delete()
                            pendingCompressedPhoto = null
                        },
                        onSend = { caption ->
                            pendingCompressedPhoto = null
                            onSendImageLatest(compressed, caption.trim().takeIf { it.isNotEmpty() })
                        }
                    )
                }

                fullScreenImageTarget?.let { target ->
                    ChatFullScreenImageDialog(
                        imageTarget = target,
                        strings = activeStrings,
                        onDismiss = { fullScreenImageTarget = null }
                    )
                }

                if (showCameraRationale) {
                    ChatPermissionRationaleDialog(
                        title = activeStrings.chatCameraRationaleTitle,
                        body = activeStrings.chatCameraRationaleBody,
                        allowText = activeStrings.chatPermissionAllowAction,
                        cancelText = activeStrings.cancel,
                        onAllow = {
                            showCameraRationale = false
                            try {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            } catch (e: Exception) {
                                Log.e(CHAT_PICKER_TAG, "Failed to request camera permission", e)
                                onShowMessageLatest(activeStrings.chatCameraUnavailableError)
                            }
                        },
                        onDismiss = { showCameraRationale = false }
                    )
                }

                if (showCameraDeniedSettings) {
                    ChatPermissionDeniedDialog(
                        title = activeStrings.chatPermissionDeniedTitle,
                        body = activeStrings.chatCameraDeniedBody,
                        settingsText = activeStrings.chatOpenSettingsAction,
                        cancelText = activeStrings.cancel,
                        onOpenSettings = {
                            showCameraDeniedSettings = false
                            openAppSettings(context)
                        },
                        onDismiss = { showCameraDeniedSettings = false }
                    )
                }

                if (showMicRationale) {
                    ChatPermissionRationaleDialog(
                        title = activeStrings.chatMicRationaleTitle,
                        body = activeStrings.chatMicRationaleBody,
                        allowText = activeStrings.chatPermissionAllowAction,
                        cancelText = activeStrings.cancel,
                        onAllow = {
                            showMicRationale = false
                            try {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } catch (e: Exception) {
                                Log.e(CHAT_PICKER_TAG, "Failed to request mic permission", e)
                                onShowMessageLatest(activeStrings.chatVoiceError)
                            }
                        },
                        onDismiss = { showMicRationale = false }
                    )
                }

                if (showMicDeniedSettings) {
                    ChatPermissionDeniedDialog(
                        title = activeStrings.chatPermissionDeniedTitle,
                        body = activeStrings.chatMicDeniedBody,
                        settingsText = activeStrings.chatOpenSettingsAction,
                        cancelText = activeStrings.cancel,
                        onOpenSettings = {
                            showMicDeniedSettings = false
                            openAppSettings(context)
                        },
                        onDismiss = { showMicDeniedSettings = false }
                    )
                }
            }
        )
    }
}

/**
 * Full voice recorder bar embedded inside the composer when recording is active.
 * Supports unlimited duration, Cancel, Pause / Resume, live Western-digit timer, and Send.
 */
@Composable
fun ChatActiveVoiceRecorderBar(
    elapsedSec: Int,
    isPaused: Boolean,
    strings: Strings,
    onCancel: () -> Unit,
    onTogglePause: () -> Unit,
    onSend: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val pulseTransition = rememberInfiniteTransition(label = "voicePulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "voiceDotAlpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_active_voice_recorder_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Cancel recording
        Surface(
            onClick = onCancel,
            shape = CircleShape,
            color = StatusError.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
            modifier = Modifier
                .size(48.dp)
                .testTag("chat_voice_cancel_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = strings.chatCancelRecordingDesc,
                    tint = StatusError,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Live timer pill (no max limit)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) DawakDarkNavy.copy(alpha = 0.92f) else DawakSkyBlue.copy(alpha = 0.65f),
            border = BorderStroke(
                1.dp,
                if (isPaused) DawakPrimaryBlue.copy(alpha = 0.4f) else StatusError.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .graphicsLayer { alpha = if (isPaused) 0.4f else dotAlpha }
                            .clip(CircleShape)
                            .background(if (isPaused) DawakPrimaryBlue else StatusError)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = ChatPolicyUtils.formatDurationMmSs(elapsedSec),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = dawakHeadingColor(isDark),
                            modifier = Modifier.testTag("chat_voice_timer_text")
                        )
                    }
                }
                if (isPaused) {
                    Text(
                        text = strings.chatRecordingPausedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
            }
        }

        // Pause / Resume toggle
        Surface(
            onClick = onTogglePause,
            shape = CircleShape,
            color = if (isDark) DawakPrimaryBlue.copy(alpha = 0.85f) else DawakSkyBlue,
            modifier = Modifier
                .size(48.dp)
                .testTag("chat_voice_pause_resume_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPaused) Icons.Filled.Mic else Icons.Filled.Pause,
                    contentDescription = if (isPaused) strings.chatResumeRecordingDesc else strings.chatPauseRecordingDesc,
                    tint = if (isDark) DawakWhite else DawakPrimaryBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Send recorded voice note
        Surface(
            onClick = onSend,
            shape = CircleShape,
            color = DawakBrightBlue,
            modifier = Modifier
                .size(48.dp)
                .testTag("chat_voice_send_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = strings.chatSendVoiceDesc,
                    tint = DawakWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun ChatVoiceNoteBubbleContent(
    item: ChatDisplayItem,
    isOwnMessage: Boolean,
    playerState: VoicePlayerUiState,
    isLoadingChunks: Boolean = false,
    strings: Strings,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onCycleSpeed: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val palette = LocalChatBubbleTheme.current.resolve(isDark)
    val isThisActive = playerState.activeMessageId == item.id
    val isPlaying = isThisActive && playerState.isPlaying
    val isBuffering = (isThisActive && playerState.isBuffering) || isLoadingChunks
    val isUploading = item.status == ChatMessageStatus.SENDING

    val totalSec = item.mediaDurationSec ?: (playerState.durationMs / 1000)
    val shownSec = if (isThisActive && playerState.currentPositionMs > 0) {
        playerState.currentPositionMs / 1000
    } else {
        totalSec
    }
    var dragPreviewFraction by remember(item.id) { mutableStateOf<Float?>(null) }
    val progress = dragPreviewFraction
        ?: if (isUploading) item.uploadProgress.coerceIn(0f, 1f)
        else if (isThisActive) playerState.progressFraction
        else 0f

    val bars = remember(item.id, item.waveform) {
        val recorded = item.waveform?.takeIf { it.size >= 8 }
        recorded ?: ChatPolicyUtils.fallbackWaveformForId(item.id, ChatLimits.VOICE_WAVEFORM_BARS)
    }

    val fgColor = if (isOwnMessage) palette.sentText else palette.receivedText
    val subColor = if (isOwnMessage) palette.sentMeta else palette.receivedMeta
    val playedBarColor = if (isOwnMessage) DawakWhite else palette.accent
    val unplayedBarColor = if (isOwnMessage) {
        DawakWhite.copy(alpha = 0.34f)
    } else {
        palette.accent.copy(alpha = if (isDark) 0.30f else 0.25f)
    }
    val playBtnBg = if (isOwnMessage) DawakWhite else palette.accent
    val playBtnIconTint = if (isOwnMessage) palette.sentEnd else DawakWhite
    val speedChipBg = if (isOwnMessage) {
        DawakWhite.copy(alpha = 0.20f)
    } else {
        palette.accent.copy(alpha = if (isDark) 0.20f else 0.12f)
    }
    val speedChipBorder = if (isOwnMessage) {
        DawakWhite.copy(alpha = 0.34f)
    } else {
        palette.accent.copy(alpha = 0.32f)
    }
    val speedChipText = if (isOwnMessage) DawakWhite else palette.accent

    val isThisActiveLatest by rememberUpdatedState(isThisActive)
    val isUploadingLatest by rememberUpdatedState(isUploading)
    val onSeekLatest by rememberUpdatedState(onSeek)
    val onTogglePlayLatest by rememberUpdatedState(onTogglePlay)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // High-contrast circular Play / Pause button (48dp touch target wrapping crisp 38dp circle)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .testTag("chat_voice_play_${item.id}")
        ) {
            Surface(
                onClick = onTogglePlay,
                enabled = !isUploading,
                shape = CircleShape,
                color = playBtnBg,
                shadowElevation = if (isDark) 0.dp else 1.5.dp,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        isUploading -> {
                            CircularProgressIndicator(
                                progress = { item.uploadProgress.coerceIn(0.08f, 1f) },
                                color = playBtnIconTint,
                                strokeWidth = 2.4.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        isBuffering -> {
                            CircularProgressIndicator(
                                color = playBtnIconTint,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        isPlaying -> {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = strings.chatPauseVoiceDesc,
                                tint = playBtnIconTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = strings.chatPlayVoiceDesc,
                                tint = playBtnIconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Compact rounded-bar waveform with tap/drag seeking & subtle playhead dot
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .testTag("chat_voice_seek_${item.id}")
                        .pointerInput(item.id) {
                            detectTapGestures { offset ->
                                if (isUploadingLatest) return@detectTapGestures
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                if (isThisActiveLatest) {
                                    onSeekLatest(frac)
                                } else {
                                    onTogglePlayLatest()
                                }
                            }
                        }
                        .pointerInput(item.id) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    if (!isUploadingLatest && isThisActiveLatest) {
                                        dragPreviewFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    if (!isUploadingLatest && isThisActiveLatest) {
                                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        dragPreviewFraction = frac
                                        onSeekLatest(frac)
                                        change.consume()
                                    }
                                },
                                onDragEnd = {
                                    dragPreviewFraction?.let { finalFrac ->
                                        if (!isUploadingLatest && isThisActiveLatest) {
                                            onSeekLatest(finalFrac)
                                        }
                                    }
                                    dragPreviewFraction = null
                                },
                                onDragCancel = {
                                    dragPreviewFraction = null
                                }
                            )
                        }
                ) {
                    val count = bars.size.coerceAtLeast(1)
                    val totalW = size.width
                    val totalH = size.height
                    val slotW = totalW / count.toFloat()
                    val barW = (slotW * 0.54f).coerceIn(2.dp.toPx(), 3.6.dp.toPx())
                    val corner = CornerRadius(barW / 2f, barW / 2f)
                    val centerY = totalH / 2f
                    val minBarH = 3.5.dp.toPx()
                    val maxBarH = (totalH - 4.dp.toPx()).coerceAtLeast(minBarH)

                    for (i in 0 until count) {
                        val amp = (bars[i].coerceIn(8, 100) / 100f)
                        val barH = (minBarH + (maxBarH - minBarH) * amp).coerceIn(minBarH, maxBarH)
                        val left = i * slotW + (slotW - barW) / 2f
                        val top = centerY - barH / 2f
                        val barFrac = (i + 0.5f) / count.toFloat()
                        val isPlayed = progress > 0f && barFrac <= progress
                        drawRoundRect(
                            color = if (isPlayed) playedBarColor else unplayedBarColor,
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = corner
                        )
                    }

                    // Crisp playhead dot when actively playing or scrubbing
                    if (!isUploading && (isThisActive || dragPreviewFraction != null)) {
                        val dotR = 4.2.dp.toPx()
                        val dotX = (progress.coerceIn(0f, 1f) * totalW).coerceIn(dotR, (totalW - dotR).coerceAtLeast(dotR))
                        drawCircle(
                            color = playedBarColor,
                            radius = dotR,
                            center = Offset(dotX, centerY)
                        )
                    }
                }
            }

            // Compact bottom strip: duration on left (LTR) + sleek bordered speed chip on right
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val timeText = if (isUploading) {
                        "${(item.uploadProgress * 100f).roundToInt().coerceIn(0, 100)}%"
                    } else if (isThisActive && playerState.currentPositionMs > 0) {
                        ChatPolicyUtils.formatDurationMmSs(shownSec)
                    } else {
                        ChatPolicyUtils.formatDurationMmSs(totalSec)
                    }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = subColor
                    )

                    if (!isUploading) {
                        Surface(
                            onClick = onCycleSpeed,
                            shape = RoundedCornerShape(999.dp),
                            color = speedChipBg,
                            border = BorderStroke(0.75.dp, speedChipBorder),
                            modifier = Modifier
                                .defaultMinSize(minWidth = 36.dp, minHeight = 22.dp)
                                .testTag("chat_voice_speed_${item.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                            ) {
                                Text(
                                    text = ChatMediaUtils.formatPlaybackSpeedLabel(playerState.playbackSpeed),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = speedChipText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun iconForFileAttachment(fileName: String?, mimeType: String?): ImageVector {
    val ext = fileName?.substringAfterLast('.', "")?.lowercase().orEmpty()
    val mime = mimeType?.lowercase().orEmpty()
    return when {
        ext == "pdf" || mime.contains("pdf") -> Icons.Filled.PictureAsPdf
        ext in listOf("xls", "xlsx", "csv") || mime.contains("spreadsheet") || mime.contains("excel") ->
            Icons.Filled.TableChart
        ext in listOf("zip", "rar", "7z", "tar", "gz") || mime.contains("zip") || mime.contains("archive") ->
            Icons.Filled.Archive
        ext in listOf("doc", "docx", "txt", "rtf") || mime.contains("word") || mime.startsWith("text/") ->
            Icons.Filled.Description
        else -> Icons.AutoMirrored.Filled.InsertDriveFile
    }
}

@Composable
fun ChatFileAttachmentBubbleContent(
    item: ChatDisplayItem,
    isOwnMessage: Boolean,
    isDownloading: Boolean,
    strings: Strings,
    onOpenOrDownload: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val palette = LocalChatBubbleTheme.current.resolve(isDark)
    val isUploading = item.isLocalPending && item.status == ChatMessageStatus.SENDING
    val fgColor = if (isOwnMessage) palette.sentText else palette.receivedText
    val subColor = if (isOwnMessage) palette.sentMeta else palette.receivedMeta
    val iconBg = if (isOwnMessage) DawakWhite.copy(alpha = 0.22f) else palette.accent.copy(alpha = 0.15f)
    val displayName = item.mediaName?.takeIf { it.isNotBlank() } ?: strings.chatFilePreviewLabel
    val sizeText = item.mediaSize?.takeIf { it > 0L }?.let { ChatPolicyUtils.formatFileSize(it) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_file_bubble_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val canOpenFile = !isUploading && !isDownloading && item.status != ChatMessageStatus.FAILED &&
            (!item.mediaUrl.isNullOrBlank() || !item.localFilePath.isNullOrBlank())
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = canOpenFile) { onOpenOrDownload() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconBg,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForFileAttachment(displayName, item.mediaMimeType),
                        contentDescription = strings.chatFilePreviewLabel,
                        tint = fgColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fgColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (sizeText != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = sizeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = subColor
                            )
                        }
                    }
                    if (isUploading) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${(item.uploadProgress * 100f).roundToInt().coerceIn(0, 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = fgColor
                            )
                        }
                    }
                }
            }

            if (!isUploading) {
                Surface(
                    onClick = onOpenOrDownload,
                    enabled = !isDownloading,
                    shape = RoundedCornerShape(12.dp),
                    color = iconBg,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("chat_file_open_${item.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                color = fgColor,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = strings.chatDownloadOpenFile,
                                tint = fgColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isUploading) {
            LinearProgressIndicator(
                progress = { item.uploadProgress.coerceIn(0.05f, 1f) },
                color = if (isOwnMessage) DawakWhite else DawakBrightBlue,
                trackColor = if (isOwnMessage) DawakWhite.copy(alpha = 0.28f) else DawakPrimaryBlue.copy(alpha = 0.2f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatAttachmentSourceBottomSheet(
    strings: Strings,
    onDismiss: () -> Unit,
    onActionAfterDismiss: (PendingAttachPickerAction) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var isClosingForAction by remember { mutableStateOf(false) }

    fun dismissAndTrigger(action: PendingAttachPickerAction) {
        if (isClosingForAction) return
        isClosingForAction = true
        runCatching { focusManager.clearFocus(force = true) }
        runCatching { keyboardController?.hide() }
        sheetScope.launch {
            try {
                sheetState.hide()
            } catch (_: Exception) {
            } finally {
                onActionAfterDismiss(action)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isClosingForAction) onDismiss()
        },
        sheetState = sheetState,
        containerColor = if (isDark) DawakDarkNavy else DawakWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.chatAttachTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                modifier = Modifier.padding(bottom = 4.dp)
            )

            AttachOptionRow(
                icon = Icons.Filled.PhotoLibrary,
                label = strings.chatChooseGallery,
                isDark = isDark,
                testTag = "chat_pick_gallery_option",
                onClick = { dismissAndTrigger(PendingAttachPickerAction.GALLERY) }
            )
            AttachOptionRow(
                icon = Icons.Filled.CameraAlt,
                label = strings.chatTakePhoto,
                isDark = isDark,
                testTag = "chat_take_photo_option",
                onClick = { dismissAndTrigger(PendingAttachPickerAction.CAMERA) }
            )
            AttachOptionRow(
                icon = Icons.AutoMirrored.Filled.InsertDriveFile,
                label = strings.chatChooseFile,
                isDark = isDark,
                testTag = "chat_pick_file_option",
                onClick = { dismissAndTrigger(PendingAttachPickerAction.FILE) }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AttachOptionRow(
    icon: ImageVector,
    label: String,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) DawakTokens.DarkGlassElevated else DawakSkyBlue.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DawakBrightBlue,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = dawakHeadingColor(isDark)
            )
        }
    }
}

@Composable
private fun ChatPhotoCaptionDialog(
    compressed: CompressedPhotoResult,
    strings: Strings,
    onCancel: () -> Unit,
    onSend: (String) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var caption by remember { mutableStateOf("") }
    val sizeKb = (compressed.sizeBytes / 1024L).coerceAtLeast(1L)

    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = if (isDark) DawakDarkNavy else DawakWhite,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.chatAttachPhotoTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = dawakHeadingColor(isDark)
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = String.format(Locale.US, "%d KB", sizeKb),
                        style = MaterialTheme.typography.labelSmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DawakDeepestNavy.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    SubcomposeAsyncImage(
                        model = compressed.file,
                        contentDescription = strings.chatPhotoPreviewLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                DawakTextField(
                    value = caption,
                    onValueChange = { if (it.length <= ChatLimits.MAX_MESSAGE_LENGTH) caption = it },
                    placeholder = strings.chatAddCaptionHint,
                    singleLine = false,
                    minLines = 1,
                    maxLines = 3,
                    maxLength = ChatLimits.MAX_MESSAGE_LENGTH,
                    inputTestTag = "chat_photo_caption_input"
                )
            }
        },
        confirmButton = {
            RoyalGradientButton(
                onClick = { onSend(caption) },
                cornerRadius = 12.dp,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("chat_send_photo_button")
            ) {
                Text(
                    text = strings.chatSendPhotoAction,
                    color = DawakWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun ChatFullScreenImageDialog(
    imageTarget: String,
    strings: Strings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    val isPrescriptionTarget = imageTarget.startsWith("rx:")
    var loadedRxFile by remember(imageTarget) { mutableStateOf<File?>(null) }
    var isLoadingRxChunks by remember(imageTarget) { mutableStateOf(isPrescriptionTarget) }

    val rxFallbackBitmap = remember(imageTarget) {
        if (isPrescriptionTarget) {
            val parts = imageTarget.removePrefix("rx:").split("|", limit = 3)
            val thumbB64 = parts.getOrNull(2).orEmpty()
            if (thumbB64.isNotBlank()) {
                com.example.data.promotions.PromotionsRepository.decodeBase64ToBitmap(thumbB64)
            } else {
                null
            }
        } else {
            null
        }
    }

    LaunchedEffect(imageTarget) {
        if (isPrescriptionTarget) {
            isLoadingRxChunks = true
            val parts = imageTarget.removePrefix("rx:").split("|", limit = 3)
            val rxId = parts.getOrNull(0).orEmpty()
            val chunkCount = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val thumbB64 = parts.getOrNull(2).orEmpty()
            val app = context.applicationContext as? android.app.Application
            if (app != null && rxId.isNotBlank()) {
                val repo = com.example.data.prescriptions.PrescriptionsRepository(app)
                val res = repo.loadFullPrescriptionImageToCacheFile(
                    prescriptionId = rxId,
                    expectedChunkCount = chunkCount,
                    fallbackThumbnailBase64 = thumbB64
                )
                loadedRxFile = res.getOrNull()
            }
            isLoadingRxChunks = false
        }
    }

    val model: Any? = remember(imageTarget, loadedRxFile) {
        when {
            isPrescriptionTarget -> loadedRxFile
            imageTarget.startsWith("http://") || imageTarget.startsWith("https://") -> imageTarget
            else -> File(imageTarget)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.5f
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale <= 1.01f) {
                            Offset.Zero
                        } else {
                            Offset(
                                x = (offset.x + pan.x).coerceIn(-600f, 600f),
                                y = (offset.y + pan.y).coerceIn(-600f, 600f)
                            )
                        }
                    }
                }
        ) {
            when {
                model != null -> {
                    SubcomposeAsyncImage(
                        model = model,
                        contentDescription = strings.chatPhotoPreviewLabel,
                        contentScale = ContentScale.Fit,
                        loading = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = DawakWhite)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                }
                rxFallbackBitmap != null -> {
                    val imgBitmap = remember(rxFallbackBitmap) {
                        rxFallbackBitmap.asImageBitmap()
                    }
                    androidx.compose.foundation.Image(
                        bitmap = imgBitmap,
                        contentDescription = strings.chatPhotoPreviewLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                }
            }

            if (isLoadingRxChunks) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = DawakBrightBlue)
                }
            }

            Surface(
                shape = CircleShape,
                color = DawakDarkNavy.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_fullscreen_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.chatCloseImageViewerDesc,
                        tint = DawakWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatPermissionRationaleDialog(
    title: String,
    body: String,
    allowText: String,
    cancelText: String,
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                onClick = onAllow,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(allowText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(cancelText)
            }
        }
    )
}

@Composable
private fun ChatPermissionDeniedDialog(
    title: String,
    body: String,
    settingsText: String,
    cancelText: String,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(settingsText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(cancelText)
            }
        }
    )
}
