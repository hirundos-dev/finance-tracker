package com.example.marle.core.common

/**
 * Имя единственной категории расходов, чьё ключевое слово содержится в [keyword].
 * Ключевые слова категорий и сам keyword ожидаются нормализованными (нижний регистр).
 */
fun findCategoryNameByKeyword(
    expenseCategories: List<Pair<String, List<String>>>,
    keyword: String
): String? {
    if (keyword.isBlank()) return null

    val normalizedKeyword = keyword.lowercase()
    val matches = expenseCategories.filter { (_, keywords) ->
        keywords.any { normalizedKeyword.contains(it) }
    }
    return if (matches.size == 1) matches.first().first else null
}
