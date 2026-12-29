package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The hi-fi's stroke icons (24×24 viewBox, 2 px stroke, round caps), copied from its inline SVGs.
 * Drawn white; tint them with ColorFilter.tint at the call site.
 */
object CozyIcons {
    val Tv = stroke("M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z", "M8 21h8M12 17v4")
    val Settings = stroke(
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0z",
        "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z",
    )
    // 0.10.0 family calendar: calendar page, chevron, settings sliders.
    val Calendar = stroke("M6.5 5h11a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3h-11a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3z", "M3.5 10h17M8 3v4M16 3v4")
    val ChevronDown = stroke("M6 9l6 6 6-6")
    val Sliders = stroke("M4 6h9M17 6h3M4 12h3M11 12h9M4 18h8M16 18h4", "M13 6a2 2 0 1 0 4 0a2 2 0 1 0-4 0z", "M7 12a2 2 0 1 0 4 0a2 2 0 1 0-4 0z", "M12 18a2 2 0 1 0 4 0a2 2 0 1 0-4 0z")
    val Plus = stroke("M12 5v14M5 12h14", width = 2.4f)
    val Crescent = stroke("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z")
    val Play = fill("M8 5v14l11-7z")
    val Left = stroke("M15 18l-6-6 6-6")
    val Right = stroke("M9 18l6-6-6-6")
    val Rows = stroke("M4 7h16M4 12h16M4 17h10")
    val Trash = stroke("M3 6h18M8 6V4h8v2M6 6l1 14h10l1-14")
    // From the settings-inputs mock: game pad (PS5), antenna (Live TV), house (Home).
    val Pad = stroke(
        "M6 9h12a4 4 0 0 1 3.8 5.3l-1 3a2.5 2.5 0 0 1-4.3.7L15 16H9l-1.5 2a2.5 2.5 0 0 1-4.3-.7l-1-3A4 4 0 0 1 6 9z",
        "M7 12v2M6 13h2M16 12h.01M18 14h.01",
    )
    /**
     * 0.9.3 PS5 tile: the PS5 wordmark (filled; path from Simple Icons, CC0). Tint it at the call site.
     * Every subpath starts with an absolute M. On Android a relative "m" after "z" is taken from the last drawn
     * point, not the subpath start as in SVG, which drew a dark wedge at the top left of the 5 on the TV.
     * Arc flags are written with spaces ("0 0 1.38", not "001.38").
     */
    const val PS5_WORDMARK_PATH = "M10.4499 14.56905a1.38287 1.38287 0 0 0 1.38287 -1.38287v-2.37841a.83315 .83315 0 0 1 .83416 -.83315h2.68403a.03732 .03732 0 0 0 .03631 -.03732V9.4612a.03631 .03631 0 0 0 -.0363 -.0363H12.1172a1.38287 1.38287 0 0 0 -1.38388 1.38286v2.38043a.83416 .83416 0 0 1 -.83315 .83415H7.25347a.03631 .03631 0 0 0 -.03631 .03632v.47608a.03631 .03631 0 0 0 .03631 .03631zM16.49478 11.35749V9.4612a.03631 .03631 0 0 1 .0363 -.0363h7.30772a.03732 .03732 0 0 1 .03732 .0363v.47609a.03833 .03833 0 0 1 -.03732 .03732h-6.20929a.03631 .03631 0 0 0 -.0363 .03631v1.2356a.3954 .3954 0 0 0 .3964 .39741h4.62267a1.46457 1.46457 0 0 1 0 2.9251h-6.0812a.03631 .03631 0 0 1 -.0363 -.0363v-.47407a.03631 .03631 0 0 1 .0363 -.03632h5.53047a.91586 .91586 0 1 0 -.00706 -1.8307h-4.72656a.83315 .83315 0 0 1 -.83315 -.83416M5.6487 11.64393a.83466 .83466 0 0 0 0 -1.66932H.03654a.03732 .03732 0 0 1 -.03632 -.03732V9.4612a.03631 .03631 0 0 1 .03632 -.0363h6.1528a1.38388 1.38388 0 0 1 0 2.76673H1.9328a.83315 .83315 0 0 0 -.83315 .83416v1.51299a.03631 .03631 0 0 1 -.03631 .0363H.03654a.03631 .03631 0 0 1 -.03632 -.04034v-1.51298a1.38287 1.38287 0 0 1 1.38388 -1.37783Z"
    /** Cropped to the wordmark itself (y 9.4..14.6 of its 24×24 box), so it lines up next to [PlayStationSymbol]. */
    val Ps5Wordmark = fill(PS5_WORDMARK_PATH, x = 0f, y = 9.4f, w = 24f, h = 5.2f)
    /**
     * 0.10.3 PS5 tile: the PlayStation symbol, left of the wordmark (Rasheed's pick E). Simple Icons, CC0.
     * Same rule as the wordmark: every subpath starts with an absolute M (the original had "zm").
     */
    const val PLAYSTATION_SYMBOL_PATH = "M8.984 2.596v17.547l3.915 1.261V6.688c0-.69.304-1.151.794-.991.636.18.76.814.76 1.505v5.875c2.441 1.193 4.362-.002 4.362-3.152 0-3.237-1.126-4.675-4.438-5.827-1.307-.448-3.728-1.186-5.39-1.502zM13.64 18.837l6.296-2.275c.715-.258.826-.625.246-.818-.586-.192-1.637-.139-2.357.123l-4.205 1.5V14.98l.24-.085s1.201-.42 2.913-.615c1.696-.18 3.785.03 5.437.661 1.848.601 2.04 1.472 1.576 2.072-.465.6-1.622 1.036-1.622 1.036l-8.544 3.107V18.86zM1.807 18.6c-1.9-.545-2.214-1.668-1.352-2.32.801-.586 2.16-1.052 2.16-1.052l5.615-2.013v2.313L4.205 17c-.705.271-.825.632-.239.826.586.195 1.637.15 2.343-.12L8.247 17v2.074c-.12.03-.256.044-.39.073-1.939.331-3.996.196-6.038-.479z"
    val PlayStationSymbol = fill(PLAYSTATION_SYMBOL_PATH, x = 0f, y = 2f, w = 24f, h = 20f)
    val Antenna = stroke("M12 12v9M8 21h8", "M5 3l7 9 7-9")
    val Home = stroke("M3 11l9-7 9 7", "M5 10v10h14V10")
    // Settings sheet (settings-inputs mock): palette, bell, USB, small gear, outline play.
    val Palette = stroke(
        "M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0z",
        "M6.8 10a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0-2.4 0z",
        "M10.8 7.5a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0-2.4 0z",
        "M14.8 10a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0-2.4 0z",
    )
    val Bell = stroke("M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9", "M10.3 21a1.9 1.9 0 0 0 3.4 0")
    val Usb = stroke("M12 2v14", "M8 6l4-4 4 4", "M9.5 19a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0z", "M12 12l-5-3v-2M12 10l5-3v-2")
    val Gear = stroke(
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0-6 0z",
        "M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1",
    )
    val PlayOutline = stroke("M8 5v14l11-7z")
    val App = stroke("M8 4h8a4 4 0 0 1 4 4v8a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4V8a4 4 0 0 1 4-4z")
    /** v2 empty photo slot (themes mock). */
    /** 0.9.1 photo mode hint: a remote (rounded bar with a button). */
    val Remote = stroke("M12 2a5 5 0 0 1 5 5v10a5 5 0 0 1-10 0V7a5 5 0 0 1 5-5z", "M12 6.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z")
    val Photo = stroke("M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M7 10a2 2 0 1 0 4 0a2 2 0 1 0-4 0z", "M21 17l-5-5-9 8")
    /** v2 All apps button: four rounded squares. */
    val AllApps = stroke(
        "M5.5 3.5h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z",
        "M15.5 3.5h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z",
        "M5.5 13.5h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z",
        "M15.5 13.5h3a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2h-3a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2z",
    )

    private fun builder() = ImageVector.Builder(
        defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
    )

    private fun stroke(vararg paths: String, width: Float = 2f): ImageVector = builder().apply {
        paths.forEach {
            addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(Color.White),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

    private fun fill(path: String): ImageVector = builder().apply {
        addPath(pathData = addPathNodes(path), fill = SolidColor(Color.White))
    }.build()

    /** A filled path cropped to the box (x, y, w, h) of its 24×24 viewport, so its bounds are the image's bounds. */
    private fun fill(path: String, x: Float, y: Float, w: Float, h: Float): ImageVector = ImageVector.Builder(
        defaultWidth = w.dp, defaultHeight = h.dp, viewportWidth = w, viewportHeight = h,
    ).apply {
        addGroup(translationX = -x, translationY = -y)
        addPath(pathData = addPathNodes(path), fill = SolidColor(Color.White))
        clearGroup()
    }.build()
}
