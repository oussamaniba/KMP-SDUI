package io.github.numq.blueprint.renderer.compose

import androidx.compose.ui.graphics.Color

internal object ColorParser {
    internal fun parseHex(hex: String) = runCatching {
        val cleanHex = hex.removePrefix("#")

        val colorLong = cleanHex.toLong(16)

        val argb = when (cleanHex.length) {
            6 -> (0xFF000000L or colorLong).toInt()

            else -> colorLong.toInt()
        }

        Color(argb)
    }.getOrDefault(Color.Transparent)
}