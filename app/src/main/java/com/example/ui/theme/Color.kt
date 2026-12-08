package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ROYAL CLUB PRO Warm Peach & Navy-to-Magenta Design System Tokens
val MainBackground = Color(0xFFFDF8F2)       // Warm Ivory Screen Canvas (calm premium base)
val HeaderPeach = Color(0xFFFFF5EA)          // Soft Cream Sticky Header Canvas
val DrawerPeach = Color(0xFFFFFBF6)          // Near-White Warm Drawer Background
val DrawerActivePeach = Color(0xFFFBE9D8)    // Muted Apricot Active Drawer Row
val TickerPeach = Color(0xFFFFF3E3)          // Soft Apricot / Cream Highlight Strip
val BannerCream = Color(0xFFFFFAF1)          // Light Gold / Cream Brand Hero Banner
val CardBackground = Color(0xFFFFFFFF)       // Crisp Pure White Card & Row Surface
val SoftBackground = Color(0xFFFDF6EE)       // Soft Warm Cream Nested Cell Surface
val AuthInputFill = Color(0xFFFFFFFF)        // Clean White Auth Input Fill
val DarkSlateCard = Color(0xFF232732)        // Dark Slate/Charcoal Ticker & Wallet Header

val NavyGradientStart = Color(0xFF0B1F7A)    // Deep Navy / Royal Blue Gradient Start
val VioletGradientStart = Color(0xFF8E1988)  // Rich Royal Violet Midpoint
val MagentaGradientEnd = Color(0xFFD9167A)   // Hot Magenta / Pink Gradient End
val PrimaryPurple = Color(0xFF0B1F7A)        // Primary Navy-Royal Accent
val DarkPurple = Color(0xFF1A1542)           // High-Contrast Deep Navy-Indigo
val MagentaAccent = Color(0xFFD9167A)        // Hot Magenta Accent
val CrownPink = Color(0xFFE91E63)            // Hot Pink Stylized "R" Crest Accent
val CrownPinkBright = Color(0xFFFF1E78)      // Vivid Pink Crest Border End
val CrownRed = Color(0xFFE53935)             // Red Crest Border Start
val RoyalGold = Color(0xFFF59E0B)            // Amber / Gold Icon Badge & Accent
val BrightGold = Color(0xFFF6C84C)           // Golden Crown & Luminous Gold Highlight
val BlackBadge = Color(0xFF232732)           // Deep Charcoal Badge

val RoyalButtonGradient = Brush.horizontalGradient(
    colors = listOf(NavyGradientStart, VioletGradientStart, MagentaGradientEnd)
)

val RoyalMutedButtonGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF9C7B90), Color(0xFFC25C8E))
)

// Calm warm canvas wash used by auth / full-screen surfaces so large areas read
// as a soft gradient instead of a flat saturated block.
val RoyalCanvasBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFCF8), Color(0xFFFDF6EE), Color(0xFFFBF0E4))
)

// Luminous gold accent used for premium hero banners and crest rings.
val RoyalGoldGradient = Brush.linearGradient(
    colors = listOf(BrightGold, RoyalGold)
)

// Deep brand gradient used for high-emphasis hero surfaces (dark on ivory canvas).
val RoyalHeroGradient = Brush.linearGradient(
    colors = listOf(PrimaryPurple, VioletGradientStart, MagentaGradientEnd)
)

val RoyalBadgeBorderGradient = Brush.linearGradient(
    colors = listOf(CrownRed, CrownPinkBright)
)

val MainText = Color(0xFF1E1E24)             // High-Contrast Dark Charcoal Ink
val SecondaryText = Color(0xFF5D616E)        // Muted Slate Gray for Timestamps & Captions

// Card Borders & Shadows
val WarmOutline = Color(0xFFF0E3D6)          // Hairline Warm Ivory Card Border
val WarmDivider = Color(0xFFF3EBE3)          // Crisp Thin Warm Divider
val GoldOutline = Color(0xFFF59E0B)          // Amber-Gold Accent Border
val VipShadowTint = Color(0x1A0B1F7A)        // Subtle Navy Elevation Shadow Tint

// Supporting Semantic & Action Tokens
val GoldContainer = Color(0xFFFFF3DC)
val OnGoldContainer = Color(0xFF7A4800)
val PurpleContainer = Color(0xFFEDE7F6)      // Soft Lavender/Purple Icon & Lock Circle Surface
val OnPurpleContainer = Color(0xFF2E0F5E)
val EmeraldSuccess = Color(0xFF2E7D32)       // Positive / Success / Running Now Green
val EmeraldContainer = Color(0xFFE8F5E9)     // Success Mint Pill
val RoseError = Color(0xFFE11D48)            // Debit / Negative / Rejected Coral-Red
val RoseContainer = Color(0xFFFFEBEE)        // Debit / Error Soft Pill
val CoralHighlight = Color(0xFFF59E0B)       // Amber/Gold Highlight Figure
val AmberWarning = Color(0xFFF59E0B)
val AmberContainer = Color(0xFFFFF3E0)
val WhatsAppGreen = Color(0xFF25D366)
val TelegramBlue = Color(0xFF0284C7)

// Game Mode Category Gradient Endpoints
val ClassicStart = Color(0xFF0B1F7A)
val ClassicEnd = Color(0xFFD9167A)
val BulkStart = Color(0xFF0F766E)
val BulkEnd = Color(0xFF2E7D32)
val MotorStart = Color(0xFFF57C00)
val MotorEnd = Color(0xFFF59E0B)
val SpecialStart = Color(0xFFD32F2F)
val SpecialEnd = Color(0xFFD9167A)
val SangamStart = Color(0xFF1B5E20)
val SangamEnd = Color(0xFF2E7D32)
