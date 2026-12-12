package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AvatarSourceType
import com.example.data.local.UserEntity
import com.example.i18n.Strings
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentTurquoise
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import com.example.ui.theme.dawakSubheadingColor
import com.example.util.PhotoValidationError
import com.example.util.PhotoValidationResult
import com.example.util.ProfilePhotoStorage
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AvatarPickerSection(
    user: UserEntity,
    strings: Strings,
    onSaveCroppedPhoto: (
        source: Bitmap,
        offsetX: Float,
        offsetY: Float,
        zoom: Float,
        viewportSizePx: Float,
        onComplete: (Boolean) -> Unit
    ) -> Unit,
    onDeletePhoto: () -> Unit,
    onSaveAvatar: (String) -> Unit,
    onRestoreDefaultAvatar: () -> Unit,
    onUsePersonalPhoto: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var pendingAvatarId by remember(user.id, user.avatarId, user.activeAvatarType) {
        mutableStateOf(
            if (user.activeAvatarType == AvatarSourceType.AVATAR && user.avatarId.isNotBlank()) {
                user.avatarId
            } else {
                ""
            }
        )
    }
    var cropCandidateBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSavingPhoto by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val hasSavedPhoto = remember(user.profilePhotoPath) {
        user.profilePhotoPath.isNotBlank() && File(user.profilePhotoPath).exists()
    }
    val hasPendingAvatarPreview = pendingAvatarId.isNotBlank() &&
        !(user.activeAvatarType == AvatarSourceType.AVATAR && user.avatarId == pendingAvatarId)

    fun handlePickedUri(uri: Uri) {
        inlineError = null
        scope.launch {
            when (val res = ProfilePhotoStorage.loadAndValidatePhoto(context, uri)) {
                is PhotoValidationResult.Valid -> {
                    cropCandidateBitmap?.recycle()
                    cropCandidateBitmap = res.bitmap
                }
                is PhotoValidationResult.Invalid -> {
                    inlineError = when (res.reason) {
                        PhotoValidationError.UNSUPPORTED_FORMAT -> strings.photoErrUnsupportedFormat
                        PhotoValidationError.FILE_TOO_LARGE -> strings.photoErrTooLarge
                        PhotoValidationError.READ_FAILED -> strings.photoErrReadFailed
                    }
                }
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            handlePickedUri(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            handlePickedUri(uri)
        }
    }

    fun launchCameraFlow() {
        inlineError = null
        runCatching {
            val uri = ProfilePhotoStorage.createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }.onFailure {
            inlineError = strings.photoErrCameraUnavailable
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraFlow()
        } else {
            inlineError = strings.photoErrCameraDenied
        }
    }

    val activeSourceLabel = when {
        user.activeAvatarType == AvatarSourceType.PHOTO && hasSavedPhoto -> strings.activeSourcePhoto
        user.activeAvatarType == AvatarSourceType.AVATAR && DawakAvatarCatalog.findById(user.avatarId) != null ->
            strings.activeSourceAvatar
        else -> strings.activeSourceDefault
    }

    RoyalGlassCard(
        cornerRadius = 22.dp,
        isHighlighted = true,
        accentColor = AccentCyan,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("choose_avatar_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section Title + Live Circular Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DawakUserAvatar(
                    user = user,
                    size = 66.dp,
                    borderWidth = 2.5.dp,
                    ringAccentColor = if (hasPendingAvatarPreview) AccentGold else AccentCyan,
                    previewAvatarIdOverride = if (hasPendingAvatarPreview) pendingAvatarId else null,
                    contentDescription = strings.chooseAvatarSectionTitle,
                    testTagPrefix = "avatar_picker_preview"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.chooseAvatarSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = dawakHeadingColor(isDark)
                    )
                    Text(
                        text = strings.chooseAvatarSectionSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                    RoyalStatusBadge(
                        label = activeSourceLabel,
                        color = when {
                            user.activeAvatarType == AvatarSourceType.PHOTO && hasSavedPhoto -> StatusSuccess
                            user.activeAvatarType == AvatarSourceType.AVATAR -> AccentCyan
                            else -> DawakBrightBlue
                        }
                    )
                }
            }

            if (hasPendingAvatarPreview) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AccentGold.copy(alpha = if (isDark) 0.16f else 0.12f),
                    border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.pendingPreviewHint,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (!inlineError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusError.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("avatar_picker_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = StatusError,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = inlineError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusError,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            RoyalSectionDivider(accentColor = AccentCyan)

            // Option A: Personal Photo Controls
            Text(
                text = strings.personalPhotoTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = dawakSubheadingColor(isDark)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        inlineError = null
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("photo_upload_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        tint = if (isDark) AccentCyan else DawakPrimaryBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasSavedPhoto) strings.replacePhoto else strings.uploadFromGallery,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            launchCameraFlow()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AccentTurquoise.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("photo_capture_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = if (isDark) AccentTurquoise else Healthcare3DPalette.NursingBottom,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.takeCameraPhoto,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (hasSavedPhoto) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) DawakDarkNavy.copy(alpha = 0.55f) else DawakSkyBlue.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (user.activeAvatarType != AvatarSourceType.PHOTO) {
                            Text(
                                text = strings.savedPhotoPreservedNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = dawakSecondaryTextColor(isDark)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (user.activeAvatarType != AvatarSourceType.PHOTO) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pendingAvatarId = ""
                                        onUsePersonalPhoto()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("use_personal_photo_button")
                                ) {
                                    Icon(
                                        Icons.Filled.AccountCircle,
                                        contentDescription = null,
                                        tint = StatusSuccess,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = strings.usePersonalPhotoInstead,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) DawakWhite else DawakDarkNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDeletePhoto()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.55f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .then(
                                        if (user.activeAvatarType == AvatarSourceType.PHOTO) Modifier.fillMaxWidth()
                                        else Modifier
                                    )
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("delete_personal_photo_button")
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = StatusError,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = strings.deletePhoto,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            RoyalSectionDivider(accentColor = AccentCyan)

            // Option B: 12 Local Pharmacy Avatars Grid (4 columns x 3 rows)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DawakAvatarCatalog.all.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { spec ->
                            val isSelectedInUi = pendingAvatarId == spec.id
                            val isCurrentlySaved = user.activeAvatarType == AvatarSourceType.AVATAR && user.avatarId == spec.id
                            AvatarGridTile(
                                spec = spec,
                                label = spec.labelProvider(strings),
                                isSelected = isSelectedInUi,
                                isSavedActive = isCurrentlySaved,
                                isDark = isDark,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    inlineError = null
                                    pendingAvatarId = spec.id
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Explicit Save Avatar + Restore Default Avatar actions
            RoyalGradientButton(
                onClick = {
                    val chosen = pendingAvatarId.ifBlank { DawakAvatarCatalog.DEFAULT_AVATAR_ID }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSaveAvatar(chosen)
                },
                enabled = pendingAvatarId.isNotBlank(),
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_selected_avatar_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DawakWhite, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.saveAvatarAction,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DawakWhite
                )
            }

            TextButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    pendingAvatarId = ""
                    onRestoreDefaultAvatar()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("restore_default_avatar_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = null,
                    tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.restoreDefaultAvatar,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                )
            }
        }
    }

    cropCandidateBitmap?.let { bmp ->
        ProfilePhotoCropDialog(
            sourceBitmap = bmp,
            isSaving = isSavingPhoto,
            strings = strings,
            onConfirmCrop = { offsetX, offsetY, zoom, viewportPx ->
                isSavingPhoto = true
                onSaveCroppedPhoto(bmp, offsetX, offsetY, zoom, viewportPx) { ok ->
                    isSavingPhoto = false
                    if (ok) {
                        pendingAvatarId = ""
                        cropCandidateBitmap?.recycle()
                        cropCandidateBitmap = null
                    } else {
                        inlineError = strings.photoErrSaveFailed
                    }
                }
            },
            onDismiss = {
                if (!isSavingPhoto) {
                    cropCandidateBitmap?.recycle()
                    cropCandidateBitmap = null
                }
            }
        )
    }
}

@Composable
private fun AvatarGridTile(
    spec: PharmacyAvatarSpec,
    label: String,
    isSelected: Boolean,
    isSavedActive: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> AccentCyan
            isSavedActive -> StatusSuccess
            isDark -> DawakSkyBlue.copy(alpha = 0.18f)
            else -> DawakPrimaryBlue.copy(alpha = 0.16f)
        },
        animationSpec = tween(200),
        label = "avatarTileBorder"
    )
    val bgColor = when {
        isSelected -> AccentCyan.copy(alpha = if (isDark) 0.20f else 0.12f)
        isDark -> DawakDarkNavy.copy(alpha = 0.45f)
        else -> DawakWhite.copy(alpha = 0.85f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 76.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(
                width = if (isSelected || isSavedActive) 1.8.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag("avatar_option_${spec.id}")
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .drawBehind {
                    if (isSelected) {
                        drawCircle(
                            color = AccentCyan.copy(alpha = 0.40f),
                            radius = size.minDimension * 0.58f
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = spec.drawableRes),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) AccentCyan else Color.Transparent,
                        shape = CircleShape
                    )
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(AccentCyan)
                        .border(1.5.dp, DawakWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = DawakDarkNavy,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) {
                if (isDark) DawakWhite else DawakDarkNavy
            } else {
                dawakSecondaryTextColor(isDark)
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
