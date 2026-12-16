package com.geori.domain
@JvmInline value class WordId(val value: String) { init { require(value.matches(Regex("0|[1-9][0-9]*")) && value.toIntOrNull()!=null) } }
enum class Category { FOOD, SHOPS, TRANSPORT, NOTICES }
data class WordDefinition(val id: WordId, val korean: String, val romanization: String, val category: Category, val order: Int, val example: String, val exampleRomanization: String, val active: Boolean=true) {
 init { require(listOf(korean,romanization,example,exampleRomanization).all { it.isNotBlank() }); require(order>=0) }
}
