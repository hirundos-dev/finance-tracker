package com.example.marle.feature.transactions

import com.example.marle.data.TransactionType
import com.example.marle.utils.PeriodLabelMode
import io.kotest.matchers.shouldBe
import org.junit.Test

/**
 * Границы выборки для инлайн-поиска на «Истории».
 *
 * Смысл: дефолтные фильтры (период = текущий месяц, тип = «все») при введённом запросе
 * не должны ограничивать выдачу — иначе поиск ощущается как «поиск внутри текущего
 * месяца». Как только фильтр выбран, поиск идёт в его рамках.
 */
class HistorySearchScopeTest {

    private val monthStart = 1_000L
    private val monthEnd = 2_000L

    @Test
    fun search_without_filters_looks_through_whole_history() {
        val scope = resolveSearchScope(
            periodStart = monthStart,
            periodEnd = monthEnd,
            query = "кофе",
            filtersAreDefault = true
        )

        scope.start shouldBe Long.MIN_VALUE
        scope.end shouldBe Long.MAX_VALUE
    }

    @Test
    fun search_with_selected_filter_stays_inside_that_filter() {
        val scope = resolveSearchScope(
            periodStart = monthStart,
            periodEnd = monthEnd,
            query = "кофе",
            filtersAreDefault = false
        )

        scope shouldBe SearchScope(monthStart, monthEnd)
    }

    @Test
    fun empty_query_never_widens_past_the_filter() {
        // без запроса показывается обычный отфильтрованный список, а не вся история
        resolveSearchScope(monthStart, monthEnd, query = "", filtersAreDefault = true) shouldBe
            SearchScope(monthStart, monthEnd)
    }

    @Test
    fun blank_query_is_treated_as_no_query() {
        resolveSearchScope(monthStart, monthEnd, query = "   ", filtersAreDefault = true) shouldBe
            SearchScope(monthStart, monthEnd)
    }

    @Test
    fun isSearchGlobal_is_true_only_for_nonblank_query_with_default_filters() {
        isSearchGlobal(query = "кофе", filtersAreDefault = true) shouldBe true
        isSearchGlobal(query = "кофе", filtersAreDefault = false) shouldBe false
        isSearchGlobal(query = "", filtersAreDefault = true) shouldBe false
    }

    @Test
    fun isFiltersDefault_requires_current_month_and_no_type() {
        isFiltersDefault(
            periodMode = PeriodLabelMode.CURRENT_MONTH,
            periodStart = monthStart,
            periodEnd = monthEnd,
            currentMonthStart = monthStart,
            currentMonthEnd = monthEnd,
            type = null
        ) shouldBe true
    }

    @Test
    fun isFiltersDefault_is_false_for_another_period() {
        isFiltersDefault(
            periodMode = PeriodLabelMode.SHORT,
            periodStart = monthStart,
            periodEnd = monthEnd,
            currentMonthStart = monthStart,
            currentMonthEnd = monthEnd,
            type = null
        ) shouldBe false
    }

    @Test
    fun isFiltersDefault_is_false_when_a_type_is_selected() {
        isFiltersDefault(
            periodMode = PeriodLabelMode.CURRENT_MONTH,
            periodStart = monthStart,
            periodEnd = monthEnd,
            currentMonthStart = monthStart,
            currentMonthEnd = monthEnd,
            type = TransactionType.EXPENSE
        ) shouldBe false
    }
}