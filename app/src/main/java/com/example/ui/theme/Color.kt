package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Obsidian Pro Studio Palette (inspired by CapCut/VN dark editing precision + Tarteel spiritual calm)
val StudioGold = Color(0xFFF2C96B)
val StudioGoldDeep = Color(0xFFC89B3C)
val StudioGoldSoft = Color(0xFFFDF3D7)
val StudioTeal = Color(0xFF33D1B8)
val StudioTealDeep = Color(0xFF136B5E)
val StudioTealSoft = Color(0xFFD5F5EE)
val StudioTealContainer = Color(0xFF132D2E)
val StudioGoldContainer = Color(0xFF2D2514)

// Legacy aliases kept so existing screens compile seamlessly with the upgraded palette
val EmeraldDeep = StudioTealContainer
val EmeraldVibrant = StudioTealDeep
val EmeraldGlow = StudioTeal
val EmeraldMist = Color(0xFF1B2432)
val EmeraldSoftTint = StudioTealSoft

val GoldPrimary = StudioGoldDeep
val GoldBright = StudioGold
val GoldMuted = Color(0xFFA6802D)
val GoldSoftContainer = StudioGoldSoft

// Dark Theme — True Cinema Obsidian (makes 9:16 videos, white calligraphy & sunset visuals POP)
val DarkBackground = Color(0xFF0B0D12)
val DarkSurface = Color(0xFF131720)
val DarkSurfaceVariant = Color(0xFF1A202C)
val DarkSurfaceContainerHigh = Color(0xFF222938)
val DarkOnSurface = Color(0xFFF6F7FA)
val DarkOnSurfaceVariant = Color(0xFF9BA6B8)
val DarkOutline = Color(0xFF2C3547)

// Light Theme — Crisp Porcelain Alabaster
val LightBackground = Color(0xFFF7F6F2)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEECE5)
val LightSurfaceContainerHigh = Color(0xFFE5E1D6)
val LightOnSurface = Color(0xFF131720)
val LightOnSurfaceVariant = Color(0xFF566070)
val LightOutline = Color(0xFFD4CFC2)

// Semantic
val ErrorCrimson = Color(0xFFCF3C4F)
val ErrorContainerDark = Color(0xFF47161E)
val ErrorContainerLight = Color(0xFFFCE2E5)
val SuccessJade = Color(0xFF2EB88A)
val WarningAmber = Color(0xFFE5A43C)

// Caption text color swatches (14 rich viral Reels colors)
val CaptionColorSwatches = listOf(
    0xFFFFFFFFL to "Pure White",
    0xFFFFD84DL to "Viral Gold",
    0xFFE5BF73L to "Royal Brass",
    0xFFFFF4D6L to "Pearl Cream",
    0xFFD6DCE2L to "Silver Chrome",
    0xFF7CE8C7L to "Emerald Glow",
    0xFF56E1E8L to "Moonlit Cyan",
    0xFFA8D8FFL to "Ice Sky",
    0xFF5D92E6L to "Royal Blue",
    0xFFF7B2B7L to "Rose Sunset",
    0xFFCFA8FFL to "Amethyst",
    0xFFFFB66DL to "Madinah Amber",
    0xFFE85D5DL to "Crimson Rose",
    0xFF14211DL to "Obsidian Ink",
)

val CaptionAccentSwatches = listOf(
    0xFFFFD84DL to "Bright Gold",
    0xFFD4AF37L to "Classic Gold",
    0xFFFFFFFFL to "White Glow",
    0xFF33D1B8L to "Electric Teal",
    0xFF56E1E8L to "Cyan",
    0xFF5D92E6L to "Sapphire",
    0xFFF7B2B7L to "Rose Gold",
    0xFFCFA8FFL to "Lavender",
    0xFFE8AE66L to "Amber",
    0xFFE35D5DL to "Crimson",
)

val CaptionBoxColorSwatches = listOf(
    0xFF0B0D12L to "Cinema Obsidian",
    0xFF131A26L to "Midnight Slate",
    0xFF061511L to "Deep Emerald",
    0xFF1E131AL to "Dark Rose",
    0xFF170D24L to "Deep Plum",
    0xFFF6F1E3L to "Ivory Paper",
)
