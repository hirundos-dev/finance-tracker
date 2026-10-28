package com.example.marle.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retryWhen
import com.example.marle.core.common.AndroidLogger
import com.example.marle.core.common.Level

/**
 * Гасит ошибки чтения из БД так, чтобы интерфейс не оставался пустым навсегда.
 *
 * Оператор `catch` завершает поток, поэтому одного `catch` мало: после первой же
 * ошибки поток больше не эмитил ничего до перезапуска процесса, и экран показывал
 * пусто. Здесь сначала делается несколько повторных подписок (Room выполняет запрос
 * заново, поэтому временная ошибка — блокировка, закрытое соединение — проходит),
 * и только когда попытки исчерпаны, отдаётся `default` и событие в [onError].
 *
 * Событие в [onError] отправляется один раз — после исчерпания попыток: иначе
 * пользователь получил бы столько сообщений, сколько было повторов.
 */
internal fun <T> Flow<T>.catchDbErrors(
    logger: AndroidLogger,
    tag: String,
    default: T,
    onError: MutableSharedFlow<Unit>? = null,
    maxRetries: Int = 3,
    retryDelayMillis: Long = 300L
): Flow<T> = retryWhen { cause, attempt ->
    if (cause is CancellationException) return@retryWhen false
    if (attempt >= maxRetries) return@retryWhen false
    logger.log(Level.WARNING, "$tag failed, retry ${attempt + 1}/$maxRetries", cause)
    delay(retryDelayMillis * (attempt + 1))
    true
}.catch { e ->
    if (e is CancellationException) throw e
    logger.log(Level.WARNING, "$tag failed after $maxRetries retries, emitting default", e)
    onError?.tryEmit(Unit)
    emit(default)
}
