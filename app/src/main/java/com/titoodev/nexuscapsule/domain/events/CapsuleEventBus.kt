package com.titoodev.nexuscapsule.domain.events

import com.titoodev.nexuscapsule.domain.model.CapsuleEvent
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

interface CapsuleEventBus {
    val events: SharedFlow<CapsuleEvent>

    fun tryEmit(event: CapsuleEvent): Boolean

    suspend fun emit(event: CapsuleEvent)
}

class DefaultCapsuleEventBus : CapsuleEventBus {
    private val _events = MutableSharedFlow<CapsuleEvent>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    override val events: SharedFlow<CapsuleEvent> = _events.asSharedFlow()

    override fun tryEmit(event: CapsuleEvent): Boolean = _events.tryEmit(event)

    override suspend fun emit(event: CapsuleEvent) {
        _events.emit(event)
    }
}
