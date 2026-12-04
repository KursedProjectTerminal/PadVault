package com.example.ui.components

import androidx.compose.ui.graphics.Color
import com.example.model.AppThemeMode

internal enum class SpriteMotionStyle {
  SPRINT_POUNCE,
  HIGH_HOP_FLIP,
  DETECTIVE_DASH,
  FIGURE8_SWOOP,
  PARABOLIC_LEAP,
  TEA_TIME_SCAMPER,
  BAKERY_TOSS,
  FIREFLY_CHASE,
  PICNIC_BALL_TOSS,
  GENTLE_HOP_GLIDE,
  SWIM_WAVE,
}

internal data class ThemeSpriteBundle(
  val primaryFrames: List<List<String>>,
  val companionFrames: List<List<String>>,
  val propFrames: List<List<String>>,
  val motionStyle: SpriteMotionStyle,
  val palette: Map<Char, Color>,
)

/**
 * Hand-coded, 100% non-AI 8-bit/16-bit pixel sprite sheets (Free / CC0 original pixel art).
 * Each theme features a primary animated character (4 action frames), an active companion
 * sprite (2-4 frames), and an interactive animated prop.
 */
internal object PixelSpriteCatalog {

  // --- Primary Sprites (12x10..12x11, 4 expressive action frames each) ---

  private val CAT_FRAMES = listOf(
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
    ),
    listOf(
      "..OO....OO..",
      ".OWWO..OWWO.",
      ".OCCCCCCCCO.",
      ".OCECPPCECO.",
      ".OCCCCCCCCO.",
      ".OCCCCCCCCOO",
      "..OCCCCCCOO.",
      ".OO......OO.",
      "............",
      "............",
    ),
    listOf(
      "............",
      "..OO....OO..",
      ".OWWO..OWWO.",
      ".OCCCCCCCCO.",
      ".OCECPPCECO.",
      ".OCCCCCCCCO.",
      ".OCCCCCCCCOO",
      "..OCCCCCC.O.",
      "...OO..OO...",
      "............",
    ),
    listOf(
      "..OO....OO..",
      ".OWWO..OWWO.",
      ".OCCCCCCCCO.",
      ".OCWCPPCECO.",
      ".OCCCCCCCCO.",
      "..OCCCCCCOO.",
      ".OCCCCCCCCOO",
      ".OO......OO.",
      "............",
      "............",
    ),
  )

  private val BUNNY_FRAMES = listOf(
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
    ),
    listOf(
      ".OO......OO.",
      ".OPO....OPO.",
      "..OWO..OWO..",
      ".OWWWWWWWWO.",
      ".OWEWPPWEWO.",
      ".OWWWWWWWWO.",
      ".OWWWWWWWWO.",
      "..OWWWWWWO..",
      ".OO......OO.",
      "............",
      "............",
    ),
    listOf(
      "...OO..OO...",
      "...OPOOPO...",
      "..OWWWWWWO..",
      ".OWEWPPWEWO.",
      ".OWWWWWWWWO.",
      ".OWWWWWWWWO.",
      "..OWWWWWWO..",
      "...OO..OO...",
      "............",
      "............",
      "............",
    ),
    listOf(
      "..OO....OO..",
      "..OPO..OPO..",
      "..OWO..OWO..",
      ".OWWWWWWWWO.",
      ".OWPWPPWPWO.",
      ".OWWWWWWWWO.",
      "..OWWWWWWO..",
      ".OWWWWWWWWO.",
      ".OO......OO.",
      "............",
      "............",
    ),
  )

  private val DUCK_FRAMES = listOf(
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
    ),
    listOf(
      "...OOOOOO...",
      "..OHHHHHHO..",
      ".OYYYYYYYYO.",
      ".OYEYYBBBB..",
      ".OYYYYBBBB..",
      ".OYYYYYYYYO.",
      "..OYYYYYYO..",
      "..OO....OO..",
      "............",
      "............",
    ),
    listOf(
      "....OOOOOO..",
      "...OHHHHHHO.",
      "..OYYYYYYYYO",
      "..OYEYYBBBB.",
      "..OYYYYBBBB.",
      "..OYYYYYYO..",
      ".OYYYYYYYYO.",
      "...OO..OO...",
      "............",
      "............",
    ),
    listOf(
      "...OOOOOO...",
      "..OHHHHHHO..",
      ".OYYYYYYYYO.",
      ".OYEYYBBBB..",
      ".OYYYYBBBB..",
      "..OYYYYYYO..",
      ".OYYYYYYYYO.",
      "..OO....OO..",
      "............",
      "............",
    ),
  )

  private val BEE_FRAMES = listOf(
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
    ),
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
    ),
    listOf(
      ".WWW....WWW.",
      "..WW....WW..",
      "..OYYYYYYO..",
      ".OYEYOYEYYO.",
      ".OYYOYYOYYO.",
      ".OYYOYYOYYO.",
      "..OYYYYYYO..",
      "....OOOO....",
      "............",
      "............",
    ),
    listOf(
      "....WWWW....",
      "..WW....WW..",
      "..OYYYYYYO..",
      ".OYEYOYEYYO.",
      ".OYYOYYOYYO.",
      ".OYYOYYOYYO.",
      "..OYYYYYYO..",
      "....OOOO....",
      "............",
      "............",
    ),
  )

  private val FROG_FRAMES = listOf(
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
    ),
    listOf(
      "..OOOOOOOO..",
      ".OLLLLLLLL..",
      "..OGG..GGO..",
      ".OGEG..GEGO.",
      ".OGGGGGGGGO.",
      ".OGPPGGPPGO.",
      "..OGGGGGGO..",
      ".OG......GO.",
      "OO........OO",
      "............",
    ),
    listOf(
      "...OOOOOO...",
      "..OLLLLLL...",
      "..OGG..GGO..",
      ".OGEG..GEGO.",
      ".OGGGGGGGGO.",
      ".OGPPGGPPGO.",
      ".OGGGGGGGGO.",
      "..OOG..GOO..",
      "............",
      "............",
    ),
    listOf(
      "..OOOOOOOO..",
      ".OLLLLLLLL..",
      "..OGG..GGO..",
      ".OGEG..GEGO.",
      ".OGGGGGGGGO.",
      ".OGPPGGPPGO.",
      "..OGGGGGGO..",
      "..OO....OO..",
      "............",
      "............",
    ),
  )

  private val BEAR_FRAMES = listOf(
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
    ),
    listOf(
      ".OO......OO.",
      "OBBOOOOOOBBO",
      ".OBBBBBBBBO.",
      ".OBEBPPBEBO.",
      ".OBBBBBBBBO.",
      ".OBBTTTTBBO.",
      ".OBBTTTTBBO.",
      "..OBBBBBBO..",
      ".OO......OO.",
      "............",
    ),
    listOf(
      ".OO......OO.",
      "OBBOOOOOOBBO",
      ".OBBBBBBBBO.",
      ".OBPBPPBPBO.",
      ".OBBBBBBBBO.",
      "..OBBBBBBO..",
      ".OBBTTTTBBO.",
      "..OBBBBBBO..",
      "...OO..OO...",
      "............",
    ),
    listOf(
      ".OO......OO.",
      "OBBOOOOOOBBO",
      ".OBBBBBBBBO.",
      ".OBEBPPBEBO.",
      ".OBBBBBBBBO.",
      ".OBBTTTTBBO.",
      "..OBBBBBBO..",
      "..OO....OO..",
      "............",
      "............",
    ),
  )

  private val HAMSTER_FRAMES = listOf(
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
    ),
    listOf(
      "..WWWWWWWW..",
      "...WWWWWW...",
      ".OCCCCCCCCO.",
      ".OCECPPCECO.",
      ".OCCCCCCCCO.",
      ".OCWYYYYWCO.",
      ".OCWWWWWCCO.",
      "..OCCCCCCOO.",
      ".OO......OO.",
      "............",
    ),
    listOf(
      "...WWWWWW...",
      "..WWWWWWWW..",
      ".OCCCCCCCCO.",
      ".OCPCPPCPCO.",
      ".OCCCCCCCCO.",
      "O.CWWWWWCC.O",
      "..OWYYYYWO..",
      "..OCCCCCCOO.",
      "...OO..OO...",
      "............",
    ),
    listOf(
      "...WWWWWW...",
      "..WWWWWWWW..",
      ".OCCCCCCCCO.",
      ".OCECPPCECO.",
      ".OCCCCCCCCO.",
      ".OCWWWWWCCO.",
      ".OCWYYYYWCO.",
      "..OO....OO..",
      "............",
      "............",
    ),
  )

  private val FOX_FRAMES = listOf(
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
    ),
    listOf(
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFEFWWFEFO.",
      ".OFFWWWWFFO.",
      ".OFFFFFFFFWO",
      "..OFFFFFFOO.",
      ".OO......OO.",
      "............",
      "............",
    ),
    listOf(
      "............",
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFEFWWFEFO.",
      ".OFFWWWWFFO.",
      ".OFFFFFFFFWO",
      "..OFFFFFFOO.",
      "...OO..OO...",
      "............",
    ),
    listOf(
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFWFWWFWFO.",
      ".OFFWWWWFFO.",
      "..OFFFFFFOO.",
      ".OFFFFFFFFWO",
      ".OO......OO.",
      "............",
      "............",
    ),
  )

  private val CORGI_FRAMES = listOf(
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
    ),
    listOf(
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFEFWWFEFO.",
      ".OFFWWWWFFO.",
      ".OFFFFWWWWOO",
      "..OFFFWWW.O.",
      ".OO......OO.",
      "............",
      "............",
    ),
    listOf(
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFPFWWFPFO.",
      ".OFFWWWWFFO.",
      "..OFFFFFFO..",
      ".OFFFFWWWWOO",
      "..OO....OO..",
      "............",
      "............",
    ),
    listOf(
      ".OO......OO.",
      ".OFO....OFO.",
      ".OFFFFFFFFO.",
      ".OFEFWWFEFO.",
      ".OFFWWWWFFO.",
      ".OFFFFWWWWOO",
      ".OFFFFWWWW.O",
      "...OO..OO...",
      "............",
      "............",
    ),
  )

  // --- Plain Eye-Ease Theme Sprites (Calm yet actively animated!) ---

  // Quiet Owl (Plain Soft Slate) — blinks, ruffles wings, hops
  private val OWL_FRAMES = listOf(
    listOf(
      "..OO....OO..",
      ".OBBOOOOBBO.",
      ".OBBBBBBBBO.",
      ".OBWEYYEWBO.",
      ".OBWWYYWWBO.",
      ".OBBWWWWBBO.",
      ".OBWWWWWWBO.",
      "..OBBBBBBO..",
      "...YY..YY...",
      "............",
    ),
    listOf(
      "..OO....OO..",
      ".OBBOOOOBBO.",
      ".OBBBBBBBBO.",
      ".OBWEYYEWBO.",
      ".OBWWYYWWBO.",
      "OBBBWWWWBBBO",
      "OB.WWWWWW.BO",
      "..OBBBBBBO..",
      "..YY....YY..",
      "............",
    ),
    listOf(
      "..OO....OO..",
      ".OBBOOOOBBO.",
      ".OBBBBBBBBO.",
      ".OBBYYYYBBO.",
      ".OBWWYYWWBO.",
      ".OBBWWWWBBO.",
      ".OBWWWWWWBO.",
      "..OBBBBBBO..",
      "...YY..YY...",
      "............",
    ),
    listOf(
      "..OO....OO..",
      ".OBBOOOOBBO.",
      ".OBBBBBBBBO.",
      ".OBWEYYEWBO.",
      ".OBWWYYWWBO.",
      ".OBBWWWWBBO.",
      "..OBWWWWBO..",
      "..YY....YY..",
      "............",
      "............",
    ),
  )

  // Sleepy Snail (Plain Dim Charcoal) — stretches eyestalks & glides smoothly
  private val SNAIL_FRAMES = listOf(
    listOf(
      "........O.O.",
      "..OOOO..B.B.",
      ".OSSSSO..BB.",
      "OSSTTTTO.BB.",
      "OSTOOSTOBBBO",
      "OSSTTTTOBBBO",
      ".OSSSSOBBBBO",
      ".OBBBBBBBBBO",
      "..OOOOOOOOO.",
      "............",
    ),
    listOf(
      ".........O.O",
      "..OOOO...B.B",
      ".OSSSSO..BB.",
      "OSSTTTTO.BB.",
      "OSTOOSTOBBBO",
      "OSSTTTTOBBBO",
      ".OSSSSOBBBBO",
      "OBBBBBBBBBBO",
      ".OOOOOOOOOO.",
      "............",
    ),
    listOf(
      "........O.O.",
      "...OOOO.B.B.",
      "..OSSSSO.BB.",
      ".OSSTTTTOBB.",
      ".OSTOOSTOBBO",
      ".OSSTTTTOBBO",
      ".OSSSSOBBBBO",
      ".OBBBBBBBBBO",
      "..OOOOOOOOO.",
      "............",
    ),
    listOf(
      ".......O.O..",
      "..OOOO..B.B.",
      ".OSSSSO..BB.",
      "OSSTTTTO.BB.",
      "OSTOOSTOBBBO",
      "OSSTTTTOBBBO",
      ".OSSSSOBBBBO",
      ".OBBBBBBBBBO",
      "..OOOOOOOOO.",
      "............",
    ),
  )

  // Origami Paper Crane (Plain Warm Paper) — smooth flapping wings
  private val CRANE_FRAMES = listOf(
    listOf(
      "...OO.......",
      "..OWWO......",
      ".OWWWWO...OO",
      "..OWWWWO.OWO",
      "...OWWWWWWO.",
      ".OOOWWWWWWO.",
      "OWWWWWWWWW..",
      "..OOOOOOOO..",
      "............",
      "............",
    ),
    listOf(
      "............",
      "..........OO",
      "....OOOO.OWO",
      "..OWWWWWWO..",
      ".OWWWWWWWWO.",
      "OWWWWWWWWW..",
      "..OWWWWO....",
      "...OOOO.....",
      "............",
      "............",
    ),
    listOf(
      "............",
      "..........OO",
      ".........OWO",
      "..OOOOOOWWO.",
      ".OWWWWWWWWO.",
      "OWWWWWWWWO..",
      "..OWWWWO....",
      "...OWWO.....",
      "....OO......",
      "............",
    ),
    listOf(
      "....OO......",
      "...OWWO...OO",
      "..OWWWWO.OWO",
      "..OWWWWWWO..",
      ".OWWWWWWWWO.",
      "OWWWWWWWWW..",
      "..OOOOOOOO..",
      "............",
      "............",
      "............",
    ),
  )

  // Pebble Turtle (Plain Soft Sage) — rhythmic leg walk & head bob
  private val TURTLE_FRAMES = listOf(
    listOf(
      "............",
      "...OOOOOO...",
      "..OGGLLGGO..",
      ".OGLLGGLLGO.",
      ".OGGGGGGGGO.",
      "OOGGGGGGGGOO",
      "OGGGGGGGGGGO",
      ".OO..OO..OO.",
      "............",
      "............",
    ),
    listOf(
      "............",
      "...OOOOOO...",
      "..OGGLLGGO..",
      ".OGLLGGLLGO.",
      ".OGGGGGGGGOO",
      "OOGGGGGGGGGO",
      ".OGGGGGGGGO.",
      "..OO....OO..",
      "............",
      "............",
    ),
    listOf(
      "............",
      "...OOOOOO...",
      "..OGGLLGGO..",
      ".OGLLGGLLGO.",
      ".OGGGGGGGGO.",
      "OOGGGGGGGGOO",
      "OGGGGGGGGGGO",
      ".OO....OO...",
      "............",
      "............",
    ),
    listOf(
      "............",
      "...OOOOOO...",
      "..OGGLLGGO..",
      ".OGLLGGLLGO.",
      ".OGGGGGGGGOO",
      "OOGGGGGGGGGO",
      ".OGGGGGGGGO.",
      "...OO..OO...",
      "............",
      "............",
    ),
  )

  // Zen Koi (Plain Cool Mist) — flowing tail swish
  private val KOI_FRAMES = listOf(
    listOf(
      "............",
      "....OOOOO...",
      "..OOWWWWWOO.",
      ".OOWPPWWWEWO",
      "O.OWPPWWWWWO",
      "OO.OWWWWWWO.",
      "O...OOOOOO..",
      "............",
      "............",
      "............",
    ),
    listOf(
      "............",
      "....OOOOO...",
      "O.OOWWWWWOO.",
      "OOOWPPWWWEWO",
      "..OWPPWWWWWO",
      "...OWWWWWWO.",
      "....OOOOOO..",
      "............",
      "............",
      "............",
    ),
    listOf(
      "............",
      "....OOOOO...",
      "..OOWWWWWOO.",
      "..OWPPWWWEWO",
      "OOOWPPWWWWWO",
      "O..OWWWWWWO.",
      "....OOOOOO..",
      "............",
      "............",
      "............",
    ),
    listOf(
      "............",
      "....OOOOO...",
      "..OOWWWWWOO.",
      ".OOWPPWWWEWO",
      "O.OWPPWWWWWO",
      "..OOWWWWWWO.",
      "....OOOOOO..",
      "............",
      "............",
      "............",
    ),
  )

  // --- Active Companion Sprites (8x7 / 9x7 — fluttering, darting, scampering!) ---

  private val BUTTERFLY_COMPANION = listOf(
    listOf(
      ".PP..PP.",
      "PPP..PPP",
      "PPPOOPPP",
      ".PP..PP.",
      "........",
      "........",
    ),
    listOf(
      "........",
      "..P..P..",
      ".PPOOPP.",
      "..P..P..",
      "........",
      "........",
    ),
  )

  private val DRAGONFLY_COMPANION = listOf(
    listOf(
      "..WW..WW..",
      ".WWWWWWWW.",
      "OSSSSSSSSO",
      "..WW..WW..",
      "..........",
    ),
    listOf(
      "..........",
      "..WW..WW..",
      "OSSSSSSSSO",
      ".WWWWWWWW.",
      "..........",
    ),
  )

  private val MINI_CHICK_COMPANION = listOf(
    listOf(
      "..OOOO..",
      ".OYYYYO.",
      ".OYEYYBB",
      ".OYYYYO.",
      "..O..O..",
    ),
    listOf(
      "..OOOO..",
      ".OYYYYO.",
      ".OYEYYBB",
      ".OYYYYO.",
      ".O....O.",
    ),
  )

  private val MINI_KITTEN_COMPANION = listOf(
    listOf(
      ".O....O.",
      "OWO..OWO",
      "OWWWWWWO",
      "OWEWWWEW",
      ".OWWWWO.",
      "..O..O..",
    ),
    listOf(
      ".O....O.",
      "OWO..OWO",
      "OWWWWWWO",
      "OWEWWWEW",
      ".OWWWWO.",
      ".O....O.",
    ),
  )

  private val MINI_HOUND_COMPANION = listOf(
    listOf(
      "OO....OO",
      "OBOOOOOB",
      ".OBBBBO.",
      ".OBEBBBO",
      "..OBBBO.",
      ".O....O.",
    ),
    listOf(
      "OO....OO",
      "OBOOOOOB",
      ".OBBBBO.",
      ".OBEBBBO",
      ".OBBBBO.",
      "..O..O..",
    ),
  )

  private val FIREFLY_COMPANION = listOf(
    listOf(
      "..WW..",
      ".WYYW.",
      "..YY..",
      "......",
    ),
    listOf(
      "......",
      "..YY..",
      ".WYYW.",
      "..WW..",
    ),
  )

  // --- Animated Props ---

  private val TEAPOT_PROP = listOf(
    listOf(
      "...S..S...",
      "....S.....",
      "...OOOO...",
      ".OOTTTTOO.",
      "O.OTTTTTOO",
      "O.OTTTTTO.",
      "..OTTTTTO.",
      "...OOOOO..",
    ),
    listOf(
      "....S.....",
      "...S..S...",
      "...OOOO...",
      ".OOTTTTOO.",
      "O.OTTTTTOO",
      "O.OTTTTTO.",
      "..OTTTTTO.",
      "...OOOOO..",
    ),
  )

  private val FIRE_PROP = listOf(
    listOf(
      "....YY....",
      "...YFFY...",
      "..YFFFFY..",
      "..FFYYFF..",
      ".OFFYYFFO.",
      "..OOOOOO..",
      ".OBBBBBBO.",
      "OBB....BBO",
    ),
    listOf(
      "...Y..Y...",
      "...FFFF...",
      "..FFYYFF..",
      ".YFFYYFFY.",
      "..OFFFFFO.",
      "..OOOOOO..",
      ".OBBBBBBO.",
      "OBB....BBO",
    ),
  )

  private val BALL_PROP = listOf(
    listOf(
      "..PPPP..",
      ".PPYYPP.",
      "PPYYYYPP",
      "PPWWWWPP",
      ".PPWWPP.",
      "..PPPP..",
    ),
    listOf(
      "..YYYY..",
      ".YYWWYY.",
      "YYWWWWYY",
      "YYPPPPYY",
      ".YYPPYY.",
      "..YYYY..",
    ),
  )

  private val DONUT_PROP = listOf(
    listOf(
      "..PPPP..",
      ".PPSSPP.",
      "PP.OO.PP",
      "PSO..OSP",
      "PP.OO.PP",
      ".PPSSPP.",
      "..OOOO..",
    ),
    listOf(
      "..PPPP..",
      ".PSPPPS.",
      "PP.OO.PP",
      "PP.OO.PP",
      "PS.OO.SP",
      ".PPSSPP.",
      "..OOOO..",
    ),
  )

  private val FLOWER_PROP = listOf(
    listOf(
      "..PPPP..",
      ".PPYYPP.",
      "PPYYYYPP",
      ".PPYYPP.",
      "..GGGG..",
      "...GG...",
      "..G..G..",
    ),
    listOf(
      ".P.PP.P.",
      ".PPYYPP.",
      "PPYYYYPP",
      ".PPYYPP.",
      "..GGGG..",
      "...GG...",
      "..G..G..",
    ),
  )

  private val CUP_PROP = listOf(
    listOf(
      "..S..S..",
      "........",
      ".OOOOOO.",
      "OTTTTTTO",
      "OTTTTTTO",
      ".OOOOOO.",
    ),
    listOf(
      "....S...",
      "..S.....",
      ".OOOOOO.",
      "OTTTTTTO",
      "OTTTTTTO",
      ".OOOOOO.",
    ),
  )

  fun bundleFor(mode: AppThemeMode): ThemeSpriteBundle =
    when (mode) {
      AppThemeMode.PLAIN_SLATE_DARK ->
        ThemeSpriteBundle(
          primaryFrames = OWL_FRAMES,
          companionFrames = BUTTERFLY_COMPANION,
          propFrames = CUP_PROP,
          motionStyle = SpriteMotionStyle.GENTLE_HOP_GLIDE,
          palette = mapOf(
            'O' to Color(0xFF1F2428),
            'B' to Color(0xFF7E97A6),
            'W' to Color(0xFFD0D8DE),
            'E' to Color(0xFF1A1E21),
            'Y' to Color(0xFFC2B28A),
            'P' to Color(0xFF9EB5A5),
            'S' to Color(0xFFA8BAC4),
            'T' to Color(0xFF6B8594),
          ),
        )
      AppThemeMode.PLAIN_AMOLED_NIGHT ->
        ThemeSpriteBundle(
          primaryFrames = SNAIL_FRAMES,
          companionFrames = FIREFLY_COMPANION,
          propFrames = CUP_PROP,
          motionStyle = SpriteMotionStyle.GENTLE_HOP_GLIDE,
          palette = mapOf(
            'O' to Color(0xFF24221E),
            'S' to Color(0xFFB39C74),
            'T' to Color(0xFF8C7958),
            'B' to Color(0xFFA3A89C),
            'W' to Color(0xFFD8D2C5),
            'Y' to Color(0xFFC9B47E),
          ),
        )
      AppThemeMode.PLAIN_WARM_PAPER ->
        ThemeSpriteBundle(
          primaryFrames = CRANE_FRAMES,
          companionFrames = MINI_KITTEN_COMPANION,
          propFrames = CUP_PROP,
          motionStyle = SpriteMotionStyle.FIGURE8_SWOOP,
          palette = mapOf(
            'O' to Color(0xFF474139),
            'W' to Color(0xFFFDFBF6),
            'E' to Color(0xFF2D2A26),
            'S' to Color(0xFF7D634A),
            'T' to Color(0xFF546B5E),
          ),
        )
      AppThemeMode.PLAIN_SOFT_SAGE ->
        ThemeSpriteBundle(
          primaryFrames = TURTLE_FRAMES,
          companionFrames = DRAGONFLY_COMPANION,
          propFrames = FLOWER_PROP,
          motionStyle = SpriteMotionStyle.GENTLE_HOP_GLIDE,
          palette = mapOf(
            'O' to Color(0xFF2B3B31),
            'G' to Color(0xFF587F6A),
            'L' to Color(0xFF88AD98),
            'W' to Color(0xFFEBF2EE),
            'S' to Color(0xFF5C6E78),
            'P' to Color(0xFF8BA096),
            'Y' to Color(0xFFC2B48F),
          ),
        )
      AppThemeMode.PLAIN_COOL_MIST ->
        ThemeSpriteBundle(
          primaryFrames = KOI_FRAMES,
          companionFrames = DRAGONFLY_COMPANION,
          propFrames = CUP_PROP,
          motionStyle = SpriteMotionStyle.SWIM_WAVE,
          palette = mapOf(
            'O' to Color(0xFF2E3A47),
            'W' to Color(0xFFF2F6FA),
            'P' to Color(0xFF6B89A6),
            'E' to Color(0xFF1E252D),
            'S' to Color(0xFF57736A),
            'T' to Color(0xFF829CB5),
          ),
        )
      AppThemeMode.DARK ->
        ThemeSpriteBundle(
          primaryFrames = CAT_FRAMES,
          companionFrames = MINI_KITTEN_COMPANION,
          propFrames = DONUT_PROP,
          motionStyle = SpriteMotionStyle.SPRINT_POUNCE,
          palette = mapOf(
            'O' to Color(0xFF2B131C),
            'C' to Color(0xFFFFB84D),
            'W' to Color(0xFFFFE4C4),
            'E' to Color(0xFF1F0E14),
            'P' to Color(0xFFFF6B8B),
            'S' to Color(0xFF67E8D2),
          ),
        )
      AppThemeMode.LIGHT ->
        ThemeSpriteBundle(
          primaryFrames = BUNNY_FRAMES,
          companionFrames = MINI_CHICK_COMPANION,
          propFrames = BALL_PROP,
          motionStyle = SpriteMotionStyle.HIGH_HOP_FLIP,
          palette = mapOf(
            'O' to Color(0xFF4F2B34),
            'W' to Color(0xFFFFF5EE),
            'P' to Color(0xFFFF7AA2),
            'E' to Color(0xFF25161A),
            'Y' to Color(0xFFFFD35C),
            'B' to Color(0xFFFF8A4D),
            'S' to Color(0xFF4F6BED),
            'T' to Color(0xFFFFDCE8),
          ),
        )
      AppThemeMode.DUCK_DETECTIVE ->
        ThemeSpriteBundle(
          primaryFrames = DUCK_FRAMES,
          companionFrames = MINI_HOUND_COMPANION,
          propFrames = CUP_PROP,
          motionStyle = SpriteMotionStyle.DETECTIVE_DASH,
          palette = mapOf(
            'O' to Color(0xFF291A0D),
            'H' to Color(0xFF7B5738),
            'Y' to Color(0xFFFFD056),
            'B' to Color(0xFFFF8F5A),
            'E' to Color(0xFF1A120A),
            'S' to Color(0xFF5AD8C7),
            'P' to Color(0xFFFFBF3F),
            'T' to Color(0xFF5AD8C7),
          ),
        )
      AppThemeMode.PINK_PURPLE_FLOWER ->
        ThemeSpriteBundle(
          primaryFrames = BEE_FRAMES,
          companionFrames = BUTTERFLY_COMPANION,
          propFrames = FLOWER_PROP,
          motionStyle = SpriteMotionStyle.FIGURE8_SWOOP,
          palette = mapOf(
            'O' to Color(0xFF2A1238),
            'Y' to Color(0xFFFFE16B),
            'W' to Color(0xFFFFE9F7),
            'E' to Color(0xFF1C0C26),
            'P' to Color(0xFFFF6EC7),
            'G' to Color(0xFF7CE8A8),
            'S' to Color(0xFFC484FC),
          ),
        )
      AppThemeMode.RAINY_FROG ->
        ThemeSpriteBundle(
          primaryFrames = FROG_FRAMES,
          companionFrames = DRAGONFLY_COMPANION,
          propFrames = CUP_PROP,
          motionStyle = SpriteMotionStyle.PARABOLIC_LEAP,
          palette = mapOf(
            'O' to Color(0xFF0E2921),
            'L' to Color(0xFF43A867),
            'G' to Color(0xFF6EEB94),
            'E' to Color(0xFF0C1E18),
            'P' to Color(0xFFFF96B8),
            'W' to Color(0xFFD6FAFF),
            'S' to Color(0xFF79D7FF),
            'T' to Color(0xFF79D7FF),
          ),
        )
      AppThemeMode.COZY_TEA_TIME ->
        ThemeSpriteBundle(
          primaryFrames = BEAR_FRAMES,
          companionFrames = MINI_KITTEN_COMPANION,
          propFrames = TEAPOT_PROP,
          motionStyle = SpriteMotionStyle.TEA_TIME_SCAMPER,
          palette = mapOf(
            'O' to Color(0xFF3A2A1C),
            'B' to Color(0xFFC68B59),
            'W' to Color(0xFFFFF4E6),
            'E' to Color(0xFF261B12),
            'P' to Color(0xFFE58A98),
            'T' to Color(0xFF6BA878),
            'S' to Color(0xFFFFFFFF),
          ),
        )
      AppThemeMode.PIXEL_BAKERY ->
        ThemeSpriteBundle(
          primaryFrames = HAMSTER_FRAMES,
          companionFrames = MINI_KITTEN_COMPANION,
          propFrames = DONUT_PROP,
          motionStyle = SpriteMotionStyle.BAKERY_TOSS,
          palette = mapOf(
            'O' to Color(0xFF331D14),
            'W' to Color(0xFFFFF8F0),
            'C' to Color(0xFFE6A164),
            'E' to Color(0xFF23130D),
            'P' to Color(0xFFFF7A9E),
            'Y' to Color(0xFFFFC95C),
            'S' to Color(0xFFFFF1D6),
          ),
        )
      AppThemeMode.STARLIGHT_CAMPFIRE ->
        ThemeSpriteBundle(
          primaryFrames = FOX_FRAMES,
          companionFrames = FIREFLY_COMPANION,
          propFrames = FIRE_PROP,
          motionStyle = SpriteMotionStyle.FIREFLY_CHASE,
          palette = mapOf(
            'O' to Color(0xFF161C33),
            'F' to Color(0xFFFF883E),
            'W' to Color(0xFFFFF5E6),
            'E' to Color(0xFF121629),
            'Y' to Color(0xFFFFE074),
            'B' to Color(0xFF7D4F30),
            'S' to Color(0xFF7AD6FF),
          ),
        )
      AppThemeMode.SUNNY_PICNIC ->
        ThemeSpriteBundle(
          primaryFrames = CORGI_FRAMES,
          companionFrames = MINI_CHICK_COMPANION,
          propFrames = BALL_PROP,
          motionStyle = SpriteMotionStyle.PICNIC_BALL_TOSS,
          palette = mapOf(
            'O' to Color(0xFF3B2416),
            'F' to Color(0xFFE59A49),
            'W' to Color(0xFFFFFBF4),
            'E' to Color(0xFF26180F),
            'P' to Color(0xFFE05A47),
            'G' to Color(0xFF3D9970),
            'Y' to Color(0xFFFFD859),
            'B' to Color(0xFFFF8F40),
            'S' to Color(0xFFFFFFFF),
          ),
        )
    }
}
