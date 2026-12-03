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
import kotlin.math.sin

/**
 * Hand-coded, 100% non-AI 8-bit/16-bit pixel sprite grids (Free / CC0 original pixel art).
 * Drawn crisply via Compose Canvas rectangles with zero external image generation.
 */
private object PixelSpriteGrids {
  // 12x10 Cute Donut Cat (Dark Mode) — frame A & frame B (tail & paw bounce)
  val CAT_A =
    listOf(
      "..OO....OO..",
      ".OWWO..OWWO.",
      ".OCCCCCCCCO.",
      ".OCECPPCECO.",
      ".OCCCCCCCCO.",
      "..OCCCCCCOO.",
      ".OCCCCCCCCOO",
      ".OCCCCCCCC.O",
      "..OO....OO..",
      "............",
    )
  val CAT_B =
    listOf(
      "..OO....OO..",
      ".OWWO..OWWO.",
      ".OCCCCCCCCO.",
      ".OCECPPCECO.",
      ".OCCCCCCCCO.",
      "..OCCCCCCOO.",
      ".OCCCCCCCCOO",
      "..OCCCCCC.O.",
      ".OO......OO.",
      "............",
    )

  // 12x11 Milkshake Bunny (Light Mode)
  val BUNNY_A =
    listOf(
      "..OO....OO..",
      "..OPO..OPO..",
      "..OWO..OWO..",
      ".OWWWWWWWWO.",
      ".OWEWPPWEWO.",
      ".OWWWWWWWWO.",
      "..OWWWWWWO..",
      ".OWWWWWWWWO.",
      "..OW....WO..",
      "..OO....OO..",
      "............",
    )
  val BUNNY_B =
    listOf(
      "..OO....OO..",
      "..OPO..OPO..",
      "..OWO..OWO..",
      ".OWWWWWWWWO.",
      ".OWEWPPWEWO.",
      ".OWWWWWWWWO.",
      ".OWWWWWWWWO.",
      "..OWWWWWWO..",
      ".OO......OO.",
      "............",
      "............",
    )

  // 12x10 Detective Duck with deerstalker cap (Duck Detective)
  val DUCK_A =
    listOf(
      "...OOOOOO...",
      "..OHHHHHHO..",
      ".OYYYYYYYYO.",
      ".OYEYYBBBB..",
      ".OYYYYBBBB..",
      "..OYYYYYYO..",
      ".OYYYYYYYYO.",
      "..OYYYYYYO..",
      "...OO..OO...",
      "............",
    )
  val DUCK_B =
    listOf(
      "...OOOOOO...",
      "..OHHHHHHO..",
      ".OYYYYYYYYO.",
      ".OYEYYBBBB..",
      ".OYYYYBBBB..",
      "..OYYYYYYO..",
      ".OYYYYYYYYO.",
      "..OYYYYYYO..",
      "..OO....OO..",
      "............",
    )

  // 12x10 Blossom Bee (Pink & Purple Flower)
  val BEE_A =
    listOf(
      "...WW..WW...",
      "..WWWWWWWW..",
      "..OYYYYYYO..",
      ".OYEYOYEYYO.",
      ".OYYOYYOYYO.",
      ".OYYOYYOYYO.",
      "..OYYYYYYO..",
      "....OOOO....",
      "............",
      "............",
    )
  val BEE_B =
    listOf(
      "............",
      "..WW....WW..",
      "..OYYYYYYO..",
      ".OYEYOYEYYO.",
      ".OYYOYYOYYO.",
      ".OYYOYYOYYO.",
      "..OYYYYYYO..",
      "....OOOO....",
      "............",
      "............",
    )

  // 12x10 Leaf-Hat Frog (Rainy Frog)
  val FROG_A =
    listOf(
      "..OOOOOOOO..",
      ".OLLLLLLLL..",
      "..OGG..GGO..",
      ".OGEG..GEGO.",
      ".OGGGGGGGGO.",
      ".OGPPGGPPGO.",
      ".OGGGGGGGGO.",
      "..OG....GO..",
      ".OO......OO.",
      "............",
    )
  val FROG_B =
    listOf(
      "..OOOOOOOO..",
      ".OLLLLLLLL..",
      "..OGG..GGO..",
      ".OGEG..GEGO.",
      ".OGGGGGGGGO.",
      ".OGPPGGPPGO.",
      "..OGGGGGGO..",
      ".OO......OO.",
      "............",
      "............",
    )

  // 12x10 Teacup Bear having tea time (Cozy Tea Time)
  val BEAR_A =
    listOf(
      ".OO......OO.",
      "OBBOOOOOOBBO",
      ".OBBBBBBBBO.",
      ".OBEBPPBEBO.",
      ".OBBBBBBBBO.",
      "..OBBBBBBO..",
      ".OBBTTTTBBO.",
      ".OBBTTTTBBO.",
      "..OO....OO..",
      "............",
    )
  val BEAR_B =
    listOf(
      ".OO......OO.",
      "OBBOOOOOOBBO",
      ".OBBBBBBBBO.",
      ".OBEBPPBEBO.",
      ".OBBBBBBBBO.",
      ".OBBTTTTBBO.",
      ".OBBTTTTBBO.",
      "..OBBBBBBO..",
      "..OO....OO..",
      "............",
    )

  // 10x9 Steaming Pixel Teapot (Cozy Tea Time prop)
  val TEAPOT_A =
    listOf(
      "...S..S...",
      "....S.....",
      "...OOOO...",
      ".OOTTTTOO.",
      "O.OTTTTTOO",
      "O.OTTTTTO.",
      "..OTTTTTO.",
      "...OOOOO..",
      "..........",
    )
  val TEAPOT_B =
    listOf(
      "....S.....",
      "...S..S...",
      "...OOOO...",
      ".OOTTTTOO.",
      "O.OTTTTTOO",
      "O.OTTTTTO.",
      "..OTTTTTO.",
      "...OOOOO..",
      "..........",
    )

  // 12x10 Chef Hamster with chef toque & croissant (Pixel Bakery)
  val HAMSTER_A =
    listOf(
      "...WWWWWW...",
      "..WWWWWWWW..",
      ".OCCCCCCCCO.",
      ".OCECPPCECO.",
      ".OCCCCCCCCO.",
      ".OCWWWWWCCO.",
      ".OCWYYYYWCO.",
      "..OCCCCCCOO.",
      "..OO....OO..",
      "............",
    )
  val HAMSTER_B =
    listOf(
      "...WWWWWW...",
      "..WWWWWWWW..",
      ".OCCCCCCCCO.",
      ".OCECPPCECO.",
      ".OCCCCCCCCO.",
      ".OCWYYYYWCO.",
      ".OCWWWWWCCO.",
      "..OCCCCCCOO.",
      ".OO......OO.",
      "............",
    )

  // 12x10 Sleepy Fox (Starlight Campfire)
  val FOX_A =
    listOf(
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFEFWWFEFO.",
      ".OFFWWWWFFO.",
      "..OFFFFFFOO.",
      ".OFFFFFFFFOO",
      ".OFFFFFFFFWO",
      "..OO....OO..",
      "............",
    )
  val FOX_B =
    listOf(
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFEFWWFEFO.",
      ".OFFWWWWFFO.",
      "..OFFFFFFOO.",
      ".OFFFFFFFFWO",
      ".OFFFFFFFFOO",
      ".OO......OO.",
      "............",
    )

  // 10x9 Pixel Campfire with flickering flames (Starlight Campfire prop)
  val FIRE_A =
    listOf(
      "....YY....",
      "...YFFY...",
      "..YFFFFY..",
      "..FFYYFF..",
      ".OFFYYFFO.",
      "..OOOOOO..",
      ".OBBBBBBO.",
      "OBB....BBO",
      "..........",
    )
  val FIRE_B =
    listOf(
      "...Y..Y...",
      "...FFFF...",
      "..FFYYFF..",
      ".YFFYYFFY.",
      "..OFFF FO.".replace(" ", "F"),
      "..OOOOOO..",
      ".OBBBBBBO.",
      "OBB....BBO",
      "..........",
    )

  // 12x10 Picnic Corgi (Sunny Picnic)
  val CORGI_A =
    listOf(
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFEFWWFEFO.",
      ".OFFWWWWFFO.",
      "..OFFFFFFO..",
      ".OFFFFWWWWOO",
      ".OFFFFWWWW.O",
      "..OO....OO..",
      "............",
    )
  val CORGI_B =
    listOf(
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFEFWWFEFO.",
      ".OFFWWWWFFO.",
      "..OFFFFFFO..",
      ".OFFFFWWWWOO",
      "..OFFFWWW.O.",
      ".OO......OO.",
      "............",
    )

  // 8x8 Pixel Teacup / Donut / Flower / Ball companion prop
  val PROP_DONUT =
    listOf(
      "..PPPP..",
      ".PPSSPP.",
      "PP.OO.PP",
      "PSO..OSP",
      "PP.OO.PP",
      ".PPSSPP.",
      "..OOOO..",
      "........",
    )

  val PROP_FLOWER =
    listOf(
      "..PPPP..",
      ".PPYYPP.",
      "PPYYYYPP",
      ".PPYYPP.",
      "..GGGG..",
      "...GG...",
      "..G..G..",
      "........",
    )

  val PROP_CUP =
    listOf(
      "..S..S..",
      "........",
      ".OOOOOO.",
      "OTTTTTTO",
      "OTTTTTTO",
      ".OOOOOO.",
      "........",
      "........",
    )
}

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

private fun spritePaletteFor(mode: AppThemeMode): Map<Char, Color> =
  when (mode) {
    AppThemeMode.DARK ->
      mapOf(
        'O' to Color(0xFF2B131C),
        'C' to Color(0xFFFFB84D),
        'W' to Color(0xFFFFE4C4),
        'E' to Color(0xFF1F0E14),
        'P' to Color(0xFFFF6B8B),
        'S' to Color(0xFF67E8D2),
      )
    AppThemeMode.LIGHT ->
      mapOf(
        'O' to Color(0xFF4F2B34),
        'W' to Color(0xFFFFF5EE),
        'P' to Color(0xFFFF7AA2),
        'E' to Color(0xFF25161A),
        'S' to Color(0xFF4F6BED),
        'T' to Color(0xFFFFDCE8),
      )
    AppThemeMode.DUCK_DETECTIVE ->
      mapOf(
        'O' to Color(0xFF291A0D),
        'H' to Color(0xFF7B5738),
        'Y' to Color(0xFFFFD056),
        'B' to Color(0xFFFF8F5A),
        'E' to Color(0xFF1A120A),
        'S' to Color(0xFF5AD8C7),
        'P' to Color(0xFFFFBF3F),
      )
    AppThemeMode.PINK_PURPLE_FLOWER ->
      mapOf(
        'O' to Color(0xFF2A1238),
        'Y' to Color(0xFFFFE16B),
        'W' to Color(0xFFFFE9F7),
        'E' to Color(0xFF1C0C26),
        'P' to Color(0xFFFF6EC7),
        'G' to Color(0xFF7CE8A8),
      )
    AppThemeMode.RAINY_FROG ->
      mapOf(
        'O' to Color(0xFF0E2921),
        'L' to Color(0xFF43A867),
        'G' to Color(0xFF6EEB94),
        'E' to Color(0xFF0C1E18),
        'P' to Color(0xFFFF96B8),
        'S' to Color(0xFF79D7FF),
        'T' to Color(0xFF79D7FF),
      )
    AppThemeMode.COZY_TEA_TIME ->
      mapOf(
        'O' to Color(0xFF3A2A1C),
        'B' to Color(0xFFC68B59),
        'E' to Color(0xFF261B12),
        'P' to Color(0xFFE58A98),
        'T' to Color(0xFF6BA878),
        'S' to Color(0xFFFFFFFF),
      )
    AppThemeMode.PIXEL_BAKERY ->
      mapOf(
        'O' to Color(0xFF331D14),
        'W' to Color(0xFFFFF8F0),
        'C' to Color(0xFFE6A164),
        'E' to Color(0xFF23130D),
        'P' to Color(0xFFFF7A9E),
        'Y' to Color(0xFFFFC95C),
        'S' to Color(0xFFFFF1D6),
      )
    AppThemeMode.STARLIGHT_CAMPFIRE ->
      mapOf(
        'O' to Color(0xFF161C33),
        'F' to Color(0xFFFF883E),
        'W' to Color(0xFFFFF5E6),
        'E' to Color(0xFF121629),
        'Y' to Color(0xFFFFE074),
        'B' to Color(0xFF7D4F30),
        'S' to Color(0xFF7AD6FF),
      )
    AppThemeMode.SUNNY_PICNIC ->
      mapOf(
        'O' to Color(0xFF3B2416),
        'F' to Color(0xFFE59A49),
        'W' to Color(0xFFFFFBF4),
        'E' to Color(0xFF26180F),
        'P' to Color(0xFFE05A47),
        'G' to Color(0xFF3D9970),
        'Y' to Color(0xFFFFD859),
        'S' to Color(0xFFFFFFFF),
      )
  }

/**
 * Optional, non-interactive cute moving pixel sprites playing around the edges of the screen.
 * 100% hand-coded non-AI pixel art; zero touch interception.
 */
@Composable
fun PixelEdgeSpritesOverlay(
  themeMode: AppThemeMode,
  enabled: Boolean,
  modifier: Modifier = Modifier,
) {
  if (!enabled) return

  val transition = rememberInfiniteTransition(label = "pixel_edge_sprites")
  val patrolProgress by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 16_000, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "patrol_progress",
    )
  val framePhase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 900, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "frame_phase",
    )

  val palette = spritePaletteFor(themeMode)
  val useFrameB = framePhase >= 0.5f

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    if (w < 80f || h < 80f) return@Canvas

    val px = (minOf(w, h) * 0.0068f).coerceIn(2.6f, 4.4f)
    val bounceY = abs(sin(framePhase * PI.toFloat())) * (px * 1.4f)

    // Ping-pong horizontal stroll along the bottom edge (above system nav bar)
    val pingPong =
      if (patrolProgress < 0.5f) patrolProgress * 2f else (1f - patrolProgress) * 2f
    val movingRight = patrolProgress < 0.5f
    val marginX = 16.dp.toPx()
    val spriteW = 12f * px
    val travelSpan = (w - marginX * 2f - spriteW).coerceAtLeast(10f)
    val bottomEdgeY = h - 98.dp.toPx()
    val topEdgeY = 44.dp.toPx()

    val (mainA, mainB) =
      when (themeMode) {
        AppThemeMode.DARK -> PixelSpriteGrids.CAT_A to PixelSpriteGrids.CAT_B
        AppThemeMode.LIGHT -> PixelSpriteGrids.BUNNY_A to PixelSpriteGrids.BUNNY_B
        AppThemeMode.DUCK_DETECTIVE -> PixelSpriteGrids.DUCK_A to PixelSpriteGrids.DUCK_B
        AppThemeMode.PINK_PURPLE_FLOWER -> PixelSpriteGrids.BEE_A to PixelSpriteGrids.BEE_B
        AppThemeMode.RAINY_FROG -> PixelSpriteGrids.FROG_A to PixelSpriteGrids.FROG_B
        AppThemeMode.COZY_TEA_TIME -> PixelSpriteGrids.BEAR_A to PixelSpriteGrids.BEAR_B
        AppThemeMode.PIXEL_BAKERY -> PixelSpriteGrids.HAMSTER_A to PixelSpriteGrids.HAMSTER_B
        AppThemeMode.STARLIGHT_CAMPFIRE -> PixelSpriteGrids.FOX_A to PixelSpriteGrids.FOX_B
        AppThemeMode.SUNNY_PICNIC -> PixelSpriteGrids.CORGI_A to PixelSpriteGrids.CORGI_B
      }

    // Companion / cozy edge scene prop on the opposite edge
    val companionGrid =
      when (themeMode) {
        AppThemeMode.COZY_TEA_TIME -> if (useFrameB) PixelSpriteGrids.TEAPOT_B else PixelSpriteGrids.TEAPOT_A
        AppThemeMode.STARLIGHT_CAMPFIRE -> if (useFrameB) PixelSpriteGrids.FIRE_B else PixelSpriteGrids.FIRE_A
        AppThemeMode.PINK_PURPLE_FLOWER, AppThemeMode.SUNNY_PICNIC -> PixelSpriteGrids.PROP_FLOWER
        AppThemeMode.DARK, AppThemeMode.PIXEL_BAKERY -> PixelSpriteGrids.PROP_DONUT
        else -> PixelSpriteGrids.PROP_CUP
      }

    // Main cute pixel buddy strolling along bottom edge
    val walkerX = marginX + travelSpan * pingPong
    drawPixelGrid(
      grid = if (useFrameB) mainB else mainA,
      palette = palette,
      topLeft = Offset(walkerX, bottomEdgeY - bounceY),
      pixelSize = px,
      flipHorizontal = !movingRight,
      alpha = 0.90f,
    )

    // Secondary buddy / cozy scene item on top-right edge (e.g. tea time teapot, campfire, flower)
    val propX = w - marginX - (10f * px)
    drawPixelGrid(
      grid = companionGrid,
      palette = palette,
      topLeft = Offset(propX, topEdgeY + (if (useFrameB) px * 0.4f else 0f)),
      pixelSize = px * 0.92f,
      alpha = 0.85f,
    )

    // Playful tiny floating pixel sparkles / steam / raindrops near the edges
    val accent = palette['S'] ?: palette['P'] ?: palette['Y'] ?: Color.White
    val sparkleY = topEdgeY + (1f - framePhase) * 14f
    drawRect(
      color = accent.copy(alpha = 0.55f),
      topLeft = Offset(propX + 3f * px, sparkleY - 6f),
      size = Size(px, px),
    )
    drawRect(
      color = accent.copy(alpha = 0.45f),
      topLeft = Offset(walkerX + (if (movingRight) -px * 1.5f else spriteW + px * 0.5f), bottomEdgeY + 7f * px),
      size = Size(px, px),
    )
  }
}

/**
 * Interactive mini-preview banner for each theme showing its live colors AND its
 * animated non-AI pixel sprite scene (used in My Stash / Settings & Theme Studio).
 */
@Composable
fun ThemePixelPreviewStage(
  themeMode: AppThemeMode,
  showSprites: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val palette = colorSchemeForTheme(themeMode)
  val spriteColors = spritePaletteFor(themeMode)

  val transition = rememberInfiniteTransition(label = "preview_${themeMode.name}")
  val phase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1200, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "preview_phase",
    )
  val stroll by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 5200, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "preview_stroll",
    )

  Surface(
    modifier = modifier.fillMaxWidth().height(92.dp),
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

      // Animated non-AI pixel sprites playing along the preview edge
      if (showSprites) {
        val useB = phase >= 0.5f
        Canvas(modifier = Modifier.fillMaxSize()) {
          val px = 3.2f
          val bounce = abs(sin(phase * PI.toFloat())) * 3.5f
          val (mainA, mainB) =
            when (themeMode) {
              AppThemeMode.DARK -> PixelSpriteGrids.CAT_A to PixelSpriteGrids.CAT_B
              AppThemeMode.LIGHT -> PixelSpriteGrids.BUNNY_A to PixelSpriteGrids.BUNNY_B
              AppThemeMode.DUCK_DETECTIVE -> PixelSpriteGrids.DUCK_A to PixelSpriteGrids.DUCK_B
              AppThemeMode.PINK_PURPLE_FLOWER -> PixelSpriteGrids.BEE_A to PixelSpriteGrids.BEE_B
              AppThemeMode.RAINY_FROG -> PixelSpriteGrids.FROG_A to PixelSpriteGrids.FROG_B
              AppThemeMode.COZY_TEA_TIME -> PixelSpriteGrids.BEAR_A to PixelSpriteGrids.BEAR_B
              AppThemeMode.PIXEL_BAKERY -> PixelSpriteGrids.HAMSTER_A to PixelSpriteGrids.HAMSTER_B
              AppThemeMode.STARLIGHT_CAMPFIRE -> PixelSpriteGrids.FOX_A to PixelSpriteGrids.FOX_B
              AppThemeMode.SUNNY_PICNIC -> PixelSpriteGrids.CORGI_A to PixelSpriteGrids.CORGI_B
            }
          val prop =
            when (themeMode) {
              AppThemeMode.COZY_TEA_TIME -> if (useB) PixelSpriteGrids.TEAPOT_B else PixelSpriteGrids.TEAPOT_A
              AppThemeMode.STARLIGHT_CAMPFIRE -> if (useB) PixelSpriteGrids.FIRE_B else PixelSpriteGrids.FIRE_A
              AppThemeMode.PINK_PURPLE_FLOWER, AppThemeMode.SUNNY_PICNIC -> PixelSpriteGrids.PROP_FLOWER
              AppThemeMode.DARK, AppThemeMode.PIXEL_BAKERY -> PixelSpriteGrids.PROP_DONUT
              else -> PixelSpriteGrids.PROP_CUP
            }

          val x1 = 12f + (size.width - 96f).coerceAtLeast(10f) * stroll
          val y1 = size.height - (10f * px) - 4f - bounce
          drawPixelGrid(
            grid = if (useB) mainB else mainA,
            palette = spriteColors,
            topLeft = Offset(x1, y1),
            pixelSize = px,
            alpha = 0.96f,
          )
          drawPixelGrid(
            grid = prop,
            palette = spriteColors,
            topLeft = Offset(size.width - (10f * px) - 10f, size.height - (9f * px) - 4f),
            pixelSize = px,
            alpha = 0.94f,
          )
        }
      }
    }
  }
}
