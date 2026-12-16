package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ROYAL CLUB PRO — "Aurora Royal" design tokens.
// Cool porcelain canvas, midnight-ink text and an electric indigo → violet → magenta
// brand flow with restrained gold. Every screen reads these tokens, so a change here
// restyles the whole app at once.

// ---------------------------------------------------------------------------
// Canvas & surfaces
// ---------------------------------------------------------------------------
val MainBackground: Color get() = dk(Color(0xFFFBD9AF), Color(0xFF141A2A))       // Home peach screen canvas
val HeaderPeach: Color get() = dk(Color(0xFFFBFCFE), Color(0xFF1E2740))          // Frosted header canvas
val DrawerPeach: Color get() = dk(Color(0xFFFDFDFF), Color(0xFF141A2A))          // Near-white drawer surface
val DrawerActivePeach: Color get() = dk(Color(0xFFEEF0FF), Color(0xFF2A3450))    // Lavender active drawer row
val TickerPeach: Color get() = dk(Color(0xFFEEF1FC), Color(0xFF232C49))          // Soft indigo highlight strip
val BannerCream: Color get() = dk(Color(0xFFF8FAFF), Color(0xFF1E2740))          // Brand hero banner wash
val CardBackground: Color get() = dk(Color(0xFFFFFFFF), Color(0xFF1E2740))       // Pure white card surface
val SoftBackground: Color get() = dk(Color(0xFFF3F5FC), Color(0xFF232C49))       // Nested cell surface
val AuthInputFill: Color get() = dk(Color(0xFFFFFFFF), Color(0xFF1E2740))        // Auth input fill
val DarkSlateCard = Color(0xFF0D1226)        // Midnight ink card / ticker

// Glass + hairline tokens used by the upgraded cards, headers and dock.
val GlassSurface: Color get() = dk(Color(0xF2FFFFFF), Color(0xF2202A45))         // Translucent frosted panel
val GlassStroke = Color(0x140B1020)          // Cool hairline on glass
val AuroraLine = Color(0x336D28D9)           // Violet hairline accent
val SoftShadowTint = Color(0x14202B5E)       // Ambient elevation tint

// ---------------------------------------------------------------------------
// Brand accent ramp
// ---------------------------------------------------------------------------
val NavyGradientStart = Color(0xFF111A4D)    // Deep midnight indigo
val VioletGradientStart = Color(0xFF5B21B6)  // Electric royal violet
val MagentaGradientEnd = Color(0xFFD81B60)   // Signature magenta
val PrimaryPurple = Color(0xFF151E5C)        // Primary midnight accent
val PurpleInk: Color get() = dk(PrimaryPurple, Color(0xFFC7D2FE))   // Accent text/icon ink on cards
val VioletInk: Color get() = dk(VioletGradientStart, Color(0xFFC4B5FD))
val DarkPurple = Color(0xFF191353)           // Deep indigo
val MagentaAccent = Color(0xFFD81B60)        // Magenta accent
val AuroraBlue = Color(0xFF2563EB)           // Electric blue highlight
val AuroraCyan = Color(0xFF22D3EE)           // Cyan spark (small areas only)
val CrownPink = Color(0xFFE91E63)            // Crest accent
val CrownPinkBright = Color(0xFFF43F8E)      // Crest border end
val CrownRed = Color(0xFFE53935)             // Crest border start
val RoyalGold = Color(0xFFC8963E)            // Refined antique gold accent
val BrightGold = Color(0xFFF3D08A)           // Luminous gold highlight
val BlackBadge = Color(0xFF0D1226)           // Midnight badge

val RoyalButtonGradient = Brush.horizontalGradient(
    colors = listOf(NavyGradientStart, VioletGradientStart, MagentaGradientEnd)
)

val RoyalMutedButtonGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF8B8FA8), Color(0xFFB27AA0))
)

// ---------------------------------------------------------------------------
// HOME THEME — the single source of colour for the whole app.
// Every screen, header, button, icon, tab, loader, popup, switch and banner
// reads these tokens. Do not add new colour codes in screen files.
// ---------------------------------------------------------------------------
val HomePeachTop: Color get() = dk(Color(0xFFFBD9AF), Color(0xFF050814))
val HomePeachBottom: Color get() = dk(Color(0xFFF7C38D), Color(0xFF0A081C))
val HomeInk: Color get() = dk(Color(0xFF262626), Color(0xFFFFFFFF))
val HomeMutedInk: Color get() = dk(Color(0xFF5B5B5B), Color(0xFFB9C2D8))
val HomeOutline: Color get() = dk(Color(0xFFF0E2D0), Color(0xFF33405F))
val HomeLiveGreen: Color get() = dk(Color(0xFF118A44), Color(0xFF4ADE80))
val HomeClosedRed: Color get() = dk(Color(0xFFC62828), Color(0xFFF87171))
val HomeResultInk = Color(0xFF3B137A)
val HomeGold = Color(0xFFE2A82B)
val HomeGoldLight = Color(0xFFF7E3B4)
val HomeGoldDeep = Color(0xFFC98C1C)
val HomeGoldScript = Color(0xFFBE8420)
val HomeStripNavy = Color(0xFF191C2A)
val HomeNavyLight = Color(0xFF2A3450)
val HomeNavyDeep = Color(0xFF141A2A)

// Brand ramp used by Home buttons, badges and the play button.
val HomeBrandDeep = Color(0xFF53196F)
val HomeBrandMid = Color(0xFF8E1C8C)
val HomeBrandBright = Color(0xFFDF1F8C)
val HomePlayStart = Color(0xFFC2188B)
val HomePlayMid = Color(0xFF8E139C)
val HomePlayEnd = Color(0xFF4A148C)
val HomeIconStart = Color(0xFF5F1E8A)
val HomeIconMid = Color(0xFFB81C86)
val HomeIconEnd = Color(0xFFD91E8A)
val HomeMutedStart = Color(0xFF9E96AE)
val HomeMutedEnd = Color(0xFFBBB1C9)

val HomePeachWash: Brush get() = Brush.verticalGradient(
    colors = listOf(HomePeachTop, HomePeachBottom)
)

val HomeActionGradient = Brush.horizontalGradient(
    colors = listOf(HomeBrandDeep, HomeBrandMid, HomeBrandBright)
)

val HomeIconGradient = Brush.linearGradient(
    colors = listOf(HomeIconStart, HomeIconMid, HomeIconEnd)
)

val HomePlayGradient = Brush.linearGradient(
    colorStops = arrayOf(
        0f to HomePlayStart,
        0.55f to HomePlayMid,
        1f to HomePlayEnd
    )
)

val HomeIconGradientMuted = Brush.linearGradient(
    colors = listOf(HomeMutedStart, HomeMutedEnd)
)

// ---------------------------------------------------------------------------
// "Royal Club" peach screens — sampled from the reference app.
// ---------------------------------------------------------------------------
val PeachCanvasTop: Color get() = dk(Color(0xFFFBD9AF), Color(0xFF050814))
val PeachCanvasBottom: Color get() = dk(Color(0xFFF7C38D), Color(0xFF0A081C))
val PeachDrawerTop: Color get() = dk(Color(0xFFFDE7CE), Color(0xFF0B1026))
val PeachDrawerBottom: Color get() = dk(Color(0xFFFFFFFF), Color(0xFF170F3A))
val PeachInk: Color get() = dk(Color(0xFF1F1F1F), Color(0xFFFFFFFF))
val PeachMutedInk: Color get() = dk(Color(0xFF6E6E6E), Color(0xFFB9C2D8))
val PeachHairline: Color get() = dk(Color(0xFFEEDCC6), Color(0xFF33405F))
val PeachGold = Color(0xFFE2A82B)
val PeachSoftFill: Color get() = dk(Color(0xFFF1ECE4), Color(0xFF232C49))
val PeachCardWhite: Color get() = dk(Color(0xFFFFFFFF), Color(0xFF1E2740))

val PeachCanvasBrush: Brush get() = if (RoyalThemeMode.dark) DarkCanvasBrush else Brush.verticalGradient(
    colors = listOf(PeachCanvasTop, PeachCanvasBottom)
)

val PeachDrawerBrush: Brush get() = Brush.verticalGradient(
    colors = listOf(PeachDrawerTop, PeachDrawerBottom)
)

val PeachPillBrush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF2C1A6E), Color(0xFF7E1273), Color(0xFFD91E86))
)

// Cool porcelain wash for auth / full-screen surfaces.
val RoyalCanvasBrush: Brush get() = if (RoyalThemeMode.dark) DarkCanvasBrush else Brush.verticalGradient(
    colors = listOf(Color(0xFFFBFCFE), Color(0xFFF4F6FC), Color(0xFFEDF0FA))
)

// Luminous gold accent used for premium hero banners and crest rings.
val RoyalGoldGradient = Brush.linearGradient(
    colors = listOf(BrightGold, RoyalGold)
)

// Deep brand gradient used for high-emphasis hero surfaces.
val RoyalHeroGradient = Brush.linearGradient(
    colors = listOf(PrimaryPurple, VioletGradientStart, MagentaGradientEnd)
)

// Aurora sweep: cool blue → violet → magenta. Used sparingly for highlights.
val RoyalAuroraGradient = Brush.linearGradient(
    colors = listOf(AuroraBlue, VioletGradientStart, MagentaGradientEnd)
)

// Frosted panel gradient for cards and docks.
val RoyalGlassGradient: Brush get() = if (RoyalThemeMode.dark) Brush.verticalGradient(listOf(DarkCardColor, DarkCardAlt)) else Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFF9FAFE))
)

// Hairline gradient border for premium cards.
val RoyalCardBorderGradient = Brush.linearGradient(
    colors = listOf(Color(0x1F151E5C), Color(0x1F5B21B6), Color(0x1FD81B60))
)

val RoyalBadgeBorderGradient = Brush.linearGradient(
    colors = listOf(CrownRed, CrownPinkBright)
)

// ---------------------------------------------------------------------------
// Text
// ---------------------------------------------------------------------------
val MainText: Color get() = dk(Color(0xFF0F1428), Color(0xFFFFFFFF))             // Midnight ink, high contrast
val SecondaryText: Color get() = dk(Color(0xFF5A6178), Color(0xFFB9C2D8))        // Cool slate gray captions

// ---------------------------------------------------------------------------
// Borders, dividers & elevations
// ---------------------------------------------------------------------------
val WarmOutline: Color get() = dk(Color(0xFFE5E8F2), Color(0xFF33405F))          // Hairline card border
val WarmDivider: Color get() = dk(Color(0xFFEDEFF7), Color(0xFF2E3A59))          // Thin divider
val GoldOutline = Color(0xFFC8963E)          // Gold accent border
val VipShadowTint = Color(0x140F1428)        // Subtle indigo elevation tint

// ---------------------------------------------------------------------------
// Semantic & action tokens
// ---------------------------------------------------------------------------
val GoldContainer: Color get() = dk(Color(0xFFFFF6E4), Color(0xFF33291A))
val OnGoldContainer: Color get() = dk(Color(0xFF6B4700), Color(0xFFF3D08A))
val PurpleContainer: Color get() = dk(Color(0xFFECEAFE), Color(0xFF2A3450))      // Soft lavender icon surface
val OnPurpleContainer: Color get() = dk(Color(0xFF241A66), Color(0xFFE4E0FF))
val EmeraldSuccess: Color get() = dk(Color(0xFF0F8A4C), Color(0xFF4ADE80))       // Positive / success green
val EmeraldContainer: Color get() = dk(Color(0xFFE6F7EE), Color(0xFF12331F))     // Success mint pill
val RoseError: Color get() = dk(Color(0xFFDC2645), Color(0xFFF87171))            // Debit / negative coral-red
val RoseContainer: Color get() = dk(Color(0xFFFFECEF), Color(0xFF3A1820))        // Error soft pill
val CoralHighlight = Color(0xFFC8963E)       // Gold highlight figure
val AmberWarning: Color get() = dk(Color(0xFFC98A12), Color(0xFFFBBF24))
val AmberContainer: Color get() = dk(Color(0xFFFFF6E2), Color(0xFF3A2C12))
val WhatsAppGreen = Color(0xFF22C55E)
val TelegramBlue = Color(0xFF2563EB)

// ---------------------------------------------------------------------------
// Game mode category gradient endpoints
// ---------------------------------------------------------------------------
val ClassicStart = Color(0xFF111A4D)
val ClassicEnd = Color(0xFFD81B60)
val BulkStart = Color(0xFF0F766E)
val BulkEnd = Color(0xFF15803D)
val MotorStart = Color(0xFFEA7000)
val MotorEnd = Color(0xFFC8963E)
val SpecialStart = Color(0xFFC62828)
val SpecialEnd = Color(0xFFD81B60)
val SangamStart = Color(0xFF14532D)
val SangamEnd = Color(0xFF15803D)
