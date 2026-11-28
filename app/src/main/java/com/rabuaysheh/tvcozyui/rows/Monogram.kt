package com.rabuaysheh.tvcozyui.rows

/** Monogram badge letter: the first Latin letter or digit, upper-cased (hi-fi rule). */
fun monogram(name: String): String =
    (name.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' } ?: name.firstOrNull() ?: ' ')
        .uppercase()
