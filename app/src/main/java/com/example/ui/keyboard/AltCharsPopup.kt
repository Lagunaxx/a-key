package com.example.ui.keyboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyboardThemePalette
import kotlin.math.roundToInt

/**
 * In-layout state for the floating long-press alternate-character selector strip.
 * Rendered directly inside KeyboardRoot's Box (never via PopupWindow/Dialog) so it
 * cannot throw WindowManager$BadTokenException inside InputMethodService.
 */
data class AltCharsPopupState(
    val anchorRectInRoot: Rect,
    val displayItems: List<String>,
    val selectedIndex: Int,
    val isCanceled: Boolean,
    val popupLeftPx: Float,
    val popupTopPx: Float,
    val popupWidthPx: Float,
    val popupHeightPx: Float,
    val cellWidthPx: Float,
    val innerPadPx: Float,
    val arrowCenterXInPopupPx: Float
) {
    val selectedChar: String?
        get() = if (isCanceled) null else displayItems.getOrNull(selectedIndex)
}

fun buildAltCharsPopupState(
    anchorRectInRoot: Rect,
    rootSizePx: IntSize,
    density: Density,
    rawItems: List<String>
): AltCharsPopupState? {
    if (rawItems.isEmpty() || rootSizePx.width <= 0 || rootSizePx.height <= 0) return null

    val marginPx = with(density) { 4.dp.toPx() }
    val innerPadPx = with(density) { 4.dp.toPx() }
    val desiredCellPx = with(density) { 38.dp.toPx() }
    val minCellPx = with(density) { 28.dp.toPx() }
    val popupHeightPx = with(density) { 44.dp.toPx() }
    val gapAboveKeyPx = with(density) { 6.dp.toPx() }
    val minTopPx = with(density) { 2.dp.toPx() }

    val maxAvailableWidth = (rootSizePx.width - marginPx * 2f - innerPadPx * 2f).coerceAtLeast(minCellPx)
    val cellWidthPx = (maxAvailableWidth / rawItems.size).coerceIn(minCellPx, desiredCellPx)
    val popupWidthPx = (rawItems.size * cellWidthPx + innerPadPx * 2f)
        .coerceAtMost(rootSizePx.width - marginPx * 2f)

    // Place the strip expanding rightward from the key when room permits;
    // near the right edge, reverse order so index 0 stays closest to the finger.
    val anchorCenterX = anchorRectInRoot.center.x
    val candidateLeftX = anchorCenterX - innerPadPx - cellWidthPx * 0.5f
    val fitsRight = candidateLeftX + popupWidthPx <= rootSizePx.width - marginPx

    val displayItems: List<String>
    val defaultIndex: Int
    val rawLeftX: Float
    if (fitsRight) {
        displayItems = rawItems
        defaultIndex = 0
        rawLeftX = candidateLeftX
    } else {
        displayItems = rawItems.asReversed()
        defaultIndex = displayItems.lastIndex
        rawLeftX = anchorCenterX - (innerPadPx + defaultIndex * cellWidthPx + cellWidthPx * 0.5f)
    }

    val maxLeftX = (rootSizePx.width - marginPx - popupWidthPx).coerceAtLeast(marginPx)
    val popupLeftPx = rawLeftX.coerceIn(marginPx, maxLeftX)
    val popupTopPx = (anchorRectInRoot.top - popupHeightPx - gapAboveKeyPx).coerceAtLeast(minTopPx)
    val arrowCenterX = (anchorCenterX - popupLeftPx)
        .coerceIn(with(density) { 14.dp.toPx() }, popupWidthPx - with(density) { 14.dp.toPx() })

    return AltCharsPopupState(
        anchorRectInRoot = anchorRectInRoot,
        displayItems = displayItems,
        selectedIndex = defaultIndex,
        isCanceled = false,
        popupLeftPx = popupLeftPx,
        popupTopPx = popupTopPx,
        popupWidthPx = popupWidthPx,
        popupHeightPx = popupHeightPx,
        cellWidthPx = cellWidthPx,
        innerPadPx = innerPadPx,
        arrowCenterXInPopupPx = arrowCenterX
    )
}

fun updateAltCharsSelection(
    state: AltCharsPopupState,
    fingerInRoot: Offset,
    density: Density
): AltCharsPopupState {
    val cancelBelowPx = with(density) { 68.dp.toPx() }
    val cancelAbovePx = with(density) { 72.dp.toPx() }
    val isCanceled = fingerInRoot.y > state.anchorRectInRoot.bottom + cancelBelowPx ||
        fingerInRoot.y < state.popupTopPx - cancelAbovePx

    val relX = fingerInRoot.x - (state.popupLeftPx + state.innerPadPx)
    val nextIndex = (relX / state.cellWidthPx)
        .toInt()
        .coerceIn(0, state.displayItems.lastIndex)

    return state.copy(
        selectedIndex = nextIndex,
        isCanceled = isCanceled
    )
}

@Composable
fun AltCharsPopupOverlay(
    state: AltCharsPopupState,
    palette: KeyboardThemePalette,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val popupWidthDp = with(density) { state.popupWidthPx.toDp() }
    val popupHeightDp = with(density) { state.popupHeightPx.toDp() }
    val cellWidthDp = with(density) { state.cellWidthPx.toDp() }
    val innerPadDp = with(density) { state.innerPadPx.toDp() }
    val arrowCenterDp = with(density) { state.arrowCenterXInPopupPx.toDp() }
    val pillShape = RoundedCornerShape(12.dp)
    val itemShape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .offset { IntOffset(state.popupLeftPx.roundToInt(), state.popupTopPx.roundToInt()) }
            .alpha(if (state.isCanceled) 0.52f else 1f)
            .testTag("alt_chars_popup")
    ) {
        // Floating pill container with alternate characters
        Surface(
            shape = pillShape,
            color = palette.keyBg,
            shadowElevation = 10.dp,
            modifier = Modifier
                .width(popupWidthDp)
                .height(popupHeightDp)
                .border(1.dp, palette.borderColor, pillShape)
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = innerPadDp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.displayItems.forEachIndexed { idx, ch ->
                    val isSelected = !state.isCanceled && idx == state.selectedIndex
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 1f,
                        animationSpec = spring(stiffness = 700f, dampingRatio = 0.72f),
                        label = "alt_char_scale"
                    )
                    Box(
                        modifier = Modifier
                            .width(cellWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(itemShape)
                            .background(if (isSelected) palette.accent else palette.keyBg)
                            .testTag("alt_char_item_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ch,
                            color = if (isSelected) palette.accentText else palette.keyText,
                            fontSize = if (ch.length > 1) 15.5.sp else 20.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }

        // Small downward triangle pointing directly toward the held key
        val triangleWidth = 12.dp
        val triangleHeight = 6.dp
        Canvas(
            modifier = Modifier
                .offset(x = arrowCenterDp - triangleWidth / 2, y = popupHeightDp - 1.dp)
                .size(width = triangleWidth, height = triangleHeight)
        ) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path = path, color = palette.keyBg)
            val borderPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width, 0f)
            }
            drawPath(
                path = borderPath,
                color = palette.borderColor,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}
