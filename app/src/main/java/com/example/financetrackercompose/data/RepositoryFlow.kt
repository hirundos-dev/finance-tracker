package com.example.financetrackercompose.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.catch
import java.util.logging.Level
import java.util.logging.Logger

internal fun <T> Flow<T>.catchDbErrors(
    logger: Logger,
    tag: String,
    default: T,
    onError: MutableSharedFlow<Unit>? = null
): Flow<T> = catch { e ->
    if (e is CancellationException) throw e
    logger.log(Level.WARNING, "$tag failed", e)
    onError?.tryEmit(Unit)
    emit(default)
}
