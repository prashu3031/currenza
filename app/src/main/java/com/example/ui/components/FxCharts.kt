package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.ChartPoint
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyPair
import com.example.domain.DailyMomentumPoint
import com.example.domain.MovingAveragePoint
import com.example.domain.RangePositionStats
import com.example.ui.theme.ChartRenderStyle
import com.example.ui.theme.LocalFxColors
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.LocalThemeTokens
import androidx.compose.ui.text.font.FontFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun InteractiveRateLineChart(
    points: List<ChartPoint>,
    isPositiveTrend: Boolean,
    showLivePulse: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    pairLabel: String = "FX pair",
    pair: CurrencyPair = CurrencyPair.DEFAULT,
    locale: Locale = Locale.US,
    precisionOverride: Int? = null,
) {
    val fxColors = LocalFxColors.current
    val glass = LocalLiquidGlass.current
    val tokens = LocalThemeTokens.current
    val onSurfaceVariant = tokens.textSecondary
    val accentColor = if (isPositiveTrend) tokens.chartLine else tokens.negative
    val glowCoreColor = if (tokens.chartGlowEnabled) {
        if (isPositiveTrend) Color(0xFFD6FFF6) else Color(0xFFFFD6DA)
    } else {
        accentColor
    }
    val haptic = LocalHapticFeedback.current

    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(points.size, points.firstOrNull()?.detailLabel, points.lastOrNull()?.rate) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_droplet")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "droplet_radius",
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.50f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "droplet_alpha",
    )

    if (points.size < 2) {
        Box(
            modifier = modifier.height(216.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Gathering live and historical data points...",
                style = MaterialTheme.typography.bodyMedium,
                color = onSurfaceVariant,
            )
        }
        return
    }

    val minRate = remember(points) { points.minOf { it.rate } }
    val maxRate = remember(points) { points.maxOf { it.rate } }
    val avgRate = remember(points) { points.map { it.rate }.average() }
    val span = maxOf(maxRate - minRate, avgRate * 0.0025, 0.0001)
    val paddedMin = minRate - span * 0.14
    val paddedMax = maxRate + span * 0.14
    val paddedSpan = paddedMax - paddedMin

    var lastHapticIdx by remember { mutableIntStateOf(-1) }

    val axisLabelColor = tokens.chartAxisLabel
    val baseRate = points.first().rate

    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
                .semantics {
                    contentDescription = "Interactive $pairLabel exchange rate line chart"
                }
                .pointerInput(points) {
                    detectTapGestures(
                        onPress = { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.lastIndex)
                            onSelectIndex(idx)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            tryAwaitRelease()
                            onSelectIndex(null)
                        }
                    )
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.lastIndex)
                            lastHapticIdx = idx
                            onSelectIndex(idx)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onHorizontalDrag = { change, _ ->
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.lastIndex)
                            if (idx != lastHapticIdx) {
                                lastHapticIdx = idx
                                onSelectIndex(idx)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            lastHapticIdx = -1
                            onSelectIndex(null)
                        },
                        onDragCancel = {
                            lastHapticIdx = -1
                            onSelectIndex(null)
                        },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 16.dp.toPx()
                val bottomPad = 18.dp.toPx()
                val leftPad = 6.dp.toPx()
                val rightPad = 14.dp.toPx()
                val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                fun xFor(index: Int): Float =
                    leftPad + (index.toFloat() / (points.size - 1)) * chartWidth

                fun yFor(rate: Double): Float {
                    val normalized = ((rate - paddedMin) / paddedSpan).toFloat().coerceIn(0f, 1f)
                    return topPad + chartHeight * (1f - normalized)
                }

                val chartStyle = tokens.chartRenderStyle
                val isTechnical = chartStyle == ChartRenderStyle.TECHNICAL_GRID
                val isClean = chartStyle == ChartRenderStyle.CLEAN_LINE
                val isOled = chartStyle == ChartRenderStyle.OLED_NEON
                val isAurora = chartStyle == ChartRenderStyle.AURORA_GRADIENT_CURVE
                val isMaterial = chartStyle == ChartRenderStyle.MATERIAL_CURVE

                // Gridlines adapted per design system
                val gridLevels = if (isTechnical) 4 else 3
                val dashEffect = if (isTechnical || isClean) null else PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
                for (i in 0..gridLevels) {
                    val y = topPad + (chartHeight / gridLevels) * i
                    drawLine(
                        color = tokens.chartGrid,
                        start = Offset(leftPad, y),
                        end = Offset(size.width - rightPad, y),
                        strokeWidth = if (isTechnical) 0.9.dp.toPx() else 1.dp.toPx(),
                        pathEffect = dashEffect,
                    )
                }
                if (isTechnical) {
                    // Technical vertical gridlines & crisp plot frame for Pro Finance terminal
                    val vCols = 4
                    for (j in 0..vCols) {
                        val x = leftPad + (chartWidth / vCols) * j
                        drawLine(
                            color = tokens.chartGrid.copy(alpha = 0.85f),
                            start = Offset(x, topPad),
                            end = Offset(x, topPad + chartHeight),
                            strokeWidth = 0.8.dp.toPx(),
                        )
                    }
                    drawRect(
                        color = tokens.borderSubtle,
                        topLeft = Offset(leftPad, topPad),
                        size = androidx.compose.ui.geometry.Size(chartWidth, chartHeight),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                // Average dashed baseline
                val avgY = yFor(avgRate)
                drawLine(
                    color = tokens.chartAverageLine,
                    start = Offset(leftPad, avgY),
                    end = Offset(size.width - rightPad, avgY),
                    strokeWidth = if (isClean) 0.9.dp.toPx() else 1.15.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )

                // Build curve: sharp linear segments for technical terminal, smooth cubic otherwise
                val linePath = Path()
                val coords = points.mapIndexed { idx, pt -> Offset(xFor(idx), yFor(pt.rate)) }
                linePath.moveTo(coords.first().x, coords.first().y)
                if (isTechnical) {
                    for (i in 1 until coords.size) {
                        linePath.lineTo(coords[i].x, coords[i].y)
                    }
                } else {
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val ctrlX = (prev.x + curr.x) / 2f
                        linePath.cubicTo(ctrlX, prev.y, ctrlX, curr.y, curr.x, curr.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, topPad + chartHeight)
                    lineTo(coords.first().x, topPad + chartHeight)
                    close()
                }

                val revealWidth = leftPad + chartWidth * revealProgress.value + rightPad
                clipRect(right = revealWidth) {
                    // Area fill tuned per theme
                    val fillTopAlpha = when (chartStyle) {
                        ChartRenderStyle.GLOW_SMOOTH -> 0.34f
                        ChartRenderStyle.AURORA_GRADIENT_CURVE -> 0.28f
                        ChartRenderStyle.MATERIAL_CURVE -> 0.22f
                        ChartRenderStyle.SOFT_DARK_CURVE -> 0.18f
                        ChartRenderStyle.TECHNICAL_GRID -> 0.12f
                        ChartRenderStyle.CLEAN_LINE -> 0.06f
                        ChartRenderStyle.OLED_NEON -> 0.05f
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = fillTopAlpha),
                                accentColor.copy(alpha = fillTopAlpha * 0.35f),
                                Color.Transparent,
                            ),
                            startY = topPad,
                            endY = topPad + chartHeight,
                        ),
                    )

                    if (tokens.chartGlowEnabled) {
                        // Outer soft neon aura (Liquid Glass only)
                        drawPath(
                            path = linePath,
                            color = accentColor.copy(alpha = 0.22f),
                            style = Stroke(
                                width = 10.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                        // Mid luminous bloom
                        drawPath(
                            path = linePath,
                            color = accentColor.copy(alpha = 0.50f),
                            style = Stroke(
                                width = 5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                    // Core stroke adapted per design system
                    val strokeWidth = when {
                        isMaterial -> 3.1.dp.toPx()
                        isClean -> 1.85.dp.toPx()
                        isTechnical -> 1.9.dp.toPx()
                        isOled -> 2.1.dp.toPx()
                        else -> 2.5.dp.toPx()
                    }
                    val strokeBrush = if (isAurora) {
                        Brush.horizontalGradient(
                            colors = listOf(tokens.gradientPrimary, tokens.gradientSecondary, tokens.gradientTertiary)
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(accentColor, glowCoreColor, accentColor)
                        )
                    }
                    drawPath(
                        path = linePath,
                        brush = strokeBrush,
                        style = Stroke(
                            width = strokeWidth,
                            cap = if (isTechnical) StrokeCap.Square else StrokeCap.Round,
                            join = if (isTechnical) StrokeJoin.Miter else StrokeJoin.Round,
                        ),
                    )
                }

                // Live endpoint indicator
                if (showLivePulse && revealProgress.value > 0.95f && selectedIndex == null) {
                    val lastPt = coords.last()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = pulseAlpha * if (tokens.chartGlowEnabled) 1f else 0.7f),
                                Color.Transparent,
                            ),
                            center = lastPt,
                            radius = 12.dp.toPx() * pulseRadius,
                        ),
                        radius = 12.dp.toPx() * pulseRadius,
                        center = lastPt,
                    )
                    if (tokens.chartGlowEnabled) {
                        drawLiquidGlassDroplet(
                            center = lastPt,
                            accentColor = accentColor,
                            highlightColor = glowCoreColor,
                        )
                    } else {
                        drawCircle(color = tokens.cardSurface, radius = 5.8.dp.toPx(), center = lastPt)
                        drawCircle(color = accentColor, radius = 4.2.dp.toPx(), center = lastPt)
                    }
                }

                // Interactive luminous crosshair scrubber
                if (selectedIndex != null && selectedIndex in coords.indices) {
                    val target = coords[selectedIndex]
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                accentColor.copy(alpha = 0.78f),
                                Color.Transparent,
                            )
                        ),
                        start = Offset(target.x, topPad),
                        end = Offset(target.x, topPad + chartHeight),
                        strokeWidth = 1.6.dp.toPx(),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.35f), Color.Transparent),
                            center = target,
                            radius = 15.dp.toPx(),
                        ),
                        radius = 15.dp.toPx(),
                        center = target,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 6.dp.toPx(),
                        center = target,
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 3.8.dp.toPx(),
                        center = target,
                    )
                }
            }
            // High-contrast floating tooltip callout when inspecting a point
            if (selectedIndex != null && selectedIndex in points.indices) {
                val pt = points[selectedIndex]
                val pctFromStart = if (baseRate > 0.0) ((pt.rate - baseRate) / baseRate) * 100.0 else 0.0
                val deltaColor = if (tokens.isDark) {
                    if (pctFromStart >= 0.0) tokens.positive else tokens.negative
                } else {
                    if (pctFromStart >= 0.0) Color(0xFF6EE7B7) else Color(0xFFFDA4AF)
                }
                val tooltipPrimary = if (tokens.isDark) tokens.textPrimary else Color(0xFFF8FAFC)
                val tooltipSecondary = if (tokens.isDark) tokens.textSecondary else Color(0xFFCBD5E1)
                val density = androidx.compose.ui.platform.LocalDensity.current
                val totalPx = with(density) { maxWidth.toPx() }
                val estTooltipPx = with(density) { 176.dp.toPx() }
                val rawX = (selectedIndex.toFloat() / (points.size - 1).coerceAtLeast(1)) * totalPx
                val clampedX = (rawX - estTooltipPx / 2f).coerceIn(4f, (totalPx - estTooltipPx - 4f).coerceAtLeast(4f))

                val tooltipCorner = when (tokens.chartRenderStyle) {
                    ChartRenderStyle.TECHNICAL_GRID -> 4.dp
                    ChartRenderStyle.CLEAN_LINE -> 6.dp
                    ChartRenderStyle.MATERIAL_CURVE -> 18.dp
                    else -> 14.dp
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset { IntOffset(clampedX.roundToInt(), 2) }
                        .widthIn(min = 128.dp, max = 188.dp)
                        .clip(RoundedCornerShape(tooltipCorner))
                        .background(tokens.chartTooltipBg)
                        .border(1.dp, tokens.accent.copy(alpha = 0.65f), RoundedCornerShape(tooltipCorner))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = pt.detailLabel.ifBlank { pt.label },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.rateFontFamily),
                        color = tooltipSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = CurrencyCatalog.formatRate(pt.rate, pair, precisionOverride, locale),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = tokens.rateFontFamily,
                            ),
                            color = tooltipPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = CurrencyCatalog.formatSignedPercent(pctFromStart),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = tokens.rateFontFamily,
                            ),
                            color = deltaColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val axisStyle = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontFamily = if (tokens.chartRenderStyle == ChartRenderStyle.TECHNICAL_GRID) FontFamily.Monospace else FontFamily.Default,
            )
            Text(
                text = points.first().label,
                style = axisStyle,
                color = axisLabelColor,
                maxLines = 1,
            )
            Text(
                text = points[points.size / 2].label,
                style = axisStyle,
                color = axisLabelColor,
                maxLines = 1,
            )
            Text(
                text = points.last().label,
                style = axisStyle,
                color = axisLabelColor,
                maxLines = 1,
            )
        }
    }
}

private fun DrawScope.drawLiquidGlassDroplet(
    center: Offset,
    accentColor: Color,
    highlightColor: Color,
) {
    val dropRadius = 6.2.dp.toPx()
    val tipY = center.y - dropRadius * 1.85f
    val bottomY = center.y + dropRadius * 0.85f

    // Soft ambient halo beneath droplet
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accentColor.copy(alpha = 0.45f), Color.Transparent),
            center = center,
            radius = dropRadius * 2.4f,
        ),
        radius = dropRadius * 2.4f,
        center = center,
    )

    // Teardrop / liquid glass bead path
    val dropPath = Path().apply {
        moveTo(center.x, tipY)
        cubicTo(
            center.x + dropRadius * 1.1f, center.y - dropRadius * 0.55f,
            center.x + dropRadius * 1.15f, bottomY,
            center.x, bottomY,
        )
        cubicTo(
            center.x - dropRadius * 1.15f, bottomY,
            center.x - dropRadius * 1.1f, center.y - dropRadius * 0.55f,
            center.x, tipY,
        )
        close()
    }

    drawPath(
        path = dropPath,
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White,
                highlightColor,
                accentColor,
                accentColor.copy(alpha = 0.72f),
            ),
            center = Offset(center.x - dropRadius * 0.25f, center.y - dropRadius * 0.3f),
            radius = dropRadius * 1.9f,
        ),
    )

    // Specular 3D rim on the droplet
    drawPath(
        path = dropPath,
        color = Color.White.copy(alpha = 0.88f),
        style = Stroke(width = 1.1.dp.toPx()),
    )

    // Glossy specular dot inside droplet
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = dropRadius * 0.26f,
        center = Offset(center.x - dropRadius * 0.25f, center.y - dropRadius * 0.15f),
    )
}

@Composable
fun DailyMomentumBarChart(
    items: List<DailyMomentumPoint>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    pairLabel: String = "FX pair",
) {
    val fxColors = LocalFxColors.current
    val glass = LocalLiquidGlass.current
    val tokens = LocalThemeTokens.current
    val onSurfaceVariant = tokens.textSecondary
    val haptic = LocalHapticFeedback.current

    val growProgress = remember { Animatable(0f) }
    LaunchedEffect(items.size, items.lastOrNull()?.dateIso) {
        growProgress.snapTo(0f)
        growProgress.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
    }

    if (items.isEmpty()) {
        Box(
            modifier = modifier.height(148.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Daily volatility bars appear once historical cache syncs.",
                style = MaterialTheme.typography.bodyMedium,
                color = onSurfaceVariant,
            )
        }
        return
    }

    val maxAbsDelta = remember(items) {
        val rawMax = items.maxOf { abs(it.delta) }
        val floor = (items.firstOrNull()?.rate ?: 1.0) * 0.001
        maxOf(rawMax, floor, 0.00005)
    }

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .semantics { contentDescription = "Interactive daily $pairLabel momentum bar chart" }
                .pointerInput(items) {
                    detectTapGestures { offset ->
                        val slot = (offset.x / size.width.coerceAtLeast(1)) * items.size
                        val idx = slot.toInt().coerceIn(0, items.lastIndex)
                        onSelectIndex(if (selectedIndex == idx) null else idx)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
        ) {
            val topPad = 12.dp.toPx()
            val bottomPad = 12.dp.toPx()
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val zeroY = topPad + chartHeight / 2f
            val halfHeight = chartHeight / 2f

            // Zero baseline
            drawLine(
                color = tokens.chartAverageLine,
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.dp.toPx(),
            )

            val slotWidth = size.width / items.size
            val barWidth = (slotWidth * 0.56f).coerceIn(6.dp.toPx(), 18.dp.toPx())
            val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

            items.forEachIndexed { idx, item ->
                val centerX = slotWidth * idx + slotWidth / 2f
                val normalized = (abs(item.delta) / maxAbsDelta).toFloat().coerceIn(0.10f, 1f)
                val barHeight = (normalized * (halfHeight - 6.dp.toPx()) * growProgress.value)
                    .coerceAtLeast(4.dp.toPx())

                val isSelected = selectedIndex == idx
                val baseColor = if (item.delta >= 0.0) glass.accentGlow else fxColors.loss
                val barAlpha = when {
                    selectedIndex == null -> 0.88f
                    isSelected -> 1f
                    else -> 0.28f
                }

                val topY = if (item.delta >= 0.0) zeroY - barHeight else zeroY
                if (tokens.chartGlowEnabled) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = barAlpha * 0.55f),
                                baseColor.copy(alpha = barAlpha),
                                baseColor.copy(alpha = barAlpha * 0.55f),
                            ),
                            startY = topY,
                            endY = topY + barHeight,
                        ),
                        topLeft = Offset(centerX - barWidth / 2f, topY),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isSelected) 0.85f else 0.35f),
                        topLeft = Offset(centerX - barWidth / 2f, topY),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner,
                        style = Stroke(width = 0.8.dp.toPx()),
                    )
                } else {
                    drawRoundRect(
                        color = baseColor.copy(alpha = barAlpha),
                        topLeft = Offset(centerX - barWidth / 2f, topY),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = items.first().shortDate,
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant,
            )
            Text(
                text = "Tap any bar to inspect swing",
                style = MaterialTheme.typography.bodySmall,
                color = onSurfaceVariant,
            )
            Text(
                text = items.last().shortDate,
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant,
            )
        }
    }
}

@Composable
fun MovingAverageComparisonChart(
    points: List<MovingAveragePoint>,
    modifier: Modifier = Modifier,
) {
    val fxColors = LocalFxColors.current
    val glass = LocalLiquidGlass.current
    val tokens = LocalThemeTokens.current
    val onSurfaceVariant = tokens.textSecondary

    if (points.size < 4) {
        Box(
            modifier = modifier.height(126.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Sync history to view 7-day vs 30-day moving averages",
                style = MaterialTheme.typography.bodyMedium,
                color = onSurfaceVariant,
            )
        }
        return
    }

    val allValues = remember(points) {
        points.flatMap { listOf(it.spotRate, it.sma7, it.sma30) }
    }
    val minVal = allValues.min()
    val maxVal = allValues.max()
    val avgVal = allValues.average()
    val span = maxOf(maxVal - minVal, avgVal * 0.0025, 0.0001)
    val padMin = minVal - span * 0.1
    val padSpan = (maxVal + span * 0.1) - padMin

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(126.dp)
            .semantics { contentDescription = "7-day and 30-day moving average comparison chart" }
    ) {
        val topPad = 10.dp.toPx()
        val bottomPad = 10.dp.toPx()
        val height = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val width = size.width

        fun xFor(i: Int) = (i.toFloat() / (points.size - 1)) * width
        fun yFor(v: Double) = topPad + height * (1f - ((v - padMin) / padSpan).toFloat().coerceIn(0f, 1f))

        drawLine(
            color = tokens.chartGrid,
            start = Offset(0f, topPad + height * 0.5f),
            end = Offset(width, topPad + height * 0.5f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f),
        )

        fun buildPath(selector: (MovingAveragePoint) -> Double): Path {
            return Path().apply {
                points.forEachIndexed { idx, pt ->
                    val x = xFor(idx)
                    val y = yFor(selector(pt))
                    if (idx == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
        }

        // Spot subtle thread
        drawPath(
            path = buildPath { it.spotRate },
            color = tokens.textTertiary.copy(alpha = 0.45f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // 30-Day SMA
        drawPath(
            path = buildPath { it.sma30 },
            color = tokens.chartLineSecondary,
            style = Stroke(
                width = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f),
            ),
        )

        val sma7Path = buildPath { it.sma7 }
        if (tokens.chartGlowEnabled) {
            drawPath(
                path = sma7Path,
                color = tokens.chartLine.copy(alpha = 0.28f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        drawPath(
            path = sma7Path,
            color = tokens.chartLine,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun RangePositionGauge(
    stats: RangePositionStats,
    pair: CurrencyPair = CurrencyPair.DEFAULT,
    locale: Locale = Locale.US,
    modifier: Modifier = Modifier,
) {
    val fxColors = LocalFxColors.current
    val glass = LocalLiquidGlass.current
    val tokens = LocalThemeTokens.current

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "1Y Range Position",
                style = MaterialTheme.typography.titleSmall,
                color = glass.textPrimary,
            )
            Text(
                text = "${(stats.percentile * 100f).roundToInt()}th percentile",
                style = MaterialTheme.typography.labelMedium,
                color = glass.accentGlow,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .semantics { contentDescription = "One year exchange rate range position gauge" }
        ) {
            val trackHeight = 9.dp.toPx()
            val centerY = size.height / 2f
            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

            // Track channel
            drawRoundRect(
                color = tokens.surfaceSubtle,
                topLeft = Offset(0f, centerY - trackHeight / 2f),
                size = Size(size.width, trackHeight),
                cornerRadius = corner,
            )

            val fillWidth = (size.width * stats.percentile).coerceIn(trackHeight, size.width)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(tokens.accent, tokens.accentSecondary, tokens.goldAccent)
                ),
                topLeft = Offset(0f, centerY - trackHeight / 2f),
                size = Size(fillWidth, trackHeight),
                cornerRadius = corner,
            )

            val thumbX = (size.width * stats.percentile).coerceIn(10.dp.toPx(), size.width - 10.dp.toPx())
            if (tokens.chartGlowEnabled) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.accent.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(thumbX, centerY),
                        radius = 14.dp.toPx(),
                    ),
                    radius = 14.dp.toPx(),
                    center = Offset(thumbX, centerY),
                )
            }
            drawCircle(
                color = tokens.accent,
                radius = 8.dp.toPx(),
                center = Offset(thumbX, centerY),
            )
            drawCircle(
                color = tokens.cardSurface,
                radius = 8.dp.toPx(),
                center = Offset(thumbX, centerY),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Low ${CurrencyCatalog.formatRate(stats.periodLow, pair, locale = locale)}",
                style = MaterialTheme.typography.labelSmall,
                color = glass.textSecondary,
            )
            Text(
                text = "Now ${CurrencyCatalog.formatRate(stats.currentRate, pair, locale = locale)}",
                style = MaterialTheme.typography.labelSmall,
                color = glass.textPrimary,
            )
            Text(
                text = "High ${CurrencyCatalog.formatRate(stats.periodHigh, pair, locale = locale)}",
                style = MaterialTheme.typography.labelSmall,
                color = glass.textSecondary,
            )
        }
    }
}
