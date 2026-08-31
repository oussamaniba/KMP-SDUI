package io.github.numq.blueprint.renderer.compose.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.numq.blueprint.renderer.BlueprintRenderer
import io.github.numq.blueprint.renderer.ComponentRenderer
import io.github.numq.blueprint.renderer.compose.applyNodeModifiers
import io.github.numq.blueprint.renderer.compose.extractWeight
import io.github.numq.blueprint.runtime.BlueprintNode
import io.github.numq.blueprint.runtime.component.LayoutPayload

object ColumnRenderer : ComponentRenderer<LayoutPayload.Column> {
    @Composable
    override fun render(node: BlueprintNode, payload: LayoutPayload.Column, renderer: BlueprintRenderer) {
        Column(
            modifier = Modifier.applyNodeModifiers(node.modifiers),
            verticalArrangement = payload.verticalArrangement.toVertical(),
            horizontalAlignment = payload.horizontalAlignment.toHorizontal()
        ) {
            node.children.forEachIndexed { index, child ->
                key(child.key) {
                    val weight = child.modifiers.extractWeight

                    Box(modifier = if (weight > 0f) Modifier.weight(weight) else Modifier) {
                        renderer.render(child)
                    }

                    if (payload.spacing > 0f && index < node.children.lastIndex) {
                        Spacer(modifier = Modifier.height(payload.spacing.dp))
                    }
                }
            }
        }
    }
}