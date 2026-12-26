package com.personal.candadoweb.domain

data class BlockedUrl(val pattern: String)
data class MathChallenge(
    val equations: List<String>, val a: Int, val b: Int, val modulus: Int, val answer: Long
)

// Sin operaciones de borrado, por diseño.
interface BlockRepository {
    fun getAll(): Set<BlockedUrl>
    fun add(url: BlockedUrl)
}
