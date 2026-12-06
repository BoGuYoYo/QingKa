package com.huang.qingka.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huang.qingka.ui.theme.QingKaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Semi-circular weight progress gauge matching the clean mint style in the reference.
 */
@Composable
fun SemiRingProgress(
  progress: Float,
  initialValue: String,
  centerValue: String,
  centerSubtitle: String,
  targetValue: String,
  modifier: Modifier = Modifier,
) {
  val animatedProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
    label = "weight_ring",
  )

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(
      modifier = Modifier.width(76.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = initialValue,
        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
      )
      Spacer(Modifier.height(4.dp))
      Text("初始", style = MaterialTheme.typography.labelMedium)
    }

    Box(
      modifier = Modifier
        .weight(1f)
        .height(128.dp),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 10.dp.toPx()
        val diameter = minOf(size.width - strokeWidth * 2, (size.height - 14.dp.toPx()) * 2f)
          .coerceAtLeast(80f)
        val radius = diameter / 2f
        val left = (size.width - diameter) / 2f
        val top = size.height - radius - 14.dp.toPx()
        val arcTopLeft = Offset(left, top)
        val arcSize = Size(diameter, diameter)
        val center = Offset(left + radius, top + radius)

        // Subtle inner mint dome glow like the reference screenshot
        val innerDiameter = diameter - 26.dp.toPx()
        if (innerDiameter > 20f) {
          val innerOffset = Offset(center.x - innerDiameter / 2f, center.y - innerDiameter / 2f)
          drawArc(
            brush = Brush.verticalGradient(
              colors = listOf(QingKaColors.MintSoftGlow, QingKaColors.MintPaleGlow, Color.Transparent),
              startY = innerOffset.y,
              endY = center.y,
            ),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = innerOffset,
            size = Size(innerDiameter, innerDiameter),
          )
        }

        // Background track arc
        drawArc(
          color = QingKaColors.TrackGray,
          startAngle = 180f,
          sweepAngle = 180f,
          useCenter = false,
          topLeft = arcTopLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Active mint progress arc
        val sweep = 180f * animatedProgress
        if (sweep > 0.5f) {
          drawArc(
            brush = Brush.horizontalGradient(
              colors = listOf(QingKaColors.MintLight, QingKaColors.Mint, QingKaColors.MintDark),
              startX = left,
              endX = left + diameter,
            ),
            startAngle = 180f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
          )
        }

        // Endpoint glowing green dot
        val angleRad = (180.0 + sweep) * PI / 180.0
        val dotX = center.x + (radius * cos(angleRad)).toFloat()
        val dotY = center.y + (radius * sin(angleRad)).toFloat()
        drawCircle(
          color = Color.White,
          radius = 9.dp.toPx(),
          center = Offset(dotX, dotY),
        )
        drawCircle(
          color = QingKaColors.Mint,
          radius = 5.5.dp.toPx(),
          center = Offset(dotX, dotY),
        )
      }

      Column(
        modifier = Modifier.padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = centerValue,
          style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = centerSubtitle,
          style = MaterialTheme.typography.labelMedium,
          textAlign = TextAlign.Center,
        )
      }
    }

    Column(
      modifier = Modifier.width(76.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = targetValue,
        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
      )
      Spacer(Modifier.height(4.dp))
      Text("目标", style = MaterialTheme.typography.labelMedium)
    }
  }
}

@Composable
fun CalorieProgressBar(
  consumed: Double,
  target: Double,
  modifier: Modifier = Modifier,
  height: Dp = 6.dp,
) {
  val safeTarget = target.coerceAtLeast(1.0)
  val rawFraction = (consumed / safeTarget).toFloat()
  val isOver = consumed > safeTarget
  val animatedFraction by animateFloatAsState(
    targetValue = rawFraction.coerceIn(0f, 1f),
    animationSpec = tween(550, easing = FastOutSlowInEasing),
    label = "kcal_bar",
  )

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(height),
  ) {
    val radius = CornerRadius(size.height / 2f, size.height / 2f)
    drawRoundRect(
      color = QingKaColors.TrackGray,
      cornerRadius = radius,
      size = size,
    )
    val fillWidth = (size.width * animatedFraction).coerceAtLeast(if (consumed > 0) size.height else 0f)
    if (fillWidth > 0f) {
      drawRoundRect(
        color = if (isOver) QingKaColors.Coral else QingKaColors.Mint,
        cornerRadius = radius,
        size = Size(fillWidth.coerceAtMost(size.width), size.height),
      )
    }
  }
}

@Composable
fun MacroDonut(
  carbsGrams: Double,
  proteinGrams: Double,
  fatGrams: Double,
  modifier: Modifier = Modifier,
  size: Dp = 112.dp,
  strokeWidth: Dp = 14.dp,
  centerTop: String = "",
  centerBottom: String = "",
) {
  val carbsKcal = (carbsGrams * 4.0).coerceAtLeast(0.0)
  val proteinKcal = (proteinGrams * 4.0).coerceAtLeast(0.0)
  val fatKcal = (fatGrams * 9.0).coerceAtLeast(0.0)
  val total = carbsKcal + proteinKcal + fatKcal

  val cSweep by animateFloatAsState(
    targetValue = if (total > 0) (carbsKcal / total * 360.0).toFloat() else 0f,
    animationSpec = tween(600),
    label = "carbs_arc",
  )
  val pSweep by animateFloatAsState(
    targetValue = if (total > 0) (proteinKcal / total * 360.0).toFloat() else 0f,
    animationSpec = tween(600),
    label = "protein_arc",
  )
  val fSweep by animateFloatAsState(
    targetValue = if (total > 0) (fatKcal / total * 360.0).toFloat() else 0f,
    animationSpec = tween(600),
    label = "fat_arc",
  )

  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val sw = strokeWidth.toPx()
      val inset = sw / 2f
      val arcSize = Size(this.size.width - sw, this.size.height - sw)
      val topLeft = Offset(inset, inset)

      if (total <= 0.01) {
        drawArc(
          color = QingKaColors.TrackGray,
          startAngle = -90f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = sw, cap = StrokeCap.Round),
        )
      } else {
        var start = -90f
        val gap = 4f
        listOf(
          cSweep to QingKaColors.Carbs,
          pSweep to QingKaColors.Protein,
          fSweep to QingKaColors.Fat,
        ).forEach { (sweep, color) ->
          if (sweep > 1f) {
            drawArc(
              color = color,
              startAngle = start + gap / 2f,
              sweepAngle = (sweep - gap).coerceAtLeast(1f),
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = sw, cap = StrokeCap.Round),
            )
            start += sweep
          }
        }
      }
    }

    if (centerTop.isNotEmpty() || centerBottom.isNotEmpty()) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (centerTop.isNotEmpty()) {
          Text(
            text = centerTop,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontFeatureSettings = "tnum",
            ),
          )
        }
        if (centerBottom.isNotEmpty()) {
          Text(
            text = centerBottom,
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }
    }
  }
}

data class DayBarPoint(
  val label: String,
  val kcal: Double,
)

@Composable
fun CalorieBarChart(
  days: List<DayBarPoint>,
  targetKcal: Double,
  selectedIndex: Int?,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (days.isEmpty()) return
  val maxKcal = max(days.maxOfOrNull { it.kcal } ?: 0.0, targetKcal * 1.2).coerceAtLeast(500.0)

  Column(modifier = modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(168.dp),
    ) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .pointerInput(days) {
            detectTapGestures { offset ->
              val count = days.size
              if (count > 0) {
                val slotWidth = size.width.toFloat() / count
                val idx = (offset.x / slotWidth).toInt().coerceIn(0, count - 1)
                onSelect(idx)
              }
            }
          },
      ) {
        val topPad = 14.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val chartHeight = size.height - topPad - bottomPad

        // Subtle horizontal baseline
        drawLine(
          color = QingKaColors.Divider,
          start = Offset(0f, size.height - bottomPad),
          end = Offset(size.width, size.height - bottomPad),
          strokeWidth = 1.dp.toPx(),
        )

        // Dashed target line
        val targetY = topPad + chartHeight * (1f - (targetKcal / maxKcal).toFloat().coerceIn(0f, 1f))
        drawLine(
          color = QingKaColors.Mint.copy(alpha = 0.55f),
          start = Offset(0f, targetY),
          end = Offset(size.width, targetY),
          strokeWidth = 1.5.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )

        val count = days.size
        val slotWidth = size.width / count
        val barWidth = (slotWidth * if (count <= 7) 0.44f else 0.58f).coerceIn(4.dp.toPx(), 24.dp.toPx())

        days.forEachIndexed { idx, day ->
          val ratio = (day.kcal / maxKcal).toFloat().coerceIn(0f, 1f)
          val barHeight = (chartHeight * ratio).coerceAtLeast(if (day.kcal > 0) 4.dp.toPx() else 0f)
          val left = idx * slotWidth + (slotWidth - barWidth) / 2f
          val top = size.height - bottomPad - barHeight

          val isSelected = selectedIndex == idx
          val barColor = when {
            day.kcal <= 0.0 -> QingKaColors.TrackGray
            day.kcal > targetKcal -> if (isSelected) QingKaColors.Coral else QingKaColors.Orange
            else -> if (isSelected) QingKaColors.MintDark else QingKaColors.Mint
          }

          if (barHeight > 0f) {
            drawRoundRect(
              color = barColor,
              topLeft = Offset(left, top),
              size = Size(barWidth, barHeight),
              cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
          } else {
            drawRoundRect(
              color = QingKaColors.TrackGray,
              topLeft = Offset(left, size.height - bottomPad - 3.dp.toPx()),
              size = Size(barWidth, 3.dp.toPx()),
              cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
          }
        }
      }
    }

    Spacer(Modifier.height(6.dp))
    val step = if (days.size <= 7) 1 else max(1, days.size / 6)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      days.forEachIndexed { idx, day ->
        if (days.size <= 7 || idx % step == 0 || idx == days.lastIndex) {
          Text(
            text = day.label,
            style = MaterialTheme.typography.labelSmall.copy(
              color = if (selectedIndex == idx) QingKaColors.MintDark else QingKaColors.TextSecondary,
              fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Medium,
            ),
            modifier = Modifier
              .clip(CircleShape)
              .clickable { onSelect(idx) }
              .padding(horizontal = 2.dp),
          )
        }
      }
    }
  }
}

data class WeightChartPoint(
  val label: String,
  val kg: Double,
)

@Composable
fun WeightLineChart(
  points: List<WeightChartPoint>,
  targetKg: Double?,
  modifier: Modifier = Modifier,
) {
  if (points.isEmpty()) return

  val allValues = buildList {
    addAll(points.map { it.kg })
    if (targetKg != null && targetKg > 0) add(targetKg)
  }
  val minV = (allValues.minOrNull() ?: 50.0) - 1.0
  val maxV = (allValues.maxOrNull() ?: 60.0) + 1.0
  val range = (maxV - minV).coerceAtLeast(2.0)

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(156.dp),
    ) {
      val padTop = 14.dp.toPx()
      val padBottom = 14.dp.toPx()
      val padX = 12.dp.toPx()
      val w = size.width - padX * 2
      val h = size.height - padTop - padBottom

      fun yFor(v: Double): Float {
        return padTop + h * (1f - ((v - minV) / range).toFloat().coerceIn(0f, 1f))
      }

      // 3 subtle horizontal gridlines
      repeat(3) { i ->
        val y = padTop + h * (i / 2f)
        drawLine(
          color = QingKaColors.Divider,
          start = Offset(padX, y),
          end = Offset(size.width - padX, y),
          strokeWidth = 1.dp.toPx(),
        )
      }

      // Target dashed line
      if (targetKg != null && targetKg > 0) {
        val ty = yFor(targetKg)
        drawLine(
          color = QingKaColors.Orange.copy(alpha = 0.6f),
          start = Offset(padX, ty),
          end = Offset(size.width - padX, ty),
          strokeWidth = 1.5.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
      }

      val coords = points.mapIndexed { idx, p ->
        val x = if (points.size == 1) size.width / 2f else padX + w * idx / (points.size - 1)
        Offset(x, yFor(p.kg))
      }

      if (coords.size >= 2) {
        val linePath = Path().apply {
          moveTo(coords.first().x, coords.first().y)
          for (i in 1 until coords.size) {
            val prev = coords[i - 1]
            val curr = coords[i]
            val midX = (prev.x + curr.x) / 2f
            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
          }
        }

        val fillPath = Path().apply {
          addPath(linePath)
          lineTo(coords.last().x, size.height - padBottom)
          lineTo(coords.first().x, size.height - padBottom)
          close()
        }

        drawPath(
          path = fillPath,
          brush = Brush.verticalGradient(
            colors = listOf(QingKaColors.Mint.copy(alpha = 0.22f), Color.Transparent),
            startY = padTop,
            endY = size.height - padBottom,
          ),
        )

        drawPath(
          path = linePath,
          color = QingKaColors.Mint,
          style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
      }

      coords.forEach { pt ->
        drawCircle(color = Color.White, radius = 5.5.dp.toPx(), center = pt)
        drawCircle(color = QingKaColors.Mint, radius = 3.5.dp.toPx(), center = pt)
      }
    }

    Spacer(Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      val shown = if (points.size <= 5) points else listOf(points.first(), points[points.size / 2], points.last())
      shown.forEach { p ->
        Text(p.label, style = MaterialTheme.typography.labelSmall)
      }
    }
  }
}

@Composable
fun MiniWeightDotLine(
  values: List<Double>,
  modifier: Modifier = Modifier,
) {
  val slots = 7
  Canvas(modifier = modifier.height(22.dp).width(120.dp)) {
    val startX = 6.dp.toPx()
    val endX = size.width - 6.dp.toPx()
    val cy = size.height / 2f
    drawLine(
      color = QingKaColors.TrackGray,
      start = Offset(startX, cy),
      end = Offset(endX, cy),
      strokeWidth = 1.5.dp.toPx(),
    )
    val recent = values.takeLast(slots)
    val minV = recent.minOrNull() ?: 0.0
    val maxV = recent.maxOrNull() ?: 0.0
    val span = (maxV - minV).coerceAtLeast(0.5)

    for (i in 0 until slots) {
      val x = startX + (endX - startX) * i / (slots - 1)
      if (i < recent.size) {
        val norm = if (recent.size == 1) 0.5f else ((recent[i] - minV) / span).toFloat()
        val y = size.height - 5.dp.toPx() - norm * (size.height - 10.dp.toPx())
        drawCircle(color = QingKaColors.Mint, radius = 3.5.dp.toPx(), center = Offset(x, y))
      } else {
        drawCircle(color = QingKaColors.TrackGray, radius = 2.8.dp.toPx(), center = Offset(x, cy))
      }
    }
  }
}
