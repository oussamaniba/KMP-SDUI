package io.github.numq.blueprint.runtime.type

private fun DynamicString.resolveSafe(state: Map<String, String>): Result<String> = when (this) {
    is DynamicString.Literal -> Result.success(value)

    is DynamicString.StateKey -> state[key]?.let { value ->
        Result.success(value)
    } ?: Result.failure(ResolveError.MissingKey(key))
}

/**
 * Resolves this [DynamicString] against the given [state] map.
 * Returns the resolved string, or empty string `""` if the state key is missing.
 *
 * @param state dynamic screen state map.
 * @return resolved string value.
 */
fun DynamicString.resolve(state: Map<String, String>): String = resolveSafe(state).getOrDefault("")