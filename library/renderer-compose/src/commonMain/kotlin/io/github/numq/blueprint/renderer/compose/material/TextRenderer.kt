package io.github.numq.blueprint.renderer.compose.material

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.numq.blueprint.renderer.BlueprintRenderer
import io.github.numq.blueprint.renderer.ComponentRenderer
import io.github.numq.blueprint.renderer.compose.ColorParser
import io.github.numq.blueprint.renderer.compose.applyNodeModifiers
import io.github.numq.blueprint.renderer.local.LocalBlueprintState
import io.github.numq.blueprint.runtime.BlueprintNode
import io.github.numq.blueprint.runtime.component.MaterialPayload
import io.github.numq.blueprint.runtime.type.resolve

object TextRenderer : ComponentRenderer<MaterialPayload.Text> {
    @Composable
    override fun render(
        node: BlueprintNode, payload: MaterialPayload.Text, renderer: BlueprintRenderer
    ) {
        val state = LocalBlueprintState.current

        Text(
            text = payload.content.resolve(state),
            style = payload.size.toComposeTextStyle(),
            color = payload.colorHex?.let(ColorParser::parseHex) ?: payload.color.toComposeColor(),
            textAlign = payload.align.toComposeTextAlign(),
            maxLines = payload.maxLines,
            modifier = Modifier.applyNodeModifiers(node.modifiers)
        )
    }
}