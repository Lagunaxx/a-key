package com.example.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyStyle
import com.example.data.KeyboardThemePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun KeyCap(
    label: String,
    palette: KeyboardThemePalette,
    keyStyle: KeyStyle,
    cornerRadiusDp: Float,
    modifier: Modifier = Modifier,
    hint: String = "",
    hintSecondary: String = "",
    isModifier: Boolean = false,
    isAccent: Boolean = false,
    isStickyActive: Boolean = false,
    ledActive: Boolean? = null,
    fontSize: TextUnit = 16.5.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    autoRepeat: Boolean = false,
    accessibilityLabel: String = label,
    tag: String? = null,
    altChars: List<String> = emptyList(),
    showAltDot: Boolean = false,
    onPressPreview: ((String?) -> Unit)? = null,
    onDoubleTap: (() -> Unit)? = null,
    onAltPopupStart: ((List<String>, LayoutCoordinates?, Offset) -> Boolean)? = null,
    onAltPopupMove: ((LayoutCoordinates?, Offset) -> Unit)? = null,
    onAltPopupCommit: ((LayoutCoordinates?, Offset) -> Unit)? = null,
    onAltPopupCancel: (() -> Unit)? = null,
    onClick: () -> Unit,
    customContent: (@Composable (Color) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val currentPreview by rememberUpdatedState(onPressPreview)
    val currentOnAltStart by rememberUpdatedState(onAltPopupStart)
    val currentOnAltMove by rememberUpdatedState(onAltPopupMove)
    val currentOnAltCommit by rememberUpdatedState(onAltPopupCommit)
    val currentOnAltCancel by rememberUpdatedState(onAltPopupCancel)
    var isPressed by remember { mutableStateOf(false) }
    var lastTapTime by remember { mutableStateOf(0L) }
    var keyCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val corner = RoundedCornerShape(cornerRadiusDp.dp)
    val bgColor = when {
        isPressed -> palette.activeBg
        isAccent -> palette.accent
        isStickyActive -> palette.accent.copy(alpha = 0.88f)
        isModifier -> palette.modifierBg
        else -> palette.keyBg
    }
    val contentColor = when {
        isAccent || isStickyActive -> palette.accentText
        isModifier -> palette.modifierText
        else -> palette.keyText
    }
    val showShadowLip = keyStyle == KeyStyle.RAISED && !isPressed
    val borderStrokeWidth: Dp = when (keyStyle) {
        KeyStyle.OUTLINE -> 1.1.dp
        KeyStyle.RAISED -> 0.5.dp
        KeyStyle.FLAT -> 0.dp
    }
    val borderColor = when {
        isAccent || isStickyActive -> palette.accent
        keyStyle == KeyStyle.OUTLINE -> palette.borderColor
        else -> palette.borderColor.copy(alpha = 0.5f)
    }

    val radiusPxValue = cornerRadiusDp

    Box(
        modifier = modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .semantics {
                role = Role.Button
                contentDescription = accessibilityLabel.ifBlank { label }
            }
            .drawBehind {
                if (showShadowLip) {
                    val lip = 2.dp.toPx()
                    drawRoundRect(
                        color = palette.shadowColor.copy(alpha = 0.55f),
                        topLeft = Offset(0f, lip),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(radiusPxValue.dp.toPx())
                    )
                }
            }
            .clip(corner)
            .background(if (keyStyle == KeyStyle.OUTLINE && !isAccent && !isStickyActive && !isPressed) Color.Transparent else bgColor)
            .then(
                if (borderStrokeWidth > 0.dp) Modifier.border(borderStrokeWidth, borderColor, corner)
                else Modifier
            )
            .onGloballyPositioned { keyCoords = it }
            .pointerInput(autoRepeat, label, altChars) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    currentPreview?.invoke(label)

                    if (autoRepeat) {
                        val repeatJob = scope.launch {
                            currentOnClick()
                            delay(400L)
                            while (true) {
                                currentOnClick()
                                delay(55L)
                            }
                        }
                        try {
                            waitForUpOrCancellation()
                        } finally {
                            repeatJob.cancel()
                            isPressed = false
                            currentPreview?.invoke(null)
                        }
                    } else if (altChars.isNotEmpty() && currentOnAltStart != null) {
                        var releasedEarly = false
                        var upChangeBeforeTimeout: androidx.compose.ui.input.pointer.PointerInputChange? = null
                        var lastPos = down.position

                        try {
                            withTimeoutOrNull(320L) {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null) {
                                        releasedEarly = true
                                        upChangeBeforeTimeout = null
                                        break
                                    }
                                    lastPos = change.position
                                    if (!change.pressed) {
                                        releasedEarly = true
                                        upChangeBeforeTimeout = change
                                        break
                                    }
                                }
                            }
                        } catch (ce: kotlinx.coroutines.CancellationException) {
                            isPressed = false
                            currentPreview?.invoke(null)
                            throw ce
                        }

                        if (releasedEarly) {
                            isPressed = false
                            currentPreview?.invoke(null)
                            if (upChangeBeforeTimeout != null && !upChangeBeforeTimeout!!.isConsumed) {
                                val now = System.currentTimeMillis()
                                if (currentOnDoubleTap != null && now - lastTapTime < 320L) {
                                    lastTapTime = 0L
                                    currentOnDoubleTap?.invoke()
                                } else {
                                    lastTapTime = now
                                    currentOnClick()
                                }
                            }
                        } else {
                            // Long press threshold reached: show alternate-character strip and track slide.
                            currentPreview?.invoke(null)
                            val started = currentOnAltStart?.invoke(altChars, keyCoords, lastPos) == true
                            if (!started) {
                                val up = try {
                                    waitForUpOrCancellation()
                                } finally {
                                    isPressed = false
                                }
                                if (up != null) currentOnClick()
                            } else {
                                var committed = false
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null) {
                                            break
                                        }
                                        change.consume()
                                        if (!change.pressed) {
                                            committed = true
                                            currentOnAltCommit?.invoke(keyCoords, change.position)
                                            break
                                        } else {
                                            currentOnAltMove?.invoke(keyCoords, change.position)
                                        }
                                    }
                                } finally {
                                    if (!committed) {
                                        currentOnAltCancel?.invoke()
                                    }
                                    isPressed = false
                                    currentPreview?.invoke(null)
                                }
                            }
                        }
                    } else {
                        val up = try {
                            waitForUpOrCancellation()
                        } finally {
                            isPressed = false
                            currentPreview?.invoke(null)
                        }

                        if (up != null) {
                            val now = System.currentTimeMillis()
                            if (currentOnDoubleTap != null && now - lastTapTime < 320L) {
                                lastTapTime = 0L
                                currentOnDoubleTap?.invoke()
                            } else {
                                lastTapTime = now
                                currentOnClick()
                            }
                        }
                    }
                }
            }
            .padding(horizontal = 2.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        if (hint.isNotEmpty() || hintSecondary.isNotEmpty()) {
            Text(
                text = hint.ifEmpty { hintSecondary },
                color = if (isAccent || isStickyActive) palette.accentText.copy(alpha = 0.8f) else palette.hintText,
                fontSize = 9.5.sp,
                lineHeight = 10.sp,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 2.dp)
            )
        } else if (showAltDot && ledActive == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(
                        if (isAccent || isStickyActive) palette.accentText.copy(alpha = 0.55f)
                        else palette.hintText.copy(alpha = 0.55f)
                    )
            )
        }
        if (ledActive != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (ledActive) palette.activeLed else palette.hintText.copy(alpha = 0.35f))
            )
        }
        if (customContent != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                customContent(contentColor)
            }
        } else {
            Text(
                text = label,
                color = contentColor,
                fontSize = fontSize,
                fontWeight = fontWeight,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}
