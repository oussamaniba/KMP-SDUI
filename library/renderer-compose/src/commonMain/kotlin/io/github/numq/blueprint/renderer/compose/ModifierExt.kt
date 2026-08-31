package io.github.numq.blueprint.renderer.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import io.github.numq.blueprint.runtime.modifier.NodeModifier

internal fun Modifier.applyNodeModifiers(modifiers: List<NodeModifier>): Modifier {
    val shape =
        modifiers.filterIsInstance<NodeModifier.CornerRadius>().firstOrNull()?.radius?.dp?.let(::RoundedCornerShape)
            ?: RectangleShape

    return modifiers.fold(this) { acc, mod ->
        when (mod) {
            is NodeModifier.Padding -> acc.padding(
                start = mod.start.dp, top = mod.top.dp, end = mod.end.dp, bottom = mod.bottom.dp
            )

            is NodeModifier.Width -> mod.width.takeUnless(Float::isNaN)?.dp?.let { width ->
                acc.width(width = width)
            } ?: acc

            is NodeModifier.Height -> mod.height.takeUnless(Float::isNaN)?.dp?.let { height ->
                acc.height(height = height)
            } ?: acc

            is NodeModifier.Size -> {
                var sizeMod = acc

                mod.width.takeUnless(Float::isNaN)?.dp?.let { width ->
                    sizeMod = sizeMod.width(width = width)
                }

                mod.height.takeUnless(Float::isNaN)?.dp?.let { height ->
                    sizeMod = sizeMod.height(height = height)
                }

                sizeMod
            }

            is NodeModifier.Background -> acc.background(
                color = ColorParser.parseHex(hex = mod.colorHex), shape = shape
            )

            is NodeModifier.Elevation -> acc.shadow(elevation = mod.elevation.dp, shape = shape, clip = false)

            is NodeModifier.CornerRadius -> acc.clip(shape = shape)

            is NodeModifier.Alpha -> acc.alpha(alpha = mod.alpha)

            is NodeModifier.Weight -> acc

            is NodeModifier.FillMaxWidth -> acc.fillMaxWidth(fraction = mod.fraction)

            is NodeModifier.FillMaxHeight -> acc.fillMaxHeight(fraction = mod.fraction)

            is NodeModifier.FillMaxSize -> acc.fillMaxSize(fraction = mod.fraction)
        }
    }
}

internal val List<NodeModifier>.extractWeight: Float
    get() = this.filterIsInstance<NodeModifier.Weight>().firstOrNull()?.weight ?: 0f