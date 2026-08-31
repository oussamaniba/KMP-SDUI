// file: library/chain/src/commonMain/kotlin/io/github/numq/blueprint/chain/BlueprintChain.kt
package io.github.numq.blueprint.chain

import io.github.numq.blueprint.runtime.Blueprint

/**
 * Immutable state container managing navigation history stack and cryptographic integrity verification
 * for server-driven UI screens.
 *
 * @property links ordered list of active screen [Blueprint] models in the navigation stack.
 * @property lastAction last transition type applied to this chain.
 * @property strictMode when `true`, cryptographic parent-hash verification and RSA signature checks are enforced.
 * @property verifier optional [SignatureVerifier] engine used to validate signed delta updates.
 */
data class BlueprintChain(
    val links: List<Blueprint> = emptyList(),
    val lastAction: Action = Action.IDLE,
    val strictMode: Boolean = true,
    val verifier: SignatureVerifier? = null
) {
    /**
     * Navigation actions recorded by the chain stack.
     */
    enum class Action {
        PUSH, POP, REPLACE, IDLE
    }

    /** The current active screen at the top of the stack, or `null` if empty. */
    val current: Blueprint? get() = links.lastOrNull()

    /** `true` if there are enough screens in the stack to perform a back ([Action.POP]) operation. */
    val canPop: Boolean get() = links.size > 1

    /** Number of screens currently in the stack. */
    val size: Int get() = links.size

    /**
     * Applies a [ChainEvent] to produce a new state of [BlueprintChain], or returns a [Result.failure] with [ChainError] if validation fails.
     *
     * @param event navigation or state patch event to reduce.
     * @return [Result] containing updated [BlueprintChain] on success, or [ChainError] on failure.
     */
    fun reduce(event: ChainEvent): Result<BlueprintChain> = when (event) {
        is ChainEvent.Push -> when {
            strictMode && links.isNotEmpty() -> when (val currentHash = current?.hash) {
                event.blueprint.previousHash -> Result.success(
                    copy(links = links + event.blueprint, lastAction = Action.PUSH)
                )

                else -> Result.failure(
                    ChainError.HashMismatch(
                        expected = currentHash ?: "null", actual = event.blueprint.previousHash
                    )
                )
            }

            else -> Result.success(copy(links = links + event.blueprint, lastAction = Action.PUSH))
        }

        is ChainEvent.Pop -> when {
            canPop -> Result.success(copy(links = links.dropLast(1), lastAction = Action.POP))

            else -> Result.failure(ChainError.CannotPopEmptyChain())
        }

        is ChainEvent.Replace -> when {
            links.isEmpty() -> Result.success(
                copy(links = listOf(event.blueprint), lastAction = Action.REPLACE)
            )

            else -> {
                val targetPreviousHash = when {
                    links.size > 1 -> links[links.size - 2].hash

                    else -> null
                }

                when {
                    strictMode && targetPreviousHash != null && event.blueprint.previousHash != targetPreviousHash -> {
                        Result.failure(
                            ChainError.HashMismatch(
                                expected = targetPreviousHash, actual = event.blueprint.previousHash
                            )
                        )
                    }

                    else -> Result.success(
                        copy(links = links.dropLast(1) + event.blueprint, lastAction = Action.REPLACE)
                    )
                }
            }
        }

        is ChainEvent.ApplyDeltas -> when {
            links.isEmpty() || event.blocks.isEmpty() -> Result.success(this)

            else -> {
                var currentChain = this

                for (block in event.blocks) {
                    val currentBlueprint = currentChain.current ?: return Result.success(currentChain)

                    when {
                        strictMode && currentBlueprint.hash != block.previousHash -> {
                            return Result.failure(
                                ChainError.HashMismatch(
                                    expected = currentBlueprint.hash, actual = block.previousHash
                                )
                            )
                        }

                        strictMode && verifier != null && !verifier.verify(
                            payload = block.newHash, signatureBase64 = block.signature
                        ) -> {
                            return Result.failure(
                                ChainError.SignatureVerificationFailed(blockHash = block.newHash)
                            )
                        }

                        else -> {
                            val updatedBlueprint = currentBlueprint.copy(
                                state = currentBlueprint.state + block.patches, hash = block.newHash
                            )

                            val newLinks = currentChain.links.toMutableList()

                            newLinks[newLinks.lastIndex] = updatedBlueprint

                            currentChain = currentChain.copy(links = newLinks, lastAction = Action.IDLE)
                        }
                    }
                }

                Result.success(currentChain)
            }
        }
    }
}