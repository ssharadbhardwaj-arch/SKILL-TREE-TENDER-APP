package com.example.skilltreestcl.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.skilltreestcl.data.CashflowPoint
import com.example.skilltreestcl.data.CategorySlice
import com.example.skilltreestcl.data.ExposureBucket
import com.example.skilltreestcl.data.PipelineStage
import com.example.skilltreestcl.ui.theme.AmberWarn
import com.example.skilltreestcl.ui.theme.EmeraldAccent
import com.example.skilltreestcl.ui.theme.EmeraldPrimary
import com.example.skilltreestcl.ui.theme.IndigoInfo
import com.example.skilltreestcl.ui.theme.RoseDanger
import com.example.skilltreestcl.ui.theme.SlateLightMuted
import java.util.Locale

private val ChartPalette = listOf(
    EmeraldPrimary,
    IndigoInfo,
    AmberWarn,
    RoseDanger,
    EmeraldAccent,
    Color(0xFF8B5CF6),
)

@Composable
fun CashflowAreaChart(
    points: List<CashflowPoint>,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            LegendDot(color = EmeraldPrimary, label = "Income (₹L)")
            LegendDot(color = RoseDanger, label = "Expense (₹L)")
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            val w = size.width
            val h = size.height - 16f
            val maxVal = maxOf(
                points.maxOfOrNull { maxOf(it.incomeLakhs, it.expenseLakhs) } ?: 1f,
                1f
            ) * 1.15f

            // Horizontal grid lines
            repeat(4) { i ->
                val y = h * i / 3f
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            val stepX = if (points.size > 1) w / (points.size - 1) else w
            val incomePath = Path()
            val fillPath = Path()
            val expensePath = Path()

            points.forEachIndexed { idx, p ->
                val x = idx * stepX
                val iy = h - (p.incomeLakhs / maxVal) * h
                val ey = h - (p.expenseLakhs / maxVal) * h
                if (idx == 0) {
                    incomePath.moveTo(x, iy)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, iy)
                    expensePath.moveTo(x, ey)
                } else {
                    incomePath.lineTo(x, iy)
                    fillPath.lineTo(x, iy)
                    expensePath.lineTo(x, ey)
                }
                if (idx == points.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(EmeraldPrimary.copy(alpha = 0.25f), Color.Transparent),
                    startY = 0f,
                    endY = h,
                ),
            )
            drawPath(incomePath, EmeraldPrimary, style = Stroke(width = 5f, cap = StrokeCap.Round))
            drawPath(expensePath, RoseDanger, style = Stroke(width = 4f, cap = StrokeCap.Round))

            points.forEachIndexed { idx, p ->
                val x = idx * stepX
                val iy = h - (p.incomeLakhs / maxVal) * h
                val ey = h - (p.expenseLakhs / maxVal) * h
                drawCircle(EmeraldPrimary, radius = 6f, center = Offset(x, iy))
                drawCircle(RoseDanger, radius = 5f, center = Offset(x, ey))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { p ->
                Text(
                    text = p.label.take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateLightMuted,
                )
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    slices: List<CategorySlice>,
    modifier: Modifier = Modifier,
) {
    if (slices.isEmpty()) return
    val total = slices.sumOf { it.lakhs.toDouble() }.toFloat().coerceAtLeast(1f)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Canvas(modifier = Modifier.size(120.dp)) {
            val strokeWidth = 24f
            var startAngle = -90f
            slices.take(6).forEachIndexed { idx, slice ->
                val sweep = (slice.lakhs / total) * 360f
                drawArc(
                    color = ChartPalette[idx % ChartPalette.size],
                    startAngle = startAngle,
                    sweepAngle = sweep.coerceAtLeast(2f),
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
                startAngle += sweep
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            slices.take(5).forEachIndexed { idx, s ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(ChartPalette[idx % ChartPalette.size], CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = s.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${s.sharePct}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun PipelineBarChart(
    stages: List<PipelineStage>,
    modifier: Modifier = Modifier,
) {
    if (stages.isEmpty()) return
    val maxVal = (stages.maxOfOrNull { it.valueCr } ?: 1f).coerceAtLeast(0.5f)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        stages.forEachIndexed { idx, stage ->
            val ratio = (stage.valueCr / maxVal).coerceIn(0.04f, 1f)
            val color = ChartPalette[idx % ChartPalette.size]
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${stage.stage} (${stage.count})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = String.format(Locale.ENGLISH, "₹%.2f Cr", stage.valueCr),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .height(10.dp)
                    ) {
                        drawRoundRect(
                            color = color,
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(12f, 12f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExposureBarChart(
    buckets: List<ExposureBucket>,
    modifier: Modifier = Modifier,
) {
    if (buckets.isEmpty()) return
    val maxVal = (buckets.maxOfOrNull { it.lakhs } ?: 1f).coerceAtLeast(1f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        buckets.take(5).forEachIndexed { idx, b ->
            val ratio = (b.lakhs / maxVal).coerceIn(0.08f, 1f)
            val color = when (idx) {
                0 -> EmeraldPrimary
                1 -> AmberWarn
                2 -> IndigoInfo
                else -> RoseDanger
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = String.format(Locale.ENGLISH, "₹%.0fL", b.lakhs),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height((88f * ratio).dp)
                        .background(color, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = b.bucket,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ReadinessRing(
    score: Int,
    label: String,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier,
) {
    val clamped = score.coerceIn(0, 100)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val color = when {
        clamped >= 75 -> EmeraldPrimary
        clamped >= 50 -> AmberWarn
        else -> RoseDanger
    }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 12f, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = (clamped / 100f) * 360f,
                useCenter = false,
                style = Stroke(width = 12f, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = color,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
