package com.ansk98.bottled.domain.model

/** A curated pastel color available for category selection. */
enum class CategoryColor(val hex: String) {
    CORAL("#F2A7A0"),
    PEACH("#F6C48F"),
    APRICOT("#F7B98D"),
    SALMON("#F3A69B"),
    MELON("#F4B5A2"),
    BLUSH("#E8B4C8"),
    ROSE("#D9A6CC"),
    BERRY("#D6A0B2"),
    TANGERINE("#F5B28D"),
    AMBER("#F6C77A"),
    HONEY("#EAC875"),
    BUTTER("#F5DFA6"),
    CUSTARD("#F1E5A4"),
    LEMON("#EAE89B"),
    CHARTREUSE("#DDE89C"),
    OLIVE("#C2D09A"),
    SAGE("#A9CF9B"),
    MINT("#92D3B0"),
    PISTACHIO("#C8DBA6"),
    FERN("#9FC9A5"),
    MOSS("#B4C79A"),
    CELADON("#B4D8C4"),
    SEAFOAM("#A8D9CC"),
    TURQUOISE("#95D6CD"),
    TEAL("#8CCFCB"),
    AQUA("#92D6D9"),
    CYAN("#9CCFE0"),
    ICE("#B8DCE8"),
    SKY("#8EC9E8"),
    DENIM("#9DBAD2"),
    BLUE("#9BAFE6"),
    PERIWINKLE("#A7B7E8"),
    SLATE_BLUE("#A9BBD3"),
    LAVENDER("#B8A7E5"),
    LILAC("#C3A8E5"),
    VIOLET("#BBA5E0"),
    IRIS("#AFADE0"),
    ORCHID("#D3A3D8"),
    MAUVE("#C9A6D8"),
    PLUM("#C7A6CE"),
    SAND("#DCC7A4"),
    BEIGE("#DEC9B4"),
    LATTE("#D4BCA6"),
    COCOA("#C9AFA2"),
    STONE("#C5C6C8"),
    SILVER("#D0D4D8"),
    SLATE("#BBC6D1"),
    FOG("#B7C4CC"),
    ;

    companion object {
        /** Returns the matching palette color, ignoring surrounding whitespace and case. */
        fun fromHex(hex: String): CategoryColor? =
            entries.firstOrNull { it.hex.equals(hex.trim(), ignoreCase = true) }
    }
}
