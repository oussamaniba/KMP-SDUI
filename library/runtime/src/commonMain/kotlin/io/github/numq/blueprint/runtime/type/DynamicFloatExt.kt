package io.github.numq.blueprint.runtime.type

private fun DynamicFloat.resolveSafe(state: Map<String, String>): Result<Float> = when (this) {
    is DynamicFloat.Literal -> Result.success(value)

    is DynamicFloat.StateKey -> {
        val value = state[key] ?: return Result.failure(ResolveError.MissingKey(key))

        value.toFloatOrNull()?.let { value ->
            Result.success(value)
        } ?: Result.failure(ResolveError.ParseFailed(key, value, "Float"))
    }
}

fun DynamicFloat.resolve(state: Map<String, String>): Float = resolveSafe(state).getOrDefault(0f)