package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrandDisplayFontFamily
import com.example.ui.theme.QuickQrTheme

fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = 500f
        ),
        label = "tactile_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun QuickQrHeader(
    isQrActive: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = QuickQrTheme.palette

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickQrBrandMark(
                backgroundColor = palette.primaryActionFill,
                strokeColor = palette.primaryActionContent,
                accentColor = palette.emerald
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = BrandDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    letterSpacing = (-0.5).sp
                ),
                color = palette.primaryInk
            )
        }

        StatusPillBadge(isQrActive = isQrActive)
    }
}

@Composable
private fun QuickQrBrandMark(
    backgroundColor: Color,
    strokeColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val bracketLen = w * 0.28f
            val strokePx = 2.1.dp.toPx()

            val bracketStroke = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            // Top-left bracket
            val tlPath = Path().apply {
                moveTo(0f, bracketLen)
                lineTo(0f, 0f)
                lineTo(bracketLen, 0f)
            }
            drawPath(tlPath, color = strokeColor, style = bracketStroke)

            // Top-right bracket
            val trPath = Path().apply {
                moveTo(w - bracketLen, 0f)
                lineTo(w, 0f)
                lineTo(w, bracketLen)
            }
            drawPath(trPath, color = strokeColor, style = bracketStroke)

            // Bottom-left bracket
            val blPath = Path().apply {
                moveTo(0f, h - bracketLen)
                lineTo(0f, h)
                lineTo(bracketLen, h)
            }
            drawPath(blPath, color = strokeColor, style = bracketStroke)

            // Bottom-right bracket
            val brPath = Path().apply {
                moveTo(w - bracketLen, h)
                lineTo(w, h)
                lineTo(w, h - bracketLen)
            }
            drawPath(brPath, color = strokeColor, style = bracketStroke)

            // Inner 2x2 minimalist QR finder blocks
            val cell = w * 0.22f
            val gap = w * 0.12f
            val start = (w - (cell * 2 + gap)) / 2f
            val corner = CornerRadius(1.8.dp.toPx(), 1.8.dp.toPx())

            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(start, start),
                size = Size(cell, cell),
                cornerRadius = corner
            )
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(start + cell + gap, start),
                size = Size(cell, cell),
                cornerRadius = corner
            )
            drawRoundRect(
                color = strokeColor,
                topLeft = Offset(start, start + cell + gap),
                size = Size(cell, cell),
                cornerRadius = corner
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(start + cell + gap, start + cell + gap),
                size = Size(cell, cell),
                cornerRadius = corner
            )
        }
    }
}

@Composable
private fun StatusPillBadge(
    isQrActive: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = QuickQrTheme.palette
    val dotColor by animateColorAsState(
        targetValue = if (isQrActive) palette.emerald else palette.secondaryInk.copy(alpha = 0.45f),
        animationSpec = spring(stiffness = 450f),
        label = "status_dot"
    )
    val textColor by animateColorAsState(
        targetValue = if (isQrActive) palette.primaryInk else palette.secondaryInk,
        animationSpec = spring(stiffness = 450f),
        label = "status_text"
    )

    Surface(
        modifier = modifier.testTag("status_pill_badge"),
        shape = CircleShape,
        color = palette.card,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = stringResource(
                    if (isQrActive) R.string.status_qr_active else R.string.status_ready
                ),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = textColor
            )
        }
    }
}

data class SegmentedOption<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
    val testTag: String
)

@Composable
fun <T> AnimatedSlidingSegmentedControl(
    options: List<SegmentedOption<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = QuickQrTheme.palette
    val haptic = LocalHapticFeedback.current
    val selectedIndex = options.indexOfFirst { it.value == selectedValue }.coerceAtLeast(0)
    val hasSubtitle = options.any { it.subtitle != null }
    val trackHeight = if (hasSubtitle) 54.dp else 48.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.inputFill)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 480f
            ),
            label = "segmented_thumb_offset"
        )

        // Sliding elevated thumb
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.segmentedThumb)
                .border(
                    width = 1.dp,
                    color = palette.segmentedThumbBorder,
                    shape = RoundedCornerShape(10.dp)
                )
        )

        // Interactive segment labels
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { option ->
                val isSelected = option.value == selectedValue
                val interactionSource = remember { MutableInteractionSource() }
                val titleColor by animateColorAsState(
                    targetValue = if (isSelected) palette.primaryInk else palette.secondaryInk,
                    animationSpec = spring(stiffness = 450f),
                    label = "segment_title_color"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .tactilePressScale(interactionSource = interactionSource, pressedScale = 0.96f)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.RadioButton,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(option.value)
                                }
                            }
                        )
                        .testTag(option.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = option.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (option.subtitle != null) {
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp
                                ),
                                color = if (isSelected) {
                                    palette.secondaryInk
                                } else {
                                    palette.secondaryInk.copy(alpha = 0.78f)
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
