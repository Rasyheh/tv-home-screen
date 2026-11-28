package com.rabuaysheh.tvcozyui.rows

/** Phase 4 stand-ins, exactly the hi-fi's sample tiles. Phase 5 replaces them with real apps + DataStore. */
object SampleRows {
    val watchTogether = listOf("YouTube", "Netflix", "Shahid", "OSN+", "Prime Video")
    val kidsCorner = listOf("YouTube Kids", "Spacetoon Go")
    val aroundTheHouse = listOf("Photos", "Music", "HDMI 1")
}

/** Monogram badge letter: the first Latin letter or digit, upper-cased (hi-fi rule). */
fun monogram(name: String): String =
    (name.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' } ?: name.firstOrNull() ?: ' ')
        .uppercase()
