package io.github.numq.blueprint.runtime.type

private fun DynamicBool.resolveSafe(state: Map<String, String>): Result<Boolean> = when (this) {
    is DynamicBool.Literal -> Result.success(value)

    is DynamicBool.StateKey -> {
        val value = state[key] ?: return Result.failure(ResolveError.MissingKey(key))

        value.toBooleanStrictOrNull()?.let { value ->
            Result.success(value)
        } ?: Result.failure(
            ResolveError.ParseFailed(
                key, value, "Boolean"
            )
        )
    }
}

fun DynamicBool.resolve(state: Map<String, String>): Boolean = resolveSafe(state).getOrDefault(false)