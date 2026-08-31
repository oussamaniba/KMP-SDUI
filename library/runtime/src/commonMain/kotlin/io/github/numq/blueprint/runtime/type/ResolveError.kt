package io.github.numq.blueprint.runtime.type

sealed class ResolveError(message: String) : RuntimeException(message) {
    data class MissingKey(val key: String) : ResolveError("Missing state key: '$key'")

    data class ParseFailed(
        val key: String, val value: String, val targetType: String
    ) : ResolveError("Failed to parse state key '$key' with value '$value' to $targetType")
}