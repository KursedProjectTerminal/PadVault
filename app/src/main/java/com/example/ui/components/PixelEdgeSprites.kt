package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode
import com.example.ui.theme.colorSchemeForTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private fun DrawScope.drawPixelGrid(
  grid: List<String>,
  palette: Map<Char, Color>,
  topLeft: Offset,
  pixelSize: Float,
  flipHorizontal: Boolean = false,
  alpha: Float = 1f,
) {
  grid.forEachIndexed { rowIdx, row ->
    val cols = row.length
    for (colIdx in 0 until cols) {
      val ch = row[colIdx]
      if (ch == '.') continue
      val color = palette[ch] ?: continue
      val drawCol = if (flipHorizontal) (cols - 1 - colIdx) else colIdx
      drawRect(
        color = color.copy(alpha = color.alpha * alpha),
        topLeft = Offset(topLeft.x + drawCol * pixelSize, topLeft.y + rowIdx * pixelSize),
        size = Size(pixelSize + 0.5f, pixelSize + 0.5f),
      )
    }
  }
}

private data class ActiveSpritePose(
  val primaryX: Float,
  val primaryY: Float,
  val primaryFlip: Boolean,
  val companionX: Float,
  val companionY: Float,
  val companionFlip: Boolean,
  val propX: Float,
  val propY: Float,
)

private fun computeActivePose(
  motionStyle: SpriteMotionStyle,
  patrol: Float,
  actionCycle: Float,
  width: Float,
  bottomY: Float,
  topY: Float,
  marginX: Float,
  spriteW: Float,
  px: Float,
): ActiveSpritePose {
  val pingPong = if (patrol < 0.5f) patrol * 2f else (1f - patrol) * 2f
  val movingRight = patrol < 0.5f
  val travel = (width - marginX * 2f - spriteW).coerceAtLeast(12f)
  val tau = (2.0 * PI).toFloat()

  // Non-linear lively burst progress (sprint -> quick pause/hop -> sprint)
  val burstOffset = sin(actionCycle * tau * 2f) * (px * 2.2f)
  val baseX = (marginX + travel * pingPong + burstOffset).coerceIn(marginX, width - marginX - spriteW)

  return when (motionStyle) {
    SpriteMotionStyle.SPRINT_POUNCE -> {
      // Cat sprints, leaps high on pounce beats, Mini Kitten trails playfully behind
      val pouncePhase = (actionCycle * 2f) % 1f
      val leapY = if (pouncePhase > 0.55f) sin(((pouncePhase - 0.55f) / 0.45f) * PI.toFloat()) * (px * 7.5f) else abs(sin(actionCycle * tau * 3f)) * (px * 2.2f)
      val followLag = ((pingPong - (if (movingRight) 0.14f else -0.14f)).coerceIn(0f, 1f))
      val kittenX = marginX + travel * followLag
      val kittenHop = abs(sin((actionCycle + 0.25f) * tau * 3f)) * (px * 4.5f)
      val ballBounce = abs(sin(actionCycle * tau * 2f)) * (px * 5f)
      ActiveSpritePose(
        primaryX = baseX,
        primaryY = bottomY - leapY,
        primaryFlip = !movingRight,
        companionX = kittenX,
        companionY = bottomY + px * 2f - kittenHop,
        companionFlip = !movingRight,
        propX = width - marginX - 9f * px - cos(actionCycle * tau) * (px * 5f),
        propY = topY + px * 2f - ballBounce * 0.4f,
      )
    }

    SpriteMotionStyle.HIGH_HOP_FLIP -> {
      // Bunny does big energetic hops; Baby Chick hops eagerly right alongside
      val hopArc = abs(sin(actionCycle * tau * 2f)) * (px * 8.5f)
      val chickX = (marginX + travel * (1f - pingPong)).coerceIn(marginX, width - marginX - spriteW)
      val chickHop = abs(sin(actionCycle * tau * 4f)) * (px * 4.2f)
      val ballX = marginX + travel * 0.5f + sin(actionCycle * tau) * (travel * 0.35f)
      val ballY = topY + abs(cos(actionCycle * tau * 2f)) * (px * 5.5f)
      ActiveSpritePose(
        primaryX = baseX,
        primaryY = bottomY - hopArc,
        primaryFlip = !movingRight,
        companionX = chickX,
        companionY = bottomY + px * 2.5f - chickHop,
        companionFlip = movingRight,
        propX = ballX,
        propY = ballY,
      )
    }

    SpriteMotionStyle.DETECTIVE_DASH -> {
      // Duck Detective dashes & stops to inspect clues while Pixel Hound bounds ahead
      val dashStep = abs(sin(actionCycle * tau * 3f)) * (px * 3.2f)
      val houndLead = (pingPong + (if (movingRight) 0.16f else -0.16f)).coerceIn(0f, 1f)
      val houndX = marginX + travel * houndLead
      val houndBound = abs(sin(actionCycle * tau * 4f)) * (px * 5.5f)
      ActiveSpritePose(
        primaryX = baseX,
        primaryY = bottomY - dashStep,
        primaryFlip = !movingRight,
        companionX = houndX,
        companionY = bottomY + px * 2f - houndBound,
        companionFlip = !movingRight,
        propX = width - marginX - 9f * px,
        propY = topY + sin(actionCycle * tau) * (px * 1.5f),
      )
    }

    SpriteMotionStyle.FIGURE8_SWOOP -> {
      // Bee / Crane swoops in wide figure-8 Lissajous arcs while Butterfly dances across the top
      val figX = marginX + travel * (0.5f + 0.46f * sin(patrol * tau))
      val figY = bottomY - (px * 5f) + sin(patrol * tau * 2f) * (px * 6.5f)
      val facingRight = cos(patrol * tau) >= 0f
      val flyX = marginX + travel * (0.5f + 0.42f * cos(patrol * tau * 1.5f))
      val flyY = topY + (px * 3f) + sin(patrol * tau * 3f) * (px * 4.5f)
      ActiveSpritePose(
        primaryX = figX,
        primaryY = figY,
        primaryFlip = !facingRight,
        companionX = flyX,
        companionY = flyY,
        companionFlip = sin(patrol * tau * 1.5f) >= 0f,
        propX = width - marginX - 9f * px,
        propY = bottomY + px * 2f,
      )
    }

    SpriteMotionStyle.PARABOLIC_LEAP -> {
      // Frog launches in tall rhythmic leaps with short pond pauses; Dragonfly zips overhead
      val leapCycle = (actionCycle * 1.5f) % 1f
      val frogArc = if (leapCycle < 0.65f) sin((leapCycle / 0.65f) * PI.toFloat()) * (px * 10.5f) else 0f
      val dragonX = marginX + travel * (0.5f + 0.45f * sin(actionCycle * tau))
      val dragonY = topY + px * 2.5f + cos(actionCycle * tau * 3f) * (px * 3.8f)
      ActiveSpritePose(
        primaryX = baseX,
        primaryY = bottomY - frogArc,
        primaryFlip = !movingRight,
        companionX = dragonX,
        companionY = dragonY,
        companionFlip = cos(actionCycle * tau) < 0f,
        propX = width - marginX - 9f * px,
        propY = topY + abs(sin(actionCycle * tau)) * (px * 1.4f),
      )
    }

    SpriteMotionStyle.TEA_TIME_SCAMPER -> {
      // Tea Bear trots back and forth to the steaming teapot while Calico Kitty hops eagerly
      val trotHop = abs(sin(actionCycle * tau * 3f)) * (px * 3.8f)
      val kittyX = marginX + travel * (1f - pingPong)
      val kittyBounce = abs(sin((actionCycle + 0.3f) * tau * 3.5f)) * (px * 5.2f)
      ActiveSpritePose(
        primaryX = baseX,
        primaryY = bottomY - trotHop,
        primaryFlip = !movingRight,
        companionX = kittyX,
        companionY = bottomY + px * 2f - kittyBounce,
        companionFlip = movingRight,
        propX = width - marginX - 10f * px,
        propY = topY + sin(actionCycle * tau * 2f) * (px * 1.2f),
      )
    }

    SpriteMotionStyle.BAKERY_TOSS -> {
      // Chef Hamster hustles while tossing a donut/croissant high in an arc; Baker Mouse scurries
      val hustle = abs(sin(actionCycle * tau * 4f)) * (px * 3.5f)
      val mouseX = marginX + travel * (0.5f + 0.44f * sin(patrol * tau * 2f))
      val mouseHop = abs(sin(actionCycle * tau * 5f)) * (px * 3.0f)
      val tossArc = abs(sin(actionCycle * tau * 1.5f)) * (px * 9.5f)
      ActiveSpritePose(
        primaryX = baseX,
        primaryY = bottomY - hustle,
        primaryFlip = !movingRight,
        companionX = mouseX,
        companionY = bottomY + px * 2.8f - mouseHop,
        companionFlip = cos(patrol * tau * 2f) < 0f,
        propX = (baseX + (if (movingRight) px * 9f else -px * 5f)).coerceIn(marginX, width - marginX - 8f * px),
        propY = bottomY - px * 4f - tossArc,
      )
    }

    SpriteMotionStyle.FIREFLY_CHASE -> {
      // Campfire Fox bounds playfully chasing orbiting fireflies above the flickering campfire
      val boundArc = abs(sin(actionCycle * tau * 2.5f)) * (px * 6.8f)
      val flyX = (baseX + cos(actionCycle * tau * 1.5f) * (px * 11f)).coerceIn(marginX, width - marginX - 6f * px)
      val flyY = bottomY - px * 8f + sin(actionCycle * tau * 3f) * (px * 4.5f)
      ActiveSpritePose(
        primaryX = baseX,
        primaryY = bottomY - boundArc,
        primaryFlip = !movingRight,
        companionX = flyX,
        companionY = flyY,
        companionFlip = sin(actionCycle * tau * 1.5f) > 0f,
        propX = width - marginX - 10f * px,
        propY = topY + px * 0.5f,
      )
    }

    SpriteMotionStyle.PICNIC_BALL_TOSS -> {
      // Picnic Corgi & Duckling sprint and volley a bouncing beach ball across the screen
      val corgiHop = abs(sin(actionCycle * tau * 3.5f)) * (px * 5.2f)
      val duckX = marginX + travel * (1f - pingPong)
      val duckHop = abs(sin((actionCycle + 0.4f) * tau * 4f)) * (px * 4.5f)
      val ballT = abs(sin(actionCycle * tau))
      val ballX = baseX + (duckX - baseX) * ballT
      val ballY = bottomY - px * 3f - sin(ballT * PI.toFloat()) * (px * 11f)
      ActiveSpritePose(
        primaryX = baseX,
        primaryY = bottomY - corgiHop,
        primaryFlip = !movingRight,
        companionX = duckX,
        companionY = bottomY + px * 2.5f - duckHop,
        companionFlip = movingRight,
        propX = ballX.coerceIn(marginX, width - marginX - 7f * px),
        propY = ballY,
      )
    }

    SpriteMotionStyle.GENTLE_HOP_GLIDE -> {
      // Calm, low-strain rhythmic movement for plain eye-ease themes
      val gentleStep = abs(sin(actionCycle * tau * 1.5f)) * (px * 3.2f)
      val compX = marginX + travel * (0.5f + 0.4f * cos(patrol * tau))
      val compY = topY + px * 2.5f + sin(actionCycle * tau * 2f) * (px * 3.2f)
      ActiveSpritePose(
        primaryX = marginX + travel * pingPong,
        primaryY = bottomY - gentleStep,
        primaryFlip = !movingRight,
        companionX = compX,
        companionY = compY,
        companionFlip = sin(patrol * tau) > 0f,
        propX = width - marginX - 9f * px,
        propY = topY + px,
      )
    }

    SpriteMotionStyle.SWIM_WAVE -> {
      // Smooth sine-wave koi swim across bottom edge + dragonfly skimming top edge
      val waveY = bottomY - px * 2f + sin(patrol * tau * 3f) * (px * 4.2f)
      val compX = marginX + travel * (1f - pingPong)
      val compY = topY + px * 2f + cos(actionCycle * tau * 2f) * (px * 3.0f)
      ActiveSpritePose(
        primaryX = marginX + travel * pingPong,
        primaryY = waveY,
        primaryFlip = !movingRight,
        companionX = compX,
        companionY = compY,
        companionFlip = movingRight,
        propX = width - marginX - 9f * px,
        propY = topY + px,
      )
    }
  }
}

/**
 * Optional, non-interactive active moving pixel sprites playing around the edges of the screen.
 * 100% hand-coded non-AI pixel art (Free / CC0); zero touch interception.
 */
@Composable
fun PixelEdgeSpritesOverlay(
  themeMode: AppThemeMode,
  enabled: Boolean,
  modifier: Modifier = Modifier,
) {
  if (!enabled) return

  val bundle = PixelSpriteCatalog.bundleFor(themeMode)
  val transition = rememberInfiniteTransition(label = "pixel_edge_sprites")
  val patrolDuration = if (themeMode.isPlainEyeEase) 15_000 else 11_000
  val actionDuration = if (themeMode.isPlainEyeEase) 2_600 else 1_650

  val patrolProgress by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = patrolDuration, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "patrol_progress",
    )
  val actionCycle by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = actionDuration, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "action_cycle",
    )

  val primaryFrameIdx = (actionCycle * bundle.primaryFrames.size).toInt().coerceIn(0, bundle.primaryFrames.lastIndex)
  val companionFrameIdx = (actionCycle * bundle.companionFrames.size * 2f).toInt() % bundle.companionFrames.size
  val propFrameIdx = (actionCycle * bundle.propFrames.size).toInt() % bundle.propFrames.size

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    if (w < 80f || h < 80f) return@Canvas

    val px = (minOf(w, h) * 0.0068f).coerceIn(2.6f, 4.4f)
    val marginX = 14.dp.toPx()
    val spriteW = 12f * px
    val bottomEdgeY = h - 102.dp.toPx()
    val topEdgeY = 46.dp.toPx()

    val pose =
      computeActivePose(
        motionStyle = bundle.motionStyle,
        patrol = patrolProgress,
        actionCycle = actionCycle,
        width = w,
        bottomY = bottomEdgeY,
        topY = topEdgeY,
        marginX = marginX,
        spriteW = spriteW,
        px = px,
      )

    val spriteAlpha = if (themeMode.isPlainEyeEase) 0.78f else 0.92f

    // 1. Primary active pixel buddy
    drawPixelGrid(
      grid = bundle.primaryFrames[primaryFrameIdx],
      palette = bundle.palette,
      topLeft = Offset(pose.primaryX, pose.primaryY),
      pixelSize = px,
      flipHorizontal = pose.primaryFlip,
      alpha = spriteAlpha,
    )

    // 2. Second active companion sprite
    drawPixelGrid(
      grid = bundle.companionFrames[companionFrameIdx],
      palette = bundle.palette,
      topLeft = Offset(pose.companionX, pose.companionY),
      pixelSize = px * 0.9f,
      flipHorizontal = pose.companionFlip,
      alpha = spriteAlpha * 0.95f,
    )

    // 3. Interactive animated prop (tossed ball/donut, steaming teapot, campfire, flower)
    drawPixelGrid(
      grid = bundle.propFrames[propFrameIdx],
      palette = bundle.palette,
      topLeft = Offset(pose.propX, pose.propY),
      pixelSize = px * 0.88f,
      alpha = spriteAlpha * 0.9f,
    )

    // 4. Lively pixel motion particles (hop dust, rising steam, bubbles, sparkles)
    val accent = bundle.palette['S'] ?: bundle.palette['P'] ?: bundle.palette['Y'] ?: Color.White
    val secondaryAccent = bundle.palette['Y'] ?: bundle.palette['W'] ?: accent
    val puffTrailX = pose.primaryX + (if (!pose.primaryFlip) -px * 1.8f else spriteW + px * 0.6f)
    for (i in 0..2) {
      val phase = (actionCycle + i * 0.33f) % 1f
      drawRect(
        color = accent.copy(alpha = (1f - phase) * (if (themeMode.isPlainEyeEase) 0.42f else 0.65f)),
        topLeft = Offset(puffTrailX - i * px * 1.4f, bottomEdgeY + 8f * px - phase * px * 5f),
        size = Size(px, px),
      )
      drawRect(
        color = secondaryAccent.copy(alpha = (1f - phase) * (if (themeMode.isPlainEyeEase) 0.38f else 0.6f)),
        topLeft = Offset(pose.propX + (2f + i * 2.2f) * px, pose.propY - phase * px * 6f),
        size = Size(px * 0.85f, px * 0.85f),
      )
    }
  }
}

/**
 * Interactive mini-preview banner for each theme showing its live colors AND its
 * active multi-sprite non-AI pixel animation (used in My Stash / Settings & Theme Studio).
 */
@Composable
fun ThemePixelPreviewStage(
  themeMode: AppThemeMode,
  showSprites: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val palette = colorSchemeForTheme(themeMode)
  val bundle = PixelSpriteCatalog.bundleFor(themeMode)

  val transition = rememberInfiniteTransition(label = "preview_${themeMode.name}")
  val actionCycle by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = if (themeMode.isPlainEyeEase) 2200 else 1400, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "preview_action",
    )
  val patrol by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = if (themeMode.isPlainEyeEase) 6800 else 4600, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "preview_patrol",
    )

  Surface(
    modifier = modifier.fillMaxWidth().height(98.dp),
    shape = RoundedCornerShape(14.dp),
    color = palette.background,
    border = BorderStroke(1.dp, palette.outline),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      // Mini storefront UI preview blocks in the theme's exact colors
      Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
              modifier = Modifier.size(width = 52.dp, height = 10.dp).clip(RoundedCornerShape(5.dp)).background(palette.primary)
            )
            Box(
              modifier = Modifier.size(width = 30.dp, height = 10.dp).clip(RoundedCornerShape(5.dp)).background(palette.secondary)
            )
            Box(
              modifier = Modifier.size(width = 24.dp, height = 10.dp).clip(RoundedCornerShape(5.dp)).background(palette.tertiary)
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(palette.primary))
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(palette.secondary))
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(palette.tertiary))
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.weight(1f)
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.surface)
                .padding(6.dp)
          ) {
            Box(
              modifier =
                Modifier.size(width = 48.dp, height = 7.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(palette.onSurface.copy(alpha = 0.72f))
            )
            Box(
              modifier =
                Modifier.align(Alignment.BottomStart)
                  .size(width = 74.dp, height = 6.dp)
                  .clip(RoundedCornerShape(3.dp))
                  .background(palette.onSurfaceVariant.copy(alpha = 0.48f))
            )
          }
          Box(
            modifier =
              Modifier.weight(0.72f)
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.surfaceVariant)
                .padding(6.dp)
          ) {
            Box(
              modifier =
                Modifier.align(Alignment.CenterStart)
                  .size(width = 42.dp, height = 12.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .background(palette.primaryContainer)
            )
          }
        }
      }

      // Active animated non-AI pixel sprite duo playing live inside the theme preview
      if (showSprites) {
        val primaryIdx = (actionCycle * bundle.primaryFrames.size).toInt().coerceIn(0, bundle.primaryFrames.lastIndex)
        val companionIdx = (actionCycle * bundle.companionFrames.size * 2f).toInt() % bundle.companionFrames.size
        val propIdx = (actionCycle * bundle.propFrames.size).toInt() % bundle.propFrames.size

        Canvas(modifier = Modifier.fillMaxSize()) {
          val px = 3.1f
          val pose =
            computeActivePose(
              motionStyle = bundle.motionStyle,
              patrol = patrol,
              actionCycle = actionCycle,
              width = size.width,
              bottomY = size.height - (10.5f * px) - 3f,
              topY = 6f,
              marginX = 8f,
              spriteW = 12f * px,
              px = px,
            )

          drawPixelGrid(
            grid = bundle.primaryFrames[primaryIdx],
            palette = bundle.palette,
            topLeft = Offset(pose.primaryX, pose.primaryY.coerceIn(4f, size.height - 9f * px)),
            pixelSize = px,
            flipHorizontal = pose.primaryFlip,
            alpha = 0.96f,
          )
          drawPixelGrid(
            grid = bundle.companionFrames[companionIdx],
            palette = bundle.palette,
            topLeft = Offset(pose.companionX, pose.companionY.coerceIn(4f, size.height - 6f * px)),
            pixelSize = px * 0.9f,
            flipHorizontal = pose.companionFlip,
            alpha = 0.94f,
          )
          drawPixelGrid(
            grid = bundle.propFrames[propIdx],
            palette = bundle.palette,
            topLeft = Offset(pose.propX, pose.propY.coerceIn(4f, size.height - 8f * px)),
            pixelSize = px * 0.85f,
            alpha = 0.92f,
          )
        }
      }
    }
  }
}
