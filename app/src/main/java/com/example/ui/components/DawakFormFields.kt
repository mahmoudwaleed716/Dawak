package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

private val DarkFieldFill = Color(0xFF0F3A66)
private val DarkFieldFillDisabled = Color(0xFF0A2B4D)
private val DarkFieldBorder = Color(0xFF3C86C8)

private val LightFieldFill = DawakWhite
private val LightFieldFillDisabled = Color(0xFFF1F5F9)
private val LightFieldBorder = Color(0xFF8FBCE6)

@Composable
fun DawakFieldLabel(
    label: String,
    isRequired: Boolean = false,
    optionalText: String? = null,
    isFocused: Boolean = false,
    hasError: Boolean = false,
    enabled: Boolean = true
) {
    if (label.isBlank()) return
    val isDark = LocalIsDarkTheme.current
    val baseColor = when {
        !enabled -> (if (isDark) DawakSkyBlue else Color(0xFF3F6486)).copy(alpha = 0.55f)
        hasError -> StatusError
        isFocused -> DawakBrightBlue
        isDark -> DawakWhite
        else -> DawakDarkNavy
    }
    val animatedColor by animateColorAsState(
        targetValue = baseColor,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "dawakFieldLabelColor"
    )
    val optionalColor = (if (isDark) DawakSkyBlue else Color(0xFF3F6486)).copy(alpha = if (enabled) 0.78f else 0.45f)

    Text(
        text = buildAnnotatedString {
            append(label)
            if (isRequired) {
                withStyle(SpanStyle(color = StatusError, fontWeight = FontWeight.Bold)) {
                    append(" *")
                }
            } else if (!optionalText.isNullOrBlank()) {
                withStyle(
                    SpanStyle(
                        color = optionalColor,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp
                    )
                ) {
                    append(" ($optionalText)")
                }
            }
        },
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.SemiBold,
        color = animatedColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

/**
 * Unified Dawak input field used across every form, search bar, dialog, and editor in the app.
 */
@Composable
fun DawakTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null,
    label: String = "",
    placeholder: String = "",
    isRequired: Boolean = false,
    optionalLabel: String? = null,
    leadingIcon: ImageVector? = null,
    leadingIconContentDescription: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    errorMessage: String? = null,
    isValid: Boolean = false,
    showValidCheck: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    maxLength: Int? = null,
    enforceLtr: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onFocusLost: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    var isFocused by remember { mutableStateOf(false) }
    var hadFocus by remember { mutableStateOf(false) }

    val hasError = !errorMessage.isNullOrBlank()
    val shape = RoundedCornerShape(14.dp)
    val ringShape = RoundedCornerShape(17.dp)

    val containerBg by animateColorAsState(
        targetValue = when {
            !enabled && isDark -> DarkFieldFillDisabled.copy(alpha = 0.72f)
            !enabled && !isDark -> LightFieldFillDisabled.copy(alpha = 0.88f)
            isDark -> DarkFieldFill
            else -> LightFieldFill
        },
        animationSpec = tween(150),
        label = "dawakFieldBg"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> (if (isDark) DarkFieldBorder else LightFieldBorder).copy(alpha = 0.35f)
            hasError -> StatusError
            isFocused -> DawakBrightBlue
            isDark -> DarkFieldBorder
            else -> LightFieldBorder
        },
        animationSpec = tween(150),
        label = "dawakFieldBorder"
    )

    val ringColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            isFocused && hasError -> StatusError.copy(alpha = 0.25f)
            isFocused -> DawakBrightBlue.copy(alpha = 0.26f)
            else -> Color.Transparent
        },
        animationSpec = tween(150),
        label = "dawakFieldRing"
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> (if (isDark) DawakSkyBlue else DawakPrimaryBlue).copy(alpha = 0.45f)
            hasError -> StatusError
            isFocused -> DawakBrightBlue
            isDark -> Color(0xFF8FBCE6)
            else -> DawakPrimaryBlue
        },
        animationSpec = tween(150),
        label = "dawakFieldIconTint"
    )

    val textColor = when {
        !enabled -> (if (isDark) DawakWhite else DawakDarkNavy).copy(alpha = 0.55f)
        isDark -> DawakWhite
        else -> DawakDarkNavy
    }

    val placeholderColor = if (isDark) {
        Color(0xFF93C5FD).copy(alpha = 0.56f)
    } else {
        Color(0xFF3F6486).copy(alpha = 0.62f)
    }

    val fieldMinHeight = if (singleLine) 52.dp else (minLines * 22 + 28).dp

    Column(modifier = modifier) {
        if (label.isNotBlank()) {
            DawakFieldLabel(
                label = label,
                isRequired = isRequired,
                optionalText = optionalLabel,
                isFocused = isFocused,
                hasError = hasError,
                enabled = enabled
            )
        }

        // Outer 3dp focus glow ring (solid subtle alpha, no blur)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 3.dp, color = ringColor, shape = ringShape)
                .padding(3.dp)
        ) {
            val containerModifier = Modifier
                .fillMaxWidth()
                .heightIn(min = fieldMinHeight)
                .clip(shape)
                .background(containerBg, shape)
                .border(
                    width = if (isFocused || hasError) 1.75.dp else 1.5.dp,
                    color = borderColor,
                    shape = shape
                )
                .padding(
                    start = if (leadingIcon != null) 12.dp else 14.dp,
                    end = if (trailingContent != null || (showValidCheck && isValid && !hasError)) 8.dp else 14.dp,
                    top = if (singleLine) 10.dp else 12.dp,
                    bottom = if (singleLine) 10.dp else 12.dp
                )

            Row(
                modifier = containerModifier,
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = leadingIconContentDescription,
                        tint = iconTint,
                        modifier = Modifier
                            .padding(top = if (singleLine) 0.dp else 2.dp)
                            .size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }

                val textFieldModifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focusState ->
                        val nowFocused = focusState.isFocused
                        if (nowFocused) {
                            hadFocus = true
                        } else if (hadFocus && isFocused) {
                            onFocusLost?.invoke()
                        }
                        isFocused = nowFocused
                    }
                    .let { base ->
                        if (!inputTestTag.isNullOrBlank()) base.testTag(inputTestTag) else base
                    }

                val textStyle = LocalTextStyle.current.copy(
                    color = textColor,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Normal
                )

                val fieldBody: @Composable () -> Unit = {
                    BasicTextField(
                        value = value,
                        onValueChange = { next ->
                            val capped = if (maxLength != null && next.length > maxLength) {
                                next.take(maxLength)
                            } else {
                                next
                            }
                            onValueChange(capped)
                        },
                        enabled = enabled,
                        readOnly = readOnly,
                        singleLine = singleLine,
                        minLines = if (singleLine) 1 else minLines,
                        maxLines = if (singleLine) 1 else maxLines,
                        textStyle = textStyle,
                        cursorBrush = SolidColor(if (hasError) StatusError else DawakBrightBlue),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        visualTransformation = visualTransformation,
                        modifier = textFieldModifier,
                        decorationBox = { innerTextField ->
                            Box(
                                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                            ) {
                                if (value.isEmpty() && placeholder.isNotBlank()) {
                                    Text(
                                        text = placeholder,
                                        color = placeholderColor,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        maxLines = if (singleLine) 1 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (enforceLtr) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            fieldBody()
                        }
                    } else {
                        fieldBody()
                    }
                }

                if (showValidCheck && isValid && !hasError && enabled) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = StatusSuccess,
                        modifier = Modifier
                            .padding(top = if (singleLine) 0.dp else 2.dp)
                            .size(18.dp)
                    )
                }

                if (trailingContent != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    trailingContent()
                }
            }
        }

        if (hasError || maxLength != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = hasError,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(120))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = StatusError,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                color = StatusError,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (maxLength != null) {
                    val atLimit = value.length >= maxLength
                    Text(
                        text = "${value.length}/$maxLength",
                        fontSize = 11.sp,
                        fontWeight = if (atLimit) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            atLimit -> StatusError
                            isDark -> DawakSkyBlue.copy(alpha = 0.72f)
                            else -> Color(0xFF3F6486)
                        }
                    )
                }
            }
        }
    }
}

/**
 * Tappable selector box (Date, Time, Dropdown) styled cleanly alongside DawakTextField
 * with a clear bold value and trailing chevron so it reads as tappable.
 */
@Composable
fun DawakSelectorField(
    label: String,
    value: String,
    leadingIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonTestTag: String? = null,
    isRequired: Boolean = false,
    optionalLabel: String? = null,
    errorMessage: String? = null,
    enforceLtrValue: Boolean = false,
    enabled: Boolean = true
) {
    val isDark = LocalIsDarkTheme.current
    val hasError = !errorMessage.isNullOrBlank()
    val shape = RoundedCornerShape(14.dp)
    val bgColor = if (isDark) DarkFieldFill else LightFieldFill
    val borderColor = when {
        !enabled -> (if (isDark) DarkFieldBorder else LightFieldBorder).copy(alpha = 0.35f)
        hasError -> StatusError
        isDark -> DarkFieldBorder
        else -> LightFieldBorder
    }

    Column(modifier = modifier) {
        if (label.isNotBlank()) {
            DawakFieldLabel(
                label = label,
                isRequired = isRequired,
                optionalText = optionalLabel,
                isFocused = false,
                hasError = hasError,
                enabled = enabled
            )
        }

        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            color = bgColor,
            border = BorderStroke(1.5.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .let { if (!buttonTestTag.isNullOrBlank()) it.testTag(buttonTestTag) else it }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (hasError) StatusError else if (isDark) Color(0xFF8FBCE6) else DawakPrimaryBlue,
                    modifier = Modifier.size(19.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    val valueText = @Composable {
                        Text(
                            text = value,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) DawakWhite else DawakDarkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (enforceLtrValue) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            valueText()
                        }
                    } else {
                        valueText()
                    }
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (isDark) DawakSkyBlue.copy(alpha = 0.85f) else DawakPrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        AnimatedVisibility(visible = hasError, enter = fadeIn(tween(150)), exit = fadeOut(tween(120))) {
            Row(
                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = StatusError,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = errorMessage.orEmpty(),
                    color = StatusError,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Dashed action button for "+ Add alternative date" etc.
 */
@Composable
fun DawakDashedActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.Add
) {
    val isDark = LocalIsDarkTheme.current
    val dashColor = if (isDark) DarkFieldBorder else DawakBrightBlue
    val bgTint = if (isDark) Color(0xFF0F3A66).copy(alpha = 0.45f) else DawakSkyBlue.copy(alpha = 0.45f)
    val contentColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgTint, RoundedCornerShape(14.dp))
            .drawBehind {
                val stroke = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = stroke
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}
