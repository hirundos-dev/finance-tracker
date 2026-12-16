package com.example.marle.data

import java.time.LocalDate

/** Насколько работа близка к сроку. */
enum class DueLevel { NO_DATA, OK, SOON, OVERDUE }

/** Последнее выполнение работы: дата и пробег на тот момент. */
data class LastDone(
    val dateEpochDay: Long,
    val odometerKm: Int
)

/**
 * Состояние одной работы: когда её делать в следующий раз и сколько осталось.
 *
 * `remainingKm`/`remainingDays` могут быть отрицательными — это просрочка.
 */
data class DueItem(
    val workKey: String,
    val title: String,
    val kind: CarWorkKind,
    val level: DueLevel,
    val lastDone: LastDone?,
    val nextDateEpochDay: Long?,
    val nextOdometerKm: Int?,
    val remainingKm: Int?,
    val remainingDays: Long?
)

/**
 * Считает сроки работ.
 *
 * Для каждой работы берётся последнее выполнение (`LastDone`): следующий срок —
 * дата записи + интервал в месяцах и пробег записи + интервал в километрах.
 * Срабатывает то, что наступит раньше. Если работы ещё не было — `NO_DATA`:
 * экран просит указать последнюю замену, а не показывает всё просроченным.
 * Работа без интервалов остаётся `OK` и никогда не просрочивается.
 */
object DueCalculator {

    /** За сколько километров предупреждать. */
    const val WARN_KM = 500

    /** За сколько дней предупреждать. */
    const val WARN_DAYS = 14L

    /**
     * Сроки по истории журнала: последнее выполнение каждой работы собирается
     * из записей и вложенных в них работ, затем считается [compute].
     *
     * Одна точка для экрана «Авто» и для напоминаний: иначе они посчитали бы
     * сроки по-разному. Запись без `workKey` (своя работа) в расчёт не идёт —
     * у неё нет места в регламенте.
     */
    fun computeFor(
        works: List<CarWorkSpec>,
        records: List<CarRecord>,
        recordWorks: List<CarRecordWork>,
        odometerKm: Int,
        todayEpochDay: Long
    ): List<DueItem> {
        val recordsById = records.associateBy { it.id }
        val lastDone: Map<String, LastDone> = recordWorks
            .mapNotNull { work ->
                val key = work.workKey ?: return@mapNotNull null
                val record = recordsById[work.recordId] ?: return@mapNotNull null
                key to record
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, done) ->
                val latest = done.maxWith(compareBy({ it.dateEpochDay }, { it.id }))
                LastDone(dateEpochDay = latest.dateEpochDay, odometerKm = latest.odometerKm)
            }
        return compute(works, lastDone, odometerKm, todayEpochDay)
    }

    fun compute(
        works: List<CarWorkSpec>,
        lastDone: Map<String, LastDone>,
        odometerKm: Int,
        todayEpochDay: Long,
        warnKm: Int = WARN_KM,
        warnDays: Long = WARN_DAYS
    ): List<DueItem> = works
        .map { work -> item(work, lastDone[work.key], odometerKm, todayEpochDay, warnKm, warnDays) }
        .sortedWith(compareBy({ urgency(it.level) }, { it.remainingDays ?: Long.MAX_VALUE }))

    private fun item(
        work: CarWorkSpec,
        last: LastDone?,
        odometerKm: Int,
        todayEpochDay: Long,
        warnKm: Int,
        warnDays: Long
    ): DueItem {
        val hasInterval = work.intervalKm != null || work.intervalMonths != null
        if (!hasInterval || last == null) {
            return DueItem(
                workKey = work.key,
                title = work.title,
                kind = work.kind,
                level = if (hasInterval) DueLevel.NO_DATA else DueLevel.OK,
                lastDone = last,
                nextDateEpochDay = null,
                nextOdometerKm = null,
                remainingKm = null,
                remainingDays = null
            )
        }

        val nextKm = work.intervalKm?.let { last.odometerKm + it }
        val nextDate = work.intervalMonths?.let {
            LocalDate.ofEpochDay(last.dateEpochDay).plusMonths(it.toLong()).toEpochDay()
        }
        val remainingKm = nextKm?.minus(odometerKm)
        val remainingDays = nextDate?.minus(todayEpochDay)

        val overdue = (remainingKm != null && remainingKm < 0) || (remainingDays != null && remainingDays < 0)
        val soon = (remainingKm != null && remainingKm <= warnKm) ||
            (remainingDays != null && remainingDays <= warnDays)

        return DueItem(
            workKey = work.key,
            title = work.title,
            kind = work.kind,
            level = when {
                overdue -> DueLevel.OVERDUE
                soon -> DueLevel.SOON
                else -> DueLevel.OK
            },
            lastDone = last,
            nextDateEpochDay = nextDate,
            nextOdometerKm = nextKm,
            remainingKm = remainingKm,
            remainingDays = remainingDays
        )
    }

    private fun urgency(level: DueLevel): Int = when (level) {
        DueLevel.OVERDUE -> 0
        DueLevel.NO_DATA -> 1
        DueLevel.SOON -> 2
        DueLevel.OK -> 3
    }
}
