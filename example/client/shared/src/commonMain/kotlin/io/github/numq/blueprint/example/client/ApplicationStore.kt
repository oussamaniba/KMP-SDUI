package io.github.numq.blueprint.example.client

import io.github.numq.blueprint.chain.BlueprintChain
import io.github.numq.blueprint.chain.ChainError
import io.github.numq.blueprint.chain.ChainEvent
import io.github.numq.blueprint.runtime.action.Effect
import io.github.numq.blueprint.runtime.action.Intent
import io.github.numq.blueprint.runtime.action.Resolution
import io.github.numq.blueprint.runtime.effect.SideEffect
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class ApplicationStore(private val scope: CoroutineScope, private val client: HttpClient) {
    private val _state = MutableStateFlow(ApplicationState())

    val state = _state.asStateFlow()

    private fun updateState(resolution: Resolution) {
        val events = buildList {
            resolution.effects.forEach { effect ->
                if (effect is Effect.Navigation) {
                    when (effect.type) {
                        Effect.Navigation.Type.PUSH -> effect.blueprint?.let { blueprint ->
                            add(ChainEvent.Push(blueprint = blueprint))
                        }

                        Effect.Navigation.Type.POP -> add(ChainEvent.Pop)

                        Effect.Navigation.Type.REPLACE -> effect.blueprint?.let { blueprint ->
                            add(ChainEvent.Replace(blueprint = blueprint))
                        }
                    }
                }
            }

            if (resolution.deltaBlocks.isNotEmpty()) {
                add(ChainEvent.ApplyDeltas(blocks = resolution.deltaBlocks))
            }
        }

        _state.update { currentState ->
            var reductionResult: Result<BlueprintChain> = Result.success(currentState.chain)

            for (event in events) {
                val currentChain = reductionResult.getOrNull() ?: break
                reductionResult = currentChain.reduce(event)
            }

            reductionResult.fold(onSuccess = { newChain ->
                currentState.copy(chain = newChain, isLoading = false)
            }, onFailure = { error ->
                val errorMessage = when (error) {
                    is ChainError.HashMismatch -> "Security Alert: Hash Mismatch (Expected ${error.expected})"

                    is ChainError.SignatureVerificationFailed -> "Security Alert: Invalid Server Signature"

                    is ChainError.CannotPopEmptyChain -> "Navigation Error: Cannot go back further"

                    else -> error.message ?: "Unknown reduction error"
                }

                currentState.copy(error = errorMessage, isLoading = false)
            })
        }
    }

    private fun extractSideEffects(resolution: Resolution) = buildList {
        resolution.effects.forEach { effect ->
            when (effect) {
                is Effect.Snackbar -> add(SideEffect.ShowSnackbar(effect.message, effect.isError))

                is Effect.Dialog -> add(SideEffect.ShowDialog(effect.title, effect.message))

                is Effect.Navigation -> Unit
            }
        }
    }

    private fun interpret(effect: SideEffect) {
        when (effect) {
            is SideEffect.ShowSnackbar -> println("Show Snackbar: ${effect.message} (Error: ${effect.isError})")

            is SideEffect.ShowDialog -> println("Show Dialog: ${effect.title} - ${effect.message}")
        }
    }

    private suspend fun executeNetworkCall(intent: Intent): Result<Resolution> = try {
        val response = client.post("http://localhost:8080/action") {
            contentType(ContentType.Application.ProtoBuf)
            setBody(intent)
        }

        if (response.status.isSuccess()) {
            Result.success(response.body<Resolution>())
        } else {
            Result.failure(IllegalStateException("Action Error ${response.status.value}: ${response.bodyAsText()}"))
        }
    } catch (c: CancellationException) {
        throw c
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun dispatch(intent: Intent) {
        scope.launch {
            _state.update { it.copy(isLoading = true, error = null) }

            executeNetworkCall(intent).fold(onSuccess = { resolution ->
                updateState(resolution)

                extractSideEffects(resolution).forEach { effect -> interpret(effect) }
            }, onFailure = { error ->
                val errorMessage = error.message ?: "Unknown network error"

                _state.update { it.copy(error = errorMessage, isLoading = false) }

                println("Server/Network action error: $errorMessage")
            })
        }
    }
}