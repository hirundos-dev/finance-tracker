package com.example.marle.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.catch
import com.example.marle.utils.AndroidLogger
import com.example.marle.utils.Level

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
