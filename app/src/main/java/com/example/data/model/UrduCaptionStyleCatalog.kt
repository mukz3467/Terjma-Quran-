package com.example.data.model

import com.example.ui.theme.UrduFontChoice

enum class CaptionBoxStyle(val id: String, val label: String, val shortTag: String) {
    FLOATING_REEL("floating_reel", "Viral Floating Glow", "Floating"),
    GOLD_UNDERLINE("gold_underline", "Gold Hairline Underline", "Underline"),
    SUBTITLE_CINEMA("subtitle_cinema", "Clean Cinema Shadow", "Cinema"),
    OUTLINE_BOLD("outline_bold", "Crisp Stroke Outline", "Outline"),
    SOFT_GLOW("soft_glow", "Radiant Halo Glow", "Glow"),
    GRADIENT_BAR("gradient_bar", "Accent Line Bars", "Minimal Bar"),
    GLASS_PILL("glass_pill", "Frosted Glass Pill", "Glass"),
    GOLD_BORDER("gold_border", "Royal Gold Frame", "Gold Frame"),
    DOUBLE_FRAME("double_frame", "Double Manuscript Border", "Manuscript"),
    LIGHT_PARCHMENT("light_parchment", "Ivory Parchment Plate", "Parchment");

    companion object {
        fun fromId(id: String): CaptionBoxStyle =
            entries.firstOrNull { it.id == id } ?: FLOATING_REEL
    }
}

enum class CaptionFontGroup(val label: String) {
    NASTALIQ("Nastaliq"),
    NASKH("Naskh"),
    FLOWING("Flowing"),
    MODERN("Modern")
}

data class CaptionColorPalette(
    val id: String,
    val name: String,
    val textPrimaryArgb: Long,
    val textSecondaryArgb: Long,
    val boxColorArgb: Long,
    val accentColorArgb: Long,
    val boxOpacity: Float
)

data class UrduCaptionStylePreset(
    val id: String,
    val index: Int,
    val name: String,
    val fontChoice: UrduFontChoice,
    val fontGroup: CaptionFontGroup,
    val palette: CaptionColorPalette,
    val boxStyle: CaptionBoxStyle,
    val isTrending: Boolean = false
)

/**
 * Transparent Trending Urdu Auto-Caption Style Library:
 * Combines 12 genuinely bundled SIL OFL 1.1 Urdu/Arabic script font families
 * × 16 trending palettes × 10 caption frame/box/floating treatments = 1,920 distinct presets.
 * Built lazily so low-RAM devices stay fast and smooth.
 */
object UrduCaptionStyleCatalog {
    const val SAMPLE_URDU_LINE = "اور جب قرآن پڑھا جائے تو توجہ سے سنا کرو"
    const val LICENSE_SUMMARY = "12 bundled SIL OFL 1.1 Urdu/Arabic fonts × 16 palettes × 10 floating/frame effects = 1,920 presets."

    val fonts: List<Pair<UrduFontChoice, CaptionFontGroup>> = listOf(
        UrduFontChoice.NOTO_NASTALIQ to CaptionFontGroup.NASTALIQ,
        UrduFontChoice.GULZAR to CaptionFontGroup.NASTALIQ,
        UrduFontChoice.HARMATTAN to CaptionFontGroup.FLOWING,
        UrduFontChoice.NOTO_NASKH to CaptionFontGroup.NASKH,
        UrduFontChoice.AMIRI to CaptionFontGroup.NASKH,
        UrduFontChoice.SCHEHERAZADE to CaptionFontGroup.NASKH,
        UrduFontChoice.MARKAZI_TEXT to CaptionFontGroup.NASKH,
        UrduFontChoice.LATEEF to CaptionFontGroup.FLOWING,
        UrduFontChoice.MIRZA to CaptionFontGroup.FLOWING,
        UrduFontChoice.NOTO_KUFI to CaptionFontGroup.MODERN,
        UrduFontChoice.EL_MESSIRI to CaptionFontGroup.MODERN,
        UrduFontChoice.CAIRO_MODERN to CaptionFontGroup.MODERN
    )

    val palettes: List<CaptionColorPalette> = listOf(
        CaptionColorPalette("viral_white_reel", "Viral Reels White", 0xFFFFFFFFL, 0xFFF4EFE6L, 0xFF061511L, 0xFFD4AF37L, 0.0f),
        CaptionColorPalette("viral_gold_glow", "Reels Gold Glow", 0xFFFFEB9EL, 0xFFD4AF37L, 0xFF071713L, 0xFFF2C94CL, 0.0f),
        CaptionColorPalette("viral_rose_dusk", "Sunset Rose Glow", 0xFFFFFFFFL, 0xFFF7C5C8L, 0xFF1A0F14L, 0xFFF7B2B7L, 0.0f),
        CaptionColorPalette("viral_ice_cyan", "Moonlit Ice Cyan", 0xFFFFFFFFL, 0xFF8EF6F6L, 0xFF06191EL, 0xFF56E1E8L, 0.0f),
        CaptionColorPalette("emerald_glow", "Emerald Lantern", 0xFFD7FFF0L, 0xFF42BA95L, 0xFF041C16L, 0xFF4AC29EL, 0.56f),
        CaptionColorPalette("gold_pearl", "Gold & Pearl", 0xFFFFFFFFL, 0xFFE8C170L, 0xFF0B1F1AL, 0xFFD4AF37L, 0.52f),
        CaptionColorPalette("alabaster_white", "Alabaster White", 0xFFFFFFFFL, 0xFFEAE3D2L, 0xFF061511L, 0xFFD4AF37L, 0.52f),
        CaptionColorPalette("royal_gold", "Royal Gold", 0xFFF7E092L, 0xFFD4AF37L, 0xFF071713L, 0xFFE5BF73L, 0.58f),
        CaptionColorPalette("pearl_silver", "Pearl & Silver", 0xFFFFFFFFL, 0xFFC6CED6L, 0xFF0E1418L, 0xFFD6DCE2L, 0.54f),
        CaptionColorPalette("rose_gold", "Rose Gold", 0xFFFBDCD2L, 0xFFE09F90L, 0xFF1A1010L, 0xFFE4A79AL, 0.54f),
        CaptionColorPalette("sky_turquoise", "Turquoise Oasis", 0xFFD6FBF8L, 0xFF38BDB5L, 0xFF061A1BL, 0xFF38BDB5L, 0.56f),
        CaptionColorPalette("royal_sapphire", "Royal Sapphire", 0xFFE0ECFFL, 0xFF689EF0L, 0xFF071224L, 0xFF5D92E6L, 0.58f),
        CaptionColorPalette("sunset_amber", "Madinah Dawn", 0xFFFFF1C7L, 0xFFE8AE66L, 0xFF1E1308L, 0xFFE8AE66L, 0.54f),
        CaptionColorPalette("amethyst_gold", "Amethyst Twilight", 0xFFF6E8FFL, 0xFFCFA8FFL, 0xFF170D24L, 0xFFE5BF73L, 0.58f),
        CaptionColorPalette("crimson_brass", "Crimson & Brass", 0xFFFFE9C9L, 0xFFDD6868L, 0xFF210B0BL, 0xFFE5BF73L, 0.58f),
        CaptionColorPalette("obsidian_ivory", "Obsidian on Ivory", 0xFF13221EL, 0xFF26473EL, 0xFFF6F1E3L, 0xFFB8923BL, 0.90f)
    )

    // 12 × 16 × 10 = 1,920 genuinely distinct Urdu caption presets
    val totalCount: Int = fonts.size * palettes.size * CaptionBoxStyle.entries.size

    private val trendingBoxStyles = setOf(
        CaptionBoxStyle.FLOATING_REEL,
        CaptionBoxStyle.GOLD_UNDERLINE,
        CaptionBoxStyle.SUBTITLE_CINEMA,
        CaptionBoxStyle.OUTLINE_BOLD,
        CaptionBoxStyle.SOFT_GLOW
    )
    private val trendingPaletteIds = setOf(
        "viral_white_reel", "viral_gold_glow", "viral_rose_dusk", "viral_ice_cyan", "gold_pearl", "emerald_glow"
    )

    /**
     * Interleaved round-robin order (boxStyle -> palette -> font) so every consecutive card
     * showcases a distinct Urdu font family, color palette, and frame/floating treatment.
     */
    val allPresets: List<UrduCaptionStylePreset> by lazy {
        val list = ArrayList<UrduCaptionStylePreset>(totalCount)
        var idx = 0
        val boxes = CaptionBoxStyle.entries
        for (bIdx in boxes.indices) {
            val boxStyle = boxes[bIdx]
            for (pIdx in palettes.indices) {
                val palette = palettes[(pIdx + bIdx) % palettes.size]
                for (fIdx in fonts.indices) {
                    val (font, group) = fonts[(fIdx + pIdx) % fonts.size]
                    val id = "${font.id}__${palette.id}__${boxStyle.id}"
                    list.add(
                        UrduCaptionStylePreset(
                            id = id,
                            index = idx++,
                            name = "${font.displayName} • ${palette.name}",
                            fontChoice = font,
                            fontGroup = group,
                            palette = palette,
                            boxStyle = boxStyle,
                            isTrending = boxStyle in trendingBoxStyles && palette.id in trendingPaletteIds
                        )
                    )
                }
            }
        }
        list
    }

    fun defaultPreset(): UrduCaptionStylePreset =
        allPresets.firstOrNull {
            it.fontChoice == UrduFontChoice.NOTO_NASTALIQ &&
                it.palette.id == "viral_white_reel" &&
                it.boxStyle == CaptionBoxStyle.FLOATING_REEL
        } ?: allPresets.first()
}
