package com.example.data.model

import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R

enum class CalligraphyCategory(val label: String) {
    ALL("All"),
    TRENDING("Trending"),
    NASKH("Naskh"),
    THULUTH("Thuluth / Display"),
    DIWANI("Diwani / Flowing"),
    RUQAA("Ruq'ah"),
    KUFIC("Kufic"),
    NASTALIQ("Nastaliq"),
    MODERN("Modern Arabic"),
    ORNAMENTAL("Ornamental")
}

data class ArabicFontFamilyDef(
    val id: String,
    val displayName: String,
    val arabicSampleLabel: String,
    val category: CalligraphyCategory,
    val license: String,
    @FontRes val resId: Int,
    val lineHeightScale: Float = 1.6f
) {
    val composeFontFamily: FontFamily by lazy {
        FontFamily(Font(resId, FontWeight.Normal))
    }
}

enum class HeadingColorMode(val id: String, val label: String) {
    SOLID("solid", "Solid"),
    LINEAR_2("linear2", "2-Color Linear"),
    LINEAR_3("linear3", "3-Color Linear"),
    RADIAL("radial", "Radial"),
    METALLIC("metallic", "Metallic Sheen");

    companion object {
        fun fromId(id: String): HeadingColorMode = entries.firstOrNull { it.id == id } ?: SOLID
    }
}

enum class HeadingOrnamentType(val id: String, val label: String, val shortTag: String) {
    QURAN_CREST("quran_crest", "Al-Quran Crest & Wings", "Trending Crest"),
    CRESCENT_STAR("crescent_star", "Crescent & Star", "Celestial"),
    RADIAL_HALO("radial_halo", "Radiant Halo Glow", "Halo"),
    METALLIC_OUTLINE("metallic_outline", "Crisp Dark Outline", "Outline"),
    SOFT_DIVIDER("soft_divider", "Diamond Line Divider", "Divider"),
    GEOMETRIC_DIAMOND("geometric_diamond", "Geometric Diamond", "Geometric"),
    FLORAL_ARCH("floral_arch", "Floral Arch Crest", "Floral"),
    EMBOSSED_3D("embossed_3d", "Embossed 3D Relief", "3D"),
    GOLD_FRAME("gold_frame", "Royal Frame", "Framed"),
    DOUBLE_BORDER("double_border", "Double Manuscript Border", "Manuscript"),
    PLAIN("plain", "Clean Calligraphy", "Minimal");

    companion object {
        fun fromId(id: String): HeadingOrnamentType = entries.firstOrNull { it.id == id } ?: QURAN_CREST
    }
}

data class HeadingColorPreset(
    val id: String,
    val name: String,
    val mode: HeadingColorMode,
    val primaryArgb: Long,
    val secondaryArgb: Long,
    val tertiaryArgb: Long,
    val outlineArgb: Long,
    val shadowArgb: Long,
    val glowArgb: Long,
    val backdropAlpha: Float,
    val highlightHarakatGold: Boolean = false
)

data class CalligraphyStylePreset(
    val id: String,
    val index: Int,
    val name: String,
    val fontDef: ArabicFontFamilyDef,
    val colorPreset: HeadingColorPreset,
    val ornament: HeadingOrnamentType,
    val isTrending: Boolean = false
) {
    val category: CalligraphyCategory get() = fontDef.category
}

object CalligraphyCatalog {
    const val LICENSE_SUMMARY = "All 19 bundled Arabic/Urdu font families are SIL Open Font License (OFL 1.1) via Google Fonts."

    val solidSwatches: List<Pair<String, Long>> = listOf(
        "Pure White" to 0xFFFFFFFFL,
        "Royal Gold" to 0xFFF2C94CL,
        "Classic Gold" to 0xFFD4AF37L,
        "Silver" to 0xFFD6DCE2L,
        "Emerald Green" to 0xFF3FD6A6L,
        "Moonlit Cyan" to 0xFF56E1E8L,
        "Royal Blue" to 0xFF5D92E6L,
        "Rose Sunset" to 0xFFF4B6C2L,
        "Amethyst" to 0xFFBB86FCL,
        "Bronze" to 0xFFC78952L,
        "Crimson" to 0xFFE35D5DL,
        "Obsidian" to 0xFF141817L
    )

    // 19 genuinely distinct, OFL-licensed Arabic & Urdu calligraphy font families (trending viral scripts first!)
    val fontFamilies: List<ArabicFontFamilyDef> = listOf(
        ArabicFontFamilyDef("amiri_quran", "Amiri Quran", "قرآنی خط", CalligraphyCategory.THULUTH, "OFL 1.1", R.font.amiri_quran, 1.9f),
        ArabicFontFamilyDef("aref_ruqaa", "Aref Ruqaa", "عارف رقعة", CalligraphyCategory.RUQAA, "OFL 1.1", R.font.aref_ruqaa, 1.75f),
        ArabicFontFamilyDef("katibeh", "Katibeh Viral", "خط كتيبة", CalligraphyCategory.THULUTH, "OFL 1.1", R.font.katibeh, 1.5f),
        ArabicFontFamilyDef("vibes", "Vibes Flowing", "خط متدفق", CalligraphyCategory.DIWANI, "OFL 1.1", R.font.vibes, 1.75f),
        ArabicFontFamilyDef("rakkas", "Rakkas Thuluth-Display", "رقاص", CalligraphyCategory.THULUTH, "OFL 1.1", R.font.rakkas, 1.5f),
        ArabicFontFamilyDef("amiri", "Amiri Classical", "أميري", CalligraphyCategory.NASKH, "OFL 1.1", R.font.amiri, 1.6f),
        ArabicFontFamilyDef("harmattan", "Harmattan Reel", "خط هرمتان", CalligraphyCategory.NASKH, "OFL 1.1", R.font.harmattan, 1.65f),
        ArabicFontFamilyDef("noto_naskh", "Noto Naskh Classic", "نسخ أصيل", CalligraphyCategory.NASKH, "OFL 1.1", R.font.noto_naskh_arabic, 1.65f),
        ArabicFontFamilyDef("scheherazade", "Scheherazade New", "شهرزاد", CalligraphyCategory.NASKH, "OFL 1.1", R.font.scheherazade_new, 1.7f),
        ArabicFontFamilyDef("mirza", "Mirza Diwani-Flow", "مرزا", CalligraphyCategory.DIWANI, "OFL 1.1", R.font.mirza, 1.55f),
        ArabicFontFamilyDef("lateef", "Lateef Classical", "لطيف", CalligraphyCategory.NASKH, "OFL 1.1", R.font.lateef, 1.65f),
        ArabicFontFamilyDef("markazi", "Markazi Text", "مركزي", CalligraphyCategory.NASKH, "OFL 1.1", R.font.markazi_text, 1.45f),
        ArabicFontFamilyDef("gulzar", "Gulzar Ornamental", "گلزار", CalligraphyCategory.ORNAMENTAL, "OFL 1.1", R.font.gulzar, 2.05f),
        ArabicFontFamilyDef("noto_nastaliq", "Noto Nastaliq", "نستعلیق", CalligraphyCategory.NASTALIQ, "OFL 1.1", R.font.noto_nastaliq_urdu, 2.15f),
        ArabicFontFamilyDef("lalezar", "Lalezar Monumental", "لالہ زار", CalligraphyCategory.ORNAMENTAL, "OFL 1.1", R.font.lalezar, 1.4f),
        ArabicFontFamilyDef("reem_kufi", "Reem Kufi", "ريم كوفي", CalligraphyCategory.KUFIC, "OFL 1.1", R.font.reem_kufi, 1.55f),
        ArabicFontFamilyDef("noto_kufi", "Noto Kufi Arabic", "كوفي حديث", CalligraphyCategory.KUFIC, "OFL 1.1", R.font.noto_kufi_arabic, 1.5f),
        ArabicFontFamilyDef("el_messiri", "El Messiri", "المسيري", CalligraphyCategory.MODERN, "OFL 1.1", R.font.el_messiri, 1.5f),
        ArabicFontFamilyDef("cairo", "Cairo Geometric", "كايرو", CalligraphyCategory.MODERN, "OFL 1.1", R.font.cairo, 1.45f)
    )

    // 16 trending color, gradient, and metallic palettes (borderless floating reels aesthetics first!)
    val colorPresets: List<HeadingColorPreset> = listOf(
        HeadingColorPreset("viral_pearl_gold", "Viral Pearl & Gold Harakat", HeadingColorMode.SOLID, 0xFFFFFFFFL, 0xFFFFD84DL, 0xFFE5B530L, 0xFF06090CL, 0xF5000000L, 0xCCF2C94CL, 0.0f, highlightHarakatGold = true),
        HeadingColorPreset("royal_gold_metal", "Liquid Gold Foil", HeadingColorMode.METALLIC, 0xFFFFF3B8L, 0xFFE8B93BL, 0xFFA67318L, 0xFF140C02L, 0xF2000000L, 0xCCFFD259L, 0.0f),
        HeadingColorPreset("sunset_rose_dusk", "Twilight Rose Pearl", HeadingColorMode.LINEAR_3, 0xFFFFFFFFL, 0xFFFFCBD1L, 0xFFE88F99L, 0xFF1C080EL, 0xF0000000L, 0xBBF7A8B0L, 0.0f, highlightHarakatGold = true),
        HeadingColorPreset("moonlit_cyan_ice", "Moonlit Cyan Ice", HeadingColorMode.LINEAR_2, 0xFFFFFFFFL, 0xFF7AF6FFL, 0xFF1FB5C9L, 0xFF04141AL, 0xF0000000L, 0xBB5CF0FFL, 0.0f),
        HeadingColorPreset("tiktok_crisp_white", "Reels Crisp White", HeadingColorMode.SOLID, 0xFFFFFFFFL, 0xFFF3EFE6L, 0xFFDCD5C5L, 0xFF05080AL, 0xF5000000L, 0xAAFFFFFFL, 0.0f),
        HeadingColorPreset("emerald_gold", "Emerald & Gold", HeadingColorMode.LINEAR_3, 0xFFFFEB99L, 0xFF5AE8BDL, 0xFF127A5EL, 0xFF031A15L, 0xEE000000L, 0xBB42BA95L, 0.0f),
        HeadingColorPreset("classic_gold_white", "Pearl & Amber Harakat", HeadingColorMode.LINEAR_2, 0xFFFFFFFFL, 0xFFFFD66BL, 0xFFC9912EL, 0xFF140E04L, 0xF0000000L, 0xAAFFE2A1L, 0.0f, highlightHarakatGold = true),
        HeadingColorPreset("silver_metal", "Silver Chrome 3D", HeadingColorMode.METALLIC, 0xFFFFFFFFL, 0xFFD6E0EBL, 0xFF7E8F9EL, 0xFF0D1217L, 0xEE000000L, 0xAADDE6F0L, 0.0f),
        HeadingColorPreset("rose_gold", "Rose Gold Sheen", HeadingColorMode.METALLIC, 0xFFFFEAE2L, 0xFFEB9F91L, 0xFFA6584AL, 0xFF1F0B08L, 0xEE000000L, 0xBBF2B4A5L, 0.0f),
        HeadingColorPreset("sunrise_gold", "Madinah Dawn", HeadingColorMode.LINEAR_3, 0xFFFFF8DBL, 0xFFFFC16BL, 0xFFD97248L, 0xFF210E05L, 0xEE000000L, 0xBBFFD591L, 0.0f),
        HeadingColorPreset("royal_purple", "Amethyst Twilight", HeadingColorMode.LINEAR_3, 0xFFFFFFFFL, 0xFFD4A8FFL, 0xFF7B4EC4L, 0xFF140629L, 0xEE000000L, 0xBBC89CFAL, 0.0f),
        HeadingColorPreset("royal_blue_silver", "Royal Sapphire", HeadingColorMode.LINEAR_2, 0xFFEBF3FFL, 0xFF5D9EF2L, 0xFF1D4894L, 0xFF050E21L, 0xEE000000L, 0xAA6CA2F0L, 0.0f),
        HeadingColorPreset("turquoise_mist", "Turquoise Oasis", HeadingColorMode.LINEAR_2, 0xFFC2FFF9L, 0xFF34C9C0L, 0xFF106E69L, 0xFF041F1DL, 0xEE000000L, 0xAA58D8D0L, 0.0f),
        HeadingColorPreset("radial_halo_gold", "Sunburst Halo Gold", HeadingColorMode.RADIAL, 0xFFFFFADCL, 0xFFFFC95CL, 0xFF9E6B14L, 0xFF1F1202L, 0xF0000000L, 0xDDFFE288L, 0.0f),
        HeadingColorPreset("crimson_gold", "Crimson & Brass", HeadingColorMode.LINEAR_2, 0xFFFFDA7AL, 0xFFE84F4FL, 0xFF7A1515L, 0xFF1C0404L, 0xEE000000L, 0xAAE06060L, 0.0f),
        HeadingColorPreset("obsidian_gold", "Obsidian Gold Ink", HeadingColorMode.SOLID, 0xFF0E1413L, 0xFF1E2D29L, 0xFF090E0DL, 0xFFFFD84DL, 0xCCF2C94CL, 0xAAF2C94CL, 0.0f)
    )

    // 19 real fonts × 16 trending color/gradient palettes × 11 ornament treatments = 3,344 distinct presets
    val totalStyleCount: Int = fontFamilies.size * colorPresets.size * HeadingOrnamentType.entries.size

    private val trendingFontIds = setOf(
        "amiri_quran", "katibeh", "rakkas", "aref_ruqaa", "vibes",
        "lalezar", "gulzar", "reem_kufi", "amiri", "harmattan", "el_messiri"
    )
    private val trendingPaletteIds = setOf(
        "viral_pearl_gold", "royal_gold_metal", "sunset_rose_dusk",
        "moonlit_cyan_ice", "classic_gold_white", "emerald_gold", "radial_halo_gold"
    )
    private val trendingOrnaments = setOf(
        HeadingOrnamentType.QURAN_CREST,
        HeadingOrnamentType.CRESCENT_STAR,
        HeadingOrnamentType.RADIAL_HALO,
        HeadingOrnamentType.METALLIC_OUTLINE,
        HeadingOrnamentType.EMBOSSED_3D,
        HeadingOrnamentType.FLORAL_ARCH,
        HeadingOrnamentType.GOLD_FRAME
    )

    /**
     * Interleaved round-robin order (ornament -> palette -> font) so every consecutive card
     * showcases a genuinely DIFFERENT font family, palette, and ornament instead of repeating
     * the same font 30 times in a row!
     */
    val allStyles: List<CalligraphyStylePreset> by lazy {
        val list = ArrayList<CalligraphyStylePreset>(totalStyleCount)
        var idx = 0
        val ornaments = HeadingOrnamentType.entries
        for (oIdx in ornaments.indices) {
            val ornament = ornaments[oIdx]
            for (pIdx in colorPresets.indices) {
                val palette = colorPresets[(pIdx + oIdx) % colorPresets.size]
                for (fIdx in fontFamilies.indices) {
                    val font = fontFamilies[(fIdx + pIdx) % fontFamilies.size]
                    val id = "${font.id}__${palette.id}__${ornament.id}"
                    val trending = font.id in trendingFontIds &&
                        palette.id in trendingPaletteIds &&
                        ornament in trendingOrnaments
                    list.add(
                        CalligraphyStylePreset(
                            id = id,
                            index = idx++,
                            name = "${font.displayName} • ${palette.name}",
                            fontDef = font,
                            colorPreset = palette,
                            ornament = ornament,
                            isTrending = trending
                        )
                    )
                }
            }
        }
        list
    }

    fun fontById(id: String): ArabicFontFamilyDef =
        fontFamilies.firstOrNull { it.id == id } ?: fontFamilies.first()

    fun presetById(id: String): CalligraphyStylePreset =
        allStyles.firstOrNull { it.id == id } ?: allStyles.first()

    fun defaultPreset(): CalligraphyStylePreset =
        allStyles.firstOrNull {
            it.fontDef.id == "amiri_quran" &&
                it.colorPreset.id == "viral_pearl_gold" &&
                it.ornament == HeadingOrnamentType.QURAN_CREST
        } ?: allStyles.first()
}
