package com.example.marle.data

import java.util.LinkedHashMap
import java.util.Locale

/**
 * Сопоставляет комментарий операции с мерчантом по ключевым словам.
 * Индекс строится один раз в [init] и не пересчитывается при сопоставлении.
 */
class MerchantMatcher(merchants: List<Merchant>) {

    private val byId = HashMap<Long, Merchant>()
    private val keywordToId = HashMap<String, Long?>()
    private val cache = LinkedHashMap<String, Merchant?>(MAX_CACHE_SIZE, LOAD_FACTOR, true)

    init {
        for (merchant in merchants) {
            byId[merchant.id] = merchant
            for (keyword in parseKeywords(merchant.keywords)) {
                val normalized = keyword.lowercase(Locale.ROOT)
                if (keywordToId.containsKey(normalized)) {
                    if (keywordToId[normalized] != merchant.id) {
                        keywordToId[normalized] = null
                    }
                } else {
                    keywordToId[normalized] = merchant.id
                }
            }
        }
    }

    fun match(note: String): Merchant? {
        if (note.isBlank()) return null
        if (cache.containsKey(note)) return cache[note]

        val lower = note.lowercase(Locale.ROOT)
        val matchedIds = HashSet<Long>()
        var ambiguous = false
        for ((keyword, merchantId) in keywordToId) {
            if (!lower.contains(keyword)) continue
            if (merchantId == null) ambiguous = true else matchedIds.add(merchantId)
        }

        val result = if (ambiguous || matchedIds.size != 1) null else byId[matchedIds.first()]
        cache[note] = result
        if (cache.size > MAX_CACHE_SIZE) {
            cache.remove(cache.keys.first())
        }
        return result
    }

    private companion object {
        const val MAX_CACHE_SIZE = 512
        const val LOAD_FACTOR = 0.75f
    }
}
