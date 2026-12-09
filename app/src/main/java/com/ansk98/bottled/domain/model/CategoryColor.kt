package com.ansk98.bottled.domain.model

/** A visually distinct color available for category selection. */
enum class CategoryColor(val hex: String) {
    CORAL("#E85D75"),
    PEACH("#FFB87A"),
    BERRY("#9D174D"),
    TANGERINE("#E66A00"),
    LEMON("#F5E642"),
    OLIVE("#798500"),
    SAGE("#86C777"),
    MINT("#54DDB0"),
    TEAL("#007F82"),
    SKY("#63C4EB"),
    BLUE("#2855B8"),
    VIOLET("#733BC2"),
    LAVENDER("#C6A7F2"),
    PLUM("#653A69"),
    COCOA("#8B5334"),
    SLATE("#77828B"),
    LIME("#24E52B"),
    COBALT("#1638E5"),
    MAGENTA("#EA149F"),
    ORCHID("#BE19E6"),
    FOREST("#17552B"),
    EMERALD("#04F087"),
    BEIGE("#DED8C4"),
    RED("#E82332"),
    CHARTREUSE("#8EC90F"),
    BLUSH("#F0ADC0"),
    CRIMSON("#8F2119"),
    LILAC("#DA81EF"),
    FERN("#26832D"),
    MAUVE("#90217B"),
    ;

    companion object {
        /** Returns the matching palette color, ignoring surrounding whitespace and case. */
        fun fromHex(hex: String): CategoryColor? =
            entries.firstOrNull { it.hex.equals(hex.trim(), ignoreCase = true) }
    }
}
