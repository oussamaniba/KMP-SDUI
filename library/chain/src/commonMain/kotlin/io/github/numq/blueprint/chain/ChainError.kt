package io.github.numq.blueprint.chain

sealed class ChainError(message: String) : RuntimeException(message) {
    data class HashMismatch(
        val expected: String, val actual: String?
    ) : ChainError("Hash mismatch: expected '$expected', actual '$actual'")

    data class SignatureVerificationFailed(
        val blockHash: String
    ) : ChainError("Signature verification failed for block hash: '$blockHash'")

    class CannotPopEmptyChain : ChainError("Cannot pop an empty or single-screen chain stack") {
        override fun equals(other: Any?) = other is CannotPopEmptyChain

        override fun hashCode() = this::class.hashCode()
    }
}