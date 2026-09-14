package com.example.financetrackercompose.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.catch
import com.example.financetrackercompose.utils.AndroidLogger
import com.example.financetrackercompose.utils.Level

internal fun <T> Flow<T>.catchDbErrors(
    logger: AndroidLogger,
    tag: String,
    default: T,
    onError: MutableSharedFlow<Unit>? = null
): Flow<T> = catch { e ->
    if (e is CancellationException) throw e
    logger.log(Level.WARNING, "$tag failed", e)
    onError?.tryEmit(Unit)
    emit(default)
}
