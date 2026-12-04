package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode
import com.example.ui.theme.LocalAppThemeMode

/**
 * Subtle American soda-fountain / candy-shop awning stripe divider.
 */
@Composable
fun SweetAwningStrip(modifier: Modifier = Modifier) {
  val mode = LocalAppThemeMode.current
  val cs = MaterialTheme.colorScheme
  if (mode.isPlainEyeEase) {
    Canvas(modifier = modifier.fillMaxWidth().height(1.dp)) {
      drawLine(
        color = cs.outline.copy(alpha = 0.55f),
        start = Offset(0f, size.height * 0.5f),
        end = Offset(size.width, size.height * 0.5f),
        strokeWidth = size.height,
      )
    }
    return
  }
  Canvas(modifier = modifier.fillMaxWidth().height(5.dp)) {
    val stripeWidth = 18.dp.toPx()
    val gap = 14.dp.toPx()
    val colors = listOf(cs.primary, cs.secondary, cs.tertiary)
    var x = -size.height
    var idx = 0
    while (x < size.width + stripeWidth) {
      drawLine(
        color = colors[idx % colors.size].copy(alpha = 0.45f),
        start = Offset(x, size.height),
        end = Offset(x + stripeWidth * 0.55f, 0f),
        strokeWidth = stripeWidth * 0.48f,
        cap = StrokeCap.Round,
      )
      x += stripeWidth + gap
      idx++
    }
  }
}

@Composable
fun ThemeAmbientDecor(modifier: Modifier = Modifier) {
  val mode = LocalAppThemeMode.current
  if (mode.isPlainEyeEase) return
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  val tertiary = MaterialTheme.colorScheme.tertiary

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height

    // Subtle candy-sprinkle accents shared lightly across every SweetBytes theme
    drawSubtleSprinkles(w = w, h = h, c1 = primary, c2 = secondary, c3 = tertiary)

    when (mode) {
      AppThemeMode.PLAIN_SLATE_DARK,
      AppThemeMode.PLAIN_AMOLED_NIGHT,
      AppThemeMode.PLAIN_WARM_PAPER,
      AppThemeMode.PLAIN_SOFT_SAGE,
      AppThemeMode.PLAIN_COOL_MIST -> Unit
      AppThemeMode.DUCK_DETECTIVE -> {
        val lensCenter = Offset(w * 0.84f, h * 0.42f)
        val r = minOf(w, h) * 0.22f
        drawCircle(
          color = primary.copy(alpha = 0.14f),
          radius = r,
          center = lensCenter,
        )
        drawCircle(
          color = primary.copy(alpha = 0.45f),
          radius = r,
          center = lensCenter,
          style = Stroke(width = 5f),
        )
        drawLine(
          color = primary.copy(alpha = 0.45f),
          start = Offset(lensCenter.x + r * 0.72f, lensCenter.y + r * 0.72f),
          end = Offset(lensCenter.x + r * 1.45f, lensCenter.y + r * 1.45f),
          strokeWidth = 8f,
          cap = StrokeCap.Round,
        )
        drawCircle(
          color = primary.copy(alpha = 0.55f),
          radius = r * 0.35f,
          center = Offset(lensCenter.x - r * 0.08f, lensCenter.y - r * 0.05f),
        )
        drawOval(
          color = secondary.copy(alpha = 0.7f),
          topLeft = Offset(lensCenter.x + r * 0.14f, lensCenter.y - r * 0.1f),
          size = Size(r * 0.42f, r * 0.22f),
        )
      }
      AppThemeMode.PINK_PURPLE_FLOWER -> {
        val centers = listOf(Offset(w * 0.85f, h * 0.35f), Offset(w * 0.72f, h * 0.72f))
        centers.forEachIndexed { idx, c ->
          val petalR = (minOf(w, h) * if (idx == 0) 0.18f else 0.12f)
          for (i in 0 until 5) {
            rotate(degrees = i * 72f, pivot = c) {
              drawOval(
                color = (if (idx == 0) primary else secondary).copy(alpha = 0.28f),
                topLeft = Offset(c.x - petalR * 0.4f, c.y - petalR * 1.25f),
                size = Size(petalR * 0.8f, petalR * 1.15f),
              )
            }
          }
          drawCircle(
            color = secondary.copy(alpha = 0.55f),
            radius = petalR * 0.32f,
            center = c,
          )
        }
      }
      AppThemeMode.RAINY_FROG -> {
        for (i in 0..7) {
          val rx = w * (0.55f + i * 0.06f)
          val ry = h * ((i % 3) * 0.25f + 0.12f)
          drawLine(
            color = secondary.copy(alpha = 0.32f),
            start = Offset(rx, ry),
            end = Offset(rx - 10f, ry + 26f),
            strokeWidth = 3f,
            cap = StrokeCap.Round,
          )
        }
        val padCenter = Offset(w * 0.84f, h * 0.68f)
        val padR = minOf(w, h) * 0.24f
        drawArc(
          color = primary.copy(alpha = 0.26f),
          startAngle = 25f,
          sweepAngle = 315f,
          useCenter = true,
          topLeft = Offset(padCenter.x - padR, padCenter.y - padR * 0.65f),
          size = Size(padR * 2f, padR * 1.3f),
        )
        drawCircle(
          color = primary.copy(alpha = 0.55f),
          radius = padR * 0.2f,
          center = Offset(padCenter.x - padR * 0.22f, padCenter.y - padR * 0.22f),
        )
        drawCircle(
          color = primary.copy(alpha = 0.55f),
          radius = padR * 0.2f,
          center = Offset(padCenter.x + padR * 0.22f, padCenter.y - padR * 0.22f),
        )
      }
      AppThemeMode.COZY_TEA_TIME -> {
        val cupCenter = Offset(w * 0.85f, h * 0.56f)
        val r = minOf(w, h) * 0.2f
        drawRoundRect(
          color = primary.copy(alpha = 0.22f),
          topLeft = Offset(cupCenter.x - r, cupCenter.y - r * 0.65f),
          size = Size(r * 2f, r * 1.3f),
          cornerRadius = CornerRadius(r * 0.35f, r * 0.35f),
        )
        drawCircle(
          color = secondary.copy(alpha = 0.35f),
          radius = r * 0.42f,
          center = Offset(cupCenter.x + r * 1.05f, cupCenter.y),
          style = Stroke(width = 5f),
        )
      }
      AppThemeMode.PIXEL_BAKERY -> {
        val center = Offset(w * 0.84f, h * 0.46f)
        val r = minOf(w, h) * 0.22f
        drawCircle(
          color = secondary.copy(alpha = 0.2f),
          radius = r,
          center = center,
        )
        drawCircle(
          color = primary.copy(alpha = 0.35f),
          radius = r * 0.62f,
          center = center,
          style = Stroke(width = 5f),
        )
      }
      AppThemeMode.STARLIGHT_CAMPFIRE -> {
        val stars = listOf(
          Offset(w * 0.72f, h * 0.22f),
          Offset(w * 0.86f, h * 0.18f),
          Offset(w * 0.91f, h * 0.42f),
          Offset(w * 0.79f, h * 0.58f),
        )
        stars.forEachIndexed { idx, pt ->
          drawCircle(
            color = (if (idx % 2 == 0) secondary else tertiary).copy(alpha = 0.42f),
            radius = if (idx % 2 == 0) 5f else 3.5f,
            center = pt,
          )
        }
      }
      AppThemeMode.SUNNY_PICNIC -> {
        val sunCenter = Offset(w * 0.88f, h * 0.24f)
        val r = minOf(w, h) * 0.18f
        drawCircle(
          color = tertiary.copy(alpha = 0.24f),
          radius = r,
          center = sunCenter,
        )
        drawCircle(
          color = primary.copy(alpha = 0.16f),
          radius = r * 1.35f,
          center = sunCenter,
          style = Stroke(width = 3f),
        )
      }
      AppThemeMode.LIGHT,
      AppThemeMode.DARK -> {
        // Subtle frosted donut ring + retro candy-counter stripes in the corner
        val donutCenter = Offset(w * 0.88f, h * 0.26f)
        val outerR = minOf(w, h) * 0.28f
        drawCircle(
          color = primary.copy(alpha = 0.14f),
          radius = outerR,
          center = donutCenter,
          style = Stroke(width = outerR * 0.42f),
        )
        drawCircle(
          color = secondary.copy(alpha = 0.12f),
          radius = outerR * 1.32f,
          center = donutCenter,
          style = Stroke(width = 2.5f),
        )
      }
    }
  }
}

private fun DrawScope.drawSubtleSprinkles(
  w: Float,
  h: Float,
  c1: Color,
  c2: Color,
  c3: Color,
) {
  val specs =
    listOf(
      Triple(Offset(w * 0.68f, h * 0.18f), 28f, c1),
      Triple(Offset(w * 0.80f, h * 0.14f), -35f, c2),
      Triple(Offset(w * 0.92f, h * 0.44f), 50f, c3),
      Triple(Offset(w * 0.76f, h * 0.80f), -22f, c1),
      Triple(Offset(w * 0.62f, h * 0.54f), 15f, c2),
      Triple(Offset(w * 0.88f, h * 0.74f), -48f, c3),
    )
  specs.forEach { (pos, angle, col) ->
    rotate(degrees = angle, pivot = pos) {
      drawRoundRect(
        color = col.copy(alpha = 0.22f),
        topLeft = Offset(pos.x - 10f, pos.y - 3.5f),
        size = Size(20f, 7f),
        cornerRadius = CornerRadius(4f, 4f),
      )
    }
  }
}
