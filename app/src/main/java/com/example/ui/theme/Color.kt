package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ROYAL CLUB PRO Warm Peach & Violet-Magenta Design System Tokens
val MainBackground = Color(0xFFFBC692)       // Warm Peach / Soft Apricot Screen Canvas
val HeaderPeach = Color(0xFFFCCB9C)          // Warm Apricot Sticky Header Canvas
val TickerPeach = Color(0xFFFFE5CC)          // Soft Apricot Highlight Strip
val CardBackground = Color(0xFFFFFFFF)       // Crisp Pure White Card & Row Surface
val SoftBackground = Color(0xFFFFF4E8)       // Soft Warm Cream Nested Cell Surface

val VioletGradientStart = Color(0xFF2E0F5E)  // Deep Royal Violet / Indigo Gradient Start
val MagentaGradientEnd = Color(0xFFD81B60)   // Vivid Magenta / Pink Gradient End
val PrimaryPurple = Color(0xFF2E0F5E)        // Deep Royal Violet Primary
val DarkPurple = Color(0xFF2E0F5E)           // Deep Royal Violet-Indigo
val MagentaAccent = Color(0xFFD81B60)        // Vivid Magenta Accent
val RoyalGold = Color(0xFFF5A623)            // Warm Golden / Amber Icon Badge & Accent
val BrightGold = Color(0xFFFFCA58)           // Luminous Gold Highlight
val BlackBadge = Color(0xFF1A102B)           // Deep Charcoal-Indigo Badge

val RoyalButtonGradient = Brush.horizontalGradient(
    colors = listOf(VioletGradientStart, MagentaGradientEnd)
)

val MainText = Color(0xFF1E1E24)             // High-Contrast Dark Charcoal Ink
val SecondaryText = Color(0xFF5D616E)        // Muted Slate Gray for Timestamps & Captions

// Card Borders & Shadows
val WarmOutline = Color(0xFFEAD2B8)          // Subtle Warm Peach-Ivory Card Border
val WarmDivider = Color(0xFFF2E2D0)          // Crisp Thin Row Divider
val GoldOutline = Color(0xFFF5A623)          // Golden-Amber Accent Border
val VipShadowTint = Color(0x1A2E0F5E)        // Subtle Violet Elevation Shadow Tint

// Supporting Semantic & Action Tokens
val GoldContainer = Color(0xFFFFF3DC)
val OnGoldContainer = Color(0xFF7A4800)
val PurpleContainer = Color(0xFFF6ECF8)      // Soft Lavender-Rose Chip Surface
val OnPurpleContainer = Color(0xFF2E0F5E)
val EmeraldSuccess = Color(0xFF2E7D32)       // Positive / Success / + Credit Green
val EmeraldContainer = Color(0xFFE8F5E9)     // Success Mint Pill
val RoseError = Color(0xFFD32F2F)            // Debit / Negative / Error Red
val RoseContainer = Color(0xFFFFEBEE)        // Debit / Error Soft Pill
val CoralHighlight = Color(0xFFF57C00)       // Warm Coral Highlight Figure
val AmberWarning = Color(0xFFF57C00)
val AmberContainer = Color(0xFFFFF3E0)
val WhatsAppGreen = Color(0xFF2E7D32)
val TelegramBlue = Color(0xFF0284C7)

// Game Mode Category Gradient Endpoints
val ClassicStart = Color(0xFF2E0F5E)
val ClassicEnd = Color(0xFFD81B60)
val BulkStart = Color(0xFF0F766E)
val BulkEnd = Color(0xFF2E7D32)
val MotorStart = Color(0xFFF57C00)
val MotorEnd = Color(0xFFF5A623)
val SpecialStart = Color(0xFFD32F2F)
val SpecialEnd = Color(0xFFD81B60)
val SangamStart = Color(0xFF1B5E20)
val SangamEnd = Color(0xFF2E7D32)
